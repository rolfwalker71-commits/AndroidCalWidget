package ch.rolfwalker.calwidget.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ch.rolfwalker.calwidget.BuildConfig
import ch.rolfwalker.calwidget.data.CalInfo
import ch.rolfwalker.calwidget.data.CalendarRepo
import ch.rolfwalker.calwidget.data.PerWidget
import ch.rolfwalker.calwidget.data.Settings
import ch.rolfwalker.calwidget.render.Size
import ch.rolfwalker.calwidget.render.Variants
import ch.rolfwalker.calwidget.update.Release
import ch.rolfwalker.calwidget.update.Updates
import ch.rolfwalker.calwidget.widget.Providers
import ch.rolfwalker.calwidget.widget.Refresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Settings.init(this)
        setContent { CalTheme { App() } }
    }
}

private val TABS = listOf("Widgets", "Kalender", "Mehr")

@Composable
private fun App() {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var access by remember { mutableStateOf(CalendarRepo.hasAccess(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        access = CalendarRepo.hasAccess(ctx)
        refreshWidgets(ctx)
    }
    LaunchedEffect(Unit) { if (WidgetsExist(ctx)) Refresh.schedule(ctx) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { i, label ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Text(listOf("▦", "☑", "⚙")[i]) }, label = { Text(label) },
                    )
                }
            }
        },
    ) { pad ->
        val modifier = Modifier.padding(pad)
        when (tab) {
            0 -> WidgetsTab(access, { access = it }, modifier)
            1 -> CalendarsTab(access, { access = it }, modifier)
            else -> MoreTab(modifier)
        }
    }
}

private fun WidgetsExist(ctx: android.content.Context) = ch.rolfwalker.calwidget.widget.WidgetUpdater.hasWidgets(ctx)

@Composable
private fun PermissionCard(onResult: (Boolean) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    InfoCard {
        Text("Kalenderzugriff", style = MaterialTheme.typography.titleMedium)
        Text("Ohne Zugriff zeigen die Widgets erfundene Beispieltermine. Die Kalenderdaten bleiben auf dem Gerät.")
        Button(onClick = { launcher.launch(Manifest.permission.READ_CALENDAR) }) { Text("Zugriff erlauben") }
    }
}

// ---------------------------------------------------------------- Widgets

@Composable
private fun WidgetsTab(access: Boolean, onAccess: (Boolean) -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val g by Settings.global.collectAsState()
    val cfg = remember(g) { Settings.resolve(g, PerWidget(), LocalDate.now()) }
    val mgr = remember { AppWidgetManager.getInstance(ctx) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("CalWidget", style = MaterialTheme.typography.headlineMedium) }
        item { Text("14 Kalender-Widgets in drei Grössen. Tippe auf «Hinzufügen» oder halte auf dem Startbildschirm lange gedrückt.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (!access) item { PermissionCard(onAccess) }
        Size.entries.forEach { size ->
            item(key = size.name) { SectionTitle(size.label) }
            items(Variants.of(size), key = { it.id }) { v ->
                InfoCard {
                    WidgetPreview(v, cfg)
                    Text(v.name, style = MaterialTheme.typography.titleMedium)
                    Text(v.blurb, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = {
                        val cls = Providers.all.first { it.second == v.id }.first
                        if (mgr.isRequestPinAppWidgetSupported) {
                            mgr.requestPinAppWidget(ComponentName(ctx, cls), null, null)
                        } else {
                            Toast.makeText(ctx, "Dein Startbildschirm kann das nicht. Halte lange auf dem Startbildschirm und wähle CalWidget.", Toast.LENGTH_LONG).show()
                        }
                    }) { Text("Hinzufügen") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Kalender

@Composable
private fun CalendarsTab(access: Boolean, onAccess: (Boolean) -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val g by Settings.global.collectAsState()
    var cals by remember { mutableStateOf<List<CalInfo>>(emptyList()) }
    LaunchedEffect(access) {
        cals = if (access) withContext(Dispatchers.IO) { CalendarRepo.calendars(ctx) } else emptyList()
    }
    val all = cals.map { it.id }.toSet()
    val selected = g.calIds?.toSet() ?: all
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item { Text("Kalender wählen", style = MaterialTheme.typography.headlineMedium) }
        item { Text("Diese Kalender erscheinen auf den Widgets. Ein einzelnes Widget kann eigene Kalender haben.", Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (!access) {
            item { PermissionCard(onAccess) }
        } else if (cals.isEmpty()) {
            item { Text("Auf diesem Gerät sind keine Kalender eingerichtet.", Modifier.padding(top = 16.dp)) }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { Settings.update(ctx) { it.copy(calIds = null) }; refreshWidgets(ctx) }) { Text("Alle") }
                    OutlinedButton(onClick = { Settings.update(ctx) { it.copy(calIds = emptyList()) }; refreshWidgets(ctx) }) { Text("Keine") }
                }
            }
            item {
                CalendarPicker(cals, selected, { id ->
                    val next = if (id in selected) selected - id else selected + id
                    Settings.update(ctx) { it.copy(calIds = if (next == all) null else next.toList()) }
                    refreshWidgets(ctx)
                })
            }
            item { Text("${selected.size} von ${cals.size} Kalendern gewählt", Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// ---------------------------------------------------------------- Mehr

@Composable
private fun MoreTab(modifier: Modifier) {
    val ctx = LocalContext.current
    val g by Settings.global.collectAsState()
    fun change(f: (ch.rolfwalker.calwidget.data.Global) -> ch.rolfwalker.calwidget.data.Global) {
        Settings.update(ctx, f)
    }
    var opacity by remember { mutableStateOf(g.opacity.toFloat()) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item { Text("Einstellungen", style = MaterialTheme.typography.headlineMedium) }

        item { SectionTitle("Design") }
        item { ModeChips(g.mode, { m -> if (m != null) { change { it.copy(mode = m) }; refreshWidgets(ctx) } }, allowInherit = false) }
        item { Text("Farbton für «Dynamisch» und die Akzente", Modifier.padding(top = 16.dp, bottom = 8.dp), style = MaterialTheme.typography.labelLarge) }
        item { HueSwatches(g.hue) { h -> change { it.copy(hue = h) }; refreshWidgets(ctx) } }
        item { Text("Deckkraft des Hintergrunds: ${opacity.toInt()} %", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.labelLarge) }
        item {
            Slider(
                value = opacity, onValueChange = { opacity = it },
                onValueChangeFinished = { change { it.copy(opacity = opacity.toInt()) }; refreshWidgets(ctx) },
                valueRange = 20f..100f, steps = 7,
            )
        }

        item { SectionTitle("Kalender") }
        item { SwitchRow("Woche beginnt am Montag", g.weekStartMonday) { v -> change { it.copy(weekStartMonday = v) }; refreshWidgets(ctx) } }
        item { SwitchRow("Wochenansicht ab heute", g.rollingWeek) { v -> change { it.copy(rollingWeek = v) }; refreshWidgets(ctx) } }
        item { SwitchRow("Abgesagte Termine ausblenden", g.hideDeclined) { v -> change { it.copy(hideDeclined = v) }; refreshWidgets(ctx) } }

        item { SectionTitle("Countdown") }
        item { CountdownFields() }

        item { SectionTitle("Info und Update") }
        item { UpdateCard() }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private val DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")

@Composable
private fun CountdownFields() {
    val ctx = LocalContext.current
    val g by Settings.global.collectAsState()
    var name by remember { mutableStateOf(g.cdName) }
    var date by remember { mutableStateOf(g.cdDate?.let { runCatching { LocalDate.parse(it).format(DATE) }.getOrNull() }.orEmpty()) }
    val invalid = date.isNotBlank() && runCatching { LocalDate.parse(date, DATE) }.isFailure
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name, onValueChange = { name = it; Settings.update(ctx) { g -> g.copy(cdName = it) }; refreshWidgets(ctx) },
            label = { Text("Name des Ereignisses") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = date,
            onValueChange = {
                date = it
                val parsed = try { LocalDate.parse(it, DATE) } catch (_: DateTimeParseException) { null }
                if (it.isBlank()) { Settings.update(ctx) { g -> g.copy(cdDate = null) }; refreshWidgets(ctx) }
                else if (parsed != null) { Settings.update(ctx) { g -> g.copy(cdDate = parsed.toString()) }; refreshWidgets(ctx) }
            },
            label = { Text("Datum (tt.mm.jjjj)") }, singleLine = true, isError = invalid,
            supportingText = { Text(if (invalid) "Bitte so schreiben: 24.12.2026" else "Leer lassen: nächster 25.12.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object Current : UpdateState
    data class Available(val release: Release) : UpdateState
    data class Loading(val release: Release, val progress: Float) : UpdateState
    data class Failed(val message: String) : UpdateState
}

@Composable
private fun UpdateCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var needsPermission by remember { mutableStateOf(false) }
    InfoCard {
        Text("CalWidget ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
        Text("Build ${BuildConfig.VERSION_CODE}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (val s = state) {
            UpdateState.Idle -> {}
            UpdateState.Checking -> Text("Suche nach Updates …")
            UpdateState.Current -> Text("Du hast die neuste Version.")
            is UpdateState.Available -> Text("Neu: Version ${s.release.name} (${s.release.size / 1024 / 1024} MB)")
            is UpdateState.Loading -> {
                Text("Lade Version ${s.release.name} …")
                LinearProgressIndicator(progress = { s.progress }, Modifier.fillMaxWidth())
            }
            is UpdateState.Failed -> Text(s.message, color = MaterialTheme.colorScheme.error)
        }
        if (needsPermission) {
            Text("Android muss dieser App das Installieren erlauben. Danach hier nochmals auf «Laden und installieren» tippen.")
        }
        val s = state
        if (s is UpdateState.Available) {
            Button(onClick = {
                if (!Updates.mayInstall(ctx)) {
                    needsPermission = true
                    Updates.allowInstall(ctx)
                    return@Button
                }
                needsPermission = false
                scope.launch {
                    state = UpdateState.Loading(s.release, 0f)
                    state = try {
                        val file = Updates.download(ctx, s.release) { p -> state = UpdateState.Loading(s.release, p) }
                        Updates.install(ctx, file)
                        UpdateState.Available(s.release)
                    } catch (e: Exception) {
                        UpdateState.Failed(e.message ?: "Update fehlgeschlagen")
                    }
                }
            }) { Text("Laden und installieren") }
        } else if (s !is UpdateState.Loading && s !is UpdateState.Checking) {
            OutlinedButton(onClick = {
                scope.launch {
                    state = UpdateState.Checking
                    state = try {
                        Updates.newer()?.let { UpdateState.Available(it) } ?: UpdateState.Current
                    } catch (e: Exception) {
                        UpdateState.Failed("Keine Verbindung zu GitHub: ${e.message ?: "unbekannter Fehler"}")
                    }
                }
            }) { Text("Nach Update suchen") }
        }
        Text("Quelle: GitHub, Releases von rolfwalker71-commits/AndroidCalWidget.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}
