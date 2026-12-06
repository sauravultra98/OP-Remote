package com.opremote.tv.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class TvProfile(
    val displayName: String,
    val shortName: String,
    val address16: Int,
    val carrierHz: Int = 38000
) {
    ONEPLUS_Y1S("OnePlus Y1S (TCL/MStar)", "Y1S", 0x40BF),
    ONEPLUS_Y1S_SKYWORTH("OnePlus Y1S Alt (Skyworth)", "Y1S Alt", 0x0E0E),
    ONEPLUS_Y1_U1("OnePlus Y1 / U1 (NEC)", "Y1 / U1", 0x04FB),
    ONEPLUS_CHANGHONG("OnePlus / Changhong", "Changhong", 0x4040),
    ANDROID_TV_GENERIC("Android TV Universal", "Universal", 0x00FF)
}

enum class RemoteKey {
    POWER,
    SLEEP,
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
    KEYBOARD_ENTER,
    KEYBOARD_BACKSPACE,
    KEYBOARD_SPACE
}

class IrController(private val context: Context) {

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

    var activeProfile: TvProfile = TvProfile.ONEPLUS_Y1S

    fun sendKey(key: RemoteKey, profile: TvProfile = activeProfile): Boolean {
        triggerHaptic()
        val command = commandCodeFor(key, profile)
        return transmitNec(profile.address16, command, profile.carrierHz)
    }

    fun sendChar(ch: Char): Boolean {
        triggerHaptic()
        val command = when (ch.lowercaseChar()) {
            ' ' -> commandCodeFor(RemoteKey.KEYBOARD_SPACE, activeProfile)
            '\n' -> commandCodeFor(RemoteKey.KEYBOARD_ENTER, activeProfile)
            '\b' -> commandCodeFor(RemoteKey.KEYBOARD_BACKSPACE, activeProfile)
            else -> {
                val code = ch.code and 0xFF
                0x80 or (code and 0x7F)
            }
        }
        return transmitNec(activeProfile.address16, command, activeProfile.carrierHz)
    }

    private fun transmitNec(address16: Int, command8: Int, carrierHz: Int): Boolean {
        if (!hasIrBlaster) return false
        return try {
            val pattern = encodeNecPattern(address16, command8)
            irManager?.transmit(carrierHz, pattern)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Encodes a 32-bit NEC frame into microsecond mark/space intervals:
     * Leader (9000us mark, 4500us space)
     * + High address byte (sent first, LSB first within byte)
     * + Low address byte (sent second, LSB first within byte)
     * + Command byte (LSB first)
     * + Inverted command byte (LSB first)
     * + Stop pulse (560us mark)
     */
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

    private fun commandCodeFor(key: RemoteKey, profile: TvProfile): Int {
        return when (profile) {
            TvProfile.ONEPLUS_Y1S -> when (key) {
                RemoteKey.POWER -> 0x12
                RemoteKey.SLEEP -> 0x1B
                RemoteKey.MUTE -> 0x10
                RemoteKey.VOL_UP -> 0x1A
                RemoteKey.VOL_DOWN -> 0x1E
                RemoteKey.DPAD_UP -> 0x19
                RemoteKey.DPAD_DOWN -> 0x1D
                RemoteKey.DPAD_LEFT -> 0x42
                RemoteKey.DPAD_RIGHT -> 0x40
                RemoteKey.DPAD_OK -> 0x21
                RemoteKey.BACK -> 0x43
                RemoteKey.HOME -> 0x41
                RemoteKey.KEYBOARD_ENTER -> 0x21
                RemoteKey.KEYBOARD_BACKSPACE -> 0x43
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }

            TvProfile.ONEPLUS_Y1S_SKYWORTH -> when (key) {
                RemoteKey.POWER -> 0x0C
                RemoteKey.SLEEP -> 0x1F
                RemoteKey.MUTE -> 0x0D
                RemoteKey.VOL_UP -> 0x10
                RemoteKey.VOL_DOWN -> 0x11
                RemoteKey.DPAD_UP -> 0x42
                RemoteKey.DPAD_DOWN -> 0x43
                RemoteKey.DPAD_LEFT -> 0x44
                RemoteKey.DPAD_RIGHT -> 0x45
                RemoteKey.DPAD_OK -> 0x46
                RemoteKey.BACK -> 0x48
                RemoteKey.HOME -> 0x47
                RemoteKey.KEYBOARD_ENTER -> 0x46
                RemoteKey.KEYBOARD_BACKSPACE -> 0x48
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }

            TvProfile.ONEPLUS_Y1_U1 -> when (key) {
                RemoteKey.POWER -> 0x08
                RemoteKey.SLEEP -> 0x0E
                RemoteKey.MUTE -> 0x09
                RemoteKey.VOL_UP -> 0x02
                RemoteKey.VOL_DOWN -> 0x03
                RemoteKey.DPAD_UP -> 0x40
                RemoteKey.DPAD_DOWN -> 0x41
                RemoteKey.DPAD_LEFT -> 0x07
                RemoteKey.DPAD_RIGHT -> 0x06
                RemoteKey.DPAD_OK -> 0x44
                RemoteKey.BACK -> 0x28
                RemoteKey.HOME -> 0x7C
                RemoteKey.KEYBOARD_ENTER -> 0x44
                RemoteKey.KEYBOARD_BACKSPACE -> 0x28
                RemoteKey.KEYBOARD_SPACE -> 0x20
            }

            TvProfile.ONEPLUS_CHANGHONG -> when (key) {
                RemoteKey.POWER -> 0x0A
                RemoteKey.SLEEP -> 0x1C
                RemoteKey.MUTE -> 0x0E
                RemoteKey.VOL_UP -> 0x15
                RemoteKey.VOL_DOWN -> 0x16
                RemoteKey.DPAD_UP -> 0x01
                RemoteKey.DPAD_DOWN -> 0x02
                RemoteKey.DPAD_LEFT -> 0x03
                RemoteKey.DPAD_RIGHT -> 0x04
                RemoteKey.DPAD_OK -> 0x05
                RemoteKey.BACK -> 0x06
                RemoteKey.HOME -> 0x07
                RemoteKey.KEYBOARD_ENTER -> 0x05
                RemoteKey.KEYBOARD_BACKSPACE -> 0x06
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }

            TvProfile.ANDROID_TV_GENERIC -> when (key) {
                RemoteKey.POWER -> 0x0D
                RemoteKey.SLEEP -> 0x1F
                RemoteKey.MUTE -> 0x0E
                RemoteKey.VOL_UP -> 0x12
                RemoteKey.VOL_DOWN -> 0x13
                RemoteKey.DPAD_UP -> 0x14
                RemoteKey.DPAD_DOWN -> 0x15
                RemoteKey.DPAD_LEFT -> 0x16
                RemoteKey.DPAD_RIGHT -> 0x17
                RemoteKey.DPAD_OK -> 0x18
                RemoteKey.BACK -> 0x19
                RemoteKey.HOME -> 0x1A
                RemoteKey.KEYBOARD_ENTER -> 0x18
                RemoteKey.KEYBOARD_BACKSPACE -> 0x19
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }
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
