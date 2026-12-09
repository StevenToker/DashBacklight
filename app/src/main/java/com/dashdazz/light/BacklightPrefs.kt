package com.dashdazz.light

import android.content.Context

enum class EffectMode(val label: String, val desc: String) {
    SOLID("Solid", "Static color across both camera rings"),
    BREATHING("Breathing", "Smooth pulsing glow across Top & Bottom rings"),
    BLINK("Blink", "Crisp rhythmic flash for alerts"),
    AURORA("Aurora", "Flowing northern-lights color shift"),
    RAINBOW("Rainbow", "Continuous full-spectrum hue rotation"),
    GRADIENT("Gradient", "Two-color gradient across Top & Bottom rings"),
    FOUR_COLOR("4-Color", "Independent T1, T2, B1, B2 quad-zone lighting"),
    PULSE("Pulse", "Energetic double-beat ring pulse"),
    LIQUID_GLASS("Liquid Glass", "Frosted prism shimmer in ice-cyan, pearl & violet")
}

enum class ChargeStyle(val label: String) {
    SOLID("Solid"),
    BREATHING("Breathing"),
    FLOW("Flow"),
    MULTI_COLOR("Multi-Color")
}

enum class AlertPattern(val label: String) {
    PULSE("Pulse"),
    DOUBLE_FLASH("Double Flash"),
    STROBE("Strobe"),
    DUAL_WAVE("Dual Wave"),
    RAINBOW("Rainbow")
}

enum class RhythmStyle(val label: String, val desc: String) {
    BASS_PULSE("Bass Pulse", "Rings thump in sync with video bass & beat"),
    DUAL_SPECTRUM("Dual Spectrum", "Top ring tracks highs, Bottom ring tracks bass"),
    CINEMA_GLOW("Cinema Glow", "Smooth ambient color shift matching audio intensity"),
    NEON_BOUNCE("Neon Bounce", "High-energy multi-color reactive flash")
}

private val DEFAULT_RHYTHM_PKGS = setOf(
    "com.google.android.youtube",
    "app.revanced.android.youtube",
    "com.spotify.music",
    "com.netflix.mediaclient",
    "org.videolan.vlc"
)

private val DEFAULT_NOTIF_PKGS = setOf(
    "com.whatsapp",
    "org.telegram.messenger",
    "tw.nekomimi.nekogram",
    "com.instagram.android",
    "com.google.android.apps.messaging",
    "com.google.android.gm"
)

data class BacklightConfig(
    val engineEnabled: Boolean = true,
    val alwaysOn: Boolean = false,
    val brightness: Int = 100,
    val speed: Float = 1.0f,
    val mode: EffectMode = EffectMode.GRADIENT,
    val t1: Int = 0xFF00C2FF.toInt(),
    val t2: Int = 0xFF00D4FF.toInt(),
    val b1: Int = 0xFF7B2CFF.toInt(),
    val b2: Int = 0xFF9D34FF.toInt(),
    val darkGlass: Boolean = true,

    // Charging trigger customization
    val chargingTrigger: Boolean = true,
    val chargeLowColor: Int = 0xFFFF3B30.toInt(),
    val chargeMidColor: Int = 0xFFFF9500.toInt(),
    val chargeFullColor: Int = 0xFF34C759.toInt(),
    val chargeMultiColor: Boolean = false,
    val chargeStyle: ChargeStyle = ChargeStyle.BREATHING,
    val chargeFullThreshold: Int = 90,

    // Incoming Call customization
    val callTrigger: Boolean = true,
    val callColor1: Int = 0xFF00E5A0.toInt(),
    val callColor2: Int = 0xFF007AFF.toInt(),
    val callPattern: AlertPattern = AlertPattern.DUAL_WAVE,

    // Notification customization + app list
    val notifTrigger: Boolean = true,
    val notifColor1: Int = 0xFF00D4FF.toInt(),
    val notifColor2: Int = 0xFFAF52DE.toInt(),
    val notifPattern: AlertPattern = AlertPattern.DOUBLE_FLASH,
    val notifDurationSec: Int = 4,
    val notifAllApps: Boolean = true,
    val notifPackages: Set<String> = DEFAULT_NOTIF_PKGS,

    // Video / Media Rhythm customization + app list
    val rhythmEnabled: Boolean = false,
    val rhythmStyle: RhythmStyle = RhythmStyle.DUAL_SPECTRUM,
    val rhythmSensitivity: Int = 75,
    val rhythmColor1: Int = 0xFF00D4FF.toInt(),
    val rhythmColor2: Int = 0xFFFF2D55.toInt(),
    val rhythmMultiColor: Boolean = true,
    val rhythmAllApps: Boolean = true,
    val rhythmPackages: Set<String> = DEFAULT_RHYTHM_PKGS,

    // Power & Schedule
    val dndEnabled: Boolean = false,
    val dndStartHour: Int = 23,
    val dndEndHour: Int = 7,
    val lowBatteryCutoff: Int = 15
)

object BacklightPrefs {
    private const val NAME = "dash_backlight_prefs_v2"

    fun load(ctx: Context): BacklightConfig {
        val sp = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        return BacklightConfig(
            engineEnabled = sp.getBoolean("engine", true),
            alwaysOn = sp.getBoolean("always_on", false),
            brightness = sp.getInt("brightness", 100),
            speed = sp.getFloat("speed", 1.0f),
            mode = runCatching { EffectMode.valueOf(sp.getString("mode", "") ?: "") }.getOrDefault(EffectMode.GRADIENT),
            t1 = sp.getInt("t1", 0xFF00C2FF.toInt()),
            t2 = sp.getInt("t2", 0xFF00D4FF.toInt()),
            b1 = sp.getInt("b1", 0xFF7B2CFF.toInt()),
            b2 = sp.getInt("b2", 0xFF9D34FF.toInt()),
            darkGlass = sp.getBoolean("dark_glass", true),

            chargingTrigger = sp.getBoolean("trig_charging", true),
            chargeLowColor = sp.getInt("chg_low", 0xFFFF3B30.toInt()),
            chargeMidColor = sp.getInt("chg_mid", 0xFFFF9500.toInt()),
            chargeFullColor = sp.getInt("chg_full", 0xFF34C759.toInt()),
            chargeMultiColor = sp.getBoolean("chg_multi", false),
            chargeStyle = runCatching { ChargeStyle.valueOf(sp.getString("chg_style", "") ?: "") }.getOrDefault(ChargeStyle.BREATHING),
            chargeFullThreshold = sp.getInt("chg_full_pct", 90),

            callTrigger = sp.getBoolean("trig_call", true),
            callColor1 = sp.getInt("call_c1", 0xFF00E5A0.toInt()),
            callColor2 = sp.getInt("call_c2", 0xFF007AFF.toInt()),
            callPattern = runCatching { AlertPattern.valueOf(sp.getString("call_pat", "") ?: "") }.getOrDefault(AlertPattern.DUAL_WAVE),

            notifTrigger = sp.getBoolean("trig_notif", true),
            notifColor1 = sp.getInt("notif_c1", 0xFF00D4FF.toInt()),
            notifColor2 = sp.getInt("notif_c2", 0xFFAF52DE.toInt()),
            notifPattern = runCatching { AlertPattern.valueOf(sp.getString("notif_pat", "") ?: "") }.getOrDefault(AlertPattern.DOUBLE_FLASH),
            notifDurationSec = sp.getInt("notif_dur", 4),
            notifAllApps = sp.getBoolean("notif_all_apps", true),
            notifPackages = sp.getStringSet("notif_pkgs", DEFAULT_NOTIF_PKGS)?.toSet() ?: DEFAULT_NOTIF_PKGS,

            rhythmEnabled = sp.getBoolean("rhythm_on", false),
            rhythmStyle = runCatching { RhythmStyle.valueOf(sp.getString("rhythm_style", "") ?: "") }.getOrDefault(RhythmStyle.DUAL_SPECTRUM),
            rhythmSensitivity = sp.getInt("rhythm_sens", 75),
            rhythmColor1 = sp.getInt("rhythm_c1", 0xFF00D4FF.toInt()),
            rhythmColor2 = sp.getInt("rhythm_c2", 0xFFFF2D55.toInt()),
            rhythmMultiColor = sp.getBoolean("rhythm_multi", true),
            rhythmAllApps = sp.getBoolean("rhythm_all_apps", true),
            rhythmPackages = sp.getStringSet("rhythm_pkgs", DEFAULT_RHYTHM_PKGS)?.toSet() ?: DEFAULT_RHYTHM_PKGS,

            dndEnabled = sp.getBoolean("dnd_on", false),
            dndStartHour = sp.getInt("dnd_start", 23),
            dndEndHour = sp.getInt("dnd_end", 7),
            lowBatteryCutoff = sp.getInt("low_bat_cut", 15)
        )
    }

    fun save(ctx: Context, cfg: BacklightConfig) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("engine", cfg.engineEnabled)
            .putBoolean("always_on", cfg.alwaysOn)
            .putInt("brightness", cfg.brightness)
            .putFloat("speed", cfg.speed)
            .putString("mode", cfg.mode.name)
            .putInt("t1", cfg.t1)
            .putInt("t2", cfg.t2)
            .putInt("b1", cfg.b1)
            .putInt("b2", cfg.b2)
            .putBoolean("dark_glass", cfg.darkGlass)
            .putBoolean("trig_charging", cfg.chargingTrigger)
            .putInt("chg_low", cfg.chargeLowColor)
            .putInt("chg_mid", cfg.chargeMidColor)
            .putInt("chg_full", cfg.chargeFullColor)
            .putBoolean("chg_multi", cfg.chargeMultiColor)
            .putString("chg_style", cfg.chargeStyle.name)
            .putInt("chg_full_pct", cfg.chargeFullThreshold)
            .putBoolean("trig_call", cfg.callTrigger)
            .putInt("call_c1", cfg.callColor1)
            .putInt("call_c2", cfg.callColor2)
            .putString("call_pat", cfg.callPattern.name)
            .putBoolean("trig_notif", cfg.notifTrigger)
            .putInt("notif_c1", cfg.notifColor1)
            .putInt("notif_c2", cfg.notifColor2)
            .putString("notif_pat", cfg.notifPattern.name)
            .putInt("notif_dur", cfg.notifDurationSec)
            .putBoolean("notif_all_apps", cfg.notifAllApps)
            .putStringSet("notif_pkgs", cfg.notifPackages)
            .putBoolean("rhythm_on", cfg.rhythmEnabled)
            .putString("rhythm_style", cfg.rhythmStyle.name)
            .putInt("rhythm_sens", cfg.rhythmSensitivity)
            .putInt("rhythm_c1", cfg.rhythmColor1)
            .putInt("rhythm_c2", cfg.rhythmColor2)
            .putBoolean("rhythm_multi", cfg.rhythmMultiColor)
            .putBoolean("rhythm_all_apps", cfg.rhythmAllApps)
            .putStringSet("rhythm_pkgs", cfg.rhythmPackages)
            .putBoolean("dnd_on", cfg.dndEnabled)
            .putInt("dnd_start", cfg.dndStartHour)
            .putInt("dnd_end", cfg.dndEndHour)
            .putInt("low_bat_cut", cfg.lowBatteryCutoff)
            .apply()
    }
}
