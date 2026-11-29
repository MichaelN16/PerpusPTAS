package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.databinding.RowDigitalMaterialBinding
import com.perkantas.perpusptas_new.model.DigitalMaterialResponse.DataMaterial

class AdapterDigitalMaterial(
    private val onReadClick: (DataMaterial) -> Unit
) : RecyclerView.Adapter<AdapterDigitalMaterial.MaterialViewHolder>() {

    private val items: ArrayList<DataMaterial> = arrayListOf()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MaterialViewHolder {
        val binding = RowDigitalMaterialBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MaterialViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MaterialViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun setItems(newItems: List<DataMaterial>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun appendItems(moreItems: List<DataMaterial>) {
        val start = items.size
        items.addAll(moreItems)
        notifyItemRangeInserted(start, moreItems.size)
    }

    fun incrementAccessCount(materialId: Int) {
        val idx = items.indexOfFirst { it.id == materialId }
        if (idx != -1) {
            items[idx].accessCount += 1
            notifyItemChanged(idx)
        }
    }

    inner class MaterialViewHolder(
        private val binding: RowDigitalMaterialBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DataMaterial) {
            binding.titleTv.text = item.title
            binding.sourceBadgeTv.text = formatSourceType(item.sourceType)

            val category = item.category?.trim().orEmpty()
            if (category.isNotEmpty()) {
                binding.categoryBadgeTv.visibility = View.VISIBLE
                binding.categoryBadgeTv.text = category
            } else {
                binding.categoryBadgeTv.visibility = View.GONE
            }

            val author = item.author?.trim().orEmpty()
            if (author.isNotEmpty()) {
                binding.authorTv.visibility = View.VISIBLE
                binding.authorTv.text = author
            } else {
                binding.authorTv.visibility = View.GONE
            }

            val description = item.description?.trim().orEmpty()
            if (description.isNotEmpty()) {
                binding.descriptionTv.visibility = View.VISIBLE
                binding.descriptionTv.text = description
            } else {
                binding.descriptionTv.visibility = View.GONE
            }

            binding.accessCountTv.text = "${item.accessCount}x dibaca"

            val coverUrl = item.coverUrl?.trim().orEmpty()
            if (coverUrl.isNotEmpty()) {
                Glide.with(binding.coverIv.context)
                    .load(coverUrl)
                    .placeholder(R.drawable.ic_pdf_gray)
                    .error(R.drawable.ic_pdf_gray)
                    .centerCrop()
                    .into(binding.coverIv)
            } else {
                binding.coverIv.setImageResource(R.drawable.ic_pdf_gray)
                binding.coverIv.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            }

            binding.readBtn.setOnClickListener { onReadClick(item) }
            binding.root.setOnClickListener { onReadClick(item) }
        }

        private fun formatSourceType(sourceType: String?): String {
            return when (sourceType?.trim()?.lowercase()) {
                "gdrive", "google_drive" -> "Google Drive"
                "pdf" -> "PDF"
                "video", "youtube" -> "Video"
                "web", "article" -> "Web"
                else -> "Online"
            }
        }
    }
}
