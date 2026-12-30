package app.portaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

const val MOTION_MS = 180

/** true quando o movimento deve ser pulado (redução de movimento ou captura estática). */
@Composable
fun rememberStillMotion(): Boolean = rememberReducedMotion() || LocalInspectionMode.current

/** Entrada curta (alpha + translationY) repetida a cada nova [key]. */
@Composable
fun Modifier.enterTransition(key: Any?): Modifier {
    val still = rememberStillMotion()
    val progress = remember(key) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(MOTION_MS)) }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 8.dp.toPx()
    }
}
