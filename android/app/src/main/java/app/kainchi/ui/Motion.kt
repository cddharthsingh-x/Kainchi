package app.kainchi.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/*
 * Everything that moves uses one of two springs, the same ones as the web app: k = 280, c = 24 for things that travel,
 * and k = 550, c = 30 for things under the finger. Android's "remove animations" setting turns them all off.
 */
fun <T> lively(threshold: T? = null): SpringSpec<T> = spring(dampingRatio = .717f, stiffness = 280f, visibilityThreshold = threshold)
fun <T> touch(): SpringSpec<T> = spring(dampingRatio = .64f, stiffness = 550f)

/** Gives a little under the finger. */
@Composable
fun Modifier.pressScale(source: InteractionSource, down: Float = .96f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) down else 1f, touch(), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

/** Arrives from a little below, each [index] slightly after the last. */
@Composable
fun Modifier.arrive(index: Int, key: Any? = Unit): Modifier {
    if (index > 8) return this
    val a = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { delay(index * 45L); a.animateTo(1f, lively()) }
    return this.graphicsLayer { translationY = (1 - a.value) * 26.dp.toPx(); alpha = (a.value * 1.6f).coerceIn(0f, 1f) }
}

/** Where [lively] is after [ms], for things drawn on the canvas. */
fun springAt(ms: Float): Float {
    val t = ms / 1000; val w = 16.733f; val z = .717f; val d = w * kotlin.math.sqrt(1 - z * z)
    return 1 - kotlin.math.exp(-z * w * t) * (kotlin.math.cos(d * t) + z * w / d * kotlin.math.sin(d * t))
}
