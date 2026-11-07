package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.databinding.ItemBookListHeaderBinding

class AdapterBookListHeader : RecyclerView.Adapter<AdapterBookListHeader.HeaderHolder>() {
    class HeaderHolder(val binding: ItemBookListHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HeaderHolder {
        return HeaderHolder(
            ItemBookListHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: HeaderHolder, position: Int) = Unit

    override fun getItemCount(): Int = 1
}