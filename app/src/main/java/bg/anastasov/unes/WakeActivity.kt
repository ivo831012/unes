package bg.anastasov.unes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Екранът за събуждане: изгрев, плавна мелодия и плъзгане за „добро утро“. */
class WakeActivity : ComponentActivity() {
    companion object { const val CLOSE = "bg.anastasov.unes.CLOSE_WAKE" }

    private val closer = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { if (!dawn) finish() }
    }
    private var dawn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        dawn = intent.getBooleanExtra("dawn", false)
        val nap = intent.getBooleanExtra("nap", false)
        ContextCompat.registerReceiver(this, closer, IntentFilter(CLOSE), ContextCompat.RECEIVER_NOT_EXPORTED)
        val s = Store.load(this)
        val last = Store.nights(this).lastOrNull()?.takeIf { it.key >= java.time.LocalDate.now().minusDays(1).toString() }
        val ring = Alarms.nextRing(s, LocalDateTime.now().minusMinutes(1))
        setContent {
            WakeUi(
                dawn = dawn, nap = nap, s = s, last = last, ring = ring,
                setBrightness = { b -> window.attributes = window.attributes.apply { screenBrightness = b } },
                onStop = {
                    if (!dawn) startService(Intent(this, AlarmService::class.java).setAction(Alarms.ACTION_STOP))
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("morning", true))
                    finish()
                },
                onSnooze = { startService(Intent(this, AlarmService::class.java).setAction(Alarms.ACTION_SNOOZE)); finish() }
            )
        }
    }

    override fun onDestroy() { runCatching { unregisterReceiver(closer) }; super.onDestroy() }
}

@Composable
private fun WakeUi(dawn: Boolean, nap: Boolean, s: Settings, last: Night?, ring: LocalDateTime?, setBrightness: (Float) -> Unit, onStop: () -> Unit, onSnooze: () -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val light = remember { Animatable(if (dawn) 0f else 0.6f) }
    LaunchedEffect(Unit) {
        launch { while (true) { now = LocalDateTime.now(); delay(5000) } }
        if (dawn) light.animateTo(1f, tween(20 * 60_000, easing = LinearEasing)) { setBrightness(0.01f + 0.99f * value) }
        else light.animateTo(1f, tween(120_000, easing = LinearEasing))
    }
    val glow = rememberInfiniteTransition(label = "w").animateFloat(0.9f, 1.08f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "ww")
    val k = light.value
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to lerp(Color(0xFF120F26), Color(0xFF2A1F55), k), 0.42f to lerp(Color(0xFF1B1638), Color(0xFF7A4A8E), k),
                0.82f to lerp(Color(0xFF2B2452), U.peach, k), 1f to lerp(Color(0xFF3A2A6A), Color(0xFFFFD2B0), k)
            )
        )
    ) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T(if (nap) "Дрямката свърши" else if (dawn) "Изгрев" else "Добро утро", 15.sp, U.text.copy(alpha = 0.85f))
            T(Plan.hm(now), 76.sp, U.text, 500, Display, spacing = (-2).sp, lineHeight = 80.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.MUSIC, U.text.copy(alpha = 0.85f), 16.dp); Spacer(Modifier.width(6.dp))
                T(
                    if (dawn) "Светлината се усилва · будилник ${ring?.let { Plan.hm(it) } ?: ""}" else "${Sound.names[s.melody.coerceIn(0, 4)]} · звукът се усилва",
                    14.sp, U.text.copy(alpha = 0.85f)
                )
            }
        }
        Canvas(Modifier.align(Alignment.Center).offset(y = (-40).dp).size(300.dp)) {
            val r = size.minDimension / 3 * glow.value * (0.6f + 0.4f * k)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6EC), Color(0xFFFFD9BD).copy(alpha = 0.9f), Color.Transparent), center, r * 1.5f), r * 1.5f)
        }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (last != null && !dawn) {
                Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x40FFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    T("Сън ${Plan.spanWords(last.asleep.toLong())} · ${Plan.cycles(last.asleep)} цикъла", 13.sp, U.plum, 600)
                }
                Spacer(Modifier.height(40.dp))
            }
            Slider(if (dawn) "Плъзни, за да станеш" else "Плъзни за добро утро", onStop)
            if (s.snooze && !dawn && !nap) {
                Spacer(Modifier.height(16.dp))
                T("Още 9 минути", 15.sp, U.plum, 600, modifier = Modifier.press(onClick = onSnooze).padding(8.dp))
            }
        }
    }
}

private fun lerp(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f
)

@Composable
private fun Slider(text: String, onDone: () -> Unit) {
    val d = LocalDensity.current
    var w by remember { mutableIntStateOf(0) }
    val x = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val knob = with(d) { 52.dp.toPx() }
    val pad = with(d) { 8.dp.toPx() }
    Box(
        Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(34.dp)).background(Color(0x8CFFFFFF))
            .onSizeChanged { w = it.width }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val max = w - knob - 2 * pad
                        scope.launch { if (x.value > max * 0.8f) { x.animateTo(max); onDone() } else x.animateTo(0f, spring(Spring.DampingRatioMediumBouncy)) }
                    }
                ) { _, dx -> scope.launch { x.snapTo((x.value + dx).coerceIn(0f, maxOf(0f, w - knob - 2 * pad))) } }
            }
    ) {
        T(text, 16.sp, U.plum, 700, modifier = Modifier.align(Alignment.Center))
        Box(
            Modifier.padding(8.dp).offset { IntOffset(x.value.roundToInt(), 0) }.size(52.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center
        ) { Ico(Ic.CHEV, U.plum, 22.dp, 2.4f) }
    }
}

