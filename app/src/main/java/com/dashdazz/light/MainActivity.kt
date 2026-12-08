package com.dashdazz.light

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                background = Color(0xFFF4F5F7),
                surface = Color.White,
                primary = Color(0xFF007AFF)
            )) {
                BacklightApp(
                    initialConfig = BacklightPrefs.load(this),
                    onSave = { cfg ->
                        BacklightPrefs.save(this, cfg)
                        startForegroundService(Intent(this, BacklightService::class.java).apply {
                            action = BacklightService.ACTION_APPLY
                        })
                    },
                    onPreview = { active ->
                        startForegroundService(Intent(this, BacklightService::class.java).apply {
                            action = BacklightService.ACTION_PREVIEW
                            putExtra("active", active)
                        })
                    },
                    onPulse = {
                        startForegroundService(Intent(this, BacklightService::class.java).apply {
                            action = BacklightService.ACTION_PULSE
                        })
                    }
                )
            }
        }
    }
}

private val PRESET_COLORS = listOf(
    0xFF00C2FF.toInt(), 0xFF00D4FF.toInt(), 0xFF007AFF.toInt(), 0xFF7B2CFF.toInt(),
    0xFF9D34FF.toInt(), 0xFFFF2D55.toInt(), 0xFFFF3B30.toInt(), 0xFFFF9500.toInt(),
    0xFFFFCC00.toInt(), 0xFF34C759.toInt(), 0xFF00E5A0.toInt(), 0xFFFFFFFF.toInt()
)

@Composable
fun BacklightApp(
    initialConfig: BacklightConfig,
    onSave: (BacklightConfig) -> Unit,
    onPreview: (Boolean) -> Unit,
    onPulse: () -> Unit
) {
    var cfg by remember { mutableStateOf(initialConfig) }
    var tab by remember { mutableStateOf(0) }
    var livePreview by remember { mutableStateOf(false) }
    var pickingZone by remember { mutableStateOf<String?>(null) }

    fun update(newCfg: BacklightConfig) {
        cfg = newCfg
        onSave(newCfg)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F5F7))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = when (tab) { 0 -> "Backlight"; 1 -> "Triggers"; else -> "Settings" },
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF141414),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            when (tab) {
                0 -> {
                    // Top Hero Card (POCO X8 PRO · AW21024)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("POCO X8 PRO · AW21024", fontSize = 11.sp, color = Color(0xFF8E8E93), fontWeight = FontWeight.Medium)
                                    Text(
                                        if (cfg.mode == EffectMode.GRADIENT) "Dual-Color Gradient" else cfg.mode.label,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF141414)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (livePreview || cfg.alwaysOn) Color(0xFFE6F4EA) else Color(0xFFF0F1F3)
                                ) {
                                    Text(
                                        text = if (livePreview || cfg.alwaysOn) "● Active" else "● Standby",
                                        fontSize = 12.sp,
                                        color = if (livePreview || cfg.alwaysOn) Color(0xFF1E8E3E) else Color(0xFF6E6E73),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Dual Ring Camera Preview Banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(cfg.t1).copy(alpha = 0.28f),
                                                Color(0xFF101824),
                                                Color(cfg.b1).copy(alpha = 0.28f)
                                            )
                                        )
                                    )
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cy = size.height * 0.45f
                                    val r = 34.dp.toPx()
                                    val c1 = Offset(size.width * 0.28f, cy)
                                    val c2 = Offset(size.width * 0.72f, cy)
                                    // Top Ring glow + lens
                                    drawCircle(Color(cfg.t1).copy(alpha = 0.35f), r + 7.dp.toPx(), c1)
                                    drawCircle(Color(0xFF0A0C10), r, c1)
                                    drawCircle(Color(cfg.t1), r, c1, style = Stroke(4.5.dp.toPx()))
                                    drawCircle(Color(0xFF1E222A), r * 0.42f, c1)
                                    // Bottom Ring glow + lens
                                    drawCircle(Color(cfg.b1).copy(alpha = 0.35f), r + 7.dp.toPx(), c2)
                                    drawCircle(Color(0xFF0A0C10), r, c2)
                                    drawCircle(Color(cfg.b1), r, c2, style = Stroke(4.5.dp.toPx()))
                                    drawCircle(Color(0xFF1E222A), r * 0.42f, c2)
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    Text("TOP RING", fontSize = 11.sp, color = Color(0xFFD0D4DC), fontWeight = FontWeight.SemiBold)
                                    Text("BOTTOM RING", fontSize = 11.sp, color = Color(0xFFD0D4DC), fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // T1 T2 B1 B2 dots + brightness %
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ZoneDot("T1", cfg.t1) { pickingZone = "T1" }
                                    ZoneDot("T2", cfg.t2) { pickingZone = "T2" }
                                    ZoneDot("B1", cfg.b1) { pickingZone = "B1" }
                                    ZoneDot("B2", cfg.b2) { pickingZone = "B2" }
                                }
                                Text("${cfg.brightness}%", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF6E6E73))
                            }

                            Slider(
                                value = cfg.brightness.toFloat(),
                                onValueChange = { update(cfg.copy(brightness = it.toInt())) },
                                valueRange = 10f..100f
                            )

                            // Live Preview & Test Pulse Buttons
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        livePreview = !livePreview
                                        onPreview(livePreview)
                                    },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (livePreview) Color(0xFF007AFF) else Color(0xFFF2F3F5),
                                        contentColor = if (livePreview) Color.White else Color(0xFF1C1C1E)
                                    )
                                ) {
                                    Icon(if (livePreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (livePreview) "Stop Preview" else "Live Preview", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onPulse,
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFF2F3F5),
                                        contentColor = Color(0xFF1C1C1E)
                                    )
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Test Pulse", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Engine & Always-On Card
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ToggleRow(
                                title = "Backlight Engine",
                                subtitle = "Active for enabled triggers and ambient lighting",
                                checked = cfg.engineEnabled,
                                onCheckedChange = { update(cfg.copy(engineEnabled = it)) }
                            )
                            HorizontalDivider(color = Color(0xFFF0F1F3))
                            ToggleRow(
                                title = "Always-On Ambient",
                                subtitle = if (cfg.alwaysOn) "Rings stay lit continuously" else "Lights up only when triggers fire",
                                checked = cfg.alwaysOn,
                                onCheckedChange = { update(cfg.copy(alwaysOn = it)) }
                            )
                        }
                    }

                    // Effect Mode Grid
                    Text("Effect Mode", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E93), modifier = Modifier.padding(start = 6.dp))
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EffectMode.entries.chunked(3).forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { mode ->
                                        val selected = cfg.mode == mode
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) Color(0xFF007AFF) else Color(0xFFF2F3F5),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clickable { update(cfg.copy(mode = mode)) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    mode.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) Color.White else Color(0xFF1C1C1E)
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            Text(cfg.mode.desc, fontSize = 12.sp, color = Color(0xFF8E8E93), modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }

                1 -> {
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ToggleRow("Charging Light", "Glow rear rings while charger is connected", cfg.chargingTrigger) {
                                update(cfg.copy(chargingTrigger = it))
                            }
                            HorizontalDivider(color = Color(0xFFF0F1F3))
                            ToggleRow("Incoming Calls", "Pulse rear rings on incoming calls", cfg.callTrigger) {
                                update(cfg.copy(callTrigger = it))
                            }
                            HorizontalDivider(color = Color(0xFFF0F1F3))
                            ToggleRow("Notifications", "Flash rear rings on new notifications", cfg.notifTrigger) {
                                update(cfg.copy(notifTrigger = it))
                            }
                        }
                    }
                }

                2 -> {
                    val directOk = remember { Aw21024Driver.canWriteDirectly() }
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hardware Driver", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Controller: AW21024 Dual-Ring (I2C 8-0030)", fontSize = 13.sp, color = Color(0xFF6E6E73))
                            Text(
                                text = if (directOk) "Sysfs Access: Direct (Zero-Root OK)" else "Sysfs Access: Blocked (Check SELinux / 0666)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (directOk) Color(0xFF1E8E3E) else Color(0xFFD93025)
                            )
                        }
                    }
                }
            }
        }

        // Floating Bottom Navigation Pill (Backlight / Triggers / Settings)
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .shadow(10.dp, RoundedCornerShape(50))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTab("Backlight", Icons.Rounded.AutoAwesome, tab == 0) { tab = 0 }
                PillTab("Triggers", Icons.Rounded.Bolt, tab == 1) { tab = 1 }
                PillTab("Settings", Icons.Rounded.Settings, tab == 2) { tab = 2 }
            }
        }

        // Zone Color Picker Dialog
        pickingZone?.let { zone ->
            AlertDialog(
                onDismissRequest = { pickingZone = null },
                title = { Text("Pick $zone Color") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PRESET_COLORS.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { col ->
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(col))
                                            .border(1.dp, Color(0x33000000), CircleShape)
                                            .clickable {
                                                val updated = when (zone) {
                                                    "T1" -> cfg.copy(t1 = col)
                                                    "T2" -> cfg.copy(t2 = col)
                                                    "B1" -> cfg.copy(b1 = col)
                                                    else -> cfg.copy(b2 = col)
                                                }
                                                update(updated)
                                                pickingZone = null
                                            }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { pickingZone = null }) { Text("Close") } }
            )
        }
    }
}

@Composable
private fun ZoneDot(label: String, colorInt: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(2.dp)
    ) {
        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(colorInt)))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, color = Color(0xFF6E6E73), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF141414))
            Text(subtitle, fontSize = 12.sp, color = Color(0xFF8E8E93))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PillTab(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) Color(0xFF007AFF) else Color(0xFF6E6E73)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 11.sp, color = tint, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
