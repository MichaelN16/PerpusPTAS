package com.perkantas.perpusptas_new.fragment

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import android.content.Context
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.adapter.LibraryPagerAdapter
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentLibraryBinding
import com.perkantas.perpusptas_new.model.CategoryResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.shared.SharedSearchViewModel
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LibraryFragment : Fragment() {
    private lateinit var binding: FragmentLibraryBinding
    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler
    private val sharedViewModel: SharedSearchViewModel by activityViewModels()
    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLibraryBinding.inflate(inflater, container, false)
        val view = binding.root

        sessionManager = SessionManager(requireContext())
        apiClient = ApiClient()
        networkHandler = NetworkHandler(requireContext())

        val fullName = sessionManager.fetchDataLog().name.trim()
        binding.welcomeTv.text = "Perpustakaan"
        binding.subtitleTv.text = if (fullName.isNotEmpty()) {
            "$fullName · Koleksi Perkantas Semarang"
        } else {
            "Koleksi Perkantas Semarang"
        }

        viewPager = binding.viewPager
        tabLayout = binding.tabLayout

        binding.clearSearchBtn.setOnClickListener {
            binding.searchEt.text?.clear()
            searchRunnable?.let { searchHandler.removeCallbacks(it) }
            sharedViewModel.setSearchQuery("")
        }

        binding.searchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val hasText = !s.isNullOrBlank()
                binding.clearSearchBtn.visibility = if (hasText) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                val query = s?.toString()?.trim().orEmpty()
                searchRunnable = Runnable {
                    sharedViewModel.setSearchQuery(query)
                    if (query.isNotEmpty() && viewPager.currentItem != 0) {
                        viewPager.currentItem = 0
                    }
                }
                searchHandler.postDelayed(searchRunnable!!, 300L)
            }
        })

        binding.searchEt.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                performSearch()
                true
            } else {
                false
            }
        }

        loadCategories()

        return view
    }

    private fun loadCategories() {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }
        
        apiClient.getApiService(requireContext()).getCategories().enqueue(object : Callback<CategoryResponse>{
            override fun onResponse(call: Call<CategoryResponse>, response: Response<CategoryResponse>) {
                networkHandler.handleResponse(
                    response,
                    onSuccess = { categoryResponse ->
                        val loadedCategoryList = ArrayList(categoryResponse.dataCat ?: emptyList())

                        // Add "Semua" category to the list
                        val allCategory = CategoryResponse.DataCat(0, "Semua")
                        loadedCategoryList.add(0, allCategory)

                        setUpViewPager(loadedCategoryList)
                    },
                    onError = { errorMessage ->
                        networkHandler.showToast(errorMessage)
                    }
                )
            }

            override fun onFailure(call: Call<CategoryResponse>, t: Throwable) {
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
                return
            }
        })
    }

    private fun setUpViewPager(categoryList: ArrayList<CategoryResponse.DataCat>) {
        //set up viewpager and tab layout
        val adapter = LibraryPagerAdapter(requireActivity(), categoryList)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = categoryList[position].category
        }.attach()

        setupCategoryChipTabs(categoryList)
    }

    private fun setupCategoryChipTabs(categoryList: ArrayList<CategoryResponse.DataCat>) {
        for (index in 0 until tabLayout.tabCount) {
            val tab = tabLayout.getTabAt(index) ?: continue
            val chipContainer = layoutInflater.inflate(R.layout.item_library_category_chip, tabLayout, false)
            val chipText = chipContainer.findViewById<TextView>(R.id.chipText)
            chipText.text = categoryList[index].category
            tab.customView = chipContainer
        }

        updateCategoryChipSelection(tabLayout.selectedTabPosition)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                updateCategoryChipSelection(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                updateCategoryChipSelection(tabLayout.selectedTabPosition)
            }

            override fun onTabReselected(tab: TabLayout.Tab) {
                updateCategoryChipSelection(tab.position)
            }
        })
    }

    private fun updateCategoryChipSelection(selectedPosition: Int) {
        for (index in 0 until tabLayout.tabCount) {
            val chip = tabLayout.getTabAt(index)?.customView?.findViewById<TextView>(R.id.chipText) ?: continue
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

    private fun performSearch() {
        val query = binding.searchEt.text.toString().trim()
        sharedViewModel.setSearchQuery(query)

        // Saat mencari, arahkan ke tab "Semua" agar hasil lebih lengkap.
        if (query.isNotEmpty() && viewPager.currentItem != 0) {
            viewPager.currentItem = 0
        }

        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEt.windowToken, 0)
    }
}
