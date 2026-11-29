package com.perkantas.perpusptas_new.shared

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.model.CategoryResponse
import com.perkantas.perpusptas_new.model.SectionResponse

class SharedSearchViewModel : ViewModel() {
    private val _searchQuery = MutableLiveData<String>()
    val searchQuery: LiveData<String> get() = _searchQuery

    var cachedCategories: ArrayList<CategoryResponse.DataCat>? = null
    var cachedSections: ArrayList<SectionResponse.DataSection>? = null
    val cachedBooksByCategory = mutableMapOf<Int, Pair<Int, ArrayList<BookResponse.DataBook>>>()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }
}
