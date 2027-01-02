package app.kainchi

import android.app.Application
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
import app.kainchi.ui.Tour
import app.kainchi.ui.Touring
import app.kainchi.ui.TourLayer
import app.kainchi.ui.TourView
import app.kainchi.ui.tourGate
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
import app.kainchi.data.Count
import app.kainchi.data.Exporter
import app.kainchi.data.ImageCache
import app.kainchi.data.ProjectMeta
import app.kainchi.data.Store
import app.kainchi.editor.Editor
import app.kainchi.editor.EditorHost
import app.kainchi.model.Project
import app.kainchi.model.TEMPLATES
import app.kainchi.model.Template
import app.kainchi.model.newProject
import app.kainchi.model.ownTemplate
import app.kainchi.ui.SaveTemplateSheet
import app.kainchi.ui.ConfirmReq
import app.kainchi.ui.EditorScreen
import app.kainchi.ui.HomeScreen
import app.kainchi.ui.KainchiTheme
import app.kainchi.ui.Look
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.delay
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

    var editor by mutableStateOf<Editor?>(null); private set
    var projects by mutableStateOf<List<ProjectMeta>>(emptyList()); private set
    var pick by mutableStateOf<PickReq?>(null)
    var confirm by mutableStateOf<ConfirmReq?>(null)
    var preview by mutableStateOf(false)
    var export by mutableStateOf(false)
    var flight by mutableStateOf<Flight?>(null)
    var showBucket by mutableStateOf(false)
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /** Learning the app by making a post. */
    val tour = Tour(this)
    /** What is on this phone has been read. */
    var loaded by mutableStateOf(false); private set
    /** Nothing has been made or collected here yet. */
    val untouched get() = projects.isEmpty() && mine.isEmpty() && bucket.value.isEmpty() && editor == null
    fun fillWithSamples(ed: Editor, done: () -> Unit) { viewModelScope.launch { try { ed.fillWithSamples { n, id -> store.importFile(ed.p, store.sample(n), id) } } finally { done() } } }

    fun refresh() { viewModelScope.launch { reload() } }
    private suspend fun reload() {
        val (own, posts) = store.list().partition { it.own }
        projects = posts; mine = own.mapNotNull { m -> store.load(m.id)?.let { p -> ownTemplate(p) { size -> store.draw(p, size) } } }
        loaded = true
    }
    override var mine by mutableStateOf<List<Template>>(emptyList()); private set
    /** The project being saved as a template, while its sheet is open. */
    var saving by mutableStateOf<Project?>(null)
    var showYours by mutableStateOf(false)
    override fun saveTemplate(p: Project) { saving = p }
    fun saveAsTemplate(id: String) { viewModelScope.launch { saving = store.load(id) } }
    fun saveTemplate(p: Project, name: String, keep: Set<String>) {
        viewModelScope.launch {
            val ed = editor
            try { ed?.saveNow(); store.saveTemplate(p, name, keep) } catch (e: java.io.IOException) { toast("There is no room to save this template"); return@launch }
            reload()
            if (ed != null && !p.own) toast("Saved in Templates, under Yours")
            else { showYours = true; editor = null; preview = false; toast("$name is ready to use") }
        }
    }
    /** A template that was never started is not kept. */
    private var blank: Editor? = null
    fun newTemplate(format: String) { blank = open(newProject(format).apply { own = true; name = "My template" }, true) }
    fun finish(ed: Editor) { ed.select(null); if (ed.p.own) saving = ed.p else export = true }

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
    fun newFromTemplate(k: String) {
        mine.find { it.k == k }?.let { t ->
            val own = t.own ?: return
            viewModelScope.launch {
                val p = newProject(own.format).apply { name = t.name }
                try { store.fill(p, own) } catch (e: java.io.IOException) { toast("There is no room to use this template"); flight = null; return@launch }
                open(p, true); if (p.els.any { it.t == "img" && it.src == null }) toast("Tap a photo to put yours in its place")
            }
            return
        }
        val t = TEMPLATES.find { it.k == k } ?: return; val ed = newFrom("portrait"); ed.p.name = t.name; ed.setN(if (t.n > 0) t.n else 4); ed.applyTemplate2(t, quiet = true)
    }
    fun home() { val ed = editor ?: return; viewModelScope.launch { ed.saveNow(); if (blank === ed && ed.p.els.isEmpty() && !ed.canUndo) store.delete(ed.p.id); blank = null; editor = null; preview = false; export = false; refresh() } }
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

    init { refresh() } // last, once every property above is ready

    override fun onCleared() { editor?.let { e -> kotlinx.coroutines.runBlocking { e.saveNow() } } }
}

class MainActivity : ComponentActivity() {
    private val vm: AppVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        dress()
        super.onCreate(savedInstanceState)
        setContent {
            LaunchedEffect(Look.paper) { dress() }
            KainchiTheme {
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
                    val view = remember { TourView() }
                    // once, for someone with nothing here yet, and only if they have not already begun on their own
                    LaunchedEffect(vm.loaded) { if (vm.loaded && !vm.tour.seen) { delay(900); if (vm.untouched && !vm.showBucket && !Touring.touched) vm.tour.greet() } }
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).tourGate(vm.tour, { view.lit }, { view.card })) {
                        AnimatedContent(ed, transitionSpec = {
                            when {
                                targetState == null -> (scaleIn(lively(), .965f) + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
                                vm.flight != null -> fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                                else -> (scaleIn(lively(), .965f) + fadeIn(tween(220))) togetherWith fadeOut(tween(140))
                            }
                        }, label = "screen") { cur ->
                            if (cur == null) homeState.SaveableStateProvider("home") {
                                HomeScreen(vm.projects, { vm.newFrom(it) }, vm::newFromTemplate, vm::openId, vm::delete,
                                    bucket = vm.bucket.collectAsState().value, onBucketPost = vm::postFromBucket, onBucketRemove = vm::removeFromBucket, onPhotos = vm::newWithPhotos,
                                    showBucket = vm.showBucket, onBucketShown = { vm.showBucket = false },
                                    mine = vm.mine, onNewTemplate = vm::newTemplate, onSaveAsTemplate = vm::saveAsTemplate, showYours = vm.showYours, onYoursShown = { vm.showYours = false },
                                    learn = vm.tour.note, teach = vm.loaded && !vm.tour.known && vm.projects.size + vm.mine.size < 2, onLearn = vm.tour::start)
                            } else Box(Modifier.fillMaxSize()) {
                                EditorScreen(cur, onHome = vm::home, onPick = vm::pickPhotos,
                                    onPreview = { cur.select(null); vm.preview = true }, onExport = { vm.finish(cur) },
                                    confirm = vm.confirm, onConfirmDone = { vm.confirm = null })
                                AnimatedVisibility(vm.preview, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) { PreviewScreen(cur.p, vm.exporter, { vm.preview = false }) { vm.preview = false; vm.finish(cur) } }
                                AnimatedVisibility(vm.export, enter = slideInVertically(lively()) { it / 8 } + fadeIn(tween(180)), exit = slideOutVertically(tween(200)) { it / 8 } + fadeOut(tween(180))) { ExportScreen(cur.p, vm.exporter, vm::toast) { vm.export = false } }
                            }
                        }
                        vm.saving?.let { p -> SaveTemplateSheet(p, { vm.store.assetFile(p, it) }, { vm.saving = null }) { name, keep -> vm.saveTemplate(p, name, keep) } }
                        FlightLayer(vm.flight, ed) { vm.flight = null }
                        TourLayer(vm.tour, view)
                        Toasts(vm.toasts)
                    }
                }
            }
        }
    }

    /** What the phone draws around the app, in the chosen colors: the bars, the window, and the screen shown the next time it starts. */
    private fun dress() {
        val p = Look.paper; val bars = if (p.light) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars); window.setBackgroundDrawable(p.bg.toArgb().toDrawable())
        if (Build.VERSION.SDK_INT >= 31) splashScreen.setSplashScreenTheme(p.splash)
    }

    override fun onStart() {
        super.onStart(); Count.opened(this)
        if (openBucket) { openBucket = false; if (vm.editor == null) vm.showBucket = true }
    }

    override fun onStop() { super.onStop(); vm.editor?.let { e -> vm.viewModelScope.launch { e.saveNow() } } }
}
