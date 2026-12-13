package bg.anastasov.unes

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.Look
import bg.anastasov.unes.ui.Tab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

sealed class Overlay {
    data object Alarm : Overlay()
    data class Ritual(val startAt: Int = 0, val single: Boolean = false) : Overlay()
    data object AddNight : Overlay()
    data class Step(val id: String) : Overlay()
    data class Knowledge(val index: Int) : Overlay()
    data object Tired : Overlay()
    data object Watch : Overlay()
}

class AppState(private val ctx: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    var settings by mutableStateOf(Store.load(ctx)); private set
    var nights by mutableStateOf(Store.nights(ctx)); private set
    var done by mutableStateOf(Store.done(ctx)); private set
    var tab by mutableStateOf(Tab.TODAY)
    var overlay by mutableStateOf<Overlay?>(null)
    var hrv by mutableStateOf<Pair<Double, Double>?>(null)
    var hcLinked by mutableStateOf(false)
    var now by mutableStateOf(LocalDateTime.now())

    var update by mutableStateOf<UpdateInfo?>(null)
    var updateMsg by mutableStateOf("")
    var updateProgress by mutableStateOf(-1f)

    val look: Look get() = Look.of(settings.look)

    fun save(s: Settings) {
        settings = s
        Store.save(ctx, s)
        Alarms.schedule(ctx)
        Reminders.scheduleAll(ctx)
    }

    fun tick() { now = LocalDateTime.now() }

    fun day(): LocalDate = Plan.dayOf(settings, now)

    fun isDone(id: String) = done.contains("${day()}:$id")

    fun markDone(id: String, on: Boolean = true) {
        val k = "${day()}:$id"
        done = if (on) done + k else done - k
        Store.saveDone(ctx, done)
    }

    fun lastNight(): Night? = nights.lastOrNull()?.takeIf { it.key >= now.toLocalDate().minusDays(1).toString() }

    fun upsertNight(n: Night) {
        val keep = nights.filterNot { it.key == n.key }
        nights = (keep + n).sortedBy { it.key }
        Store.saveNights(ctx, nights)
    }

    fun setQuality(q: Int) {
        val n = lastNight() ?: return
        upsertNight(n.copy(quality = q))
    }

    /** Чете часовника, без да трие ръчните оценки за усещане. */
    fun refreshHealth() {
        scope.launch {
            hcLinked = Health.granted(ctx)
            if (!hcLinked) return@launch
            val fresh = Health.nights(ctx)
            if (fresh.isNotEmpty()) {
                val map = nights.associateBy { it.key }.toMutableMap()
                fresh.forEach { f -> val old = map[f.key]; map[f.key] = f.copy(quality = old?.quality ?: -1) }
                nights = map.values.sortedBy { it.key }
                Store.saveNights(ctx, nights)
            }
            hrv = Health.hrv(ctx)
        }
    }

    fun checkUpdate(manual: Boolean) {
        if (manual) updateMsg = "Проверявам…"
        scope.launch {
            val u = Updater.check(ctx)
            update = u
            updateMsg = if (u == null && manual) "Имаш последната версия." else ""
        }
    }

    fun installUpdate() {
        val u = update ?: return
        if (!Updater.canInstall(ctx)) { Updater.openInstallPermission(ctx); updateMsg = "Разреши инсталирането и натисни пак."; return }
        updateProgress = 0f
        scope.launch {
            val f = Updater.download(ctx, u) { updateProgress = it }
            updateProgress = -1f
            if (f == null) updateMsg = "Свалянето не стана. Опитай пак." else Updater.install(ctx, f)
        }
    }

    fun version(): String = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }.getOrDefault("")
}

val LocalApp = staticCompositionLocalOf<AppState> { error("no app") }

fun cleanNotes(s: String) = s.lines().filterNot { it.startsWith("Co-Authored-By") || it.startsWith("Claude-Session") }.joinToString("\n").trim()
