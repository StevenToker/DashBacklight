package com.dashdazz.light

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val cfg = BacklightPrefs.load(context)
        if (!cfg.engineEnabled) return

        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                if (cfg.alwaysOn || cfg.rhythmEnabled) {
                    BacklightService.dispatch(context, BacklightService.ACTION_APPLY)
                }
            }
            Intent.ACTION_POWER_CONNECTED -> {
                if (cfg.chargingTrigger) {
                    BacklightService.dispatch(context, BacklightService.ACTION_APPLY)
                }
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                BacklightService.dispatch(context, BacklightService.ACTION_APPLY)
            }
            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                if (!cfg.callTrigger) return
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    BacklightService.dispatch(context, BacklightService.ACTION_RING_START)
                } else {
                    BacklightService.dispatch(context, BacklightService.ACTION_RING_STOP)
                }
            }
        }
    }
}
