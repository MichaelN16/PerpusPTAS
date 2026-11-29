package com.perkantas.perpusptas_new.fragment

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.activity.HistoryDetailActivity
import com.perkantas.perpusptas_new.adapter.AdapterHistory
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentRentListBinding
import com.perkantas.perpusptas_new.model.RentHistoryResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import com.perkantas.perpusptas_new.util.getStatus
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RentListFragment : Fragment() {
    private lateinit var binding: FragmentRentListBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var rvRent: RecyclerView
    private lateinit var adapterHistory: AdapterHistory
    private lateinit var networkHandler: NetworkHandler
    private var rentList = ArrayList<RentHistoryResponse.RentData>()
    private var rentCall: Call<RentHistoryResponse>? = null

    companion object {
        fun newInstance(key: String, type: String): RentListFragment {
            val fragment = RentListFragment()
            val args = Bundle()
            args.putString("key", key)
            args.putString("type", type)
            fragment.arguments = args
            return fragment
        }
    }

    private var key = ""
    private var type = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        key = requireArguments().getString("key", "")
        type = requireArguments().getString("type", "")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding = FragmentRentListBinding.inflate(LayoutInflater.from(context), container, false)
        rvRent = binding.rentHistoryRv

        sessionManager = SessionManager(requireContext())
        apiClient = ApiClient()
        networkHandler = NetworkHandler(requireContext())

        val progressBar = binding.progressBar
        progressBar.visibility = View.VISIBLE

        binding.searchEt.addTextChangedListener(object : TextWatcher{
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(s: CharSequence?, p1: Int, p2: Int, p3: Int) {
                try {
                    adapterHistory.filter.filter(s)
                } catch (e: Exception) {
                    Log.d("Response", "Search exception : ${e.message}")
                }
            }
            override fun afterTextChanged(p0: Editable?) {}
        })

        setSwipeRefresh()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (sessionManager.isLoggedIn()) {
            fetchRentList()
        }
    }

    private fun setSwipeRefresh() {
        binding.swipeToRefresh.setOnRefreshListener {
            fetchRentList()
            binding.swipeToRefresh.isRefreshing = false
        }
    }

    override fun onResume() {
        super.onResume()
        if(rentList.isEmpty()) fetchRentList()
    }


    override fun onDestroyView() {
        rentCall?.cancel()
        rentCall = null
        super.onDestroyView()
    }

    private fun fetchRentList() {
        if (!networkHandler.hasNetworkConnection()){
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        rentList.clear()
        rentCall?.cancel()
        rentCall = apiClient.getApiService(requireContext()).getRentList(key)
        rentCall?.enqueue(object : Callback<RentHistoryResponse>{
            override fun onResponse(call: Call<RentHistoryResponse>, response: Response<RentHistoryResponse>) {
                if (!isAdded || view == null || call.isCanceled) return
                networkHandler.handleResponse(
                    response,
                    onSuccess = { result ->
                        if(result.success == true){
                            binding.progressBar.visibility = View.GONE
                            val rentHistory = response.body()!!.data

                            if (response.isSuccessful){
                                //rentList.addAll(rentHistory)
                                rentList = ArrayList(rentHistory)
                                showRentList()
                            }
                            else{
                                networkHandler.showToast("Tidak ada daftar riwayat peminjaman. Silahkan pinjam buku.")
                            }
                        }
                    },
                    onError = { errorMessage ->
                        networkHandler.showToast("Gagal mengambil data riwayat peminjaman: $errorMessage ")
                    }

                )
            }

            override fun onFailure(call: Call<RentHistoryResponse>, t: Throwable) {
                if (!isAdded || view == null || call.isCanceled) return
                binding.progressBar.visibility = View.GONE
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
            }
        })
    }

    private fun showRentList() {
        val layoutManager = LinearLayoutManager(activity)
        layoutManager.orientation = LinearLayoutManager.VERTICAL
        rvRent.layoutManager = layoutManager

        val mappedRentList = rentList.map { Pair(it, getStatus(it)) }

        // Check if the filtered rent list is empty
        if (mappedRentList.isEmpty()) {
            // Hide the RecyclerView
            rvRent.visibility = View.GONE
            // Keep search input shell visible so outlined style remains consistent.
            binding.searchInputLayout.visibility = View.VISIBLE
            // Show a message indicating no items for this status
            binding.noItemTv.visibility = View.VISIBLE
        } else {
            // Show the RecyclerView if there are items
            rvRent.visibility = View.VISIBLE
            binding.searchInputLayout.visibility = View.VISIBLE
            // Hide the message TextView
            binding.noItemTv.visibility = View.GONE

            // Extract the RentHistoryResponse.RentData objects from the pairs
            val rentDataList = mappedRentList.map { it.first }

            // Create an adapter and set it to the RecyclerView
            adapterHistory = AdapterHistory(ArrayList(rentDataList), object : AdapterHistory.OnAdapterListener {
                override fun onClick(data: RentHistoryResponse.RentData) {
                    val intent = Intent(requireContext(), HistoryDetailActivity::class.java)
                    intent.putExtra("dataHistory", data)
                    startActivity(intent)
                }
            }, ArrayList(rentDataList))
            rvRent.adapter = adapterHistory
        }
    }
}