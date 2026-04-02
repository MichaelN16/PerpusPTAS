package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.model.ReviewResponse

class AdapterReview(
    private var reviews: List<ReviewResponse.ReviewItem>,
    private val currentUserId: Int?,
    private val onDeleteClick: ((ReviewResponse.ReviewItem) -> Unit)? = null
) : RecyclerView.Adapter<AdapterReview.ReviewViewHolder>() {

    inner class ReviewViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val avatarTv: TextView = itemView.findViewById(R.id.avatarTv)
        val userNameTv: TextView = itemView.findViewById(R.id.userNameTv)
        val star1: ImageView = itemView.findViewById(R.id.star1)
        val star2: ImageView = itemView.findViewById(R.id.star2)
        val star3: ImageView = itemView.findViewById(R.id.star3)
        val star4: ImageView = itemView.findViewById(R.id.star4)
        val star5: ImageView = itemView.findViewById(R.id.star5)
        val dateTv: TextView = itemView.findViewById(R.id.dateTv)
        val reviewTextTv: TextView = itemView.findViewById(R.id.reviewTextTv)
        val deleteBtn: ImageButton = itemView.findViewById(R.id.deleteBtn)
        val reviewDivider: View = itemView.findViewById(R.id.reviewDivider)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_review, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = reviews[position]

        // Hide divider for first item
        holder.reviewDivider.visibility = if (position == 0) View.GONE else View.VISIBLE

        // Avatar - first letter of name
        val initial = review.userName.firstOrNull()?.uppercase() ?: "?"
        holder.avatarTv.text = initial

        // User name
        holder.userNameTv.text = review.userName

        // Stars
        val stars = listOf(holder.star1, holder.star2, holder.star3, holder.star4, holder.star5)
        stars.forEachIndexed { index, imageView ->
            if (index < review.rating) {
                imageView.setImageResource(R.drawable.ic_star_filled)
            } else {
                imageView.setImageResource(R.drawable.ic_star_empty)
            }
        }

        // Date
        holder.dateTv.text = review.createdAt

        // Review text
        if (!review.review.isNullOrBlank()) {
            holder.reviewTextTv.visibility = View.VISIBLE
            holder.reviewTextTv.text = review.review
        } else {
            holder.reviewTextTv.visibility = View.GONE
        }

        // Show delete button only for user's own review
        if (currentUserId != null && review.userId == currentUserId) {
            holder.deleteBtn.visibility = View.VISIBLE
            holder.deleteBtn.setOnClickListener {
                onDeleteClick?.invoke(review)
            }
        } else {
            holder.deleteBtn.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = reviews.size

    fun updateData(newReviews: List<ReviewResponse.ReviewItem>) {
        reviews = newReviews
        notifyDataSetChanged()
    }
}
