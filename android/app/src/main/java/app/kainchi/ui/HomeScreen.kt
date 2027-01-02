package app.kainchi.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kainchi.data.Count
import app.kainchi.data.ProjectMeta
import app.kainchi.data.decodeFile
import app.kainchi.model.CATS
import app.kainchi.model.FEATURED
import app.kainchi.model.FORMATS
import app.kainchi.model.TEMPLATES
import app.kainchi.model.Template
import app.kainchi.render.Samples
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The mark: one strip, cut in two. */
@Composable
fun BrandMark(size: Dp = 28.dp) {
    val fill = MaterialTheme.colorScheme.primary; val on = MaterialTheme.colorScheme.onPrimary
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        fun poly(vararg p: Float) = Path().apply { moveTo(p[0] * u, p[1] * u); for (i in 2 until p.size step 2) lineTo(p[i] * u, p[i + 1] * u); close() }
        drawRoundRect(fill, cornerRadius = CornerRadius(6 * u))
        drawPath(poly(4.5f, 6.5f, 13f, 6.5f, 10f, 15.5f, 4.5f, 15.5f), on)
        drawPath(poly(14.6f, 8.5f, 19.5f, 8.5f, 19.5f, 17.5f, 11.6f, 17.5f), on)
    }
}

private enum class Page(val label: String, val menu: String, val icon: ImageVector) { HOME("Home", "Home", Ic.home), TEMPLATES("Templates", "Templates", Ic.tpl), TRIPS("Projects", "Your projects", Ic.proj) }

/** The designs shown first, then the wall with all of them. */
private val SHOWN = FEATURED.map { k -> TEMPLATES.first { it.k == k } }
private val WALL = SHOWN + (TEMPLATES - SHOWN.toSet())

@Composable
fun HomeScreen(
    projects: List<ProjectMeta>,
    onNew: (String) -> Unit, onTemplate: (String) -> Unit, onOpen: (String) -> Unit, onDelete: (String) -> Unit,
    bucket: List<File> = emptyList(), onBucketPost: (List<File>) -> Unit = {}, onBucketRemove: (List<File>) -> Unit = {},
    onPhotos: (String) -> Unit = {}, showBucket: Boolean = false, onBucketShown: () -> Unit = {},
    mine: List<Template> = emptyList(), onNewTemplate: (String) -> Unit = {}, onSaveAsTemplate: (String) -> Unit = {}, showYours: Boolean = false, onYoursShown: () -> Unit = {},
    learn: String = "Seven moves", teach: Boolean = false, onLearn: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme; val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var newPost by rememberSaveable { mutableStateOf(false) }
    var bucketOpen by rememberSaveable { mutableStateOf(false) }
    var look by rememberSaveable { mutableStateOf<String?>(null) }
    var newTpl by rememberSaveable { mutableStateOf(false) }
    var cat by rememberSaveable { mutableStateOf("all") }
    var askTpl by remember { mutableStateOf<String?>(null) }
    var credits by rememberSaveable { mutableStateOf(false) }
    var privacy by rememberSaveable { mutableStateOf(false) }
    var looks by rememberSaveable { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(showBucket) { if (showBucket) { bucketOpen = true; onBucketShown() } }

    LaunchedEffect(showYours) { if (showYours) { cat = "yours"; page = Page.TEMPLATES; look = null; onYoursShown() } }

    val homeScroll = rememberScrollState(); val wall = rememberLazyStaggeredGridState(); val trips = rememberLazyListState()
    val flow = rememberPagerState(if (LocalConfiguration.current.screenWidthDp >= 700) 1 else 0) { SHOWN.size }
    fun go(to: Page) { scope.launch { when (to) { Page.HOME -> homeScroll.animateScrollTo(0); Page.TEMPLATES -> wall.animateScrollToItem(0); Page.TRIPS -> trips.animateScrollToItem(0) } }; page = to }
    fun learnIt() { menu = false; go(Page.HOME); scope.launch { delay(260); onLearn() } }

    BackHandler(page != Page.HOME) { page = Page.HOME }
    BackHandler(menu) { menu = false }

    val lean by animateFloatAsState(if (menu) 1f else 0f, lively(), label = "lean")
    BoxWithConstraints(Modifier.fillMaxSize().background(lerp(cs.surface, cs.surfaceContainerHighest, lean.coerceIn(0f, 1f)))) {
        val wide = maxWidth >= 700.dp; val pad = if (wide) 40.dp else 22.dp; val screenH = maxHeight
        if (lean > .01f || menu) TiltMenu(bucket.size, learn, { menu = false; go(it) }, ::learnIt, { menu = false; bucketOpen = true }, { menu = false; looks = true }, { menu = false; credits = true }, { menu = false; privacy = true })
        // the app leans aside to show the menu behind it
        Box(Modifier.fillMaxSize().graphicsLayer {
            translationX = lean * (if (wide) 330.dp.toPx() else size.width * .7f); val k = 1 - lean * (if (wide) .12f else .18f); scaleX = k; scaleY = k; rotationZ = -lean * (if (wide) 2f else 3f)
            shape = RoundedCornerShape(34.dp * lean.coerceIn(0f, 1f)); clip = lean > 0f; shadowElevation = lean.coerceIn(0f, 1f) * 24.dp.toPx(); spotShadowColor = Shade; ambientShadowColor = Shade
        }.background(cs.surface)) {
            AnimatedContent(page, Modifier.fillMaxSize(), transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(lively()) { (it * .22f * dir).toInt() } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(260)) { (-it * .18f * dir).toInt() } + fadeOut(tween(200)))
            }, label = "page") { p ->
                val bar = @Composable { TopBar(pad) { menu = true } }
                when (p) {
                    Page.HOME -> HomePage(projects, bucket, homeScroll, flow, pad, screenH, wide, bar, { newPost = true }, { bucketOpen = true }, { go(Page.TRIPS) }, { look = it }, onOpen, teach, ::learnIt)
                    Page.TEMPLATES -> WallPage(wall, mine, cat, { cat = it }, pad, bar, { newTpl = true }) { look = it }
                    Page.TRIPS -> TripsPage(projects, trips, pad, wide, bar, onOpen, { askDelete = it }, onSaveAsTemplate) { newPost = true }
                }
            }
            // status bar scrim
            Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(.6f to cs.surface.copy(alpha = .94f), 1f to cs.surface.copy(alpha = 0f))).statusBarsPadding().height(10.dp))
            FloatingNav(page, ::go, { newPost = true }, Modifier.align(Alignment.BottomCenter))
            if (menu) Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { menu = false }.semantics { contentDescription = "Close menu" })
        }
    }

    TemplateLook(look?.let { k -> (mine + TEMPLATES).find { it.k == k } }, onBack = { look = null }, onEdit = { look = null; it.own?.let { p -> onOpen(p.id) } }, onDelete = { askTpl = it.own?.id }) { look = null; onTemplate(it.k) }
    if (newPost) NewPostSheet({ newPost = false }, onNew, onPhotos)
    if (bucketOpen) BucketSheet(bucket, { bucketOpen = false }, onBucketPost, onBucketRemove)
    if (newTpl) NewTemplateSheet({ newTpl = false }, onNewTemplate)
    askTpl?.let { id -> AskSheet("Delete this template?", "It will be removed from this device. Posts you made with it stay.", "Delete", "Keep it", { askTpl = null }) { look = null; onDelete(id) } }
    if (looks) AppearanceSheet { looks = false }
    if (credits) BottomSheet({ credits = false }) { close ->
        Text("Photo credits", style = MaterialTheme.typography.headlineMedium)
        Text(Samples.CREDIT, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        Button({ close {} }, Modifier.align(Alignment.End), big = true) { Text("Close") }
    }
    if (privacy) BottomSheet({ privacy = false }) { close ->
        Text("Privacy", style = MaterialTheme.typography.headlineMedium)
        Text("Your photos and projects stay on this phone.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        Text("Kainchi counts how many people open it and save a post. It sends no name, no photo and no ID. GoatCounter keeps the count, along with the country and the Android version.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        Button({ close {} }, Modifier.align(Alignment.End), big = true) { Text("Close") }
    }
    askDelete?.let { id -> AskSheet("Delete this project?", "It will be removed from this device. This can't be undone.", "Delete", "Keep it", { askDelete = null }) { onDelete(id) } }
}

@Composable
private fun TopBar(pad: Dp, onMenu: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = pad, end = 14.dp, top = 8.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Kainchi", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        RoundButton(Ic.menu, "Menu", onClick = onMenu)
    }
}

/* ---------------- Home ---------------- */

@Composable
private fun HomePage(
    projects: List<ProjectMeta>, bucket: List<File>, scroll: ScrollState, flow: PagerState, pad: Dp, screenH: Dp, wide: Boolean, bar: @Composable () -> Unit,
    onPost: () -> Unit, onBucket: () -> Unit, onTrips: () -> Unit, onTemplate: (String) -> Unit, onOpen: (String) -> Unit, teach: Boolean, onLearn: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().testTag("home").verticalScroll(scroll).navigationBarsPadding().padding(bottom = 110.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        bar()
        Showcase(flow, screenH * .46f, onTemplate)
        SwapTitle(SHOWN[flow.currentPage].name, Modifier.padding(top = 20.dp))
        Text("Swipe for more, tap to preview", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
        Button(onPost, big = true) { Icon(Ic.plus, null, Modifier.size(22.dp)); Spacer(Modifier.width(10.dp)); Text("Choose photos") }
        AnimatedVisibility(bucket.isNotEmpty(), enter = scaleIn(lively(), .8f) + fadeIn() + expandVertically(lively()), exit = fadeOut() + shrinkVertically()) { BucketPill(bucket, onBucket) }
        if (teach) TourPill(onLearn)
        if (projects.isNotEmpty()) {
            SectionHead("Your projects", pad, "See all", onTrips)
            LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = pad), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(projects.take(5), key = { it.id }) { p -> TripTile(p, wide, Modifier.animateItem()) { onOpen(p.id) } }
            }
        } else {
            SectionHead("One long picture, cut into slides", pad)
            LongPicture(pad, if (wide) 300.dp else 230.dp)
            Text("Choose your photos and arrange them on one strip. Kainchi cuts it where Instagram swipes.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start).padding(horizontal = pad).padding(top = 14.dp).widthIn(max = 520.dp))
        }
    }
}

/** The designs as cards in a row. The ones at the sides step back, and each long picture slides along as its card passes. */
@Composable
private fun Showcase(flow: PagerState, h: Dp, onTemplate: (String) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val cw = minOf(maxWidth * .74f, h * 1.02f, 520.dp)
    HorizontalPager(flow, Modifier.spot("flow").fillMaxWidth().padding(top = 6.dp).semantics { contentDescription = "Designs to start from" }, contentPadding = PaddingValues(horizontal = (maxWidth - cw) / 2), pageSize = PageSize.Fixed(cw), beyondViewportPageCount = 1,
        flingBehavior = PagerDefaults.flingBehavior(flow, snapAnimationSpec = lively())) { i ->
        val t = SHOWN[i]; val bmp = design(t); val src = remember { MutableInteractionSource() }
        fun off() = i - flow.currentPage - flow.currentPageOffsetFraction
        fun shift() = (-off()).coerceIn(0f, 1f) * .5f
        Box(Modifier.graphicsLayer { val d = off(); val k = 1 - minOf(1f, abs(d)) * .13f; translationX = -d * .05f * size.width; scaleX = k; scaleY = k }
            .pressScale(src, .98f).fillMaxWidth().height(h).spot("card$i").clip(RoundedCornerShape(26.dp)).background(hexColor(t.bg.c[0]))
            .clickable(src, null, role = Role.Button) { onTemplate(t.k) }.semantics { contentDescription = "Preview ${t.name}" }) {
            Picture(bmp) { shift() }
        }
    }
}

/** A name that changes with a small lift out of a blur. */
@Composable
private fun SwapTitle(text: String, modifier: Modifier) {
    val a = remember { Animatable(1f) }; var first by remember { mutableStateOf(true) }
    LaunchedEffect(text) { if (first) first = false else { a.snapTo(0f); a.animateTo(1f, lively()) } }
    Text(text, style = MaterialTheme.typography.displayMedium, maxLines = 1, softWrap = false, modifier = modifier.graphicsLayer {
        val v = a.value; translationY = (1 - v) * 16.dp.toPx(); alpha = (v * 2).coerceIn(0f, 1f)
        renderEffect = if (Build.VERSION.SDK_INT >= 31 && v < .98f) BlurEffect((1 - v) * 4.dp.toPx() + .1f, (1 - v) * 4.dp.toPx() + .1f) else null
    })
}

@Composable
private fun SectionHead(title: String, pad: Dp, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = pad, end = pad, top = 34.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).alignByBaseline())
        action?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.alignByBaseline().clip(Pill).clickable(onClick = onAction).padding(vertical = 12.dp)) }
    }
}

/** The whole idea in one picture: a strip of photos, with the cuts marked. */
@Composable
private fun LongPicture(pad: Dp, h: Dp) {
    val strip by produceState<Bitmap?>(null) { value = withContext(Dispatchers.Default) { Samples.stripBitmap(700) } }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = pad).semantics { contentDescription = "Photos laid side by side on one strip, cut into four slides" }) {
        Canvas(Modifier.size(h * 3.2f, h).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)) {
            strip?.let { strip(it, 0f) }
            for (i in 1..3) drawLine(Color(0xF2FFFAF8), Offset(size.width * i / 4, 0f), Offset(size.width * i / 4, size.height), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        }
    }
}

@Composable
private fun TripTile(p: ProjectMeta, wide: Boolean, modifier: Modifier, onOpen: () -> Unit) {
    val bmp = cover(p); val pad = remember { Pad() }; val fly = LocalFly.current; val r = with(LocalDensity.current) { 14.dp.toPx() }; val src = remember { MutableInteractionSource() }; val drift = drift(36_000)
    Column(modifier.width(if (wide) 290.dp else 216.dp).pressScale(src).clickable(src, null) { pad.flight(bmp, drift.value, r)?.let(fly); onOpen() }) {
        Box(Modifier.fillMaxWidth().height(if (wide) 230.dp else 180.dp).onGloballyPositioned { pad.at = it }.clip(ThumbShape).background(MaterialTheme.colorScheme.surfaceContainer)) { Picture(bmp) { drift.value } }
        Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
        Text(meta(p), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/* ---------------- Templates ---------------- */

@Composable
private fun WallPage(state: LazyStaggeredGridState, mine: List<Template>, cat: String, onCat: (String) -> Unit, pad: Dp, bar: @Composable () -> Unit, onCreate: () -> Unit, onTemplate: (String) -> Unit) {
    val list = remember(cat, mine) { (mine + WALL).filter { cat == "all" || it.cat == cat } }
    LazyVerticalStaggeredGrid(StaggeredGridCells.Adaptive(168.dp), Modifier.fillMaxSize().testTag("templates"), state, contentPadding = PaddingValues(start = pad - 7.dp, end = pad - 7.dp, bottom = 130.dp)) {
        item(span = StaggeredGridItemSpan.FullLine) {
            Column(Modifier.bleed(pad - 7.dp)) {
                bar()
                Row(Modifier.padding(start = pad, end = pad, top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Templates", style = MaterialTheme.typography.displayLarge, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
                    Button(onCreate, Modifier.height(46.dp).semantics { contentDescription = "Create a template" }) { Icon(Ic.plus, null, Modifier.size(20.dp)); Spacer(Modifier.width(7.dp)); Text("Create") }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = pad), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 18.dp)) {
                    items(CATS) { (k, l) -> Chip(l, cat == k, MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurface) { onCat(k) } }
                }
            }
        }
        if (list.isEmpty()) item(span = StaggeredGridItemSpan.FullLine) {
            Column(Modifier.padding(horizontal = 7.dp, vertical = 10.dp)) {
                Text(NO_TEMPLATES, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 20.dp))
                Button(onCreate, big = true) { Icon(Ic.plus, null, Modifier.size(22.dp)); Spacer(Modifier.width(10.dp)); Text("Create a template") }
            }
        }
        itemsIndexed(list, key = { _, t -> cat + t.k }) { i, t -> WallTile(t, listOf(1.32f, .98f, 1.15f)[i % 3], Modifier.padding(horizontal = 7.dp).padding(bottom = 18.dp).arrive(i, cat)) { onTemplate(t.k) } }
    }
}

@Composable
private fun WallTile(t: Template, tall: Float, modifier: Modifier, onOpen: () -> Unit) {
    val bmp = design(t); val src = remember { MutableInteractionSource() }; val drift = drift(48_000)
    Column(modifier.pressScale(src).clickable(src, null, role = Role.Button, onClick = onOpen)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1 / tall).clip(ThumbShape).background(hexColor(t.bg.c[0]))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .06f), ThumbShape)) { Picture(bmp) { drift.value } }
        Text(t.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
    }
}

/** Reaches [by] past the edges it was given, so a row can scroll off the side of the screen. */
private fun Modifier.bleed(by: Dp) = layout { m, c ->
    val e = by.roundToPx(); val p = m.measure(c.copy(minWidth = c.maxWidth + e * 2, maxWidth = c.maxWidth + e * 2))
    layout(c.maxWidth, p.height) { p.place(-e, 0) }
}

/* ---------------- Your projects ---------------- */

@Composable
private fun TripsPage(projects: List<ProjectMeta>, state: LazyListState, pad: Dp, wide: Boolean, bar: @Composable () -> Unit, onOpen: (String) -> Unit, onDelete: (String) -> Unit, onTemplate: (String) -> Unit, onPost: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize().testTag("trips"), state, contentPadding = PaddingValues(bottom = 130.dp)) {
        item(key = "top") { bar(); Text("Your projects", style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(start = pad, top = 4.dp, bottom = 16.dp)) }
        if (projects.isEmpty()) item(key = "none") {
            Column(Modifier.padding(horizontal = pad)) {
                Text("Nothing here yet. Your posts are kept here, each at its full length.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 20.dp))
                Button(onPost, big = true) { Text("Choose photos") }
            }
        }
        itemsIndexed(projects, key = { _, p -> p.id }) { i, p ->
            val bmp = cover(p); val from = remember { Pad() }; val fly = LocalFly.current; val r = with(LocalDensity.current) { 14.dp.toPx() }; val src = remember { MutableInteractionSource() }
            val h = if (wide) 260.dp else 196.dp; val f = FORMATS[p.format] ?: FORMATS.getValue("portrait")
            Column(Modifier.animateItem().arrive(i).padding(bottom = 26.dp)) {
                Row(Modifier.padding(start = pad, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(p.name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).alignByBaseline())
                        Text(meta(p), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, modifier = Modifier.alignByBaseline())
                    }
                    RoundButton(Ic.tplplus, "Save ${p.name} as a template", tint = cs.onSurfaceVariant) { onTemplate(p.id) }
                    RoundButton(Ic.trash, "Delete ${p.name}", tint = cs.onSurfaceVariant) { onDelete(p.id) }
                }
                // the whole strip, to slide through without opening it
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = pad)) {
                    val ratio = bmp?.let { it.width.toFloat() / it.height } ?: (f.w.toFloat() / f.h * p.n)
                    Box(Modifier.pressScale(src, .985f).size(h * ratio, h).onGloballyPositioned { from.at = it }.clip(ThumbShape).background(cs.surfaceContainer)
                        .clickable(src, null, role = Role.Button) { from.flight(bmp, 0f, r)?.let(fly); onOpen(p.id) }.semantics { contentDescription = "Open ${p.name}" }) { Picture(bmp) { 0f } }
                }
            }
        }
    }
}

/* ---------------- Shared pictures ---------------- */

/** A long picture seen through its window. It fades in once it is ready. */
@Composable
private fun Picture(bmp: Bitmap?, shift: () -> Float) {
    val a = remember(bmp == null) { Animatable(if (bmp == null) 0f else .01f) }
    LaunchedEffect(bmp == null) { if (bmp != null) a.animateTo(1f, tween(300)) }
    if (bmp != null) Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = a.value }) { strip(bmp, shift()) }
}

/** A slow back and forth, for long pictures in small windows. */
@Composable
private fun drift(ms: Int): State<Float> =
    if (LocalContext.current.let { android.provider.Settings.Global.getFloat(it.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) } == 0f) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = "drift").animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = EaseInOut), RepeatMode.Reverse), label = "drift")

@Composable
private fun design(t: Template): Bitmap? {
    var b by remember(t.k, t.own?.updated) { mutableStateOf(Thumbs.cached(t)) }
    LaunchedEffect(t.k, t.own?.updated) { if (b == null) b = Thumbs.get(t) }
    return b
}

@Composable
private fun cover(p: ProjectMeta): Bitmap? {
    var b by remember(p.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(p.thumb?.path, p.updated) { b = p.thumb?.let { f -> withContext(Dispatchers.IO) { BitmapFactory.decodeFile(f.path) } } ?: b }
    return b
}

private fun meta(p: ProjectMeta) = "${p.n} ${if (p.n > 1) "slides" else "slide"}, ${ago(p.updated)}"
private fun ago(t: Long): String { val m = (System.currentTimeMillis() - t) / 60_000
    return when { m < 1 -> "just now"; m < 60 -> "$m min ago"; m < 1440 -> "${m / 60} h ago"; else -> java.time.format.DateTimeFormatter.ofPattern("d MMMM").format(java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault())) } }

/* ---------------- Moving around ---------------- */

/** The floating bar. The open page grows a label, and the dark pill glides to it. */
@Composable
private fun FloatingNav(page: Page, onGo: (Page) -> Unit, onNew: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val up = remember { Animatable(1f) }; LaunchedEffect(Unit) { up.animateTo(0f, lively()) }
    val at by animateFloatAsState(page.ordinal.toFloat(), lively(), label = "nav")
    val spots = remember { mutableStateListOf(*Array(Page.entries.size) { Offset.Zero }) } // left edge and width of each button
    Row(modifier.navigationBarsPadding().padding(bottom = 18.dp).graphicsLayer { translationY = up.value * 110.dp.toPx() }
        .shadow(14.dp, Pill, ambientColor = Shade, spotColor = Shade).background(cs.surfaceContainerHighest, Pill).padding(6.dp)
        .drawBehind {
            val i = floor(at).toInt().coerceIn(0, spots.size - 2); val f = at - i; val a = spots[i]; val b = spots[i + 1]
            val x = a.x + (b.x - a.x) * f; val r = a.x + a.y + (b.x + b.y - a.x - a.y) * f
            drawRoundRect(cs.onSurface, Offset(x, 0f), Size(maxOf(0f, r - x), size.height), CornerRadius(size.height / 2))
        }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Page.entries.forEach { p ->
            val on = p == page; val ink by animateColorAsState(if (on) cs.surface else cs.onSurface, label = "nav ink"); val src = remember { MutableInteractionSource() }
            Row(Modifier.onGloballyPositioned { spots[p.ordinal] = Offset(it.positionInParent().x, it.size.width.toFloat()) }
                .height(50.dp).clip(Pill).selectable(on, src, null, role = Role.Tab) { onGo(p) }.semantics { contentDescription = p.label }.pressScale(src, .92f).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(p.icon, null, Modifier.size(22.dp), tint = ink)
                AnimatedVisibility(on, enter = expandHorizontally(lively(), Alignment.Start) + fadeIn(tween(200)), exit = shrinkHorizontally(lively(), Alignment.Start) + fadeOut(tween(100))) {
                    Text(p.label, Modifier.padding(start = 8.dp).clearAndSetSemantics { }, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1, softWrap = false)
                }
            }
        }
        val src = remember { MutableInteractionSource() }
        Box(Modifier.padding(start = 4.dp).pressScale(src, .9f).size(50.dp).clip(CircleShape).background(cs.primary).clickable(src, ripple(), role = Role.Button, onClick = onNew), contentAlignment = Alignment.Center) {
            Icon(Ic.plus, "New post", Modifier.size(22.dp), tint = cs.onPrimary)
        }
    }
}

@Composable
private fun TiltMenu(waiting: Int, learn: String, onGo: (Page) -> Unit, onLearn: () -> Unit, onBucket: () -> Unit, onLooks: () -> Unit, onCredits: () -> Unit, onPrivacy: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxHeight().fillMaxWidth(.7f).widthIn(max = 360.dp).systemBarsPadding().verticalScroll(rememberScrollState()).padding(start = 26.dp, end = 10.dp), verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.height(40.dp))
        Page.entries.forEachIndexed { i, p ->
            Box(Modifier.arrive(i).fillMaxWidth().heightIn(min = 56.dp).clip(ControlShape).clickable { onGo(p) }, contentAlignment = Alignment.CenterStart) { Text(p.menu, style = MaterialTheme.typography.headlineLarge) }
        }
        Spacer(Modifier.height(20.dp))
        MenuRow(3, "Learn Kainchi", learn, onLearn)
        MenuRow(4, "Photo bucket", if (waiting > 0) "$waiting waiting" else "Empty", onBucket)
        MenuRow(5, "Appearance", Look.paper.label, onLooks)
        MenuRow(6, "Photo credits", null, onCredits)
        if (Count.on) MenuRow(7, "Privacy", null, onPrivacy)
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun MenuRow(i: Int, label: String, note: String?, onClick: () -> Unit) {
    Row(Modifier.arrive(i).fillMaxWidth().heightIn(min = 50.dp).clip(ControlShape).clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 14.dp)) }
    }
}

/* ---------------- New post ---------------- */

/** Short names, so all five fit on a small phone. */
fun shapeName(k: String) = when (k) { "post" -> "Single"; "wide" -> "Wide"; else -> FORMATS.getValue(k).label }

/** Pick a shape, then photos. */
@Composable
private fun NewPostSheet(onDismiss: () -> Unit, onNew: (String) -> Unit, onPhotos: (String) -> Unit) {
    var format by rememberSaveable { mutableStateOf("portrait") }
    BottomSheet(onDismiss) { close ->
        Text("New post", style = MaterialTheme.typography.displaySmall)
        Shapes(format) { format = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton({ close { onNew(format) } }, big = true) { Text("Start blank") }
            Button({ close { onPhotos(format) } }, Modifier.weight(1f), big = true) { Text("Choose photos") }
        }
        Text("Your photos never leave your phone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp))
    }
}

@Composable
private fun NewTemplateSheet(onDismiss: () -> Unit, onNew: (String) -> Unit) {
    var format by rememberSaveable { mutableStateOf("portrait") }; val cs = MaterialTheme.colorScheme
    BottomSheet(onDismiss) { close ->
        Text("New template", style = MaterialTheme.typography.displaySmall)
        Text("Set your colors, fonts and logo once, then start every post from it.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Shapes(format) { format = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton({ close {} }, big = true) { Text("Cancel") }
            Button({ close { onNew(format) } }, Modifier.weight(1f), big = true) { Text("Start designing") }
        }
        Text("Already have a design? Open your projects and save one as a template.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp))
    }
}

@Composable
private fun Shapes(format: String, onPick: (String) -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    FORMATS.forEach { (k, f) -> ShapeOption(f.w.toFloat() / f.h, f.n, shapeName(k), k == format, Modifier.weight(1f)) { onPick(k) } }
}

@Composable
private fun ShapeOption(ratio: Float, n: Int, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val src = remember { MutableInteractionSource() }
    val ink by animateColorAsState(if (on) cs.onSurface else cs.onSurfaceVariant, label = "ink")
    val bg by animateColorAsState(if (on) cs.surfaceContainerHighest else Color.Transparent, label = "shape")
    Column(modifier.pressScale(src).clip(ControlShape).background(bg).selectable(on, src, null, role = Role.RadioButton, onClick = onClick).padding(top = 13.dp, bottom = 11.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(40.dp, 28.dp)) {
            val s = 1.5.dp.toPx(); val h = minOf(size.height - s, (size.width * (if (n > 1) .8f else 1f)) / ratio); val w = h * ratio
            val x = (size.width - w - (if (n > 1) 5.dp.toPx() else 0f)) / 2; val y = (size.height - h) / 2
            // the next slide peeks out on carousels
            if (n > 1) { val e = x + w + 5.dp.toPx(); drawLine(ink, Offset(x + w, y), Offset(e, y), s); drawLine(ink, Offset(x + w, y + h), Offset(e, y + h), s) }
            drawRect(ink, Offset(x, y), Size(w, h), style = Stroke(s))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 7.dp))
    }
}
