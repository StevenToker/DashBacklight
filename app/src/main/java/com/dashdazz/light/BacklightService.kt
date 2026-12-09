package com.dashdazz.light

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.Visualizer
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.telephony.TelephonyManager
import kotlinx.coroutines.*
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

class BacklightService : Service() {
    companion object {
        const val ACTION_APPLY = "com.dashdazz.light.APPLY"
        const val ACTION_PREVIEW = "com.dashdazz.light.PREVIEW"
        const val ACTION_PULSE = "com.dashdazz.light.PULSE"
        const val ACTION_TEST_CALL = "com.dashdazz.light.TEST_CALL"
        const val ACTION_NOTIF_FLASH = "com.dashdazz.light.NOTIF_FLASH"
        const val ACTION_RING_START = "com.dashdazz.light.RING_START"
        const val ACTION_RING_STOP = "com.dashdazz.light.RING_STOP"
        const val ACTION_STOP_LED = "com.dashdazz.light.STOP_LED"
        private const val EXTRA_AS_FGS = "as_fgs"
        private const val CH_ID = "dash_backlight_engine"

        fun dispatch(ctx: Context, action: String, activeExtra: Boolean? = null) {
            val intent = Intent(ctx, BacklightService::class.java).apply {
                this.action = action
                if (activeExtra != null) putExtra("active", activeExtra)
            }
            try {
                ctx.startService(intent)
            } catch (_: IllegalStateException) {
                intent.putExtra(EXTRA_AS_FGS, true)
                runCatching { ctx.startForegroundService(intent) }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var animJob: Job? = null
    private var visualizer: Visualizer? = null
    private var playbackCallbackRegistered = false
    private var isForeground = false

    @Volatile private var bassLevel = 0f
    @Volatile private var trebleLevel = 0f
    @Volatile private var isCharging = false
    @Volatile private var batteryPct = 50
    @Volatile private var isRinging = false
    @Volatile private var previewActive = false

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            refreshEngine()
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val prevCharging = isCharging
                    parseBatteryIntent(intent)
                    if (isCharging != prevCharging) refreshEngine()
                }
                TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                    val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                    val ringingNow = state == TelephonyManager.EXTRA_STATE_RINGING
                    if (ringingNow != isRinging) {
                        isRinging = ringingNow
                        refreshEngine()
                    }
                }
            }
        }
    }

    private fun parseBatteryIntent(intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 50)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        batteryPct = (level * 100) / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        isCharging = plugged != 0 ||
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    override fun onCreate() {
        super.onCreate()
        parseBatteryIntent(registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        registerReceiver(systemReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        })
    }

    private fun promoteToForegroundIfNeeded() {
        if (isForeground) return
        val ch = NotificationChannel(CH_ID, "Backlight Engine", NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        val notif = Notification.Builder(this, CH_ID)
            .setContentTitle("Dash Backlight")
            .setContentText("Rear RGB lighting active")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(101, notif)
        isForeground = true
    }

    private fun syncPlaybackCallback(enable: Boolean) {
        val am = getSystemService(AudioManager::class.java) ?: return
        if (enable && !playbackCallbackRegistered) {
            am.registerAudioPlaybackCallback(playbackCallback, Handler(Looper.getMainLooper()))
            playbackCallbackRegistered = true
        } else if (!enable && playbackCallbackRegistered) {
            am.unregisterAudioPlaybackCallback(playbackCallback)
            playbackCallbackRegistered = false
        }
    }

    private fun isRhythmMediaActive(cfg: BacklightConfig): Boolean {
        val am = getSystemService(AudioManager::class.java)
        if (am?.isMusicActive != true) return false
        if (cfg.rhythmAllApps) return true
        return try {
            val msm = getSystemService(MediaSessionManager::class.java)
            val comp = ComponentName(this, BacklightNotificationListener::class.java)
            val sessions = msm?.getActiveSessions(comp) ?: return false
            sessions.any { ctrl ->
                val st = ctrl.playbackState?.state
                (st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING) &&
                    cfg.rhythmPackages.contains(ctrl.packageName)
            }
        } catch (_: SecurityException) {
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra(EXTRA_AS_FGS, false) == true) {
            promoteToForegroundIfNeeded()
        }
        parseBatteryIntent(registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))

        when (intent?.action) {
            ACTION_PREVIEW -> {
                previewActive = intent.getBooleanExtra("active", false)
                refreshEngine()
            }
            ACTION_PULSE -> runTestPulse()
            ACTION_TEST_CALL -> runAlertBurst(isCall = true, durationMs = 4500L)
            ACTION_NOTIF_FLASH -> {
                val dur = BacklightPrefs.load(this).notifDurationSec.coerceIn(1, 15) * 1000L
                runAlertBurst(isCall = false, durationMs = dur)
            }
            ACTION_RING_START -> {
                isRinging = true
                refreshEngine()
            }
            ACTION_RING_STOP -> {
                isRinging = false
                refreshEngine()
            }
            ACTION_STOP_LED -> {
                previewActive = false
                shutdownService()
            }
            else -> refreshEngine()
        }
        return START_NOT_STICKY
    }

    private fun shutdownService() {
        releaseVisualizer()
        syncPlaybackCallback(false)
        animJob?.cancel()
        scope.launch {
            Aw21024Driver.turnOff()
            withContext(Dispatchers.Main) {
                if (isForeground) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    isForeground = false
                }
                stopSelf()
            }
        }
    }

    private fun isInQuietHours(cfg: BacklightConfig): Boolean {
        if (!cfg.dndEnabled) return false
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (cfg.dndStartHour > cfg.dndEndHour) {
            hour >= cfg.dndStartHour || hour < cfg.dndEndHour
        } else {
            hour in cfg.dndStartHour until cfg.dndEndHour
        }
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
                    delay(35)
                }
            }
            refreshEngine()
        }
    }

    private fun runAlertBurst(isCall: Boolean, durationMs: Long) {
        animJob?.cancel()
        val cfg = BacklightPrefs.load(this)
        val c1 = if (isCall) cfg.callColor1 else cfg.notifColor1
        val c2 = if (isCall) cfg.callColor2 else cfg.notifColor2
        val pat = if (isCall) cfg.callPattern else cfg.notifPattern
        animJob = scope.launch {
            Aw21024Driver.initDualRing(cfg.brightness)
            val endAt = System.currentTimeMillis() + durationMs
            var tick = 0
            while (isActive && System.currentTimeMillis() < endAt) {
                renderAlertFrame(c1, c2, pat, cfg.brightness, tick++)
                delay(55)
            }
            refreshEngine()
        }
    }

    private fun renderAlertFrame(c1: Int, c2: Int, pat: AlertPattern, brightness: Int, tick: Int) {
        when (pat) {
            AlertPattern.PULSE -> {
                val f = ((sin(tick * 0.25) + 1.0) / 2.0).toFloat()
                Aw21024Driver.setFourZones(c1, c1, c2, c2, (brightness * (0.1f + 0.9f * f)).toInt())
            }
            AlertPattern.DOUBLE_FLASH -> {
                val p = tick % 18
                val on = p in 0..2 || p in 5..7
                Aw21024Driver.setFourZones(c1, c1, c2, c2, if (on) brightness else 0)
            }
            AlertPattern.STROBE -> {
                val on = (tick % 4) < 2
                Aw21024Driver.setFourZones(c1, c2, c2, c1, if (on) brightness else 0)
            }
            AlertPattern.DUAL_WAVE -> {
                val swap = (tick % 10) < 5
                if (swap) Aw21024Driver.setFourZones(c1, c1, c2, c2, brightness)
                else Aw21024Driver.setFourZones(c2, c2, c1, c1, brightness)
            }
            AlertPattern.RAINBOW -> {
                val h = (tick * 12f) % 360f
                Aw21024Driver.setFourZones(
                    Color.HSVToColor(floatArrayOf(h, 1f, 1f)),
                    Color.HSVToColor(floatArrayOf((h + 90f) % 360f, 1f, 1f)),
                    Color.HSVToColor(floatArrayOf((h + 180f) % 360f, 1f, 1f)),
                    Color.HSVToColor(floatArrayOf((h + 270f) % 360f, 1f, 1f)),
                    brightness
                )
            }
        }
    }

    private fun attachVisualizer(): Boolean {
        releaseVisualizer()
        return runCatching {
            val v = Visualizer(0)
            v.captureSize = Visualizer.getCaptureSizeRange()[0]
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(vis: Visualizer?, waveform: ByteArray?, rate: Int) {}
                override fun onFftDataCapture(vis: Visualizer?, fft: ByteArray?, rate: Int) {
                    if (fft == null || fft.size < 16) return
                    var lowSum = 0.0
                    for (i in 2 until 12 step 2) {
                        lowSum += hypot(fft[i].toDouble(), fft[i + 1].toDouble())
                    }
                    var highSum = 0.0
                    val limit = fft.size.coerceAtMost(48)
                    for (i in 14 until limit step 2) {
                        highSum += hypot(fft[i].toDouble(), fft[i + 1].toDouble())
                    }
                    bassLevel = (lowSum / 140.0).toFloat().coerceIn(0f, 1f)
                    trebleLevel = (highSum / 180.0).toFloat().coerceIn(0f, 1f)
                }
            }, Visualizer.getMaxCaptureRate() / 2, false, true)
            v.enabled = true
            visualizer = v
            true
        }.getOrDefault(false)
    }

    private fun releaseVisualizer() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
    }

    private fun refreshEngine() {
        animJob?.cancel()
        releaseVisualizer()
        val cfg = BacklightPrefs.load(this)
        syncPlaybackCallback(cfg.engineEnabled && cfg.rhythmEnabled)

        if (!previewActive && (!cfg.engineEnabled || isInQuietHours(cfg))) {
            shutdownService()
            return
        }
        if (!previewActive && !isCharging && batteryPct <= cfg.lowBatteryCutoff) {
            if (cfg.rhythmEnabled) {
                scope.launch { Aw21024Driver.turnOff() }
            } else {
                shutdownService()
            }
            return
        }

        // Priority 1: Incoming Call
        if (isRinging && cfg.callTrigger) {
            animJob = scope.launch {
                Aw21024Driver.initDualRing(cfg.brightness)
                var tick = 0
                while (isActive && isRinging) {
                    renderAlertFrame(cfg.callColor1, cfg.callColor2, cfg.callPattern, cfg.brightness, tick++)
                    delay(50)
                }
                refreshEngine()
            }
            return
        }

        // Priority 2: Video / Media Rhythm
        val mediaPlaying = isRhythmMediaActive(cfg)
        if (!previewActive && cfg.rhythmEnabled && mediaPlaying) {
            val hasVis = attachVisualizer()
            animJob = scope.launch {
                Aw21024Driver.initDualRing(cfg.brightness)
                val gain = 0.5f + (cfg.rhythmSensitivity / 100f) * 1.4f
                var tick = 0
                while (isActive) {
                    val b = if (hasVis) (bassLevel * gain).coerceIn(0.08f, 1f)
                            else ((sin(tick * 0.35) + 1.0) / 2.0).toFloat().coerceIn(0.15f, 1f)
                    val t = if (hasVis) (trebleLevel * gain).coerceIn(0.08f, 1f)
                            else ((sin(tick * 0.52 + 1.2) + 1.0) / 2.0).toFloat().coerceIn(0.15f, 1f)

                    val hue1 = (tick * 4f + b * 120f) % 360f
                    val hue2 = (hue1 + 140f + t * 90f) % 360f
                    val cTop = if (cfg.rhythmMultiColor) Color.HSVToColor(floatArrayOf(hue1, 1f, 1f)) else cfg.rhythmColor1
                    val cBot = if (cfg.rhythmMultiColor) Color.HSVToColor(floatArrayOf(hue2, 1f, 1f)) else cfg.rhythmColor2

                    when (cfg.rhythmStyle) {
                        RhythmStyle.BASS_PULSE -> {
                            Aw21024Driver.setFourZones(cTop, cTop, cBot, cBot, (cfg.brightness * b).toInt())
                        }
                        RhythmStyle.DUAL_SPECTRUM -> {
                            val topCol = scaleColor(cTop, t)
                            val botCol = scaleColor(cBot, b)
                            Aw21024Driver.setFourZones(topCol, topCol, botCol, botCol, cfg.brightness)
                        }
                        RhythmStyle.CINEMA_GLOW -> {
                            val smooth = ((b + t) * 0.5f).coerceIn(0.25f, 1f)
                            Aw21024Driver.setFourZones(cTop, cBot, cBot, cTop, (cfg.brightness * smooth).toInt())
                        }
                        RhythmStyle.NEON_BOUNCE -> {
                            val beat = b > 0.55f
                            val br = if (beat) cfg.brightness else (cfg.brightness * 0.22f).toInt()
                            Aw21024Driver.setFourZones(cTop, cBot, cTop, cBot, br)
                        }
                    }
                    tick++
                    delay(40)
                }
            }
            return
        }

        // Priority 3: Charging Light
        if (!previewActive && isCharging && cfg.chargingTrigger) {
            animJob = scope.launch {
                Aw21024Driver.initDualRing(cfg.brightness)
                var tick = 0
                while (isActive && isCharging) {
                    val baseColor = when {
                        batteryPct >= cfg.chargeFullThreshold -> cfg.chargeFullColor
                        batteryPct <= 20 -> cfg.chargeLowColor
                        else -> cfg.chargeMidColor
                    }
                    if (cfg.chargeMultiColor || cfg.chargeStyle == ChargeStyle.MULTI_COLOR) {
                        val h = (tick * 4f * cfg.speed) % 360f
                        Aw21024Driver.setFourZones(
                            Color.HSVToColor(floatArrayOf(h, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf((h + 60f) % 360f, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf((h + 150f) % 360f, 1f, 1f)),
                            Color.HSVToColor(floatArrayOf((h + 240f) % 360f, 1f, 1f)),
                            cfg.brightness
                        )
                        delay(55)
                    } else {
                        when (cfg.chargeStyle) {
                            ChargeStyle.SOLID -> {
                                Aw21024Driver.setFourZones(baseColor, baseColor, baseColor, baseColor, cfg.brightness)
                                delay(1000)
                            }
                            ChargeStyle.BREATHING -> {
                                val f = ((sin(tick * 0.12 * cfg.speed) + 1.0) / 2.0).toFloat()
                                val br = (cfg.brightness * (0.15f + 0.85f * f)).toInt()
                                Aw21024Driver.setFourZones(baseColor, baseColor, baseColor, baseColor, br)
                                delay(45)
                            }
                            ChargeStyle.FLOW -> {
                                val f1 = ((sin(tick * 0.14 * cfg.speed) + 1.0) / 2.0).toFloat()
                                val f2 = ((sin(tick * 0.14 * cfg.speed + PI) + 1.0) / 2.0).toFloat()
                                Aw21024Driver.setFourZones(
                                    scaleColor(baseColor, 0.25f + 0.75f * f1),
                                    scaleColor(baseColor, 0.25f + 0.75f * f1),
                                    scaleColor(baseColor, 0.25f + 0.75f * f2),
                                    scaleColor(baseColor, 0.25f + 0.75f * f2),
                                    cfg.brightness
                                )
                                delay(45)
                            }
                            ChargeStyle.MULTI_COLOR -> delay(55)
                        }
                    }
                    tick++
                }
            }
            return
        }

        // Priority 4: Preview or Always-On Ambient
        if (previewActive || cfg.alwaysOn) {
            animJob = scope.launch {
                Aw21024Driver.initDualRing(cfg.brightness)
                var tick = 0
                val spd = cfg.speed.coerceIn(0.4f, 2.5f)
                while (isActive) {
                    when (cfg.mode) {
                        EffectMode.SOLID -> {
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t1, cfg.t1, cfg.t1, cfg.brightness)
                            delay(800)
                        }
                        EffectMode.GRADIENT -> {
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t1, cfg.b1, cfg.b1, cfg.brightness)
                            delay(800)
                        }
                        EffectMode.FOUR_COLOR -> {
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, cfg.brightness)
                            delay(800)
                        }
                        EffectMode.BREATHING -> {
                            val f = ((sin(tick * 0.12 * spd) + 1.0) / 2.0).toFloat()
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, (cfg.brightness * (0.12f + 0.88f * f)).toInt())
                            delay(45)
                        }
                        EffectMode.BLINK -> {
                            val on = ((tick * spd).toInt() % 10) < 5
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, if (on) cfg.brightness else 0)
                            delay(85)
                        }
                        EffectMode.PULSE -> {
                            val phase = (tick * spd).toInt() % 24
                            val br = if (phase in 0..3 || phase in 6..9) cfg.brightness else (cfg.brightness / 10)
                            Aw21024Driver.setFourZones(cfg.t1, cfg.t2, cfg.b1, cfg.b2, br)
                            delay(65)
                        }
                        EffectMode.RAINBOW -> {
                            val h1 = (tick * 5f * spd) % 360f
                            Aw21024Driver.setFourZones(
                                Color.HSVToColor(floatArrayOf(h1, 1f, 1f)),
                                Color.HSVToColor(floatArrayOf((h1 + 90f) % 360f, 1f, 1f)),
                                Color.HSVToColor(floatArrayOf((h1 + 180f) % 360f, 1f, 1f)),
                                Color.HSVToColor(floatArrayOf((h1 + 270f) % 360f, 1f, 1f)),
                                cfg.brightness
                            )
                            delay(50)
                        }
                        EffectMode.AURORA -> {
                            val h1 = (150f + 50f * sin(tick * 0.08 * spd).toFloat())
                            val h2 = (250f + 45f * sin(tick * 0.08 * spd + 1.5).toFloat())
                            Aw21024Driver.setFourZones(
                                Color.HSVToColor(floatArrayOf(h1, 0.9f, 1f)),
                                Color.HSVToColor(floatArrayOf((h1 + 22f) % 360f, 0.9f, 1f)),
                                Color.HSVToColor(floatArrayOf(h2, 0.9f, 1f)),
                                Color.HSVToColor(floatArrayOf((h2 + 22f) % 360f, 0.9f, 1f)),
                                cfg.brightness
                            )
                            delay(55)
                        }
                        EffectMode.LIQUID_GLASS -> {
                            val w1 = ((sin(tick * 0.07 * spd) + 1.0) / 2.0).toFloat()
                            val w2 = ((sin(tick * 0.07 * spd + 1.4) + 1.0) / 2.0).toFloat()
                            val w3 = ((sin(tick * 0.07 * spd + 2.8) + 1.0) / 2.0).toFloat()
                            val c1 = Color.HSVToColor(floatArrayOf(190f + 25f * w1, 0.25f + 0.45f * w1, 1f))
                            val c2 = Color.HSVToColor(floatArrayOf(215f + 35f * w2, 0.18f + 0.42f * w2, 1f))
                            val c3 = Color.HSVToColor(floatArrayOf(260f + 30f * w3, 0.28f + 0.45f * w3, 1f))
                            val c4 = Color.HSVToColor(floatArrayOf(180f + 30f * w2, 0.15f + 0.40f * w3, 1f))
                            val shimmer = (cfg.brightness * (0.70f + 0.30f * w1)).toInt()
                            Aw21024Driver.setFourZones(c1, c2, c3, c4, shimmer)
                            delay(55)
                        }
                    }
                    tick++
                }
            }
            return
        }

        // Idle state: turn off LED and stop service unless Rhythm callback needs to listen
        if (cfg.rhythmEnabled) {
            scope.launch { Aw21024Driver.turnOff() }
        } else {
            shutdownService()
        }
    }

    private fun scaleColor(color: Int, factor: Float): Int {
        val f = factor.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(color) * f).toInt(),
            (Color.green(color) * f).toInt(),
            (Color.blue(color) * f).toInt()
        )
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(systemReceiver) }
        syncPlaybackCallback(false)
        releaseVisualizer()
        animJob?.cancel()
        scope.cancel()
        Aw21024Driver.turnOff()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
