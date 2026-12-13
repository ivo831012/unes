package bg.anastasov.unes

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import bg.anastasov.unes.data.*
import bg.anastasov.unes.screens.*
import bg.anastasov.unes.ui.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private lateinit var app: AppState

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        Alarms.channels(this)
        app = AppState(this)
        handle(intent)
        setContent {
            CompositionLocalProvider(LocalApp provides app) { Root() }
        }
        Alarms.schedule(this)
        Reminders.scheduleAll(this)
        app.checkUpdate(false)
    }

    override fun onResume() {
        super.onResume()
        app.tick()
        app.refreshHealth()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        i ?: return
        if (i.getStringExtra("open") == "alarm") app.overlay = Overlay.Alarm
        // за автоматичните снимки на екраните при билда
        i.getStringExtra("shot_look")?.let { look ->
            if (i.getBooleanExtra("shot_demo", false)) demo()
            app.save(app.settings.copy(look = look, onboarded = true, watch = "amazfit"))
            app.overlay = null
            when (i.getStringExtra("shot_tab")) {
                "sleep" -> app.tab = Tab.SLEEP
                "guide" -> app.tab = Tab.GUIDE
                "me" -> app.tab = Tab.ME
                "alarm" -> { app.tab = Tab.TODAY; app.overlay = Overlay.Alarm }
                "ritual" -> { app.tab = Tab.TODAY; app.overlay = Overlay.Ritual(i.getIntExtra("shot_step", 2)) }
                else -> app.tab = Tab.TODAY
            }
        }
        if (i.getBooleanExtra("shot_onboard", false)) app.save(app.settings.copy(onboarded = false))
    }

    private fun demo() {
        val z = ZoneId.systemDefault()
        for (k in 1..7) {
            val d = LocalDate.now().minusDays((k - 1).toLong())
            val bed = d.minusDays(1).atTime(23, 0).plusMinutes(listOf(8, 25, -10, 40, 5, 15, 0)[k - 1].toLong())
            val wake = d.atTime(7, 0).plusMinutes(listOf(0, 5, -5, 20, 0, 50, 10)[k - 1].toLong())
            val b = bed.atZone(z).toInstant().toEpochMilli(); val w = wake.atZone(z).toInstant().toEpochMilli()
            val total = ((w - b) / 60000).toInt()
            val pattern = listOf(2 to 20, 3 to 50, 2 to 40, 1 to 20, 2 to 30, 3 to 30, 2 to 50, 1 to 30, 0 to 8, 2 to 60, 1 to 40, 2 to 40, 1 to 30, 0 to 10)
            val segs = mutableListOf<Seg>(); var t = b
            for ((st, m) in pattern) { val e = minOf(w, t + m * 60000L); if (t < e) segs += Seg(t, e, st); t = e }
            if (t < w) segs += Seg(t, w, 2)
            fun sum(k2: Int) = segs.filter { it.stage == k2 }.sumOf { (it.end - it.start) / 60000L }.toInt()
            app.upsertNight(Night(d.toString(), b, w, if (k == 1) -1 else 2, "hc", sum(2), sum(3), sum(1), sum(0), segs))
            if (total < 0) break
        }
        app.hrv = 58.0 to 52.0
    }

    @Composable
    private fun Root() {
        val a = LocalApp.current
        LaunchedEffect(Unit) { while (true) { a.tick(); delay(20_000) } }
        val notifPerm = rememberNotifLauncher()
        Box(Modifier.fillMaxSize().background(U.bg)) {
            if (!a.settings.onboarded) {
                Onboarding { notifPerm() }
                return@Box
            }
            val look = a.look
            AnimatedContent(
                targetState = a.tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (fadeIn(tween(260)) + slideInHorizontally(tween(320)) { it / 10 * dir }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(320)) { -it / 10 * dir })
                },
                label = "tabs"
            ) { t ->
                when (t) {
                    Tab.TODAY -> TodayScreen(look)
                    Tab.SLEEP -> SleepScreen(look)
                    Tab.GUIDE -> GuideScreen()
                    Tab.ME -> MeScreen()
                }
            }
            val barBg = when {
                look == Look.B && a.tab == Tab.TODAY -> Color(0xB8282050)
                (look == Look.B || look == Look.D) && a.tab == Tab.SLEEP -> Color(0xEB2B1F4A)
                look == Look.C -> Color(0xFF0E0B20)
                else -> U.tabBar
            }
            TabBar(a.tab, barBg, { a.tab = it; a.overlay = null }, { a.overlay = Overlay.Ritual() }, Modifier.align(Alignment.BottomCenter))

            AnimatedVisibility(
                visible = a.overlay != null,
                enter = fadeIn(tween(200)) + slideInVertically(tween(340)) { it / 6 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(300)) { it / 6 }
            ) {
                val holder = remember { arrayOfNulls<Overlay>(1) }
                if (a.overlay != null) holder[0] = a.overlay
                val o = a.overlay ?: holder[0]
                when (o) {
                    is Overlay.Alarm -> AlarmScreen(look)
                    is Overlay.Ritual -> RitualScreen(look, o.startAt, o.single)
                    is Overlay.AddNight -> AddNightSheet()
                    is Overlay.Step -> StepSheet(o.id)
                    is Overlay.Knowledge -> KnowledgeSheet(o.index)
                    is Overlay.Tired -> TiredSheet()
                    is Overlay.Watch -> WatchSheet()
                    null -> {}
                }
            }
            BackHandler(a.overlay != null) { a.overlay = null }
            BackHandler(a.overlay == null && a.tab != Tab.TODAY) { a.tab = Tab.TODAY }
        }
    }

    @Composable
    private fun rememberNotifLauncher(): () -> Unit {
        val l = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
        return { if (Build.VERSION.SDK_INT >= 33) l.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
}
