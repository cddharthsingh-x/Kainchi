package app.kainchi.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.kainchi.model.Project
import app.kainchi.model.photo
import app.kainchi.model.pic
import java.io.File

const val NO_TEMPLATES = "Nothing here yet. Save your own colors, fonts and logo as a template, then start every post from it."

/** Names a template and picks the pictures every post made from it should have. */
@Composable
fun SaveTemplateSheet(p: Project, picture: (String) -> File?, onDismiss: () -> Unit, onSave: (String, Set<String>) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val photos = remember { p.els.filter { it.pic != null }.distinctBy { it.photo } }
    // see-through pictures are usually logos
    var keep by remember { mutableStateOf(photos.filter { it.keep ?: (it.pic?.cut == null && p.assets[it.pic?.src]?.endsWith(".png") == true) }.mapNotNull { it.photo }.toSet()) }
    var name by remember { mutableStateOf(p.name) }
    BottomSheet(onDismiss) { close ->
        val save = { close { onSave(name.trim().ifEmpty { p.name }, keep) } }
        Text(if (p.own) "Save template" else "Save as template", style = MaterialTheme.typography.headlineMedium)
        Text("It keeps your colors, fonts, text and layout. Find it under Templates, in Yours.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        SectionLabel("Name")
        BasicTextField(name, { name = it.take(40) }, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface), cursorBrush = SolidColor(cs.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Template name" },
            decorationBox = { field -> Box(Modifier.fillMaxWidth().height(52.dp).background(cs.surfaceContainerHighest, ControlShape).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) { field() } })
        if (photos.isNotEmpty()) {
            SectionLabel("Pictures that stay")
            Text("Tap the ones every post should have, like your logo. The others become empty frames to fill.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                photos.forEachIndexed { i, e ->
                    val id = e.photo!!; val on = id in keep; val src = remember { MutableInteractionSource() }; val k by animateFloatAsState(if (on) 1f else 0f, lively(), label = "keep")
                    Box(Modifier.pressScale(src).size(78.dp).clip(ThumbShape).background(cs.surfaceContainerHighest).toggleable(on, src, null) { keep = if (it) keep + id else keep - id }.semantics { contentDescription = "Picture ${i + 1}" }) {
                        picture(e.pic!!.src!!)?.let { FileThumb(it, Modifier.fillMaxSize().graphicsLayer { alpha = (.55f + .45f * k).coerceIn(0f, 1f) }) }
                        if (k > .02f) Box(Modifier.fillMaxSize().border((3 * k.coerceAtMost(1f)).dp, cs.primary, ThumbShape))
                        Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(24.dp).graphicsLayer { scaleX = k; scaleY = k }.background(cs.primary, CircleShape), contentAlignment = Alignment.Center) { Icon(Ic.check, null, Modifier.size(16.dp), tint = cs.onPrimary) }
                    }
                }
            }
        }
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton({ close {} }, big = true) { Text("Cancel") }
            Button(save, Modifier.weight(1f), big = true) { Text("Save template", maxLines = 1, softWrap = false) }
        }
    }
}
