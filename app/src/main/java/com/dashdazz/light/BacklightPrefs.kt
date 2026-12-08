package com.dashdazz.light

import android.content.Context

enum class EffectMode(val label: String, val desc: String) {
    SOLID("Solid", "Static dual-ring lighting across Top & Bottom camera rings"),
    BREATHING("Breathing", "Smooth pulsing fade across Top & Bottom camera rings"),
    BLINK("Blink", "Crisp rhythmic flash for alerts and notifications"),
    AURORA("Aurora", "Flowing northern-lights color shift across both rings"),
    RAINBOW("Rainbow", "Continuous full-spectrum hue rotation"),
    GRADIENT("Gradient", "Two-color gradient across Top & Bottom camera rings"),
    FOUR_COLOR("4-Color", "Independent T1, T2, B1, B2 quad-zone lighting"),
    PULSE("Pulse", "Energetic double-beat ring pulse")
}

data class BacklightConfig(
    val engineEnabled: Boolean = true,
    val alwaysOn: Boolean = false,
    val chargingTrigger: Boolean = true,
    val callTrigger: Boolean = true,
    val notifTrigger: Boolean = true,
    val brightness: Int = 100,
    val mode: EffectMode = EffectMode.GRADIENT,
    val t1: Int = 0xFF00C2FF.toInt(),
    val t2: Int = 0xFF00D4FF.toInt(),
    val b1: Int = 0xFF7B2CFF.toInt(),
    val b2: Int = 0xFF9D34FF.toInt()
)

object BacklightPrefs {
    private const val NAME = "dash_backlight_prefs"

    fun load(ctx: Context): BacklightConfig {
        val sp = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        val modeName = sp.getString("mode", EffectMode.GRADIENT.name) ?: EffectMode.GRADIENT.name
        val mode = runCatching { EffectMode.valueOf(modeName) }.getOrDefault(EffectMode.GRADIENT)
        return BacklightConfig(
            engineEnabled = sp.getBoolean("engine", true),
            alwaysOn = sp.getBoolean("always_on", false),
            chargingTrigger = sp.getBoolean("trig_charging", true),
            callTrigger = sp.getBoolean("trig_call", true),
            notifTrigger = sp.getBoolean("trig_notif", true),
            brightness = sp.getInt("brightness", 100),
            mode = mode,
            t1 = sp.getInt("t1", 0xFF00C2FF.toInt()),
            t2 = sp.getInt("t2", 0xFF00D4FF.toInt()),
            b1 = sp.getInt("b1", 0xFF7B2CFF.toInt()),
            b2 = sp.getInt("b2", 0xFF9D34FF.toInt())
        )
    }

    fun save(ctx: Context, cfg: BacklightConfig) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("engine", cfg.engineEnabled)
            .putBoolean("always_on", cfg.alwaysOn)
            .putBoolean("trig_charging", cfg.chargingTrigger)
            .putBoolean("trig_call", cfg.callTrigger)
            .putBoolean("trig_notif", cfg.notifTrigger)
            .putInt("brightness", cfg.brightness)
            .putString("mode", cfg.mode.name)
            .putInt("t1", cfg.t1)
            .putInt("t2", cfg.t2)
            .putInt("b1", cfg.b1)
            .putInt("b2", cfg.b2)
            .apply()
    }
}
