package com.darhub.darhubfarmer.data.network.models

import com.google.gson.annotations.SerializedName

// --- Push notifications: device registration and the inbox (docs/PUSH_NOTIFICATIONS.md) ---

data class RegisterDeviceRequest(
    @SerializedName("fcm_token") val fcmToken: String,
    @SerializedName("app") val app: String,
    @SerializedName("platform") val platform: String = "android",
    @SerializedName("device_id") val deviceId: String? = null,
    @SerializedName("device_name") val deviceName: String? = null,
    @SerializedName("app_version") val appVersion: String? = null,
    @SerializedName("os_version") val osVersion: String? = null,
    @SerializedName("locale") val locale: String? = null
)

data class UnregisterDeviceRequest(@SerializedName("fcm_token") val fcmToken: String)

data class NotificationItem(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String = "",
    @SerializedName("category") val category: String = "system",
    @SerializedName("title") val title: String = "",
    @SerializedName("body") val body: String = "",
    @SerializedName("data") val data: Map<String, Any?> = emptyMap(),
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class NotificationPage(
    @SerializedName("items") val items: List<NotificationItem> = emptyList(),
    @SerializedName("unread_count") val unreadCount: Int = 0,
    @SerializedName("next_cursor") val nextCursor: String? = null
)

data class NotificationPageResponse(@SerializedName("data") val data: NotificationPage? = null)

data class UnreadCount(@SerializedName("unread_count") val unreadCount: Int = 0)
data class UnreadCountResponse(@SerializedName("data") val data: UnreadCount? = null)

/** Answer of the endpoints that only say success (register, unregister, mark read). */
data class PushAck(@SerializedName("success") val success: Boolean = true)
