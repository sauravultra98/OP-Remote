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
    ONEPLUS_Y_U("OnePlus Y1 / U1 (NEC)", "Y1 / U1", 0x04FB),
    ONEPLUS_Q_SKYWORTH("OnePlus Q1 / Skyworth", "Q1 / Pro", 0x0E0E),
    ONEPLUS_Y1S_TCL("OnePlus Y1S / Edge", "Y1S / Edge", 0x40BF),
    ANDROID_TV_ALT("Android TV Universal", "Universal", 0x1818)
}

enum class RemoteKey {
    POWER,
    SLEEP,
    MUTE,
    VOL_UP,
    VOL_DOWN,
    CH_UP,
    CH_DOWN,
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    DPAD_OK,
    BACK,
    HOME,
    MENU,
    SOURCE,
    SETTINGS,
    PLAY_PAUSE,
    REWIND,
    FAST_FORWARD,
    STOP,
    NUM_0,
    NUM_1,
    NUM_2,
    NUM_3,
    NUM_4,
    NUM_5,
    NUM_6,
    NUM_7,
    NUM_8,
    NUM_9,
    RED,
    GREEN,
    YELLOW,
    BLUE,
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

    var activeProfile: TvProfile = TvProfile.ONEPLUS_Y_U

    fun sendKey(key: RemoteKey): Boolean {
        triggerHaptic()
        val command = commandCodeFor(key, activeProfile)
        return transmitNec(activeProfile.address16, command, activeProfile.carrierHz)
    }

    fun sendChar(ch: Char): Boolean {
        triggerHaptic()
        val command = when (ch.lowercaseChar()) {
            '0' -> commandCodeFor(RemoteKey.NUM_0, activeProfile)
            '1' -> commandCodeFor(RemoteKey.NUM_1, activeProfile)
            '2' -> commandCodeFor(RemoteKey.NUM_2, activeProfile)
            '3' -> commandCodeFor(RemoteKey.NUM_3, activeProfile)
            '4' -> commandCodeFor(RemoteKey.NUM_4, activeProfile)
            '5' -> commandCodeFor(RemoteKey.NUM_5, activeProfile)
            '6' -> commandCodeFor(RemoteKey.NUM_6, activeProfile)
            '7' -> commandCodeFor(RemoteKey.NUM_7, activeProfile)
            '8' -> commandCodeFor(RemoteKey.NUM_8, activeProfile)
            '9' -> commandCodeFor(RemoteKey.NUM_9, activeProfile)
            ' ' -> commandCodeFor(RemoteKey.KEYBOARD_SPACE, activeProfile)
            '\n' -> commandCodeFor(RemoteKey.KEYBOARD_ENTER, activeProfile)
            '\b' -> commandCodeFor(RemoteKey.KEYBOARD_BACKSPACE, activeProfile)
            else -> {
                // Map ASCII printable characters deterministically in extended NEC space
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
     * + 16-bit address (LSB first)
     * + 8-bit command (LSB first)
     * + 8-bit inverted command (LSB first)
     * + Stop pulse (560us mark)
     */
    private fun encodeNecPattern(address16: Int, command8: Int): IntArray {
        val pulses = ArrayList<Int>(68)
        pulses.add(9000)
        pulses.add(4500)

        val addrLow = address16 and 0xFF
        val addrHigh = (address16 shr 8) and 0xFF
        val cmd = command8 and 0xFF
        val cmdInv = cmd.inv() and 0xFF

        appendByteLsbFirst(pulses, addrLow)
        appendByteLsbFirst(pulses, addrHigh)
        appendByteLsbFirst(pulses, cmd)
        appendByteLsbFirst(pulses, cmdInv)

        // Trailing stop burst
        pulses.add(560)
        return pulses.toIntArray()
    }

    private fun appendByteLsbFirst(pulses: MutableList<Int>, value: Int) {
        for (bit in 0 until 8) {
            pulses.add(560) // mark
            if (((value shr bit) and 1) == 1) {
                pulses.add(1690) // logic '1' space
            } else {
                pulses.add(560) // logic '0' space
            }
        }
    }

    private fun commandCodeFor(key: RemoteKey, profile: TvProfile): Int {
        return when (profile) {
            TvProfile.ONEPLUS_Y_U -> when (key) {
                RemoteKey.POWER -> 0x08
                RemoteKey.SLEEP -> 0x0E
                RemoteKey.MUTE -> 0x09
                RemoteKey.VOL_UP -> 0x02
                RemoteKey.VOL_DOWN -> 0x03
                RemoteKey.CH_UP -> 0x00
                RemoteKey.CH_DOWN -> 0x01
                RemoteKey.DPAD_UP -> 0x40
                RemoteKey.DPAD_DOWN -> 0x41
                RemoteKey.DPAD_LEFT -> 0x07
                RemoteKey.DPAD_RIGHT -> 0x06
                RemoteKey.DPAD_OK -> 0x44
                RemoteKey.BACK -> 0x28
                RemoteKey.HOME -> 0x7C
                RemoteKey.MENU -> 0x43
                RemoteKey.SOURCE -> 0x0B
                RemoteKey.SETTINGS -> 0x45
                RemoteKey.PLAY_PAUSE -> 0xB0
                RemoteKey.REWIND -> 0x8F
                RemoteKey.FAST_FORWARD -> 0x8E
                RemoteKey.STOP -> 0xB1
                RemoteKey.NUM_0 -> 0x10
                RemoteKey.NUM_1 -> 0x11
                RemoteKey.NUM_2 -> 0x12
                RemoteKey.NUM_3 -> 0x13
                RemoteKey.NUM_4 -> 0x14
                RemoteKey.NUM_5 -> 0x15
                RemoteKey.NUM_6 -> 0x16
                RemoteKey.NUM_7 -> 0x17
                RemoteKey.NUM_8 -> 0x18
                RemoteKey.NUM_9 -> 0x19
                RemoteKey.RED -> 0x72
                RemoteKey.GREEN -> 0x71
                RemoteKey.YELLOW -> 0x63
                RemoteKey.BLUE -> 0x61
                RemoteKey.KEYBOARD_ENTER -> 0x44
                RemoteKey.KEYBOARD_BACKSPACE -> 0x28
                RemoteKey.KEYBOARD_SPACE -> 0x20
            }

            TvProfile.ONEPLUS_Q_SKYWORTH -> when (key) {
                RemoteKey.POWER -> 0x0C
                RemoteKey.SLEEP -> 0x1F
                RemoteKey.MUTE -> 0x0D
                RemoteKey.VOL_UP -> 0x10
                RemoteKey.VOL_DOWN -> 0x11
                RemoteKey.CH_UP -> 0x20
                RemoteKey.CH_DOWN -> 0x21
                RemoteKey.DPAD_UP -> 0x42
                RemoteKey.DPAD_DOWN -> 0x43
                RemoteKey.DPAD_LEFT -> 0x44
                RemoteKey.DPAD_RIGHT -> 0x45
                RemoteKey.DPAD_OK -> 0x46
                RemoteKey.BACK -> 0x48
                RemoteKey.HOME -> 0x47
                RemoteKey.MENU -> 0x49
                RemoteKey.SOURCE -> 0x38
                RemoteKey.SETTINGS -> 0x4A
                RemoteKey.PLAY_PAUSE -> 0x50
                RemoteKey.REWIND -> 0x51
                RemoteKey.FAST_FORWARD -> 0x52
                RemoteKey.STOP -> 0x53
                RemoteKey.NUM_0 -> 0x00
                RemoteKey.NUM_1 -> 0x01
                RemoteKey.NUM_2 -> 0x02
                RemoteKey.NUM_3 -> 0x03
                RemoteKey.NUM_4 -> 0x04
                RemoteKey.NUM_5 -> 0x05
                RemoteKey.NUM_6 -> 0x06
                RemoteKey.NUM_7 -> 0x07
                RemoteKey.NUM_8 -> 0x08
                RemoteKey.NUM_9 -> 0x09
                RemoteKey.RED -> 0x60
                RemoteKey.GREEN -> 0x61
                RemoteKey.YELLOW -> 0x62
                RemoteKey.BLUE -> 0x63
                RemoteKey.KEYBOARD_ENTER -> 0x46
                RemoteKey.KEYBOARD_BACKSPACE -> 0x48
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }

            TvProfile.ONEPLUS_Y1S_TCL -> when (key) {
                RemoteKey.POWER -> 0x12
                RemoteKey.SLEEP -> 0x1A
                RemoteKey.MUTE -> 0x10
                RemoteKey.VOL_UP -> 0x1A
                RemoteKey.VOL_DOWN -> 0x1E
                RemoteKey.CH_UP -> 0x1B
                RemoteKey.CH_DOWN -> 0x1F
                RemoteKey.DPAD_UP -> 0x19
                RemoteKey.DPAD_DOWN -> 0x1D
                RemoteKey.DPAD_LEFT -> 0x42
                RemoteKey.DPAD_RIGHT -> 0x40
                RemoteKey.DPAD_OK -> 0x21
                RemoteKey.BACK -> 0x43
                RemoteKey.HOME -> 0x41
                RemoteKey.MENU -> 0x17
                RemoteKey.SOURCE -> 0x14
                RemoteKey.SETTINGS -> 0x44
                RemoteKey.PLAY_PAUSE -> 0x48
                RemoteKey.REWIND -> 0x49
                RemoteKey.FAST_FORWARD -> 0x4A
                RemoteKey.STOP -> 0x4B
                RemoteKey.NUM_0 -> 0x00
                RemoteKey.NUM_1 -> 0x01
                RemoteKey.NUM_2 -> 0x02
                RemoteKey.NUM_3 -> 0x03
                RemoteKey.NUM_4 -> 0x04
                RemoteKey.NUM_5 -> 0x05
                RemoteKey.NUM_6 -> 0x06
                RemoteKey.NUM_7 -> 0x07
                RemoteKey.NUM_8 -> 0x08
                RemoteKey.NUM_9 -> 0x09
                RemoteKey.RED -> 0x50
                RemoteKey.GREEN -> 0x51
                RemoteKey.YELLOW -> 0x52
                RemoteKey.BLUE -> 0x53
                RemoteKey.KEYBOARD_ENTER -> 0x21
                RemoteKey.KEYBOARD_BACKSPACE -> 0x43
                RemoteKey.KEYBOARD_SPACE -> 0x29
            }

            TvProfile.ANDROID_TV_ALT -> when (key) {
                RemoteKey.POWER -> 0x0A
                RemoteKey.SLEEP -> 0x1C
                RemoteKey.MUTE -> 0x0E
                RemoteKey.VOL_UP -> 0x15
                RemoteKey.VOL_DOWN -> 0x16
                RemoteKey.CH_UP -> 0x17
                RemoteKey.CH_DOWN -> 0x18
                RemoteKey.DPAD_UP -> 0x01
                RemoteKey.DPAD_DOWN -> 0x02
                RemoteKey.DPAD_LEFT -> 0x03
                RemoteKey.DPAD_RIGHT -> 0x04
                RemoteKey.DPAD_OK -> 0x05
                RemoteKey.BACK -> 0x06
                RemoteKey.HOME -> 0x07
                RemoteKey.MENU -> 0x08
                RemoteKey.SOURCE -> 0x09
                RemoteKey.SETTINGS -> 0x0B
                RemoteKey.PLAY_PAUSE -> 0x20
                RemoteKey.REWIND -> 0x21
                RemoteKey.FAST_FORWARD -> 0x22
                RemoteKey.STOP -> 0x23
                RemoteKey.NUM_0 -> 0x30
                RemoteKey.NUM_1 -> 0x31
                RemoteKey.NUM_2 -> 0x32
                RemoteKey.NUM_3 -> 0x33
                RemoteKey.NUM_4 -> 0x34
                RemoteKey.NUM_5 -> 0x35
                RemoteKey.NUM_6 -> 0x36
                RemoteKey.NUM_7 -> 0x37
                RemoteKey.NUM_8 -> 0x38
                RemoteKey.NUM_9 -> 0x39
                RemoteKey.RED -> 0x40
                RemoteKey.GREEN -> 0x41
                RemoteKey.YELLOW -> 0x42
                RemoteKey.BLUE -> 0x43
                RemoteKey.KEYBOARD_ENTER -> 0x05
                RemoteKey.KEYBOARD_BACKSPACE -> 0x06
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
