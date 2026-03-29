package com.perkantas.perpusptas_new.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.perkantas.perpusptas_new.databinding.ItemNotificationBinding
import com.perkantas.perpusptas_new.model.NotificationResponse
import com.perkantas.perpusptas_new.util.getIntervalFromTimestamp

class AdapterNotification (private var data : MutableList<NotificationResponse.Data> = mutableListOf(), private val listener: OnAdapterListener)
    : RecyclerView.Adapter<AdapterNotification.Holder>() {

    class Holder (val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)

        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val notification = data[position]
        holder.binding.titleTv.text = notification.data.title
        holder.binding.messageTv.text = notification.data.message
        holder.binding.timestampTv.text = getIntervalFromTimestamp(notification.created_at)

        // Update UI based on read status
        if (notification.read_at != null) {
            holder.itemView.alpha = 0.92f
            holder.binding.unreadIndicator.visibility = View.INVISIBLE
            holder.binding.statusChip.visibility = View.GONE
        } else {
            holder.itemView.alpha = 1.0f
            holder.binding.unreadIndicator.visibility = View.VISIBLE
            holder.binding.statusChip.visibility = View.VISIBLE
        }

        holder.itemView.setOnClickListener {
            listener.onClick(notification)
        }
    }

    override fun getItemCount():Int = data.size
    
    fun updateData(newData: List<NotificationResponse.Data>) {
        val diffCallback = NotificationDiffCallback(data, newData)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        data.clear()
        data.addAll(newData)
        
        diffResult.dispatchUpdatesTo(this)
    }

     interface OnAdapterListener{
         fun onClick(data: NotificationResponse.Data)
     }
     
     class NotificationDiffCallback(
         private val oldList: List<NotificationResponse.Data>,
         private val newList: List<NotificationResponse.Data>
     ) : DiffUtil.Callback() {
         
         override fun getOldListSize() = oldList.size
         
         override fun getNewListSize() = newList.size
         
         override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
             return oldList[oldItemPosition].id == newList[newItemPosition].id
         }
         
         override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
             val oldItem = oldList[oldItemPosition]
             val newItem = newList[newItemPosition]
             
             return oldItem.id == newItem.id &&
                     oldItem.data.title == newItem.data.title &&
                     oldItem.data.message == newItem.data.message &&
                     oldItem.read_at == newItem.read_at &&
                     oldItem.created_at == newItem.created_at
         }
     }

}