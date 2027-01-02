package app.kainchi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/** Short messages, in a pill that drops in near the top, clear of the dock. A new one replaces the last. */
@Composable
fun BoxScope.Toasts(from: Flow<String>) {
    var msg by remember { mutableStateOf("") }; var on by remember { mutableStateOf(false) }
    LaunchedEffect(from) { from.collectLatest { on = false; if (it.isEmpty()) return@collectLatest; msg = it; delay(60); on = true; delay(2600); on = false } }
    AnimatedVisibility(on, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 72.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically(lively()) { -it } + scaleIn(lively(), .9f) + fadeIn(tween(140)), exit = slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160))) {
        Text(msg, Modifier.background(Ink, RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelLarge, color = OnInk, textAlign = TextAlign.Center)
    }
}
