package com.perkantas.perpusptas_new.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.activityViewModels
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLibraryBinding.inflate(inflater, container, false)
        val view = binding.root

        sessionManager = SessionManager(requireContext())
        apiClient = ApiClient()
        networkHandler = NetworkHandler(requireContext())

        viewPager = binding.viewPager
        tabLayout = binding.tabLayout

        binding.searchBtn.setOnClickListener {
            val query = binding.searchEt.text.toString().trim()
            sharedViewModel.setSearchQuery(query)
            
            // Jika user menekan tombol cari, otomatis pindah ke tab "Semua" (index 0) agar pencarian global
            if (query.isNotEmpty() && viewPager.currentItem != 0) {
                viewPager.currentItem = 0
            }

            // Hide keyboard
            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(binding.searchEt.windowToken, 0)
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
            // Customize tab labels based on your category data
            tab.text = categoryList[position].category
        }.attach()
    }
}
