package com.perkantas.perpusptas_new.fragment

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.adapter.AdapterDigitalMaterial
import com.perkantas.perpusptas_new.databinding.FragmentDigitalMaterialBinding
import com.perkantas.perpusptas_new.model.DigitalMaterialCategoryResponse
import com.perkantas.perpusptas_new.model.DigitalMaterialResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.ExternalLinkOpener
import com.perkantas.perpusptas_new.util.NetworkHandler
import com.perkantas.perpusptas_new.util.ThemeManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DigitalMaterialFragment : Fragment() {

    private var _binding: FragmentDigitalMaterialBinding? = null
    private val binding get() = _binding!!

    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler
    private lateinit var adapter: AdapterDigitalMaterial

    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    private var categoriesCall: Call<DigitalMaterialCategoryResponse>? = null
    private var materialsCall: Call<DigitalMaterialResponse>? = null

    private val categories: ArrayList<String> = arrayListOf("Semua")
    private var selectedCategory: String? = null
    private var currentSearchQuery: String = ""

    private var currentPage = 1
    private var totalPages = 1
    private var isLoading = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDigitalMaterialBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        apiClient = ApiClient()
        networkHandler = NetworkHandler(requireContext())

        setupDarkModeSwitch()
        setupRecyclerView()
        setupSearch()
        setupSwipeRefresh()
        renderCategoryTabs()

        loadCategories()
        loadMaterials(resetPage = true)
    }

    override fun onResume() {
        super.onResume()
        _binding?.darkModeSwitch?.setChecked(
            ThemeManager.isDarkMode(requireContext()),
            animate = false
        )
    }

    override fun onDestroyView() {
        searchRunnable?.let { searchHandler.removeCallbacks(it) }
        categoriesCall?.cancel()
        materialsCall?.cancel()
        categoriesCall = null
        materialsCall = null
        _binding = null
        super.onDestroyView()
    }

    private fun setupDarkModeSwitch() {
        binding.darkModeSwitch.setChecked(ThemeManager.isDarkMode(requireContext()), animate = false)
        binding.darkModeSwitch.onToggleListener = { isDark ->
            if (isAdded && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                activity?.window?.setWindowAnimations(android.R.style.Animation_Toast)
                ThemeManager.setDarkMode(requireContext(), isDark)
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = AdapterDigitalMaterial { material ->
            openMaterial(material)
        }
        val layoutManager = LinearLayoutManager(requireContext())
        binding.materialsRv.layoutManager = layoutManager
        binding.materialsRv.adapter = adapter

        binding.materialsRv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0 || isLoading || currentPage >= totalPages) return

                val visibleItemCount = layoutManager.childCount
                val totalItemCount = layoutManager.itemCount
                val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()

                if (visibleItemCount + firstVisiblePosition >= totalItemCount - 3) {
                    loadMaterials(resetPage = false)
                }
            }
        })
    }

    private fun setupSearch() {
        binding.clearSearchBtn.setOnClickListener {
            binding.searchEt.text?.clear()
            searchRunnable?.let { searchHandler.removeCallbacks(it) }
            if (currentSearchQuery.isNotEmpty()) {
                currentSearchQuery = ""
                loadMaterials(resetPage = true)
            }
        }

        binding.searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.clearSearchBtn.visibility =
                    if (s.isNullOrBlank()) View.GONE else View.VISIBLE
            }

            override fun afterTextChanged(s: Editable?) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                val query = s?.toString()?.trim().orEmpty()
                searchRunnable = Runnable {
                    if (query != currentSearchQuery) {
                        currentSearchQuery = query
                        loadMaterials(resetPage = true)
                    }
                }
                searchHandler.postDelayed(searchRunnable!!, 300L)
            }
        })

        binding.searchEt.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                currentSearchQuery = binding.searchEt.text?.toString()?.trim().orEmpty()
                hideKeyboard()
                loadMaterials(resetPage = true)
                true
            } else {
                false
            }
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeToRefresh.setOnRefreshListener {
            loadCategories()
            loadMaterials(resetPage = true)
        }
    }

    private fun loadCategories() {
        if (!networkHandler.hasNetworkConnection()) return

        categoriesCall?.cancel()
        categoriesCall = apiClient.getApiService(requireContext()).getDigitalMaterialCategories()
        categoriesCall?.enqueue(object : Callback<DigitalMaterialCategoryResponse> {
            override fun onResponse(
                call: Call<DigitalMaterialCategoryResponse>,
                response: Response<DigitalMaterialCategoryResponse>
            ) {
                if (!isAdded || _binding == null || call.isCanceled) return
                networkHandler.handleResponse(
                    response,
                    onSuccess = { catResponse ->
                        val updated = arrayListOf("Semua")
                        catResponse.data
                            .map { it.trim() }
                            .filter { it.isNotEmpty() && !it.equals("Semua", ignoreCase = true) }
                            .distinct()
                            .forEach { updated.add(it) }

                        if (updated != categories) {
                            categories.clear()
                            categories.addAll(updated)
                            renderCategoryTabs()
                        }
                    },
                    onError = { /* Keep default "Semua" tab */ }
                )
            }

            override fun onFailure(call: Call<DigitalMaterialCategoryResponse>, t: Throwable) {
                // Keep default "Semua" tab silently
            }
        })
    }

    private fun renderCategoryTabs() {
        val tabLayout = binding.tabLayout
        tabLayout.clearOnTabSelectedListeners()
        tabLayout.removeAllTabs()

        categories.forEachIndexed { index, title ->
            val tab = tabLayout.newTab()
            val chipContainer = layoutInflater.inflate(
                R.layout.item_library_category_chip,
                tabLayout,
                false
            )
            chipContainer.findViewById<TextView>(R.id.chipText).text = title
            tab.customView = chipContainer
            tabLayout.addTab(tab, index == 0)
        }

        updateCategoryChipSelection(tabLayout.selectedTabPosition.coerceAtLeast(0))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                updateCategoryChipSelection(tab.position)
                val chosen = categories.getOrNull(tab.position)
                val newCategory = if (chosen.isNullOrEmpty() || chosen == "Semua") null else chosen
                if (newCategory != selectedCategory) {
                    selectedCategory = newCategory
                    loadMaterials(resetPage = true)
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}

            override fun onTabReselected(tab: TabLayout.Tab) {
                updateCategoryChipSelection(tab.position)
            }
        })
    }

    private fun updateCategoryChipSelection(selectedPosition: Int) {
        val tabLayout = binding.tabLayout
        for (index in 0 until tabLayout.tabCount) {
            val chip = tabLayout.getTabAt(index)?.customView?.findViewById<TextView>(R.id.chipText)
                ?: continue
            val isSelected = index == selectedPosition
            chip.setBackgroundResource(
                if (isSelected) R.drawable.tab_background_selected
                else R.drawable.tab_background_unselected
            )
            chip.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.home_tab_selected_text else R.color.home_tab_unselected_text
                )
            )
        }
    }

    private fun loadMaterials(resetPage: Boolean) {
        if (!networkHandler.hasNetworkConnection()) {
            binding.swipeToRefresh.isRefreshing = false
            showEmptyState("Tidak ada koneksi internet.\nTarik ke bawah untuk mencoba lagi.")
            return
        }

        if (resetPage) {
            currentPage = 1
            totalPages = 1
        } else {
            currentPage += 1
        }

        isLoading = true
        if (resetPage && !binding.swipeToRefresh.isRefreshing) {
            showShimmer(true)
        }

        materialsCall?.cancel()
        val searchParam = currentSearchQuery.ifEmpty { null }
        materialsCall = apiClient.getApiService(requireContext()).getDigitalMaterials(
            page = currentPage,
            search = searchParam,
            category = selectedCategory
        )

        materialsCall?.enqueue(object : Callback<DigitalMaterialResponse> {
            override fun onResponse(
                call: Call<DigitalMaterialResponse>,
                response: Response<DigitalMaterialResponse>
            ) {
                if (!isAdded || _binding == null || call.isCanceled) return
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
                showShimmer(false)

                networkHandler.handleResponse(
                    response,
                    onSuccess = { result ->
                        totalPages = result.pagination?.totalPages ?: 1
                        if (resetPage) {
                            adapter.setItems(result.data)
                        } else {
                            adapter.appendItems(result.data)
                        }

                        if (adapter.itemCount == 0) {
                            val emptyMsg = if (currentSearchQuery.isNotEmpty() || selectedCategory != null) {
                                "Materi digital tidak ditemukan"
                            } else {
                                "Belum ada materi digital tersedia"
                            }
                            showEmptyState(emptyMsg)
                        } else {
                            binding.noItemTv.visibility = View.GONE
                            binding.materialsRv.visibility = View.VISIBLE
                        }
                    },
                    onError = { errorMessage ->
                        if (resetPage && adapter.itemCount == 0) {
                            showEmptyState(errorMessage)
                        } else {
                            networkHandler.showToast(errorMessage)
                        }
                    }
                )
            }

            override fun onFailure(call: Call<DigitalMaterialResponse>, t: Throwable) {
                if (!isAdded || _binding == null || call.isCanceled) return
                isLoading = false
                binding.swipeToRefresh.isRefreshing = false
                showShimmer(false)

                val errorMessage = networkHandler.handleNetworkError(t)
                if (resetPage && adapter.itemCount == 0) {
                    showEmptyState(errorMessage)
                } else {
                    networkHandler.showToast(errorMessage)
                }
            }
        })
    }

    private fun openMaterial(material: DigitalMaterialResponse.DataMaterial) {
        val opened = ExternalLinkOpener.open(requireContext(), material.materialUrl)
        if (opened) {
            adapter.incrementAccessCount(material.id)
            apiClient.getApiService(requireContext())
                .trackDigitalMaterialAccess(material.id)
                .enqueue(object : Callback<Void> {
                    override fun onResponse(call: Call<Void>, response: Response<Void>) {}
                    override fun onFailure(call: Call<Void>, t: Throwable) {}
                })
        }
    }

    private fun showShimmer(show: Boolean) {
        if (show) {
            binding.shimmerFrameLayout.visibility = View.VISIBLE
            binding.shimmerFrameLayout.startShimmer()
            binding.materialsRv.visibility = View.GONE
            binding.noItemTv.visibility = View.GONE
        } else {
            binding.shimmerFrameLayout.stopShimmer()
            binding.shimmerFrameLayout.visibility = View.GONE
        }
    }

    private fun showEmptyState(message: String) {
        binding.noItemTv.text = message
        binding.noItemTv.visibility = View.VISIBLE
        binding.materialsRv.visibility = View.GONE
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEt.windowToken, 0)
    }
}
