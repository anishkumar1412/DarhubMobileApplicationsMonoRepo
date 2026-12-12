package com.darhub.darhubfarmer.notifications

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.NotificationItem
import java.time.OffsetDateTime

class NotificationsAdapter(
    private val onClick: (NotificationItem) -> Unit
) : RecyclerView.Adapter<NotificationsAdapter.Holder>() {

    private val items = mutableListOf<NotificationItem>()

    fun replaceAll(newItems: List<NotificationItem>) {
        items.clear(); items.addAll(newItems); notifyDataSetChanged()
    }

    fun append(more: List<NotificationItem>) {
        val start = items.size
        items.addAll(more); notifyItemRangeInserted(start, more.size)
    }

    fun markReadLocally(id: String) {
        val index = items.indexOfFirst { it.id == id }
        if (index >= 0 && !items[index].isRead) { items[index] = items[index].copy(isRead = true); notifyItemChanged(index) }
    }

    fun markAllReadLocally() {
        for (i in items.indices) items[i] = items[i].copy(isRead = true)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_push_notification, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        holder.body.text = item.body
        holder.time.text = relativeTime(item.createdAt)
        holder.dot.visibility = if (item.isRead) View.INVISIBLE else View.VISIBLE
        holder.title.setTypeface(null, if (item.isRead) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
        holder.itemView.setOnClickListener { onClick(item) }
    }

    private fun relativeTime(iso: String?): String = try {
        DateUtils.getRelativeTimeSpanString(OffsetDateTime.parse(iso).toInstant().toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    } catch (e: Exception) { "" }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvPushTitle)
        val body: TextView = view.findViewById(R.id.tvPushBody)
        val time: TextView = view.findViewById(R.id.tvPushTime)
        val dot: View = view.findViewById(R.id.viewUnreadDot)
    }
}
