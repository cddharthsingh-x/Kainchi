package app.kainchi

import android.app.Application
import android.content.Context
import android.net.Uri
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import app.kainchi.ui.ExportScreen
import app.kainchi.ui.Flight
import app.kainchi.ui.FlightLayer
import app.kainchi.ui.LocalFly
import app.kainchi.ui.PreviewScreen
import app.kainchi.ui.Toasts
import app.kainchi.ui.lively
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
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kainchi.data.Bucket
import app.kainchi.data.Exporter
import app.kainchi.data.ImageCache
import app.kainchi.data.ProjectMeta
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.model.Project
import app.kainchi.model.TEMPLATES
import app.kainchi.model.newProject
import app.kainchi.ui.ConfirmReq
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.runtime.collectAsState

/** Set when "Open Kainchi" is tapped after sharing photos, so the bucket is what the person sees. */
internal var openBucket = false

class PickReq(val target: String?)

class AppVM(app: Application) : AndroidViewModel(app), EditorHost {
    val store = Store(app)
    val exporter = Exporter(app, store)
    private val shared = Bucket.get(app)
    private val prefs = app.getSharedPreferences("kainchi", Context.MODE_PRIVATE)

    var editor by mutableStateOf<Editor?>(null); private set
    var projects by mutableStateOf<List<ProjectMeta>>(emptyList()); private set
    var dynamic by mutableStateOf(prefs.getBoolean("dynamic", false)); private set
    var pick by mutableStateOf<PickReq?>(null)
    var confirm by mutableStateOf<ConfirmReq?>(null)
    var preview by mutableStateOf(false)
    var export by mutableStateOf(false)
    var flight by mutableStateOf<Flight?>(null)
    var showBucket by mutableStateOf(false)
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
        if (flight != null) ed.veil = 0f // the tapped picture lands first
        editor = ed
        if (isNew) viewModelScope.launch { ed.saveNow() }
        return ed
    }
    fun openId(id: String) { viewModelScope.launch { store.load(id)?.let { open(it) } } }
    fun newFrom(format: String) = open(newProject(format), true)
    /** From the first screen: photos first. The new project gets a slide for each photo, as with the bucket. */
    fun newWithPhotos(format: String) { newFrom(format); fresh = true; pickPhotos(null) }
    private var fresh = false
    fun newFromTemplate(k: String) { val t = TEMPLATES.find { it.k == k } ?: return; val ed = newFrom("portrait"); ed.p.name = t.name; ed.setN(if (t.n > 0) t.n else 4); ed.applyTemplate2(t, quiet = true) }
    fun home() { val ed = editor ?: return; viewModelScope.launch { ed.saveNow(); editor = null; preview = false; export = false; refresh() } }
    fun delete(id: String) { viewModelScope.launch { store.delete(id); refresh() } }

    /** Imports picked photos into the open project, then places them. */
    fun onPicked(uris: List<Uri>, target: String?) {
        val ed = editor ?: return
        val first = fresh; fresh = false
        if (uris.isEmpty()) return
        if (first && target == null && ed.p.els.isEmpty() && ed.p.format != "post") ed.setN(uris.size.coerceIn(1, 20))
        toast(if (uris.size > 1) "Adding ${uris.size} photos" else "Adding photo")
        viewModelScope.launch { ed.bringIn(uris, target) { u, id -> store.importImage(ed.p, u, id) } }
    }

    /** Starts a post with photos from the bucket: one slide each, and the photos waiting in the tray. */
    fun postFromBucket(files: List<File>) {
        if (files.isEmpty() || editor != null) return
        val ed = newFrom("portrait")
        ed.setN(files.size.coerceIn(1, 20))
        useBucket(files)
    }

    override val bucket get() = shared.photos
    private var using = false
    override fun useBucket(files: List<File>) {
        val ed = editor ?: return
        if (using || files.isEmpty()) return
        using = true
        viewModelScope.launch {
            try {
                val ok = ed.bringIn(files, null) { f, id -> store.importFile(ed.p, f, id) }
                // the project has its own copies once it is saved, so only then do they leave the bucket
                ed.saveNow(); shared.remove(ok)
            } finally { using = false }
        }
    }
    fun removeFromBucket(files: List<File>) { viewModelScope.launch { shared.remove(files) } }

    override fun onCleared() { editor?.let { e -> kotlinx.coroutines.runBlocking { e.saveNow() } } }
}

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT); enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        setContent {
            KainchiTheme(vm.dynamic) {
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

                val ed = vm.editor; val homeState = rememberSaveableStateHolder()
                CompositionLocalProvider(LocalFly provides { vm.flight = it }) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                        AnimatedContent(ed, transitionSpec = {
                            when {
                                targetState == null -> (scaleIn(lively(), .965f) + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
                                vm.flight != null -> fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                                else -> (scaleIn(lively(), .965f) + fadeIn(tween(220))) togetherWith fadeOut(tween(140))
                            }
                        }, label = "screen") { cur ->
                            if (cur == null) homeState.SaveableStateProvider("home") {
                                HomeScreen(vm.projects, vm.dynamic, vm::changeDynamic, { vm.newFrom(it) }, vm::newFromTemplate, vm::openId, vm::delete,
                                    bucket = vm.bucket.collectAsState().value, onBucketPost = vm::postFromBucket, onBucketRemove = vm::removeFromBucket, onPhotos = vm::newWithPhotos,
                                    showBucket = vm.showBucket, onBucketShown = { vm.showBucket = false })
                            } else Box(Modifier.fillMaxSize()) {
                                EditorScreen(cur, onHome = vm::home, onPick = vm::pickPhotos,
                                    onPreview = { cur.select(null); vm.preview = true }, onExport = { cur.select(null); vm.export = true },
                                    confirm = vm.confirm, onConfirmDone = { vm.confirm = null })
                                AnimatedVisibility(vm.preview, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) { PreviewScreen(cur.p, vm.exporter, { vm.preview = false }) { vm.preview = false; vm.export = true } }
                                AnimatedVisibility(vm.export, enter = slideInVertically(lively()) { it / 8 } + fadeIn(tween(180)), exit = slideOutVertically(tween(200)) { it / 8 } + fadeOut(tween(180))) { ExportScreen(cur.p, vm.exporter, vm::toast) { vm.export = false } }
                            }
                        }
                        FlightLayer(vm.flight, ed) { vm.flight = null }
                        Toasts(vm.toasts)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (openBucket) { openBucket = false; if (vm.editor == null) vm.showBucket = true }
    }

    override fun onStop() { super.onStop(); vm.editor?.let { e -> vm.viewModelScope.launch { e.saveNow() } } }
}
