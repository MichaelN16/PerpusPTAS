package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.perkantas.perpusptas_new.activity.FilterBook
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.databinding.RowBookListBinding
import java.lang.ref.WeakReference

class AdapterBook(
    var data: ArrayList<BookResponse.DataBook>,
    private var filterList: ArrayList<BookResponse.DataBook>,
    private val listener: OnAdapterListener)
    : RecyclerView.Adapter<RecyclerView.ViewHolder>(), Filterable {

    private var filter: FilterBook? = null
    private var showFooter = false

    companion object{
        private const val TYPE_BOOK = 0
        private const val TYPE_FOOTER = 1
    }

    class BookHolder(val binding: RowBookListBinding): RecyclerView.ViewHolder(binding.root)
    class FooterHolder(view: View): RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int): Int {
        return if (position < data.size) TYPE_BOOK else TYPE_FOOTER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_BOOK){
            val binding = RowBookListBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            BookHolder(binding)
        } else{
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.row_footer, parent, false)
            FooterHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is BookHolder){
            val currentBook = data[position]
            holder.binding.titleTv.text = currentBook.bookTitle
            holder.binding.descriptionTv.text = currentBook.bookDesc
            holder.binding.categoryTv.text = currentBook.category
            holder.binding.codeBookTv.text = currentBook.bookCode
            holder.binding.stockCountTv.text = currentBook.stock.toString()

            // Use Glide to load the book cover asynchronously
            Glide.with(holder.itemView.context)
                .load(Constants.BASE_URL + "/" + currentBook.bookCover)
                .centerCrop()
                .error(R.drawable.ic_error_gray) // Placeholder for error case
                .into(holder.binding.coverBook)

            //click item in recycler, move to detail book activity
            holder.itemView.setOnClickListener {
                listener.onClick(currentBook)
            }

            // Set the visibility of the ProgressBar based on the loading status
            if (currentBook.isLoading) {
                holder.binding.progressBar.visibility = View.VISIBLE
            } else {
                holder.binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int {
        return data.size + if (showFooter) 1 else 0
    }

    override fun getFilter(): Filter {
        if (filter == null){
            // Use WeakReference to prevent memory leaks
            filter = FilterBook(ArrayList(filterList), WeakReference(this))
        }
        return filter as FilterBook
    }

    fun setShowFooter(show: Boolean) {
        if (showFooter != show) {
            showFooter = show
            notifyDataSetChanged()
        }
    }

    interface OnAdapterListener{
        fun onClick(data: BookResponse.DataBook)
    }

    fun addBooks(items: ArrayList<BookResponse.DataBook>){
        val startPosition = data.size
        data.addAll(items)
        notifyItemRangeInserted(startPosition, items.size)
    }

    fun updateBooks(newItems: ArrayList<BookResponse.DataBook>){
        // Calculate the difference using DiffUtil
        val diffCallback = BookDiffCallback(data, newItems)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        // Update the data
        data.clear()
        data.addAll(newItems)
        
        // Dispatch the updates to the RecyclerView
        diffResult.dispatchUpdatesTo(this)
    }

    fun clearBooks(){
        val count = data.size
        data.clear()
        notifyItemRangeRemoved(0, count)
    }
}

// DiffUtil callback to calculate differences between old and new lists
class BookDiffCallback(
    private val oldList: List<BookResponse.DataBook>,
    private val newList: List<BookResponse.DataBook>
) : DiffUtil.Callback() {
    
    override fun getOldListSize() = oldList.size

    override fun getNewListSize() = newList.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition].id == newList[newItemPosition].id
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return oldList[oldItemPosition] == newList[newItemPosition]
    }
}