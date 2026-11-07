package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.databinding.ItemSectionBookBinding
import com.perkantas.perpusptas_new.model.BookResponse

class AdapterSectionBook(
    private val listener: (BookResponse.DataBook) -> Unit
) : RecyclerView.Adapter<AdapterSectionBook.BookHolder>() {
    private val books = ArrayList<BookResponse.DataBook>()

    class BookHolder(val binding: ItemSectionBookBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookHolder {
        return BookHolder(
            ItemSectionBookBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: BookHolder, position: Int) {
        val book = books[position]
        holder.binding.sectionTitleTv.text = book.bookTitle
        Glide.with(holder.itemView.context)
            .load(Constants.BASE_URL + "/" + book.bookCover)
            .centerCrop()
            .error(R.drawable.ic_error_gray)
            .into(holder.binding.sectionCoverBook)
        holder.itemView.setOnClickListener { listener(book) }
    }

    override fun getItemCount(): Int = books.size

    fun updateBooks(items: List<BookResponse.DataBook>) {
        books.clear()
        books.addAll(items)
        notifyDataSetChanged()
    }
}