package com.perkantas.perpusptas_new.activity

import android.widget.Filter
import com.perkantas.perpusptas_new.adapter.AdapterBook
import com.perkantas.perpusptas_new.model.BookResponse
import java.lang.ref.WeakReference

class FilterBook(
    //arraylist in which we want to search
    var filterList: ArrayList<BookResponse.DataBook>,
    //adapter in which filter need to be implemented - using WeakReference to prevent memory leaks
    var adapterBookRef: WeakReference<AdapterBook>
    ) : Filter() {

    override fun performFiltering(constraint: CharSequence?): Filter.FilterResults {
        var constraint:CharSequence? = constraint //value to search
        val results = Filter.FilterResults()
        //value to be searched should be not null or not empty
        if (constraint != null && constraint.isNotEmpty()){
            //change to upper case or lower case to avoid sensitive case
            constraint = constraint.toString().lowercase()
            val filteredModels = ArrayList<BookResponse.DataBook>()
            for (i in filterList.indices){
                //validate if match (search in title, author, and category)
                if (
                    filterList[i].bookTitle.lowercase().contains(constraint)
                    || filterList[i].author.lowercase().contains(constraint)
                    || filterList[i].category.lowercase().contains(constraint)
                ) {
                    //searched value is similar to value in list, add to filtered list
                    filteredModels.add(filterList[i])
                }
            }
            results.count = filteredModels.size
            results.values = filteredModels
        }
        else {
            //searched value is either null or empty, return all data
            results.count = filterList.size
            results.values = filterList
        }
        return results
    }

    override fun publishResults(constraint: CharSequence, results: Filter.FilterResults) {
        // Get the adapter from the WeakReference
        val adapter = adapterBookRef.get()
        if (adapter != null) {
            //apply filter change
            adapter.data = results.values as ArrayList<BookResponse.DataBook>
            
            //notify change
            adapter.notifyDataSetChanged()
        }
    }
}