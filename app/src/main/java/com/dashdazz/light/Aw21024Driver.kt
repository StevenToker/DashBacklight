package com.dashdazz.light

import android.graphics.Color
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object Aw21024Driver {
    private const val TAG = "Aw21024Driver"
    private const val LED_DIR = "/sys/class/leds/aw21024_led"
    private val regFile = File(LED_DIR, "reg")
    private val hwenFile = File(LED_DIR, "hwen")
    private val effectFile = File(LED_DIR, "effect")

    private var initialized = false

    fun canWriteDirectly(): Boolean = regFile.exists() && regFile.canWrite()

    @Synchronized
    private fun writeNode(file: File, value: String): Boolean {
        return try {
            FileOutputStream(file).use { it.write("$value\n".toByteArray()) }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing '$value' to ${file.path}: ${e.message}")
            false
        }
    }

    @Synchronized
    fun initDualRing(brightnessPct: Int = 100): Boolean {
        val br = ((brightnessPct.coerceIn(0, 100) * 255) / 100)
        val brHex = String.format("0x%02x", br)
        if (!writeNode(hwenFile, "1")) return false
        try { Thread.sleep(15) } catch (_: InterruptedException) {}
        writeNode(effectFile, "2")
        try { Thread.sleep(15) } catch (_: InterruptedException) {}
        writeNode(regFile, "0x00 0x11")
        writeNode(regFile, "0x6e 0xff")
        writeNode(regFile, "0x7a 0x01")
        writeNode(regFile, "0xa0 0x00")
        writeNode(regFile, "0xa1 0x00")
        writeNode(regFile, "0xab 0x00")
        writeNode(regFile, "0xac 0x10")
        for (ch in 0x01..0x18) {
            writeNode(regFile, String.format("0x%02x %s", ch, brHex))
        }
        initialized = true
        return true
    }

    @Synchronized
    fun setFourZones(t1: Int, t2: Int, b1: Int, b2: Int, brightnessPct: Int) {
        if (!initialized) initDualRing(brightnessPct)
        val scale = brightnessPct.coerceIn(0, 100) / 100f
        // 8 RGB LEDs across 0x4a..0x61: LED 0-1 = T1, LED 2-3 = T2, LED 4-5 = B1, LED 6-7 = B2
        val zones = intArrayOf(t1, t1, t2, t2, b1, b1, b2, b2)
        var reg = 0x4a
        for (c in zones) {
            val r = (Color.red(c) * scale).toInt().coerceIn(0, 255)
            val g = (Color.green(c) * scale).toInt().coerceIn(0, 255)
            val b = (Color.blue(c) * scale).toInt().coerceIn(0, 255)
            writeNode(regFile, String.format("0x%02x 0x%02x", reg++, r))
            writeNode(regFile, String.format("0x%02x 0x%02x", reg++, g))
            writeNode(regFile, String.format("0x%02x 0x%02x", reg++, b))
        }
        writeNode(regFile, "0x49 0x00")
    }

    @Synchronized
    fun turnOff() {
        writeNode(effectFile, "0")
        writeNode(regFile, "0xa1 0x00")
        writeNode(regFile, "0xab 0x00")
        initialized = false
    }
}
