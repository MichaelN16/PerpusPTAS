package com.perkantas.perpusptas_new.fragment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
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

        if(sessionManager.isLoggedIn()){
            fetchNotification()
        }
        setSwipeRefresh()

        return view
    }

    private fun setSwipeRefresh() {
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
    }

    private fun fetchNotificationsIfActive() {
        // Only fetch if the fragment is currently active, visible and user is logged in
        if (isResumed && isVisible && sessionManager.isLoggedIn()) {
            fetchNotification()
        }
    }

    private fun fetchNotification() {
        if (!networkHandler.hasNetworkConnection()) {
            binding.progressBar.visibility = View.GONE
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        apiClient.getApiService(requireContext()).getNotification().enqueue(object : Callback<NotificationResponse>{
            override fun onFailure(call: Call<NotificationResponse>, t: Throwable) {
                binding.progressBar.visibility = View.GONE
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
                return
            }

            override fun onResponse(call: Call<NotificationResponse>, response: Response<NotificationResponse>) {
                binding.progressBar.visibility = View.GONE
                networkHandler.handleResponse(
                    response,
                    onSuccess = { notificationResponse ->
                        showNotification(notificationResponse.data)
                    },
                    onError = { errorMessage ->
                        networkHandler.showToast(errorMessage)
                    }
                )
            }
        })
    }

    private fun showNotification(notificationData: List<NotificationResponse.Data>) {
        if (notificationData.isEmpty()){
            rvNotification.visibility = View.GONE
            binding.noItemTv.visibility = View.VISIBLE
        } else {
            binding.noItemTv.visibility = View.GONE
            rvNotification.visibility = View.VISIBLE

            // Use the new updateData method instead of creating a new adapter
            adapterNotification.updateData(notificationData)
        }

    }
}