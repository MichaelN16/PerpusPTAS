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
import androidx.fragment.app.activityViewModels
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.activity.BookDetailActivity
import com.perkantas.perpusptas_new.activity.VerificationActivity
import com.perkantas.perpusptas_new.adapter.AdapterBook
import com.perkantas.perpusptas_new.adapter.AdapterBookListHeader
import com.perkantas.perpusptas_new.adapter.AdapterSections
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.shared.SharedSearchViewModel
import com.perkantas.perpusptas_new.databinding.FragmentBookBinding
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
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
    private lateinit var sectionAdapter: AdapterSections
    private lateinit var bookListHeaderAdapter: AdapterBookListHeader
    private lateinit var combinedAdapter: ConcatAdapter
    private lateinit var networkHandler: NetworkHandler
    private val sharedViewModel: SharedSearchViewModel by activityViewModels()

    private var categoryId = 0
    private var category = ""

    //pagination state
    private var page = 1
    private var totalPages = 1
    private var isLoading = false
    private var sectionsCall: Call<com.perkantas.perpusptas_new.model.SectionResponse>? = null
    private var booksCall: Call<BookResponse>? = null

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

        sectionAdapter = AdapterSections { openBookDetail(it) }

        adapterBook = AdapterBook(arrayListOf(), arrayListOf(), object : AdapterBook.OnAdapterListener{
            override fun onClick(data: BookResponse.DataBook) {
                openBookDetail(data)
            }

        })

        bookListHeaderAdapter = AdapterBookListHeader()
        combinedAdapter = ConcatAdapter(sectionAdapter, bookListHeaderAdapter, adapterBook)
        rvBook.adapter = combinedAdapter

        ///endless scrolling
        rvBook.addOnScrollListener(object : RecyclerView.OnScrollListener(){
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()
                val firstBookPosition = sectionAdapter.itemCount + bookListHeaderAdapter.itemCount
                val lastBookPosition = firstBookPosition + adapterBook.itemCount - 1

                if(!isLoading && page < totalPages){
                    if (lastVisiblePosition >= lastBookPosition){
                        page++
                        loadBooks(false)
                    }
                }
                super.onScrolled(recyclerView, dx, dy)
            }
        })

        setSwipeRefresh()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Search functionality updated via SharedViewModel
        sharedViewModel.searchQuery.observe(viewLifecycleOwner) { query ->
            try {
                if (::adapterBook.isInitialized) {
                    page = 1
                    val cached = if (query.isEmpty()) sharedViewModel.cachedBooksByCategory[categoryId] else null
                    if (cached != null) {
                        totalPages = cached.first
                        adapterBook.updateBooks(ArrayList(cached.second))
                        adapterBook.setShowFooter(page >= totalPages)
                        binding.booksRv.visibility = View.VISIBLE
                        binding.noItemTv.visibility = View.GONE
                    } else {
                        adapterBook.updateBooks(arrayListOf())
                        loadBooks(false)
                    }
                }
            } catch (e: Exception) {
                Log.d("Response", "Search exception : ${e.message}")
            }
        }

        if (category == "Semua") {
            val cachedSections = sharedViewModel.cachedSections
            if (cachedSections != null) {
                sectionAdapter.updateSections(cachedSections)
            } else {
                loadSections()
            }
        }

        if (sharedViewModel.searchQuery.value.isNullOrEmpty()) {
            sharedViewModel.cachedBooksByCategory[categoryId]?.let { (cachedTotalPages, cachedBooks) ->
                totalPages = cachedTotalPages
                adapterBook.updateBooks(ArrayList(cachedBooks))
                adapterBook.setShowFooter(page >= totalPages)
                binding.booksRv.visibility = View.VISIBLE
                binding.noItemTv.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        sectionsCall?.cancel()
        sectionsCall = null
        booksCall?.cancel()
        booksCall = null
        isLoading = false
        super.onDestroyView()
    }

    private fun openBookDetail(data: BookResponse.DataBook) {
        if (sessionManager.isLoggedIn()) {
            val intent = Intent(requireContext(), BookDetailActivity::class.java)
            intent.putExtra("dataBook", data)
            startActivity(intent)
        } else {
            Toast.makeText(requireContext(), "Silahkan log in untuk menggunakan fitur ini", Toast.LENGTH_SHORT).show()
            startActivity(Intent(requireContext(), VerificationActivity::class.java))
        }
    }

    private fun setSwipeRefresh() {
        binding.swipeToRefresh.setColorSchemeColors(
            ContextCompat.getColor(requireContext(), R.color.home_swipe_fg)
        )
        binding.swipeToRefresh.setProgressBackgroundColorSchemeColor(
            ContextCompat.getColor(requireContext(), R.color.home_swipe_bg)
        )
        binding.swipeToRefresh.setOnRefreshListener {
            page = 1
            loadBooks(true)
        }
    }

    private fun loadSections() {
        if (!networkHandler.hasNetworkConnection()) return

        sectionsCall?.cancel()
        sectionsCall = apiClient.getApiService(requireContext()).getSections()
        sectionsCall?.enqueue(object : Callback<com.perkantas.perpusptas_new.model.SectionResponse> {
                override fun onResponse(
                    call: Call<com.perkantas.perpusptas_new.model.SectionResponse>,
                    response: Response<com.perkantas.perpusptas_new.model.SectionResponse>
                ) {
                    if (!isAdded || view == null || call.isCanceled) return
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { sectionResponse ->
                            sharedViewModel.cachedSections = sectionResponse.data
                            sectionAdapter.updateSections(sectionResponse.data)
                        },
                        onError = { networkHandler.showToast(it) }
                    )
                }

                override fun onFailure(
                    call: Call<com.perkantas.perpusptas_new.model.SectionResponse>,
                    t: Throwable
                ) {
                    if (!isAdded || view == null || call.isCanceled) return
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }
            })
    }

    override fun onResume() {
        super.onResume()
        if (adapterBook.itemCount == 0) loadBooks(false)
    }

    private fun loadBooks(isOnRefresh: Boolean) {
        if (isLoading) return
        
        // Check network connectivity before making the request
        if (!networkHandler.hasNetworkConnection()) {
            binding.shimmerFrameLayout.visibility = View.GONE
            binding.shimmerFrameLayout.stopShimmer()
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            isLoading = false
            binding.swipeToRefresh.isRefreshing = false
            return
        }

        isLoading = true
        if (!isOnRefresh) {
            binding.booksRv.visibility = View.GONE
            binding.shimmerFrameLayout.visibility = View.VISIBLE
            binding.shimmerFrameLayout.startShimmer()
        }

        val searchQuery = sharedViewModel.searchQuery.value?.takeIf { it.isNotEmpty() }
        val apiService = apiClient.getApiService(requireContext())
        val call: Call<BookResponse> = if (searchQuery != null) {
            apiService.searchBooks(searchQuery, page)
        } else {
            apiService.getBookIndex(page, totalPages, categoryId)
        }

        booksCall?.cancel()
        booksCall = call
        call.enqueue(object : Callback<BookResponse> {
            override fun onResponse(call: Call<BookResponse>, response: Response<BookResponse>) {
                if (!isAdded || view == null || call.isCanceled) return
                networkHandler.handleResponse(
                    response,
                    onSuccess = { bookResponse ->
                        binding.shimmerFrameLayout.visibility = View.GONE
                        binding.shimmerFrameLayout.stopShimmer()
                        totalPages = bookResponse.pagination.totalPages
                        val books = bookResponse.dataBook

                        // 🔑 Apply client-side filter (extra safeguard)
                        val filteredBooks = if (category == "Semua") {
                            ArrayList(books)
                        } else {
                            ArrayList(books.filter { it.category == category })
                        }

                        if (searchQuery == null && page == 1 && filteredBooks.isNotEmpty()) {
                            sharedViewModel.cachedBooksByCategory[categoryId] = Pair(totalPages, ArrayList(filteredBooks))
                        }

                        if (page == 1 && filteredBooks.isEmpty()) {
                            binding.booksRv.visibility = View.GONE
                            binding.noItemTv.visibility = View.VISIBLE
                        } else {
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
                        binding.shimmerFrameLayout.visibility = View.GONE
                        binding.shimmerFrameLayout.stopShimmer()
                        networkHandler.showToast("Gagal memuat data: $errorMessage")
                    }
                )
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
            }

            override fun onFailure(call: Call<BookResponse>, t: Throwable) {
                if (!isAdded || view == null || call.isCanceled) return
                binding.shimmerFrameLayout.visibility = View.GONE
                binding.shimmerFrameLayout.stopShimmer()
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
            }
        })
    }

}
