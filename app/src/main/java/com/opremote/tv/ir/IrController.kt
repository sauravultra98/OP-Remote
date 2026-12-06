package com.opremote.tv.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.opremote.tv.util.AppLogger

enum class RemoteKey {
    POWER,
    MUTE,
    VOL_UP,
    VOL_DOWN,
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    DPAD_OK,
    BACK,
    HOME,
    SETTINGS,
    SEARCH,
    KEYBOARD_ENTER,
    KEYBOARD_BACKSPACE,
    KEYBOARD_SPACE
}

class IrController(context: Context) {

    private companion object {
        const val ONEPLUS_Y1S_ADDR = 0x40BF
        const val CARRIER_HZ = 38000
    }

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val hasIrBlaster: Boolean
        get() = try {
            irManager?.hasIrEmitter() == true
        } catch (_: Exception) {
            false
        }

    fun sendKey(key: RemoteKey): Boolean {
        triggerHaptic()
        val command = commandCodeFor(key)
        return transmitNec(ONEPLUS_Y1S_ADDR, command)
    }

    fun sendChar(ch: Char): Boolean {
        triggerHaptic()
        val command = when (ch.lowercaseChar()) {
            ' ' -> commandCodeFor(RemoteKey.KEYBOARD_SPACE)
            '\n' -> commandCodeFor(RemoteKey.KEYBOARD_ENTER)
            '\b' -> commandCodeFor(RemoteKey.KEYBOARD_BACKSPACE)
            else -> {
                val code = ch.code and 0xFF
                0x80 or (code and 0x7F)
            }
        }
        return transmitNec(ONEPLUS_Y1S_ADDR, command)
    }

    private fun transmitNec(address16: Int, command8: Int): Boolean {
        if (!hasIrBlaster) {
            AppLogger.log("IR", "No IR blaster hardware; skipped cmd=0x${command8.toString(16)}")
            return false
        }
        return try {
            val pattern = encodeNecPattern(address16, command8)
            irManager?.transmit(CARRIER_HZ, pattern)
            AppLogger.log("IR", "Sent NEC 0x${address16.toString(16)} cmd=0x${command8.toString(16)}")
            true
        } catch (e: Exception) {
            AppLogger.log("IR", "Transmit failed: ${e.message}")
            false
        }
    }

    private fun encodeNecPattern(address16: Int, command8: Int): IntArray {
        val pulses = ArrayList<Int>(68)
        pulses.add(9000)
        pulses.add(4500)

        val addrFirstByte = (address16 shr 8) and 0xFF
        val addrSecondByte = address16 and 0xFF
        val cmd = command8 and 0xFF
        val cmdInv = cmd.inv() and 0xFF

        appendByteLsbFirst(pulses, addrFirstByte)
        appendByteLsbFirst(pulses, addrSecondByte)
        appendByteLsbFirst(pulses, cmd)
        appendByteLsbFirst(pulses, cmdInv)

        pulses.add(560)
        return pulses.toIntArray()
    }

    private fun appendByteLsbFirst(pulses: MutableList<Int>, value: Int) {
        for (bit in 0 until 8) {
            pulses.add(560)
            if (((value shr bit) and 1) == 1) {
                pulses.add(1690)
            } else {
                pulses.add(560)
            }
        }
    }

    private fun commandCodeFor(key: RemoteKey): Int {
        return when (key) {
            RemoteKey.POWER -> 0x12
            RemoteKey.MUTE -> 0x15
            RemoteKey.VOL_UP -> 0x1A
            RemoteKey.VOL_DOWN -> 0x1E
            RemoteKey.DPAD_UP -> 0x19
            RemoteKey.DPAD_DOWN -> 0x1D
            RemoteKey.DPAD_LEFT -> 0x42
            RemoteKey.DPAD_RIGHT -> 0x40
            RemoteKey.DPAD_OK -> 0x21
            RemoteKey.BACK -> 0x43
            RemoteKey.HOME -> 0x41
            RemoteKey.SETTINGS -> 0x45
            RemoteKey.SEARCH -> 0x0F
            RemoteKey.KEYBOARD_ENTER -> 0x21
            RemoteKey.KEYBOARD_BACKSPACE -> 0x43
            RemoteKey.KEYBOARD_SPACE -> 0x29
        }
    }

    fun triggerStepHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(14, 150)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(14)
            }
        } catch (_: Exception) {
            // Ignore if vibration is unavailable
        }
    }

    private fun triggerHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(22, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(22)
            }
        } catch (_: Exception) {
            // Ignore if vibration is unavailable
        }
    }
}
