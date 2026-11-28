package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.databinding.ItemBookSectionBinding
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.model.SectionResponse

class AdapterSections(
    private val listener: (BookResponse.DataBook) -> Unit
) : RecyclerView.Adapter<AdapterSections.SectionHolder>() {
    private val sections = ArrayList<SectionResponse.DataSection>()

    class SectionHolder(val binding: ItemBookSectionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionHolder {
        return SectionHolder(
            ItemBookSectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: SectionHolder, position: Int) {
        val section = sections[position]
        holder.binding.sectionNameTv.text = section.name
        holder.binding.sectionMetaTv.text = "${section.books.size} buku pilihan"
        holder.binding.sectionBooksRv.layoutManager =
            LinearLayoutManager(holder.itemView.context, LinearLayoutManager.HORIZONTAL, false)
        holder.binding.sectionBooksRv.adapter = AdapterSectionBook(listener).apply {
            updateBooks(section.books)
        }
        holder.binding.sectionBooksRv.addOnItemTouchListener(object : RecyclerView.OnItemTouchListener {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        rv.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                }
                return false
            }

            override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {}
            override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {}
        })
    }

    override fun getItemCount(): Int = sections.size

    fun updateSections(items: List<SectionResponse.DataSection>) {
        sections.clear()
        sections.addAll(items.filter { it.books.isNotEmpty() })
        notifyDataSetChanged()
    }
}