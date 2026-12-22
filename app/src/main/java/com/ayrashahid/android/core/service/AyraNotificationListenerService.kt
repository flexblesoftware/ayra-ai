package com.ayrashahid.android.core.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

data class CapturedNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long
)

class AyraNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        if (sbn.packageName == packageName) return

        recent.add(0, CapturedNotification(sbn.packageName, title, text, sbn.postTime))
        while (recent.size > MAX_ITEMS) {
            recent.removeAt(recent.lastIndex)
        }
    }

    companion object {
        private const val MAX_ITEMS = 25
        private val recent = CopyOnWriteArrayList<CapturedNotification>()

        fun getRecent(limit: Int = 5): List<CapturedNotification> =
            recent.take(limit.coerceIn(1, MAX_ITEMS))

        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val cn = ComponentName(context, AyraNotificationListenerService::class.java).flattenToString()
            return flat.contains(cn)
        }
    }
}
