package com.example.campusolx.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.campusolx.R
import com.example.campusolx.models.AppNotification
import java.text.SimpleDateFormat
import java.util.*

class NotificationAdapter(
    private val notifications: MutableList<AppNotification>,
    private val onNotificationClick: (AppNotification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(notifications[position])
    }

    override fun getItemCount(): Int = notifications.size

    inner class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvNotificationTitle)
        private val tvMessage: TextView = itemView.findViewById(R.id.tvNotificationMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvNotificationTime)
        private val notificationDot: View = itemView.findViewById(R.id.notificationDot)

        fun bind(notification: AppNotification) {
            tvTitle.text = notification.title
            tvMessage.text = notification.message
            
            // Format timestamp
            val timeAgo = getTimeAgo(notification.timestamp)
            tvTime.text = timeAgo
            
            // Show dot for unread notifications
            notificationDot.visibility = if (notification.isRead) View.GONE else View.VISIBLE
            
            itemView.setOnClickListener {
                onNotificationClick(notification)
            }
        }

        private fun getTimeAgo(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp
            
            val seconds = diff / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24
            
            return when {
                seconds < 60 -> "Just now"
                minutes < 60 -> "$minutes minute${if (minutes > 1) "s" else ""} ago"
                hours < 24 -> "$hours hour${if (hours > 1) "s" else ""} ago"
                days < 7 -> "$days day${if (days > 1) "s" else ""} ago"
                else -> {
                    val date = Date(timestamp)
                    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
                }
            }
        }
    }

    fun updateNotifications(newNotifications: List<AppNotification>) {
        if (notifications !== newNotifications) {
            notifications.clear()
            notifications.addAll(newNotifications)
        }
        notifyDataSetChanged()
    }

    fun markAsRead(position: Int) {
        if (position < notifications.size) {
            notifications[position] = notifications[position].copy(isRead = true)
            notifyItemChanged(position)
        }
    }
}
