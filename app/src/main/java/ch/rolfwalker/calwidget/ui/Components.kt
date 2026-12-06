package ch.rolfwalker.calwidget.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ch.rolfwalker.calwidget.data.CalInfo
import ch.rolfwalker.calwidget.data.CalendarRepo
import ch.rolfwalker.calwidget.data.DesignMode
import ch.rolfwalker.calwidget.data.Resolved
import ch.rolfwalker.calwidget.render.Ok
import ch.rolfwalker.calwidget.render.Renderer
import ch.rolfwalker.calwidget.render.Sample
import ch.rolfwalker.calwidget.render.Snap
import ch.rolfwalker.calwidget.render.Variant
import ch.rolfwalker.calwidget.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

/** The widget as bitmap, drawn by the same code as on the home screen. Shows invented events while the calendar is not readable. */
@Composable
fun WidgetPreview(v: Variant, cfg: Resolved, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, v, cfg, CalendarRepo.hasAccess(ctx)) {
        value = withContext(Dispatchers.Default) { previewBitmap(ctx, v, cfg) }
    }
    Box(
        modifier.widthIn(max = v.size.refW.dp).fillMaxWidth().aspectRatio(v.size.refW / v.size.refH),
        contentAlignment = Alignment.Center,
    ) {
        bmp?.let {
            Image(it.asImageBitmap(), contentDescription = "Vorschau ${v.name}", modifier = Modifier.fillMaxWidth().aspectRatio(v.size.refW / v.size.refH))
        }
    }
}

fun previewBitmap(ctx: Context, v: Variant, cfg: Resolved): Bitmap {
    val snap = if (CalendarRepo.hasAccess(ctx)) Snap.live(ctx, v, cfg) else {
        val now = LocalDateTime.now()
        Sample.snap(cfg, now.toLocalDate(), now.hour * 60 + now.minute)
    }
    return Renderer.render(ctx, v, v.size.refW, v.size.refH, snap, Renderer.pal(ctx, cfg))
}

/** Redraw all widgets on the home screen (off the main thread). */
fun refreshWidgets(ctx: Context) {
    val app = ctx.applicationContext
    Thread { WidgetUpdater.updateAll(app) }.start()
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

/** Coloured check boxes, grouped by account (like the Google Calendar list). */
@Composable
fun CalendarPicker(cals: List<CalInfo>, selected: Set<Long>, onToggle: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        cals.groupBy { it.account }.forEach { (account, list) ->
            Text(account, Modifier.padding(top = 12.dp, bottom = 2.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            list.forEach { c ->
                Row(
                    Modifier.fillMaxWidth().clickable { onToggle(c.id) }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = Color(c.color or 0xFF000000.toInt())
                    Checkbox(
                        checked = c.id in selected, onCheckedChange = { onToggle(c.id) },
                        colors = CheckboxDefaults.colors(checkedColor = color, uncheckedColor = color),
                    )
                    Text(c.name, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ModeChips(mode: DesignMode?, onMode: (DesignMode?) -> Unit, allowInherit: Boolean) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowInherit) FilterChip(selected = mode == null, onClick = { onMode(null) }, label = { Text("Wie App") })
        DesignMode.entries.forEach { m ->
            FilterChip(selected = mode == m, onClick = { onMode(m) }, label = { Text(m.label) })
        }
    }
}

val HUES = listOf("Blau" to 260, "Grün" to 155, "Koralle" to 25, "Violett" to 315)

@Composable
fun HueSwatches(hue: Int, onHue: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        HUES.forEach { (name, h) ->
            val color = Color(Ok.argb(0.55, 0.17, h.toDouble()))
            Box(
                Modifier.size(40.dp).background(color, CircleShape)
                    .then(if (hue == h) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .clickable { onHue(h) }
                    .semantics { contentDescription = name },
            )
        }
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.material3.Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() } }
}

fun today(): LocalDate = LocalDate.now()
