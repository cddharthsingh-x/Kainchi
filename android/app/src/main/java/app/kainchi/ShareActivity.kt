package app.kainchi

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.activity.SystemBarStyle
import app.kainchi.ui.lively
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kainchi.data.Bucket
import app.kainchi.data.BucketResult
import app.kainchi.ui.KainchiTheme
import app.kainchi.ui.SharedCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShareVM(app: Application) : AndroidViewModel(app) {
    val bucket = Bucket.get(app)
    var total by mutableIntStateOf(0); private set
    var read by mutableIntStateOf(0); private set
    var result by mutableStateOf<BucketResult?>(null); private set
    fun add(uris: List<Uri>) {
        if (total > 0) return
        total = uris.size
        viewModelScope.launch { result = bucket.add(uris) { read = it } }
    }
}

/**
 * Where photos shared from Google Photos or any gallery land. It is a small card over the other app: the photos
 * go into the bucket, the card closes by itself, and the person is back where they were browsing.
 */
class ShareActivity : ComponentActivity() {
    private val vm: ShareVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT); enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        val uris = sharedPhotos(intent)
        if (uris.isEmpty()) { finish(); return }
        vm.add(uris)
        val dynamic = getSharedPreferences("kainchi", Context.MODE_PRIVATE).getBoolean("dynamic", false)
        setContent {
            KainchiTheme(dynamic) {
                val photos by vm.bucket.photos.collectAsState()
                val result = vm.result
                var touched by remember { mutableStateOf(false) }
                // the photos can only be read while this card is open, so it stays until they are copied
                BackHandler(result == null) {}
                LaunchedEffect(result, touched) { if (result != null && !touched) { delay(if (result.failed > 0) 5000 else 2600); finish() } }
                val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                Box(Modifier.fillMaxSize().pointerInput(result != null) {
                    awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); if (result != null && e.changes.any { it.pressed && !it.previousPressed && !it.isConsumed }) finish() } }
                }) {
                    AnimatedVisibility(shown, Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), enter = slideInVertically(lively()) { it / 2 } + fadeIn()) {
                        Box(Modifier.pointerInput(Unit) {
                            // touching the card keeps it open; touches it does not use must not count as a tap outside
                            awaitPointerEventScope { while (true) { val e = awaitPointerEvent(); touched = true; e.changes.forEach { it.consume() } } }
                        }) {
                            SharedCard(vm.total, vm.read, result, photos, onBrowse = ::finish, onOpen = ::openApp)
                        }
                    }
                }
            }
        }
    }

    private fun openApp() {
        openBucket = true
        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
        finish()
    }
}

/** The pictures in a share from another app. */
internal fun sharedPhotos(i: Intent): List<Uri> = when (i.action) {
    Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
    Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty().filterNotNull()
    else -> emptyList()
}.filter { it.scheme == "content" }
