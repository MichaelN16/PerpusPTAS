package com.perkantas.perpusptas_new.adapter

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.perkantas.perpusptas_new.fragment.BookFragment
import com.perkantas.perpusptas_new.model.CategoryResponse

class LibraryPagerAdapter(
    fragment: Fragment,
    private val categoryList: ArrayList<CategoryResponse.DataCat>
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = categoryList.size

    override fun createFragment(position: Int): Fragment {
        val currentCategory = categoryList[position]
        return if (currentCategory.category == "Semua") {
            BookFragment.newInstance(0, "Semua")
        } else {
            BookFragment.newInstance(currentCategory.categoryId, currentCategory.category)
        }
    }
}
