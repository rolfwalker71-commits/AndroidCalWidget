package ch.rolfwalker.calwidget.widget

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ch.rolfwalker.calwidget.data.CalInfo
import ch.rolfwalker.calwidget.data.CalendarRepo
import ch.rolfwalker.calwidget.data.PerWidget
import ch.rolfwalker.calwidget.data.Settings
import ch.rolfwalker.calwidget.render.Variants
import ch.rolfwalker.calwidget.ui.CalTheme
import ch.rolfwalker.calwidget.ui.CalendarPicker
import ch.rolfwalker.calwidget.ui.InfoCard
import ch.rolfwalker.calwidget.ui.ModeChips
import ch.rolfwalker.calwidget.ui.SectionTitle
import ch.rolfwalker.calwidget.ui.WidgetPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Opens when a widget is added (and when its settings are opened from the launcher). */
class ConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val cls = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.className
        val base = cls?.let { Providers.variantOf(it) }?.let { Variants.byId(it) }
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || base == null) { finish(); return }
        Settings.init(this)
        setContent {
            CalTheme {
                Editor(id, base) {
                    WidgetUpdater.update(this, id)
                    Refresh.schedule(this)
                    setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                    finish()
                }
            }
        }
    }
}

private val DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")

@Composable
private fun Editor(id: Int, base: ch.rolfwalker.calwidget.render.Variant, done: () -> Unit) {
    val ctx = LocalContext.current
    val g by Settings.global.collectAsState()
    var w by remember { mutableStateOf(Settings.widget(ctx, id)) }
    var access by remember { mutableStateOf(CalendarRepo.hasAccess(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { access = it }
    var cals by remember { mutableStateOf<List<CalInfo>>(emptyList()) }
    LaunchedEffect(access) { cals = if (access) withContext(Dispatchers.IO) { CalendarRepo.calendars(ctx) } else emptyList() }

    val variant = w.variant?.let { Variants.byId(it) }?.takeIf { it.size == base.size } ?: base
    val cfg = remember(g, w) { Settings.resolve(g, w, LocalDate.now()) }
    val allIds = cals.map { it.id }.toSet()
    val ownSelected = w.calIds?.toSet() ?: allIds

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp)) {
        Text("Widget einrichten", style = MaterialTheme.typography.headlineMedium)
        Text("${base.size.label}, ${variant.name}", Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        InfoCard(Modifier.padding(top = 16.dp)) { WidgetPreview(variant, cfg) }

        SectionTitle("Darstellung")
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Variants.of(base.size).forEach { v ->
                FilterChip(selected = v.id == variant.id, onClick = { w = w.copy(variant = if (v.id == base.id) null else v.id) }, label = { Text(v.name) })
            }
        }
        Text(variant.blurb, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionTitle("Kalender")
        if (!access) {
            Text("Ohne Kalenderzugriff zeigt das Widget Beispieltermine.")
            Button(onClick = { permission.launch(Manifest.permission.READ_CALENDAR) }, modifier = Modifier.padding(top = 8.dp)) { Text("Zugriff erlauben") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Eigene Auswahl für dieses Widget", Modifier.weight(1f))
                Switch(checked = w.ownCals, onCheckedChange = { w = w.copy(ownCals = it, calIds = if (it) (w.calIds ?: g.calIds) else w.calIds) })
            }
            if (w.ownCals) {
                CalendarPicker(cals, ownSelected, { c ->
                    val next = if (c in ownSelected) ownSelected - c else ownSelected + c
                    w = w.copy(calIds = if (next == allIds) null else next.toList())
                })
            } else {
                Text("Es gelten die Kalender der App.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionTitle("Design")
        ModeChips(w.mode, { w = w.copy(mode = it) }, allowInherit = true)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Eigene Deckkraft", Modifier.weight(1f))
            Switch(checked = w.opacity != null, onCheckedChange = { w = w.copy(opacity = if (it) g.opacity else null) })
        }
        w.opacity?.let { op ->
            Text("Hintergrund: $op %", style = MaterialTheme.typography.labelLarge)
            Slider(value = op.toFloat(), onValueChange = { w = w.copy(opacity = it.toInt()) }, valueRange = 20f..100f, steps = 7)
        }

        if (variant.id == "22f") {
            SectionTitle("Countdown")
            var date by remember { mutableStateOf(w.cdDate?.let { runCatching { LocalDate.parse(it).format(DATE) }.getOrNull() }.orEmpty()) }
            val invalid = date.isNotBlank() && runCatching { LocalDate.parse(date, DATE) }.isFailure
            OutlinedTextField(
                value = w.cdName ?: "", onValueChange = { w = w.copy(cdName = it.ifBlank { null }) },
                label = { Text("Name des Ereignisses") }, placeholder = { Text(g.cdName) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = date,
                onValueChange = {
                    date = it
                    val parsed = try { LocalDate.parse(it, DATE) } catch (_: DateTimeParseException) { null }
                    if (it.isBlank()) w = w.copy(cdDate = null) else if (parsed != null) w = w.copy(cdDate = parsed.toString())
                },
                label = { Text("Datum (tt.mm.jjjj)") }, singleLine = true, isError = invalid,
                supportingText = { Text(if (invalid) "Bitte so schreiben: 24.12.2026" else "Leer lassen: wie in der App") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }

        Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { Settings.setWidget(ctx, id, w); done() }, modifier = Modifier.weight(1f)) { Text("Fertig") }
        }
    }
}
