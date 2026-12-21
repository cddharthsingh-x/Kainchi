package app.kainchi

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kainchi.data.Exporter
import app.kainchi.data.ImageCache
import app.kainchi.data.Imported
import app.kainchi.data.ProjectMeta
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.model.Project
import app.kainchi.model.TEMPLATES
import app.kainchi.model.newProject
import app.kainchi.ui.ConfirmReq
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.ExportSheet
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import app.kainchi.ui.PreviewDialog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class PickReq(val target: String?)

class AppVM(app: Application) : AndroidViewModel(app), EditorHost {
    val store = Store(app)
    val exporter = Exporter(app, store)
    private val prefs = app.getSharedPreferences("kainchi", Context.MODE_PRIVATE)

    var editor by mutableStateOf<Editor?>(null); private set
    var projects by mutableStateOf<List<ProjectMeta>>(emptyList()); private set
    var dynamic by mutableStateOf(prefs.getBoolean("dynamic", true)); private set
    var pick by mutableStateOf<PickReq?>(null)
    var confirm by mutableStateOf<ConfirmReq?>(null)
    var preview by mutableStateOf(false)
    var export by mutableStateOf(false)
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 4)

    init { refresh() }

    fun refresh() { viewModelScope.launch { projects = store.list() } }
    fun changeDynamic(v: Boolean) { dynamic = v; prefs.edit().putBoolean("dynamic", v).apply() }

    override fun toast(msg: String) { toasts.tryEmit(msg) }
    override fun pickPhotos(target: String?) { pick = PickReq(target) }
    override fun confirm(title: String, body: String, yes: String, action: () -> Unit) { confirm = ConfirmReq(title, body, yes, action) }

    fun open(p: Project, isNew: Boolean = false): Editor {
        ImageCache.clear()
        val ed = Editor(p, store, viewModelScope, this)
        editor = ed
        if (isNew) viewModelScope.launch { ed.saveNow() }
        return ed
    }
    fun openId(id: String) { viewModelScope.launch { store.load(id)?.let { open(it) } } }
    fun newFrom(format: String) = open(newProject(format), true)
    fun newFromTemplate(k: String) { val ed = newFrom("portrait"); TEMPLATES.find { it.k == k }?.let { ed.applyTemplate2(it) } }
    fun home() { val ed = editor ?: return; viewModelScope.launch { ed.saveNow(); editor = null; preview = false; export = false; refresh() } }
    fun delete(id: String) { viewModelScope.launch { store.delete(id); refresh() } }

    /** Imports picked photos into the open project, then places them. */
    fun onPicked(uris: List<Uri>, target: String?) {
        val ed = editor ?: return
        if (uris.isEmpty()) return
        toast(if (uris.size > 1) "Adding ${uris.size} photos…" else "Adding photo…")
        viewModelScope.launch {
            val done = mutableListOf<Imported>()
            for (u in uris) store.importImage(ed.p, u)?.let { done += it } ?: toast("One photo could not be read")
            ed.onPhotos(done, target)
        }
    }

    /** Photos shared to Kainchi from the gallery start a new carousel. */
    fun onShared(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ed = editor ?: newFrom("portrait")
        if (ed.p.n < uris.size && ed.p.els.isEmpty()) ed.setN(minOf(20, uris.size))
        onPicked(uris, null)
    }

    override fun onCleared() { editor?.let { e -> kotlinx.coroutines.runBlocking { e.saveNow() } } }
}

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            KainchiTheme(vm.dynamic) {
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { vm.toasts.collect { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(it) } }

                var pickTarget by remember { mutableStateOf<String?>(null) }
                val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { vm.onPicked(it, pickTarget) }
                val one = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> u?.let { vm.onPicked(listOf(it), pickTarget) } }
                LaunchedEffect(vm.pick) {
                    val r = vm.pick ?: return@LaunchedEffect
                    vm.pick = null; pickTarget = r.target
                    val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    val single = r.target == "bg" || r.target == "pano" || r.target?.startsWith("replace:") == true
                    if (single) one.launch(req) else many.launch(req)
                }

                val ed = vm.editor
                AnimatedContent(ed, transitionSpec = {
                    // opening a project rises up from the list; going back settles the list into place
                    val opening = targetState != null
                    val sp = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = .86f, stiffness = 340f)
                    if (opening) (slideInVertically(sp) { it / 6 } + fadeIn(tween(240)) + scaleIn(initialScale = .94f)) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 1.03f))
                    else (fadeIn(tween(240)) + scaleIn(initialScale = 1.04f)) togetherWith (slideOutVertically(tween(220)) { it / 6 } + fadeOut(tween(180)))
                }, label = "screen") { cur ->
                    if (cur == null) HomeScreen(vm.projects, vm.dynamic, vm::changeDynamic, { vm.newFrom(it) }, vm::newFromTemplate, vm::openId, vm::delete, snack)
                    else Box(Modifier.fillMaxSize()) {
                        EditorScreen(cur, onHome = vm::home, onPick = vm::pickPhotos,
                            onPreview = { cur.select(null); vm.preview = true }, onExport = { cur.select(null); vm.export = true },
                            confirm = vm.confirm, onConfirmDone = { vm.confirm = null })
                        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 84.dp))
                        if (vm.preview) PreviewDialog(cur.p, vm.exporter, { vm.preview = false }) { vm.preview = false; vm.export = true }
                        if (vm.export) ExportSheet(cur.p, vm.exporter, vm::toast) { vm.export = false }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); handleShare(intent) }

    override fun onStop() { super.onStop(); vm.editor?.let { e -> vm.viewModelScope.launch { e.saveNow() } } }

    @Suppress("DEPRECATION")
    private fun handleShare(i: Intent?) {
        i ?: return
        val uris = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(androidx.core.content.IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> androidx.core.content.IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java) ?: emptyList()
            else -> emptyList()
        }
        vm.onShared(uris)
    }
}
