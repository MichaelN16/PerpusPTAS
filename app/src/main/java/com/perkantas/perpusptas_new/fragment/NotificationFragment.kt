package com.perkantas.perpusptas_new.fragment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.activity.NotificationDetailActivity
import com.perkantas.perpusptas_new.adapter.AdapterNotification
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentNotificationBinding
import com.perkantas.perpusptas_new.model.NotificationResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response


class NotificationFragment : Fragment() {
    private lateinit var binding: FragmentNotificationBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var rvNotification:RecyclerView
    private lateinit var adapterNotification: AdapterNotification
    private lateinit var networkHandler: NetworkHandler
    private var currentNotifications: List<NotificationResponse.Data> = emptyList()
    private var notificationCall: Call<NotificationResponse>? = null
    private var isMarkingAll = false
    private val markAllTimeoutRunnable = Runnable {
        if (isMarkingAll) {
            isMarkingAll = false
            binding.progressBar.visibility = View.GONE
            updateMarkAllButton(getUnreadCount())
            networkHandler.showToast("Gagal memproses baca semua. Silakan coba lagi.")
        }
    }
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = object : Runnable {
        override fun run() {
            fetchNotificationsIfActive()
            // Schedule next refresh after 30 seconds
            handler.postDelayed(this, 30000)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentNotificationBinding.inflate(inflater, container, false)
        val view = binding.root
        rvNotification = binding.notificationRv

        sessionManager = SessionManager(requireContext())
        apiClient = ApiClient()
        networkHandler = NetworkHandler(requireContext())

        // Initialize adapter with empty list
        adapterNotification = AdapterNotification(mutableListOf(), object : AdapterNotification.OnAdapterListener {
            override fun onClick(data: NotificationResponse.Data) {
                val intent = Intent(requireContext(), NotificationDetailActivity::class.java)
                intent.putExtra("dataNotification", data)
                startActivity(intent)
            }
        })
        
        // Set up RecyclerView
        val layoutManager = LinearLayoutManager(activity)
        layoutManager.orientation = LinearLayoutManager.VERTICAL
        rvNotification.layoutManager = layoutManager
        rvNotification.adapter = adapterNotification

        //progress bar
        val progressBar = binding.progressBar
        progressBar.visibility = View.VISIBLE

        setSwipeRefresh()
        setMarkAllButton()

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (sessionManager.isLoggedIn()) {
            fetchNotification()
        }
    }

    private fun setMarkAllButton() {
        binding.markAllBtn.setOnClickListener {
            markAllNotificationsAsRead()
        }
    }

    private fun setSwipeRefresh() {
        binding.swipeToRefresh.setColorSchemeColors(
            ContextCompat.getColor(requireContext(), R.color.home_swipe_fg),
            ContextCompat.getColor(requireContext(), R.color.home_tab_selected_bg)
        )
        binding.swipeToRefresh.setProgressBackgroundColorSchemeColor(
            ContextCompat.getColor(requireContext(), R.color.home_swipe_bg)
        )
        binding.swipeToRefresh.setOnRefreshListener {
            fetchNotification()
            binding.swipeToRefresh.isRefreshing = false
        }
    }

    override fun onResume() {
        super.onResume()
        if(sessionManager.isLoggedIn()){
            fetchNotification()
        }
        // Start auto-refresh when fragment becomes visible
        handler.postDelayed(refreshRunnable, 30000)
    }

    override fun onPause() {
        super.onPause()
        // Stop auto-refresh when fragment is no longer visible
        handler.removeCallbacks(refreshRunnable)
        handler.removeCallbacks(markAllTimeoutRunnable)
    }

    private fun fetchNotificationsIfActive() {
        // Only fetch if the fragment is currently active, visible and user is logged in
        if (isResumed && isVisible && sessionManager.isLoggedIn()) {
            fetchNotification()
        }
    }

    override fun onDestroyView() {
        notificationCall?.cancel()
        notificationCall = null
        handler.removeCallbacks(refreshRunnable)
        handler.removeCallbacks(markAllTimeoutRunnable)
        super.onDestroyView()
    }

    private fun fetchNotification() {
        if (!networkHandler.hasNetworkConnection()) {
            binding.progressBar.visibility = View.GONE
            if (isMarkingAll) {
                isMarkingAll = false
                updateMarkAllButton(getUnreadCount())
            }
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        notificationCall?.cancel()
        notificationCall = apiClient.getApiService(requireContext()).getNotification()
        notificationCall?.enqueue(object : Callback<NotificationResponse>{
            override fun onFailure(call: Call<NotificationResponse>, t: Throwable) {
                if (!isAdded || view == null || call.isCanceled) return
                binding.progressBar.visibility = View.GONE
                if (isMarkingAll) {
                    isMarkingAll = false
                    updateMarkAllButton(getUnreadCount())
                }
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
                return
            }

            override fun onResponse(call: Call<NotificationResponse>, response: Response<NotificationResponse>) {
                if (!isAdded || view == null || call.isCanceled) return
                binding.progressBar.visibility = View.GONE
                networkHandler.handleResponse(
                    response,
                    onSuccess = { notificationResponse ->
                        showNotification(notificationResponse.data)
                    },
                    onError = { errorMessage ->
                        if (isMarkingAll) {
                            isMarkingAll = false
                            updateMarkAllButton(getUnreadCount())
                        }
                        networkHandler.showToast(errorMessage)
                    }
                )
            }
        })
    }

    private fun showNotification(notificationData: List<NotificationResponse.Data>) {
        currentNotifications = notificationData
        val unreadCount = notificationData.count { it.read_at == null }
        binding.notificationCountTv.text = "${notificationData.size} notifikasi • $unreadCount belum dibaca"
        updateMarkAllButton(unreadCount)

        if (notificationData.isEmpty()){
            rvNotification.visibility = View.GONE
            binding.emptyStateContainer.visibility = View.VISIBLE
        } else {
            binding.emptyStateContainer.visibility = View.GONE
            rvNotification.visibility = View.VISIBLE

            // Use the new updateData method instead of creating a new adapter
            adapterNotification.updateData(notificationData)
        }

    }

    private fun updateMarkAllButton(unreadCount: Int) {
        when {
            isMarkingAll -> {
                binding.markAllBtn.visibility = View.VISIBLE
                binding.markAllBtn.isEnabled = false
                binding.markAllBtn.text = "Memproses..."
            }
            unreadCount > 0 -> {
                binding.markAllBtn.visibility = View.VISIBLE
                binding.markAllBtn.isEnabled = true
                binding.markAllBtn.text = "Baca Semua"
            }
            else -> {
                binding.markAllBtn.visibility = View.GONE
                binding.markAllBtn.isEnabled = false
                binding.markAllBtn.text = "Baca Semua"
            }
        }
    }

    private fun markAllNotificationsAsRead() {
        if (isMarkingAll) return

        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        val unreadNotifications = currentNotifications.filter { it.read_at == null }
        if (unreadNotifications.isEmpty()) {
            networkHandler.showToast("Semua notifikasi sudah terbaca")
            return
        }

        isMarkingAll = true
        binding.progressBar.visibility = View.VISIBLE
        updateMarkAllButton(unreadNotifications.size)
        handler.postDelayed(markAllTimeoutRunnable, 15000)

        val total = unreadNotifications.size
        var completed = 0
        var failed = 0

        unreadNotifications.forEach { notification ->
            apiClient.getApiService(requireContext()).sendReadMark(notification.id)
                .enqueue(object : Callback<NotificationResponse> {
                    override fun onFailure(call: Call<NotificationResponse>, t: Throwable) {
                        if (!isAdded || view == null || call.isCanceled) return
                        failed += 1
                        completed += 1
                        finishMarkAllIfNeeded(total, completed, failed)
                    }

                    override fun onResponse(
                        call: Call<NotificationResponse>,
                        response: Response<NotificationResponse>
                    ) {
                        if (!isAdded || view == null || call.isCanceled) return
                        if (!response.isSuccessful) {
                            failed += 1
                        }
                        completed += 1
                        finishMarkAllIfNeeded(total, completed, failed)
                    }
                })
        }
    }

    private fun finishMarkAllIfNeeded(total: Int, completed: Int, failed: Int) {
        if (completed < total) return

        handler.removeCallbacks(markAllTimeoutRunnable)
        isMarkingAll = false
        binding.progressBar.visibility = View.GONE
        updateMarkAllButton(getUnreadCount())

        if (failed == 0) {
            networkHandler.showToast("Semua notifikasi sudah ditandai terbaca")
        } else {
            networkHandler.showToast("Sebagian notifikasi gagal ditandai terbaca")
        }

        fetchNotification()
    }

    private fun getUnreadCount(): Int {
        return currentNotifications.count { it.read_at == null }
    }
}