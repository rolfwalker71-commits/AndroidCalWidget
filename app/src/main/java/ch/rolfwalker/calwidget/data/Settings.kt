package ch.rolfwalker.calwidget.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
enum class DesignMode(val label: String) {
    System("System"), Light("Hell"), Dark("Dunkel"), Dynamic("Dynamisch")
}

/** Settings for the whole app. A widget can override calendars, design, opacity and countdown. */
@Serializable
data class Global(
    /** null = every calendar of the device. */
    val calIds: List<Long>? = null,
    val mode: DesignMode = DesignMode.System,
    val hue: Int = 260,
    val opacity: Int = 100,
    val weekStartMonday: Boolean = true,
    val rollingWeek: Boolean = true,
    val hideDeclined: Boolean = true,
    val cdName: String = "Weihnachten",
    /** ISO date; null means the next 25 December. */
    val cdDate: String? = null,
)

@Serializable
data class PerWidget(
    /** Id of a layout of the same size class that replaces the one the widget was added with. */
    val variant: String? = null,
    val ownCals: Boolean = false,
    val calIds: List<Long>? = null,
    val mode: DesignMode? = null,
    val opacity: Int? = null,
    val cdName: String? = null,
    val cdDate: String? = null,
    /** Months (month widgets) or three-day steps (3-day widget) away from today. */
    val offset: Int = 0,
)

/** Global and per-widget settings merged. */
data class Resolved(
    val variant: String?,
    val calIds: Set<Long>?,
    val mode: DesignMode,
    val hue: Int,
    val opacity: Int,
    val weekStartMonday: Boolean,
    val rollingWeek: Boolean,
    val hideDeclined: Boolean,
    val cdName: String,
    val cdDate: LocalDate,
    val offset: Int,
)

object Settings {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var prefs: SharedPreferences
    private val _global = MutableStateFlow(Global())
    val global: StateFlow<Global> get() = _global

    @Synchronized
    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences("calwidget", Context.MODE_PRIVATE)
        _global.value = prefs.getString("global", null)?.let { runCatching { json.decodeFromString<Global>(it) }.getOrNull() } ?: Global()
    }

    fun update(ctx: Context, change: (Global) -> Global) {
        init(ctx)
        val next = change(_global.value)
        _global.value = next
        prefs.edit().putString("global", json.encodeToString(Global.serializer(), next)).apply()
    }

    fun widget(ctx: Context, id: Int): PerWidget {
        init(ctx)
        return prefs.getString("w_$id", null)?.let { runCatching { json.decodeFromString<PerWidget>(it) }.getOrNull() } ?: PerWidget()
    }

    fun setWidget(ctx: Context, id: Int, w: PerWidget) {
        init(ctx)
        prefs.edit().putString("w_$id", json.encodeToString(PerWidget.serializer(), w)).apply()
    }

    fun deleteWidget(ctx: Context, id: Int) {
        init(ctx)
        prefs.edit().remove("w_$id").apply()
    }

    fun string(ctx: Context, key: String): String? { init(ctx); return prefs.getString(key, null) }
    fun putString(ctx: Context, key: String, value: String) { init(ctx); prefs.edit().putString(key, value).apply() }

    fun resolve(g: Global, w: PerWidget, today: LocalDate): Resolved {
        val explicit = (w.cdDate ?: g.cdDate)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val christmas = LocalDate.of(today.year, 12, 25).let { if (it.isBefore(today)) it.plusYears(1) else it }
        return Resolved(
            variant = w.variant,
            calIds = if (w.ownCals) w.calIds?.toSet() ?: emptySet() else g.calIds?.toSet(),
            mode = w.mode ?: g.mode,
            hue = g.hue,
            opacity = (w.opacity ?: g.opacity).coerceIn(0, 100),
            weekStartMonday = g.weekStartMonday,
            rollingWeek = g.rollingWeek,
            hideDeclined = g.hideDeclined,
            cdName = (w.cdName ?: g.cdName).ifBlank { "Ereignis" },
            cdDate = explicit ?: christmas,
            offset = w.offset,
        )
    }
}
