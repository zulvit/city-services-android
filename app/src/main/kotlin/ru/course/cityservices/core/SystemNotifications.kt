package ru.course.cityservices.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import ru.course.cityservices.R
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.domain.NotificationGateway

const val REQUEST_EXTRA = "cityservices.request"
const val NOTICE_EXTRA = "cityservices.notice"
private const val CHANNEL = "requests"

class SystemNotifications(
    private val context: Context,
    private val destination: (Notice) -> PendingIntent,
) : NotificationGateway {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Мои заявки", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    fun clear() = manager.cancelAll()

    override fun show(notice: Notice) {
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val message = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_status)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(notice.text)
            .setStyle(Notification.BigTextStyle().bigText(notice.text))
            .setContentIntent(destination(notice))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        manager.notify(notice.id.toInt(), message)
    }
}
