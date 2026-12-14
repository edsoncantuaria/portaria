package app.portaria.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import app.portaria.R
import app.portaria.domain.ReadOutcome
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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

/** GATE-A vira só a letra, para montar o nome via string resource. */
fun gateLetter(gateId: String): String = gateId.substringAfterLast("-").ifBlank { gateId }

@Composable
fun gateLabel(gateId: String): String =
    androidx.compose.ui.res.stringResource(R.string.gate_name, gateLetter(gateId))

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

/** Bipe por veredito: agudo (válido), duplo (já usado), grave (inválido). */
fun beepForResult(outcome: ReadOutcome) {
    val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
    when (outcome) {
        ReadOutcome.VALID -> tone.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
        ReadOutcome.ALREADY_USED -> {
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        }
        ReadOutcome.INVALID -> tone.startTone(ToneGenerator.TONE_PROP_NACK, 380)
    }
    // Libera depois do bipe mais longo sem bloquear a UI.
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 600)
}

/** Feedback completo do veredito, respeitando Ajustes. */
fun verdictFeedback(context: Context, outcome: ReadOutcome, sound: Boolean, vibration: Boolean) {
    if (vibration) vibrateForResult(context, outcome)
    if (sound) beepForResult(outcome)
}

/** true quando o sistema pede menos movimento (escala de animação zerada). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/** Rede disponível agora; a faixa zebrada aparece quando cai. */
@Composable
fun rememberOnline(): Boolean {
    val context = LocalContext.current
    var online by remember { mutableStateOf(isOnlineNow(context)) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true }
            override fun onLost(network: Network) { online = isOnlineNow(context) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        try {
            cm.registerNetworkCallback(NetworkRequest.Builder().build(), callback)
        } catch (_: Exception) {
            online = isOnlineNow(context)
        }
        onDispose {
            try { cm.unregisterNetworkCallback(callback) } catch (_: Exception) {}
        }
    }
    return online
}

private fun isOnlineNow(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}

/** Compartilha o CSV gerado (cache/exports via FileProvider). */
fun shareCsv(context: Context, fileName: String, content: String) {
    val dir = File(context.cacheDir, context.getString(R.string.csv_dir)).apply { mkdirs() }
    val file = File(dir, fileName)
    file.writeText(content)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = context.getString(R.string.csv_mime)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.csv_share_title))
    )
}

fun formatEventDate(instant: Instant, pattern: String): String {
    val fmt = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
        .withZone(ZoneId.systemDefault())
    return fmt.format(instant)
}
