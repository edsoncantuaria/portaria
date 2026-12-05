package app.portaria.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import app.portaria.domain.ReadOutcome
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

fun formatTime(instant: Instant?): String {
    if (instant == null) return ""
    val fmt = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
    return fmt.format(instant)
}

fun formatTimeHm(instant: Instant?): String {
    if (instant == null) return ""
    val fmt = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    return fmt.format(instant)
}

fun vibrateForResult(context: Context, outcome: ReadOutcome) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    val effect = when (outcome) {
        ReadOutcome.VALID -> VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
        ReadOutcome.ALREADY_USED -> VibrationEffect.createWaveform(longArrayOf(0, 120, 80, 120), -1)
        ReadOutcome.INVALID -> VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE)
    }
    vibrator.vibrate(effect)
}
