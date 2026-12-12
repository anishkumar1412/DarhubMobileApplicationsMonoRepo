package com.darhub.darhubfarmer.notifications

import com.darhub.darhubfarmer.data.network.models.NotificationItem
import com.darhub.darhubfarmer.data.network.models.NotificationPage
import com.darhub.darhubfarmer.data.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The notification inbox on the server. Every call is the signed-in user's own data; failures return null / false. */
class NotificationRepository(private val api: ApiService = com.darhub.darhubfarmer.data.network.RetrofitClient.apiService) {

    suspend fun page(before: String? = null, limit: Int = 20): NotificationPage? = withContext(Dispatchers.IO) {
        try {
            val response = api.getNotifications(limit = limit, before = before)
            response.body()?.data?.takeIf { response.isSuccessful }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun unreadCount(): Int? = withContext(Dispatchers.IO) {
        try {
            api.getUnreadNotificationCount().body()?.data?.unreadCount
        } catch (e: Exception) {
            null
        }
    }

    suspend fun markRead(id: String): Boolean = withContext(Dispatchers.IO) {
        try { api.markNotificationRead(id).isSuccessful } catch (e: Exception) { false }
    }

    suspend fun markAllRead(): Boolean = withContext(Dispatchers.IO) {
        try { api.markAllNotificationsRead().isSuccessful } catch (e: Exception) { false }
    }
}
