package com.darhub.darhubfarmer.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.home.MainActivity
import kotlinx.coroutines.launch

/**
 * The notification list: newest first, loads the next page when you reach the end, tap = mark read + open the screen
 * the notification is about. It reads the server's inbox, so it is complete even for pushes that were never shown.
 */
class NotificationsFragment : Fragment() {

    private val repository = NotificationRepository()
    private lateinit var adapter: NotificationsAdapter
    private lateinit var list: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var empty: TextView
    private lateinit var markAll: TextView

    private var nextCursor: String? = null
    private var loading = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_push_notifications, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        list = view.findViewById(R.id.rvPushNotifications)
        progress = view.findViewById(R.id.progressPush)
        empty = view.findViewById(R.id.tvPushEmpty)
        markAll = view.findViewById(R.id.btnMarkAllRead)

        view.findViewById<View>(R.id.btnPushBack).setOnClickListener { parentFragmentManager.popBackStack() }

        adapter = NotificationsAdapter { item ->
            if (!item.isRead) {
                adapter.markReadLocally(item.id)
                viewLifecycleOwner.lifecycleScope.launch { repository.markRead(item.id) }
            }
            (requireActivity() as? MainActivity)?.openPushTarget(item.data["screen"]?.toString(), item.data["booking_id"]?.toString())
        }
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                val lm = rv.layoutManager as LinearLayoutManager
                if (dy > 0 && lm.findLastVisibleItemPosition() >= adapter.itemCount - 3) loadMore()
            }
        })

        markAll.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                if (repository.markAllRead()) adapter.markAllReadLocally()
            }
        }
        loadFirstPage()
    }

    private fun loadFirstPage() {
        progress.visibility = View.VISIBLE
        empty.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            val page = repository.page()
            progress.visibility = View.GONE
            if (page == null) {
                empty.setText(R.string.push_inbox_error); empty.visibility = View.VISIBLE
                empty.setOnClickListener { loadFirstPage() }          // tap to retry
                return@launch
            }
            empty.setOnClickListener(null)
            nextCursor = page.nextCursor
            adapter.replaceAll(page.items)
            empty.setText(R.string.push_inbox_empty)
            empty.visibility = if (page.items.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun loadMore() {
        val cursor = nextCursor ?: return
        if (loading) return
        loading = true
        viewLifecycleOwner.lifecycleScope.launch {
            repository.page(before = cursor)?.let { adapter.append(it.items); nextCursor = it.nextCursor }
            loading = false
        }
    }
}
