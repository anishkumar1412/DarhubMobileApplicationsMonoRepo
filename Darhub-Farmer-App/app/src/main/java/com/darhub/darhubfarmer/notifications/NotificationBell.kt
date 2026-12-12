package com.darhub.darhubfarmer.notifications

import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.ui.home.MainActivity
import kotlinx.coroutines.launch

/**
 * The bell in a screen header: opens the inbox, and shows how many notifications are unread (the number comes from
 * the server, so it is the same on every device). Call [refresh] from onResume.
 */
class NotificationBell(private val fragment: Fragment, bell: View, private val badge: TextView) {

    private val repository = NotificationRepository()

    init {
        bell.setOnClickListener { (fragment.activity as? MainActivity)?.openNotifications() }
        badge.visibility = View.GONE
    }

    fun refresh() {
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val count = repository.unreadCount() ?: return@launch
            badge.text = if (count > 99) "99+" else count.toString()
            badge.visibility = if (count > 0) View.VISIBLE else View.GONE
        }
    }
}
