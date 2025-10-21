package com.perkantas.perpusptas_new.fragment

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.activity.BookDetailActivity
import com.perkantas.perpusptas_new.activity.VerificationActivity
import com.perkantas.perpusptas_new.adapter.AdapterBook
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.databinding.FragmentBookBinding
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookFragment : Fragment() {
    private lateinit var binding:FragmentBookBinding
    private lateinit var adapterBook: AdapterBook
    private lateinit var rvBook: RecyclerView
    private lateinit var apiClient:ApiClient
    private lateinit var sessionManager:SessionManager
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var networkHandler: NetworkHandler

    private var categoryId = 0
    private var category = ""

    //pagination state
    private var page = 1
    private var totalPages = 1
    private var isLoading = false

    companion object {
        fun newInstance(categoryId: Int, category: String): BookFragment {
            val fragment = BookFragment()
            val args = Bundle()
            args.putInt("categoryId", categoryId)
            args.putString("category", category)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        categoryId = requireArguments().getInt("categoryId", 0)
        category = requireArguments().getString("category", "")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentBookBinding.inflate(inflater, container, false)
        rvBook = binding.booksRv

        apiClient = ApiClient()
        sessionManager = SessionManager(requireContext())
        networkHandler = NetworkHandler(requireContext())

        layoutManager = LinearLayoutManager(activity)
        rvBook.layoutManager = layoutManager

        adapterBook = AdapterBook(arrayListOf(), arrayListOf(), object : AdapterBook.OnAdapterListener{
            override fun onClick(data: BookResponse.DataBook) {
                if(sessionManager.isLoggedIn()){
                    val intent = Intent(requireContext(), BookDetailActivity::class.java)
                    intent.putExtra("dataBook", data)
                    startActivity(intent)
                } else {
                    Toast.makeText(requireContext(), "Silahkan log in untuk menggunakan fitur ini", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(requireContext(), VerificationActivity::class.java))
                }
            }

        })

        rvBook.adapter = adapterBook

        ///endless scrolling
        rvBook.addOnScrollListener(object : RecyclerView.OnScrollListener(){
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val visibleItemCount = layoutManager.childCount
                val pastVisibleItem = layoutManager.findFirstVisibleItemPosition()
                val total = adapterBook.itemCount

                if (com.perkantas.perpusptas_new.BuildConfig.DEBUG) {
                    Log.d("ScrollDebug", "page=$page totalPages=$totalPages vis=$visibleItemCount first=$pastVisibleItem total=$total dy=$dy")
                }

                if(!isLoading && page < totalPages){
                    if (visibleItemCount + pastVisibleItem >= total){
                        if (com.perkantas.perpusptas_new.BuildConfig.DEBUG) {
                            Log.d("ScrollDebug", "Triggered load more → page=${page+1}")
                        }
                        page++
                        loadBooks(false)
                    }
                }
                super.onScrolled(recyclerView, dx, dy)
            }
        })

        // Search functionality
        binding.searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                try {
                    adapterBook.filter.filter(s)
                } catch (e: Exception) {
                    Log.d("Response", "Search exception : ${e.message}")
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        setSwipeRefresh()
        loadBooks(false)

        return binding.root
    }

    private fun setSwipeRefresh() {
        binding.swipeToRefresh.setOnRefreshListener {
            page = 1
            loadBooks(true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (adapterBook.itemCount == 0) loadBooks(false)
    }

    private fun loadBooks(isOnRefresh: Boolean) {
        // Check network connectivity before making the request
        if (!networkHandler.hasNetworkConnection()) {
            binding.progressBar.visibility = View.GONE
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            isLoading = false
            binding.swipeToRefresh.isRefreshing = false
            return
        }

        isLoading = true
        if (!isOnRefresh) binding.progressBar.visibility = View.VISIBLE

        val apiService = apiClient.getApiService(requireContext())
        val call: Call<BookResponse> = apiService.getBookIndex(page, totalPages, categoryId)

        call?.enqueue(object : Callback<BookResponse> {
            override fun onResponse(call: Call<BookResponse>, response: Response<BookResponse>) {
                networkHandler.handleResponse(
                    response,
                    onSuccess = { bookResponse ->
                        binding.progressBar.visibility = View.GONE
                        totalPages = bookResponse.pagination.totalPages
                        val books = bookResponse.dataBook

                        // 🔑 Apply client-side filter (extra safeguard)
                        val filteredBooks = if (category == "Semua") {
                            ArrayList(books)
                        } else {
                            ArrayList(books.filter { it.category == category })
                        }

                        if (page == 1 && filteredBooks.isEmpty()) {
                            binding.searchEt.visibility = View.GONE
                            binding.booksRv.visibility = View.GONE
                            binding.noItemTv.visibility = View.VISIBLE
                        } else {
                            binding.searchEt.visibility = View.VISIBLE
                            binding.booksRv.visibility = View.VISIBLE
                            binding.noItemTv.visibility = View.GONE

                            if (isOnRefresh || page == 1) {
                                // replace with new data
                                adapterBook.updateBooks(filteredBooks)
                                rvBook.scrollToPosition(0) // optional: always reset to top
                            } else {
                                // append for endless scrolling
                                adapterBook.addBooks(filteredBooks)
                            }

                            if (page >= totalPages) {
                                adapterBook.setShowFooter(true)
                            } else {
                                adapterBook.setShowFooter(false)
                            }
                        }
                    },
                    onError = { errorMessage ->
                        binding.progressBar.visibility = View.GONE
                        networkHandler.showToast("Gagal memuat data: $errorMessage")
                    }
                )
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
            }

            override fun onFailure(call: Call<BookResponse>, t: Throwable) {
                binding.progressBar.visibility = View.GONE
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
            }
        })
    }

}
