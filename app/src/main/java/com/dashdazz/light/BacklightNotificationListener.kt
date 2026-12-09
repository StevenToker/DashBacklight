package com.dashdazz.light

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BacklightNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val cfg = BacklightPrefs.load(this)
        if (!cfg.engineEnabled || !cfg.notifTrigger) return
        if (!cfg.notifAllApps && !cfg.notifPackages.contains(sbn.packageName)) return
        runCatching {
            startForegroundService(Intent(this, BacklightService::class.java).apply {
                action = BacklightService.ACTION_NOTIF_FLASH
            })
        }
    }
}
