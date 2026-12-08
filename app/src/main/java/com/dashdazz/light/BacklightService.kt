package com.dashdazz.light

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.IBinder
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.sin

class BacklightService : Service() {
    companion object {
        const val ACTION_APPLY = "com.dashdazz.light.APPLY"
        const val ACTION_PREVIEW = "com.dashdazz.light.PREVIEW"
        const val ACTION_PULSE = "com.dashdazz.light.PULSE"
        const val ACTION_STOP_LED = "com.dashdazz.light.STOP_LED"
        private const val CH_ID = "dash_backlight_engine"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var animJob: Job? = null
    private var isCharging = false
    private var previewActive = false

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            isCharging = intent?.action == Intent.ACTION_POWER_CONNECTED
            refreshEngine()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val ch = NotificationChannel(CH_ID, "Backlight Engine", NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        val notif = Notification.Builder(this, CH_ID)
            .setContentTitle("Backlight Engine Active")
            .setContentText("Controlling AW21024 rear RGB rings")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(101, notif)

        val bm = getSystemService(BatteryManager::class.java)
        isCharging = bm?.isCharging == true
        registerReceiver(powerReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PREVIEW -> {
                previewActive = intent.getBooleanExtra("active", false)
                refreshEngine()
            }
            ACTION_PULSE -> runTestPulse()
            ACTION_STOP_LED -> {
                previewActive = false
                animJob?.cancel()
                Aw21024Driver.turnOff()
            }
            else -> refreshEngine()
        }
        return START_STICKY
    }

    private fun runTestPulse() {
        animJob?.cancel()
        val cfg = BacklightPrefs.load(this)
        animJob = scope.launch {
            Aw21024Driver.initDualRing(cfg.brightness)
            repeat(2) {
                for (step in 0..20) {
                    val f = sin((step / 20.0) * PI).toFloat()
                    Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, (cfg.brightness * f).toInt())
                    delay(40)
                }
            }
            refreshEngine()
        }
    }

    private fun refreshEngine() {
        animJob?.cancel()
        val cfg = BacklightPrefs.load(this)
        val shouldLight = previewActive || (cfg.engineEnabled && (cfg.alwaysOn || (cfg.chargingTrigger && isCharging)))
        if (!shouldLight) {
            scope.launch { Aw21024Driver.turnOff() }
            return
        }

        animJob = scope.launch {
            Aw21024Driver.initDualRing(cfg.brightness)
            var tick = 0
            while (isActive) {
                when (cfg.mode) {
                    EffectMode.SOLID -> {
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t1, cfg.t1, cfg.t1, cfg.brightness)
                        delay(500)
                    }
                    EffectMode.GRADIENT -> {
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t1, cfg.b1, cfg.b1, cfg.brightness)
                        delay(500)
                    }
                    EffectMode.FOUR_COLOR -> {
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, cfg.brightness)
                        delay(500)
                    }
                    EffectMode.BREATHING -> {
                        val f = ((sin(tick * 0.12) + 1.0) / 2.0).toFloat()
                        val br = (cfg.brightness * (0.12f + 0.88f * f)).toInt()
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, br)
                        delay(45)
                    }
                    EffectMode.BLINK -> {
                        val on = (tick % 10) < 5
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, if (on) cfg.brightness else 0)
                        delay(90)
                    }
                    EffectMode.PULSE -> {
                        val phase = tick % 24
                        val br = if (phase in 0..3 || phase in 6..9) cfg.brightness else (cfg.brightness / 10)
                        Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, br)
                        delay(70)
                    }
                    EffectMode.RAINBOW -> {
                        val h1 = (tick * 5f) % 360f
                        val h2 = (h1 + 90f) % 360f
                        val h3 = (h1 + 180f) % 360f
                        val h4 = (h1 + 270f) % 360f
                        Aw21024Driver.setFourZones(
                            Color.HSVToColor(floatArrayOf(h1, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf(h2, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf(h3, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf(h4, 1f, 1f)),
                            cfg.brightness
                        )
                        delay(55)
                    }
                    EffectMode.AURORA -> {
                        val h1 = (150f + 50f * sin(tick * 0.08).toFloat())
                        val h2 = (250f + 45f * sin(tick * 0.08 + 1.5).toFloat())
                        Aw21024Driver.setFourZones(
                            Color.HSVToColor(floatArrayOf(h1, 0.9f, 1f)),
                            Color.HSVToColor(floatArrayOf((h1 + 20f) % 360f, 0.9f, 1f)),
                            Color.HSVToColor(floatArrayOf(h2, 0.9f, 1f)),
                            Color.HSVToColor(floatArrayOf((h2 + 20f) % 360f, 0.9f, 1f)),
                            cfg.brightness
                        )
                        delay(60)
                    }
                }
                tick++
            }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(powerReceiver)
        animJob?.cancel()
        scope.cancel()
        Aw21024Driver.turnOff()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
