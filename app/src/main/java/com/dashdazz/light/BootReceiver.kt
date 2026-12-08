package com.dashdazz.light

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (BacklightPrefs.load(context).engineEnabled) {
            context.startForegroundService(Intent(context, BacklightService::class.java).apply {
                action = BacklightService.ACTION_APPLY
            })
        }
    }
}
