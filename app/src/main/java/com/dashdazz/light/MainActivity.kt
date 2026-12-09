package com.dashdazz.light

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initial = BacklightPrefs.load(this)
        applyBarStyle(initial.darkGlass)

        setContent {
            var cfg by remember { mutableStateOf(initial) }
            LaunchedEffect(cfg.darkGlass) { applyBarStyle(cfg.darkGlass) }

            val scheme = if (cfg.darkGlass) {
                darkColorScheme(primary = Color(0xFF38BDF8), background = Color(0xFF060913))
            } else {
                lightColorScheme(primary = Color(0xFF007AFF), background = Color(0xFFEEF3FA))
            }

            MaterialTheme(colorScheme = scheme) {
                LiquidBacklightApp(
                    cfg = cfg,
                    onUpdate = { newCfg ->
                        cfg = newCfg
                        BacklightPrefs.save(this, newCfg)
                        startForegroundService(Intent(this, BacklightService::class.java).apply {
                            action = BacklightService.ACTION_APPLY
                        })
                    },
                    onAction = { action, extra ->
                        startForegroundService(Intent(this, BacklightService::class.java).apply {
                            this.action = action
                            if (extra != null) putExtra("active", extra)
                        })
                    }
                )
            }
        }
    }

    private fun applyBarStyle(dark: Boolean) {
        if (dark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            )
        }
    }
}

private val SWATCH_COLORS = listOf(
    // Glass & Ice Prism
    0xFFE0F7FF.toInt(), 0xFFA5F3FC.toInt(), 0xFF67E8F9.toInt(), 0xFFC4B5FD.toInt(), 0xFFF5D0FE.toInt(),
    // Electric Blues & Cyans
    0xFF00F0FF.toInt(), 0xFF00C2FF.toInt(), 0xFF007AFF.toInt(), 0xFF2563EB.toInt(), 0xFF4F46E5.toInt(),
    // Purples & Magentas
    0xFF7B2CFF.toInt(), 0xFF9D34FF.toInt(), 0xFFAF52DE.toInt(), 0xFFD946EF.toInt(), 0xFFFF007F.toInt(),
    // Reds & Corals
    0xFFFF2D55.toInt(), 0xFFFF3B30.toInt(), 0xFFEF4444.toInt(), 0xFFFB7185.toInt(), 0xFFFF6B35.toInt(),
    // Ambers, Golds & Yellows
    0xFFFF9500.toInt(), 0xFFF59E0B.toInt(), 0xFFFFCC00.toInt(), 0xFFFDE047.toInt(), 0xFFBEF264.toInt(),
    // Greens, Mints & Teals
    0xFF84CC16.toInt(), 0xFF34C759.toInt(), 0xFF10B981.toInt(), 0xFF00E5A0.toInt(), 0xFF14B8A6.toInt(),
    // Pastels & Pure Whites
    0xFF38BDF8.toInt(), 0xFFF472B6.toInt(), 0xFFFDA4AF.toInt(), 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt()
)

private data class ScenePreset(
    val name: String, val subtitle: String,
    val t1: Int, val t2: Int, val b1: Int, val b2: Int, val mode: EffectMode
)

private val PRESETS = listOf(
    ScenePreset("Liquid Glass", "Frosted ice-cyan, pearl & violet prism shimmer", 0xFFA5F3FC.toInt(), 0xFFE0F7FF.toInt(), 0xFFC4B5FD.toInt(), 0xFF67E8F9.toInt(), EffectMode.LIQUID_GLASS),
    ScenePreset("Frost Prism", "Crystal sky blue & diamond white glow", 0xFF67E8F9.toInt(), 0xFFFFFFFF.toInt(), 0xFF38BDF8.toInt(), 0xFFE0F7FF.toInt(), EffectMode.BREATHING),
    ScenePreset("Cyberpunk", "Electric cyan & neon magenta", 0xFF00F0FF.toInt(), 0xFF00B8FF.toInt(), 0xFFFF007F.toInt(), 0xFF9D34FF.toInt(), EffectMode.GRADIENT),
    ScenePreset("Ocean Aurora", "Deep aqua & arctic violet flow", 0xFF00E5A0.toInt(), 0xFF00C2FF.toInt(), 0xFF4F46E5.toInt(), 0xFF7B2CFF.toInt(), EffectMode.AURORA),
    ScenePreset("Sunset Lava", "Amber gold & crimson pulse", 0xFFFFCC00.toInt(), 0xFFFF9500.toInt(), 0xFFFF3B30.toInt(), 0xFFFF2D55.toInt(), EffectMode.BREATHING),
    ScenePreset("Emerald Matrix", "Pure neon green dual rings", 0xFF00E5A0.toInt(), 0xFF34C759.toInt(), 0xFF34C759.toInt(), 0xFF14B8A6.toInt(), EffectMode.PULSE),
    ScenePreset("Vaporwave", "Pastel pink & sky blue quad-zone", 0xFFF472B6.toInt(), 0xFFD946EF.toInt(), 0xFF38BDF8.toInt(), 0xFF00D4FF.toInt(), EffectMode.FOUR_COLOR),
    ScenePreset("Crimson Nitro", "Racing red & hot coral pulse", 0xFFFF3B30.toInt(), 0xFFFF6B35.toInt(), 0xFFFF2D55.toInt(), 0xFFFF3B30.toInt(), EffectMode.PULSE),
    ScenePreset("Golden Hour", "Warm champagne gold & soft peach", 0xFFFDE047.toInt(), 0xFFFFCC00.toInt(), 0xFFFF9500.toInt(), 0xFFFDA4AF.toInt(), EffectMode.GRADIENT),
    ScenePreset("Spectrum Pro", "Full 360° rainbow rotation", 0xFFFF3B30.toInt(), 0xFFFFCC00.toInt(), 0xFF34C759.toInt(), 0xFF007AFF.toInt(), EffectMode.RAINBOW)
)

@Composable
private fun LiquidBacklightApp(
    cfg: BacklightConfig,
    onUpdate: (BacklightConfig) -> Unit,
    onAction: (String, Boolean?) -> Unit
) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var livePreview by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var onPickResult by remember { mutableStateOf<((Int) -> Unit)?>(null) }

    var expandCharging by remember { mutableStateOf(true) }
    var expandCalls by remember { mutableStateOf(false) }
    var expandNotifs by remember { mutableStateOf(true) }

    var rhythmSearch by remember { mutableStateOf("") }
    var showAllRhythmApps by remember { mutableStateOf(false) }
    var notifSearch by remember { mutableStateOf("") }
    var showAllNotifApps by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    val allInstalledApps = remember {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != ctx.packageName }
    }

    val rhythmPriority = remember {
        listOf(
            "com.google.android.youtube", "app.revanced.android.youtube",
            "com.google.android.apps.youtube.music", "com.spotify.music",
            "com.netflix.mediaclient", "com.amazon.avod.thirdpartyclient",
            "in.startv.hotstar", "org.videolan.vlc", "com.mxtech.videoplayer.ad",
            "com.instagram.android", "com.zhiliaoapp.musically"
        )
    }
    val notifPriority = remember {
        listOf(
            "com.whatsapp", "org.telegram.messenger", "tw.nekomimi.nekogram",
            "com.instagram.android", "com.google.android.apps.messaging",
            "com.google.android.gm", "com.discord", "com.snapchat.android",
            "com.twitter.android", "com.facebook.orca"
        )
    }

    val dark = cfg.darkGlass
    val textPrimary = if (dark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (dark) Color(0xFF94A3B8) else Color(0xFF475569)
    val accent = if (dark) Color(0xFF38BDF8) else Color(0xFF007AFF)

    val inf = rememberInfiniteTransition(label = "bg")
    val orbShift by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
        label = "orb"
    )

    fun openColorPicker(title: String, current: Int, onSelect: (Int) -> Unit) {
        activePicker = title to current
        onPickResult = onSelect
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Liquid-Glass Ambient Mesh Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF050814), Color(0xFF0B1124), Color(0xFF070B18))
                    else listOf(Color(0xFFE6F0FF), Color(0xFFF3EEFF), Color(0xFFE8F4F8))
                )
            )
            val a1 = if (dark) 0.28f else 0.24f
            val a2 = if (dark) 0.24f else 0.20f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(cfg.t1).copy(alpha = a1), Color.Transparent),
                    center = Offset(size.width * (0.18f + 0.14f * orbShift), size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * (0.18f + 0.14f * orbShift), size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(cfg.b1).copy(alpha = a2), Color.Transparent),
                    center = Offset(size.width * (0.84f - 0.14f * orbShift), size.height * 0.56f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * (0.84f - 0.14f * orbShift), size.height * 0.56f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashRgbLogo()
                    Text(
                        text = when (tab) {
                            0 -> "Backlight"
                            1 -> "Triggers"
                            2 -> "Rhythm"
                            3 -> "Presets"
                            else -> "Settings"
                        },
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
                IconButton(onClick = { onUpdate(cfg.copy(darkGlass = !cfg.darkGlass)) }) {
                    Icon(
                        if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Theme",
                        tint = textPrimary
                    )
                }
            }

            when (tab) {
                // TAB 0: BACKLIGHT
                0 -> {
                    GlassCard(dark) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("POCO X8 PRO MAX · AW21024", fontSize = 11.sp, color = textSecondary, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (cfg.mode == EffectMode.GRADIENT) "Dual-Color Gradient" else cfg.mode.label,
                                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textPrimary
                                )
                            }
                            val active = livePreview || cfg.alwaysOn || cfg.rhythmEnabled
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) Color(0xFF10B981).copy(alpha = 0.2f) else textSecondary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    if (active) "● Active" else "● Standby",
                                    fontSize = 12.sp,
                                    color = if (active) Color(0xFF10B981) else textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Dual Ring Hero Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(134.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(cfg.t1).copy(alpha = 0.32f),
                                            Color(0xFF0A101D),
                                            Color(cfg.b1).copy(alpha = 0.32f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cy = size.height * 0.44f
                                val r = 34.dp.toPx()
                                val c1 = Offset(size.width * 0.28f, cy)
                                val c2 = Offset(size.width * 0.72f, cy)
                                drawCircle(Color(cfg.t1).copy(alpha = 0.38f), r + 8.dp.toPx(), c1)
                                drawCircle(Color(0xFF090C12), r, c1)
                                drawCircle(Color(cfg.t1), r, c1, style = Stroke(4.5.dp.toPx()))
                                drawCircle(Color(0xFF1E2430), r * 0.42f, c1)

                                drawCircle(Color(cfg.b1).copy(alpha = 0.38f), r + 8.dp.toPx(), c2)
                                drawCircle(Color(0xFF090C12), r, c2)
                                drawCircle(Color(cfg.b1), r, c2, style = Stroke(4.5.dp.toPx()))
                                drawCircle(Color(0xFF1E2430), r * 0.42f, c2)
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Text("TOP RING", fontSize = 11.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
                                Text("BOTTOM RING", fontSize = 11.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ColorDot("T1", cfg.t1, textSecondary) { openColorPicker("Top Ring T1", cfg.t1) { onUpdate(cfg.copy(t1 = it)) } }
                                ColorDot("T2", cfg.t2, textSecondary) { openColorPicker("Top Ring T2", cfg.t2) { onUpdate(cfg.copy(t2 = it)) } }
                                ColorDot("B1", cfg.b1, textSecondary) { openColorPicker("Bottom Ring B1", cfg.b1) { onUpdate(cfg.copy(b1 = it)) } }
                                ColorDot("B2", cfg.b2, textSecondary) { openColorPicker("Bottom Ring B2", cfg.b2) { onUpdate(cfg.copy(b2 = it)) } }
                            }
                            Text("${cfg.brightness}%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                        }

                        Slider(
                            value = cfg.brightness.toFloat(),
                            onValueChange = { onUpdate(cfg.copy(brightness = it.toInt())) },
                            valueRange = 10f..100f
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassPillButton(
                                label = if (livePreview) "Stop Preview" else "Live Preview",
                                icon = if (livePreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                active = livePreview, dark = dark, accent = accent,
                                modifier = Modifier.weight(1f)
                            ) {
                                livePreview = !livePreview
                                onAction(BacklightService.ACTION_PREVIEW, livePreview)
                            }
                            GlassPillButton(
                                label = "Test Pulse",
                                icon = Icons.Rounded.Refresh,
                                active = false, dark = dark, accent = accent,
                                modifier = Modifier.weight(1f)
                            ) { onAction(BacklightService.ACTION_PULSE, null) }
                        }
                    }

                    GlassCard(dark) {
                        ToggleRow("Backlight Engine", "Master switch for all triggers & ambient light", cfg.engineEnabled, textPrimary, textSecondary) {
                            onUpdate(cfg.copy(engineEnabled = it))
                        }
                        HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                        ToggleRow("Always-On Ambient", if (cfg.alwaysOn) "Rings glow continuously" else "Lights up only when triggers fire", cfg.alwaysOn, textPrimary, textSecondary) {
                            onUpdate(cfg.copy(alwaysOn = it))
                        }
                    }

                    GlassCard(dark) {
                        Text("Effect Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                        EffectMode.entries.chunked(3).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { m ->
                                    SelectableChip(m.label, cfg.mode == m, dark, accent, Modifier.weight(1f)) {
                                        onUpdate(cfg.copy(mode = m))
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Text(cfg.mode.desc, fontSize = 12.sp, color = textSecondary)
                    }
                }

                // TAB 1: TRIGGERS (Expandable Charging, Calls, Notifications + App List)
                1 -> {
                    // Charging Light Card
                    GlassCard(dark) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { expandCharging = !expandCharging },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(cfg.chargeFullColor), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Charging Light", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("Tap to customize Low, Mid, Full & Multi-Color", fontSize = 12.sp, color = textSecondary)
                            }
                            Switch(checked = cfg.chargingTrigger, onCheckedChange = {
                                onUpdate(cfg.copy(chargingTrigger = it))
                                if (it) expandCharging = true
                            })
                        }
                        AnimatedVisibility(visible = expandCharging && cfg.chargingTrigger) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                                HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                                Text("Battery Level Colors", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ColorBadge("Low ≤20%", cfg.chargeLowColor, textPrimary) {
                                        openColorPicker("Low Charge Color", cfg.chargeLowColor) { onUpdate(cfg.copy(chargeLowColor = it)) }
                                    }
                                    ColorBadge("Charging", cfg.chargeMidColor, textPrimary) {
                                        openColorPicker("Charging Color", cfg.chargeMidColor) { onUpdate(cfg.copy(chargeMidColor = it)) }
                                    }
                                    ColorBadge("Full ≥${cfg.chargeFullThreshold}%", cfg.chargeFullColor, textPrimary) {
                                        openColorPicker("Full Charge Color", cfg.chargeFullColor) { onUpdate(cfg.copy(chargeFullColor = it)) }
                                    }
                                }
                                ToggleRow("Multi-Color Cycle", "Flow through rainbow hues while charging", cfg.chargeMultiColor, textPrimary, textSecondary) {
                                    onUpdate(cfg.copy(chargeMultiColor = it))
                                }
                                Text("Charging Animation Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChargeStyle.entries.forEach { st ->
                                        SelectableChip(st.label, cfg.chargeStyle == st, dark, accent, Modifier.weight(1f)) {
                                            onUpdate(cfg.copy(chargeStyle = st))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Incoming Calls Card
                    GlassCard(dark) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { expandCalls = !expandCalls },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = Color(cfg.callColor1), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Incoming Calls", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("Tap to customize ring colors & call pattern", fontSize = 12.sp, color = textSecondary)
                            }
                            Switch(checked = cfg.callTrigger, onCheckedChange = {
                                onUpdate(cfg.copy(callTrigger = it))
                                if (it) expandCalls = true
                            })
                        }
                        AnimatedVisibility(visible = expandCalls && cfg.callTrigger) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                                HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    ColorBadge("Top Ring", cfg.callColor1, textPrimary) {
                                        openColorPicker("Call Top Color", cfg.callColor1) { onUpdate(cfg.copy(callColor1 = it)) }
                                    }
                                    ColorBadge("Bottom Ring", cfg.callColor2, textPrimary) {
                                        openColorPicker("Call Bottom Color", cfg.callColor2) { onUpdate(cfg.copy(callColor2 = it)) }
                                    }
                                }
                                AlertPattern.entries.chunked(3).forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { p ->
                                            SelectableChip(p.label, cfg.callPattern == p, dark, accent, Modifier.weight(1f)) {
                                                onUpdate(cfg.copy(callPattern = p))
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                                GlassPillButton("Test Call Light", Icons.Rounded.PlayArrow, false, dark, accent, Modifier.fillMaxWidth()) {
                                    onAction(BacklightService.ACTION_TEST_CALL, null)
                                }
                            }
                        }
                    }

                    // Notifications Card (with Per-App Selection List)
                    GlassCard(dark) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { expandNotifs = !expandNotifs },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Notifications, null, tint = Color(cfg.notifColor1), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifications", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text(
                                    if (cfg.notifAllApps) "All apps enabled · tap to pick specific apps"
                                    else "${cfg.notifPackages.size} apps selected for RGB alerts",
                                    fontSize = 12.sp, color = textSecondary
                                )
                            }
                            Switch(checked = cfg.notifTrigger, onCheckedChange = {
                                onUpdate(cfg.copy(notifTrigger = it))
                                if (it) expandNotifs = true
                            })
                        }
                        AnimatedVisibility(visible = expandNotifs && cfg.notifTrigger) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                                HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    ColorBadge("Top Ring", cfg.notifColor1, textPrimary) {
                                        openColorPicker("Notification Top Color", cfg.notifColor1) { onUpdate(cfg.copy(notifColor1 = it)) }
                                    }
                                    ColorBadge("Bottom Ring", cfg.notifColor2, textPrimary) {
                                        openColorPicker("Notification Bottom Color", cfg.notifColor2) { onUpdate(cfg.copy(notifColor2 = it)) }
                                    }
                                }
                                AlertPattern.entries.chunked(3).forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { p ->
                                            SelectableChip(p.label, cfg.notifPattern == p, dark, accent, Modifier.weight(1f)) {
                                                onUpdate(cfg.copy(notifPattern = p))
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                                Text("Flash Duration: ${cfg.notifDurationSec}s", fontSize = 13.sp, color = textSecondary)
                                Slider(
                                    value = cfg.notifDurationSec.toFloat(),
                                    onValueChange = { onUpdate(cfg.copy(notifDurationSec = it.toInt())) },
                                    valueRange = 2f..10f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    GlassPillButton("Test Flash", Icons.Rounded.Bolt, false, dark, accent, Modifier.weight(1f)) {
                                        onAction(BacklightService.ACTION_NOTIF_FLASH, null)
                                    }
                                    GlassPillButton("Notif Access", Icons.Rounded.Security, false, dark, accent, Modifier.weight(1f)) {
                                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                    }
                                }

                                HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                                AppSelectorSection(
                                    title = "Notification Apps",
                                    allAppsLabel = "Flash for All Apps",
                                    allAppsSub = "Turn off or tap any app below to pick specific apps",
                                    allApps = cfg.notifAllApps,
                                    selectedPackages = cfg.notifPackages,
                                    installedApps = allInstalledApps,
                                    priorityPackages = notifPriority,
                                    searchQuery = notifSearch,
                                    onSearchChange = { notifSearch = it },
                                    showAll = showAllNotifApps,
                                    onToggleShowAll = { showAllNotifApps = !showAllNotifApps },
                                    onAllAppsToggle = { onUpdate(cfg.copy(notifAllApps = it)) },
                                    onPackagesChange = { next -> onUpdate(cfg.copy(notifAllApps = false, notifPackages = next)) },
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    accent = accent
                                )
                            }
                        }
                    }
                }

                // TAB 2: VIDEO & MEDIA RHYTHM (Always-Visible App List + Search)
                2 -> {
                    val audioGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    GlassCard(dark) {
                        ToggleRow(
                            "Video & Media Rhythm",
                            "Real-time RGB beat sync for YouTube, Netflix, VLC & music apps",
                            cfg.rhythmEnabled, textPrimary, textSecondary
                        ) {
                            onUpdate(cfg.copy(rhythmEnabled = it))
                            if (it && !audioGranted) {
                                permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        }
                        if (!audioGranted) {
                            GlassPillButton("Grant Audio Visualizer Access", Icons.Rounded.GraphicEq, true, dark, accent, Modifier.fillMaxWidth()) {
                                permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        }
                    }

                    GlassCard(dark) {
                        Text("Rhythm Mode", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                        RhythmStyle.entries.chunked(2).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { st ->
                                    SelectableChip(st.label, cfg.rhythmStyle == st, dark, accent, Modifier.weight(1f)) {
                                        onUpdate(cfg.copy(rhythmStyle = st))
                                    }
                                }
                            }
                        }
                        Text(cfg.rhythmStyle.desc, fontSize = 12.sp, color = textSecondary)
                        HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                        Text("Beat Sensitivity: ${cfg.rhythmSensitivity}%", fontSize = 13.sp, color = textSecondary)
                        Slider(
                            value = cfg.rhythmSensitivity.toFloat(),
                            onValueChange = { onUpdate(cfg.copy(rhythmSensitivity = it.toInt())) },
                            valueRange = 20f..100f
                        )
                        ToggleRow("Dynamic Multi-Color Shift", "Automatically shift hues with video audio", cfg.rhythmMultiColor, textPrimary, textSecondary) {
                            onUpdate(cfg.copy(rhythmMultiColor = it))
                        }
                        if (!cfg.rhythmMultiColor) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                ColorBadge("Treble / Top", cfg.rhythmColor1, textPrimary) {
                                    openColorPicker("Rhythm Top Color", cfg.rhythmColor1) { onUpdate(cfg.copy(rhythmColor1 = it)) }
                                }
                                ColorBadge("Bass / Bottom", cfg.rhythmColor2, textPrimary) {
                                    openColorPicker("Rhythm Bottom Color", cfg.rhythmColor2) { onUpdate(cfg.copy(rhythmColor2 = it)) }
                                }
                            }
                        }
                    }

                    GlassCard(dark) {
                        AppSelectorSection(
                            title = "Synced Video & Music Apps",
                            allAppsLabel = "Sync All Audio & Video Apps",
                            allAppsSub = "Turn off or tap any app below to sync only chosen apps",
                            allApps = cfg.rhythmAllApps,
                            selectedPackages = cfg.rhythmPackages,
                            installedApps = allInstalledApps,
                            priorityPackages = rhythmPriority,
                            searchQuery = rhythmSearch,
                            onSearchChange = { rhythmSearch = it },
                            showAll = showAllRhythmApps,
                            onToggleShowAll = { showAllRhythmApps = !showAllRhythmApps },
                            onAllAppsToggle = { onUpdate(cfg.copy(rhythmAllApps = it)) },
                            onPackagesChange = { next -> onUpdate(cfg.copy(rhythmAllApps = false, rhythmPackages = next)) },
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            accent = accent
                        )
                        GlassPillButton("Enable Notif Access (Per-App Sync)", Icons.Rounded.Security, false, dark, accent, Modifier.fillMaxWidth()) {
                            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                }

                // TAB 3: PRESETS & SCHEDULE
                3 -> {
                    GlassCard(dark) {
                        Text("Liquid Glass & RGB Scenes", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        PRESETS.forEach { p ->
                            val isSelected = cfg.mode == p.mode && cfg.t1 == p.t1 && cfg.b1 == p.b1
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else if (dark) Color.White.copy(alpha = 0.06f)
                                        else Color.White.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = if (dark) 0.12f else 0.6f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        onUpdate(cfg.copy(t1 = p.t1, t2 = p.t2, b1 = p.b1, b2 = p.b2, mode = p.mode))
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(p.t1), Color(p.t2), Color(p.b1))))
                                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                    Text(p.subtitle, fontSize = 12.sp, color = textSecondary)
                                }
                                Text(p.mode.label, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    GlassCard(dark) {
                        Text("Schedule & Power Saver", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        ToggleRow("Quiet Hours (23:00 – 07:00)", "Automatically pause rear LEDs overnight", cfg.dndEnabled, textPrimary, textSecondary) {
                            onUpdate(cfg.copy(dndEnabled = it))
                        }
                        HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                        Text("Low Battery Auto-Off: ${cfg.lowBatteryCutoff}%", fontSize = 13.sp, color = textSecondary)
                        Slider(
                            value = cfg.lowBatteryCutoff.toFloat(),
                            onValueChange = { onUpdate(cfg.copy(lowBatteryCutoff = it.toInt())) },
                            valueRange = 0f..35f
                        )
                    }
                }

                // TAB 4: SETTINGS
                4 -> {
                    val directOk = remember { Aw21024Driver.canWriteDirectly() }
                    GlassCard(dark) {
                        Text("Appearance & Motion", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        ToggleRow("Liquid Dark Glass", "Switch between Dark & Light frosted glass", cfg.darkGlass, textPrimary, textSecondary) {
                            onUpdate(cfg.copy(darkGlass = it))
                        }
                        HorizontalDivider(color = textSecondary.copy(alpha = 0.16f))
                        Text("Animation Speed: ${String.format("%.1fx", cfg.speed)}", fontSize = 13.sp, color = textSecondary)
                        Slider(
                            value = cfg.speed,
                            onValueChange = { onUpdate(cfg.copy(speed = it)) },
                            valueRange = 0.5f..2.2f
                        )
                    }

                    GlassCard(dark) {
                        Text("Permissions & Hardware", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        Text("Controller: AW21024 Dual-Ring (I2C)", fontSize = 13.sp, color = textSecondary)
                        Text(
                            if (directOk) "Sysfs Access: Direct Zero-Root OK" else "Sysfs Access: Blocked (Check SELinux / 0666)",
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = if (directOk) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassPillButton("Audio & Call", Icons.Rounded.Tune, false, dark, accent, Modifier.weight(1f)) {
                                permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_PHONE_STATE))
                            }
                            GlassPillButton("Notif Access", Icons.Rounded.Notifications, false, dark, accent, Modifier.weight(1f)) {
                                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                        }
                    }
                }
            }
        }

        // Floating 5-Tab Liquid-Glass Pill Dock
        val dockBg = if (dark) Color(0xCC111827) else Color(0xD9FFFFFF)
        val dockBorder = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.85f)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .shadow(16.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(dockBg)
                .border(1.dp, dockBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockItem("Light", Icons.Rounded.AutoAwesome, tab == 0, accent, textSecondary) { tab = 0 }
            DockItem("Triggers", Icons.Rounded.Bolt, tab == 1, accent, textSecondary) { tab = 1 }
            DockItem("Rhythm", Icons.Rounded.GraphicEq, tab == 2, accent, textSecondary) { tab = 2 }
            DockItem("Presets", Icons.Rounded.Palette, tab == 3, accent, textSecondary) { tab = 3 }
            DockItem("Settings", Icons.Rounded.Settings, tab == 4, accent, textSecondary) { tab = 4 }
        }

        // Rich Color Picker Dialog (35 Swatches + Full Hue/Sat/Value Sliders)
        activePicker?.let { (title, current) ->
            val hsv = remember(current) {
                FloatArray(3).also { AndroidColor.colorToHSV(current, it) }
            }
            var hue by remember(current) { mutableStateOf(hsv[0]) }
            var sat by remember(current) { mutableStateOf(hsv[1].coerceAtLeast(0.05f)) }
            var bri by remember(current) { mutableStateOf(hsv[2].coerceAtLeast(0.25f)) }
            val customCol = AndroidColor.HSVToColor(floatArrayOf(hue, sat, bri))
            val hexStr = String.format("#%06X", 0xFFFFFF and customCol)

            AlertDialog(
                onDismissRequest = { activePicker = null },
                title = { Text(title, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SWATCH_COLORS.chunked(5).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                row.forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(c))
                                            .border(2.dp, if (c == current) accent else Color.White.copy(alpha = 0.4f), CircleShape)
                                            .clickable {
                                                onPickResult?.invoke(c)
                                                activePicker = null
                                            }
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(customCol)).border(1.dp, Color.White, CircleShape))
                            Column {
                                Text("Custom Color ($hexStr)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Hue · Saturation · Brightness", fontSize = 11.sp, color = textSecondary)
                            }
                        }
                        Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)
                        Slider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
                        Slider(value = bri, onValueChange = { bri = it }, valueRange = 0.15f..1f)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onPickResult?.invoke(customCol)
                        activePicker = null
                    }) { Text("Apply Custom") }
                },
                dismissButton = {
                    TextButton(onClick = { activePicker = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun AppSelectorSection(
    title: String,
    allAppsLabel: String,
    allAppsSub: String,
    allApps: Boolean,
    selectedPackages: Set<String>,
    installedApps: List<Pair<String, String>>,
    priorityPackages: List<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onAllAppsToggle: (Boolean) -> Unit,
    onPackagesChange: (Set<String>) -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    accent: Color
) {
    val sortedFiltered = remember(installedApps, selectedPackages, searchQuery) {
        installedApps
            .filter { (pkg, label) ->
                searchQuery.isBlank() ||
                    label.contains(searchQuery, ignoreCase = true) ||
                    pkg.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareBy(
                    { if (selectedPackages.contains(it.first)) 0 else 1 },
                    { val idx = priorityPackages.indexOf(it.first); if (idx == -1) 999 else idx },
                    { it.second.lowercase() }
                )
            )
    }

    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
    ToggleRow(allAppsLabel, allAppsSub, allApps, textPrimary, textSecondary, onAllAppsToggle)

    Text(
        text = if (allApps) "Mode: All installed apps (${installedApps.size} available)"
        else "Mode: Custom (${selectedPackages.size} selected)",
        fontSize = 12.sp,
        color = accent,
        fontWeight = FontWeight.SemiBold
    )

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search installed apps...", fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )

    val displayList = if (showAll || searchQuery.isNotBlank()) sortedFiltered else sortedFiltered.take(8)
    displayList.forEach { (pkg, label) ->
        val checked = if (allApps) true else selectedPackages.contains(pkg)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    val base = if (allApps) selectedPackages else selectedPackages
                    val next = if (!allApps && checked) base - pkg else base + pkg
                    onPackagesChange(next)
                }
                .padding(vertical = 3.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                Text(pkg, fontSize = 11.sp, color = textSecondary, maxLines = 1)
            }
            Checkbox(
                checked = checked,
                onCheckedChange = { isChecked ->
                    val next = if (allApps) {
                        if (isChecked) selectedPackages + pkg else selectedPackages - pkg
                    } else {
                        if (isChecked) selectedPackages + pkg else selectedPackages - pkg
                    }
                    onPackagesChange(next)
                }
            )
        }
    }

    if (searchQuery.isBlank() && sortedFiltered.size > 8) {
        TextButton(
            onClick = onToggleShowAll,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (showAll) "Show Fewer Apps" else "Show All ${sortedFiltered.size} Installed Apps",
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GlassCard(dark: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val bgBrush = if (dark) {
        Brush.linearGradient(listOf(Color(0x99162036), Color(0x730F172A)))
    } else {
        Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x99F8FAFC)))
    }
    val borderBrush = if (dark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.35f)))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(bgBrush)
            .border(1.dp, borderBrush, RoundedCornerShape(26.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun GlassPillButton(
    label: String, icon: ImageVector, active: Boolean, dark: Boolean, accent: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val bg = when {
        active -> accent
        dark -> Color.White.copy(alpha = 0.11f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val fg = if (active) Color.White else if (dark) Color.White else Color(0xFF0F172A)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = if (dark) 0.16f else 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, dark: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = when {
            selected -> accent
            dark -> Color.White.copy(alpha = 0.08f)
            else -> Color.Black.copy(alpha = 0.05f)
        }, label = "chip"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else if (dark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
            maxLines = 1
        )
    }
}

@Composable
private fun ColorDot(label: String, colorInt: Int, textColor: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(2.dp)
    ) {
        Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(colorInt)).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, color = textColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ColorBadge(label: String, colorInt: Int, textColor: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(colorInt))
                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = textColor, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, primary: Color, secondary: Color, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = primary)
            Text(subtitle, fontSize = 12.sp, color = secondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DockItem(label: String, icon: ImageVector, selected: Boolean, accent: Color, inactive: Color, onClick: () -> Unit) {
    val bg = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent
    val tint = if (selected) accent else inactive
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 10.sp, color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun DashRgbLogo() {
    Canvas(modifier = Modifier.size(38.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.44f
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF00D4FF), Color(0xFFAF52DE), Color(0xFFFF3B30))
            ),
            radius = outerR,
            center = c,
            style = Stroke(width = 3.2.dp.toPx())
        )
        val rLens = size.minDimension * 0.16f
        val topC = Offset(c.x, c.y - rLens * 1.15f)
        val botC = Offset(c.x, c.y + rLens * 1.15f)
        drawCircle(Color(0xFF0A0E1A), rLens, topC)
        drawCircle(Color(0xFF00D4FF), rLens, topC, style = Stroke(1.8.dp.toPx()))
        drawCircle(Color(0xFF0A0E1A), rLens, botC)
        drawCircle(Color(0xFFB54CFF), rLens, botC, style = Stroke(1.8.dp.toPx()))
    }
}
