package com.dashdazz.light

import android.app.Notification
import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BacklightNotificationListener : NotificationListenerService() {
    private val trackedControllers = mutableListOf<MediaController>()
    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val playbackCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val cfg = BacklightPrefs.load(this@BacklightNotificationListener)
            if (!cfg.engineEnabled || !cfg.rhythmEnabled) return
            val st = state?.state
            if (st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_STOPPED) {
                BacklightService.dispatch(this@BacklightNotificationListener, BacklightService.ACTION_APPLY)
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        attachMediaSessionWatcher()
    }

    override fun onListenerDisconnected() {
        detachMediaSessionWatcher()
        super.onListenerDisconnected()
    }

    private fun attachMediaSessionWatcher() {
        detachMediaSessionWatcher()
        runCatching {
            val msm = getSystemService(MediaSessionManager::class.java) ?: return
            val comp = ComponentName(this, BacklightNotificationListener::class.java)
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                rebindControllers(controllers ?: emptyList())
                val cfg = BacklightPrefs.load(this)
                if (cfg.engineEnabled && cfg.rhythmEnabled) {
                    BacklightService.dispatch(this, BacklightService.ACTION_APPLY)
                }
            }
            msm.addOnActiveSessionsChangedListener(listener, comp)
            sessionListener = listener
            rebindControllers(msm.getActiveSessions(comp) ?: emptyList())
        }
    }

    private fun rebindControllers(controllers: List<MediaController>) {
        trackedControllers.forEach { runCatching { it.unregisterCallback(playbackCallback) } }
        trackedControllers.clear()
        controllers.forEach { ctrl ->
            runCatching {
                ctrl.registerCallback(playbackCallback)
                trackedControllers.add(ctrl)
            }
        }
    }

    private fun detachMediaSessionWatcher() {
        trackedControllers.forEach { runCatching { it.unregisterCallback(playbackCallback) } }
        trackedControllers.clear()
        sessionListener?.let { l ->
            runCatching { getSystemService(MediaSessionManager::class.java)?.removeOnActiveSessionsChangedListener(l) }
        }
        sessionListener = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val cfg = BacklightPrefs.load(this)
        if (!cfg.engineEnabled) return

        // Incoming Call detection (SIM & VoIP) without READ_PHONE_STATE permission
        if (sbn.notification?.category == Notification.CATEGORY_CALL) {
            if (cfg.callTrigger) {
                BacklightService.dispatch(this, BacklightService.ACTION_RING_START)
            }
            return
        }

        if (sbn.isOngoing || !cfg.notifTrigger) return
        if (!cfg.notifAllApps && !cfg.notifPackages.contains(sbn.packageName)) return
        BacklightService.dispatch(this, BacklightService.ACTION_NOTIF_FLASH)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.notification?.category == Notification.CATEGORY_CALL) {
            BacklightService.dispatch(this, BacklightService.ACTION_RING_STOP)
        }
    }
}
