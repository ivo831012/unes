package bg.anastasov.unes.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.data.Noise
import bg.anastasov.unes.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class RStep(val id: String, val title: String, val time: String, val text: String, val kind: Int) // 0 отметка, 1 списък, 2 дишане, 3 сканиране, 4 нощ

val ritualSteps = listOf(
    RStep("pj", "Пижама и зъби", "1 мин", "Пижама, зъби, оправено легло. Всяка вечер в същия ред – така мозъкът разбира, че е време.", 0),
    RStep("list", "Списък за утре", "5 мин", "Запиши какво остава за утре. Остави утре за утре.", 1),
    RStep("breath", "Дишане 4-7-8", "2 мин", "Вдишай за 4, задръж за 7, издишай за 8.", 2),
    RStep("scan", "Сканиране на тялото", "10 мин", "Легни удобно. Следвай вниманието си от стъпалата нагоре.", 3),
    RStep("night", "Нощен екран", "—", "Без часовник. Само тъмнина и, ако искаш, розов шум.", 4),
)

private val scanLines = listOf(
    "Легни удобно. Издишай бавно, като през сламка.",
    "Почувствай стъпалата си. Нека се отпуснат и натежат.",
    "Прасците и коленете. Остави ги да потънат в леглото.",
    "Бедрата и таза. Дишай бавно и спокойно.",
    "Корема. Нека се повдига и спуска сам.",
    "Гърдите и гърба. Всяко издишване отнася малко напрежение.",
    "Отпусни раменете. Почувствай тежестта на ръцете си върху завивката. Издишай бавно, като през сламка.",
    "Ръцете и пръстите. Топли и тежки.",
    "Шията и челюстта. Нека зъбите не се допират.",
    "Лицето, очите, челото. Всичко е меко.",
    "Цялото тяло е тежко и топло. Остави мислите да минават като облаци.",
    "Остани така. Сънят ще дойде сам.",
)

@Composable
fun RitualScreen(look: Look, startAt: Int, single: Boolean) {
    val a = LocalApp.current
    var started by remember { mutableStateOf(look != Look.C || single) }
    var idx by remember { mutableIntStateOf(startAt.coerceIn(0, ritualSteps.lastIndex)) }
    val doneSet = remember { mutableStateListOf<String>().apply { ritualSteps.take(startAt).forEach { add(it.id) } } }
    fun next() {
        doneSet.add(ritualSteps[idx].id)
        if (single || idx == ritualSteps.lastIndex) { a.markDone("ritual"); a.overlay = null } else idx++
    }
    if (!started) {
        RitualList(doneSet, idx, { idx = it; started = true }) { a.overlay = null }
        return
    }
    val st = ritualSteps[idx]
    if (st.kind == 4) { NightScreen { a.markDone("ritual"); a.overlay = null }; return }
    val sky = look == Look.B || look == Look.D
    Box(
        Modifier.fillMaxSize().background(
            if (sky) Brush.verticalGradient(0f to Color(0xFF2E2463), 0.55f to U.night, 1f to U.night)
            else SolidColor(U.night)
        )
    ) {
        if (sky) Stars(Modifier.fillMaxSize(), 12, 21, 0.5f)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Ритуал · стъпка ${idx + 1} от ${ritualSteps.size}", 13.sp, U.mute, modifier = Modifier.weight(1f), align = if (sky) TextAlign.Center else TextAlign.Start)
                RoundIconButton(Ic.CLOSE, U.card2, U.mute, 40.dp) { a.overlay = null }
            }
            if (!sky) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ritualSteps.forEachIndexed { i, _ ->
                        val c by androidx.compose.animation.animateColorAsState(when { i < idx || ritualSteps[i].id in doneSet -> U.lilac; i == idx -> U.peach; else -> U.card }, label = "pb")
                        Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c))
                    }
                }
            }
            AnimatedContent(idx, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) }, label = "rs", modifier = Modifier.weight(1f)) { i ->
                val s = ritualSteps[i]
                Column(Modifier.fillMaxSize()) {
                    if (sky) StepVisualSky(s, ::next) else StepVisualA(s, doneSet, idx)
                }
            }
            if (!sky) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Пропусни", Modifier.weight(1f), outline = true) { if (idx < ritualSteps.lastIndex && !single) idx++ else a.overlay = null }
                    PillButton("Готово", Modifier.weight(2f)) { next() }
                }
            }
        }
    }
}

/** Облик В: списък с карти преди началото. */
@Composable
private fun RitualList(done: List<String>, current: Int, onStart: (Int) -> Unit, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(U.bg).verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = BottomGap),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            H("Ритуал", 30.sp, weight = 700, modifier = Modifier.weight(1f))
            Box(Modifier.clip(RoundedCornerShape(16.dp)).background(U.card).padding(horizontal = 12.dp, vertical = 6.dp)) { T("${done.size} от ${ritualSteps.size}", 13.sp, U.moon) }
            Spacer(Modifier.width(10.dp))
            RoundIconButton(Ic.CLOSE, U.card2, U.mute, 40.dp) { onClose() }
        }
        T("Едно и също всяка вечер – така мозъкът разбира, че е време за сън.", 15.sp, U.mute)
        ritualSteps.forEachIndexed { i, s ->
            val isDone = s.id in done
            if (i == current && !isDone) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(U.peach).padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { H(s.title, 19.sp, U.ink, modifier = Modifier.weight(1f)); M(s.time, 13.sp, U.ink) }
                    T(s.text, 14.sp, U.ink)
                    PillButton("Започни", Modifier.fillMaxWidth(), bg = U.ink, fg = U.moon, height = 50.dp, icon = Ic.NEXT) { onStart(i) }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(U.card2).press { onStart(i) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDone) Box(Modifier.size(26.dp).clip(CircleShape).background(U.lilac), contentAlignment = Alignment.Center) { Ico(Ic.CHECK, U.bg, 16.dp, 2.6f) }
                    else Box(Modifier.size(26.dp).clip(CircleShape).border(2.dp, U.dim, CircleShape))
                    Spacer(Modifier.width(12.dp))
                    T(s.title, 15.sp, if (isDone) U.faint else U.text, 600, modifier = Modifier.weight(1f))
                    M(s.time, 12.sp, U.faint)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            var noise by remember { mutableStateOf(Noise.playing) }
            Row(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (noise) U.lilac.copy(alpha = 0.25f) else U.card2).press { if (noise) Noise.stop() else Noise.start(); noise = !noise }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.MUSIC, U.lilac, 18.dp); Spacer(Modifier.width(8.dp)); T(if (noise) "Розов шум · вкл." else "Розов шум", 13.sp)
            }
            Row(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(U.card2).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.PHONE, U.lilac, 18.dp); Spacer(Modifier.width(8.dp)); T("Телефонът – настрани", 13.sp)
            }
        }
    }
}

/** Облик А: стъпка с голям визуален център и списък отдолу. */
@Composable
private fun ColumnScope.StepVisualA(s: RStep, done: List<String>, idx: Int) {
    val a = LocalApp.current
    Spacer(Modifier.height(14.dp))
    H(s.title, 28.sp)
    Spacer(Modifier.height(6.dp))
    T(s.text, 15.sp, U.mute)
    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
        when (s.kind) {
            2 -> Breathing()
            3 -> ScanText(dark = true)
            1 -> {
                var t by remember { mutableStateOf(a.settings.tomorrow) }
                BasicTextField(
                    t, { t = it; a.save(a.settings.copy(tomorrow = it)) },
                    Modifier.fillMaxWidth().heightIn(min = 160.dp).clip(RoundedCornerShape(24.dp)).background(U.card2).padding(18.dp),
                    textStyle = TextStyle(color = U.text, fontSize = 16.sp, fontFamily = Body), cursorBrush = SolidColor(U.peach),
                    decorationBox = { inner -> if (t.isEmpty()) T("Обади се на…, купи…, не забравяй…", 16.sp, U.faint); inner() }
                )
            }
            else -> Lantern(U.peach, 140.dp)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(U.bg).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ritualSteps.forEachIndexed { i, r ->
            val state = when { r.id in done || i < idx -> 0; i == idx -> 1; else -> 2 }
            Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                when (state) {
                    0 -> Box(Modifier.size(26.dp).clip(CircleShape).background(U.lilac), contentAlignment = Alignment.Center) { Ico(Ic.CHECK, U.bg, 16.dp, 2.6f) }
                    1 -> Box(Modifier.size(26.dp).shadow(0.dp, CircleShape).border(5.dp, U.peach.copy(alpha = 0.2f), CircleShape).padding(5.dp).clip(CircleShape).background(U.peach))
                    else -> Box(Modifier.size(26.dp).clip(CircleShape).border(2.dp, U.dim, CircleShape))
                }
                Spacer(Modifier.width(12.dp))
                T(r.title, 15.sp, when (state) { 0 -> U.mute; 1 -> U.text; else -> U.faint }, if (state == 1) 700 else 500)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
}

/** Облик Б/Г: луна с пръстен и текст отдолу. */
@Composable
private fun ColumnScope.StepVisualSky(s: RStep, onNext: () -> Unit) {
    val a = LocalApp.current
    var paused by remember { mutableStateOf(false) }
    val total = when (s.kind) { 2 -> 114; 3 -> 600; 1 -> 300; else -> 60 }
    var left by remember { mutableIntStateOf(total) }
    LaunchedEffect(paused) { while (!paused && left > 0) { delay(1000); left-- } }
    Spacer(Modifier.height(40.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val prog = 1f - left.toFloat() / total
        Canvas(Modifier.size(250.dp)) {
            drawCircle(Color.White.copy(alpha = 0.08f), size.minDimension / 2 - 3.dp.toPx(), style = Stroke(6.dp.toPx()))
            drawArc(U.lilac, -90f, 360f * prog, false, Offset(3.dp.toPx(), 3.dp.toPx()), androidx.compose.ui.geometry.Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        }
        if (s.kind == 2) Breathing(small = true)
        else Box(Modifier.size(182.dp).shadow(40.dp, CircleShape, spotColor = Color(0xFFFFD9BD)).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFFFF3E6), Color(0xFFFFD9BD), Color(0xFFE8A98F))))) {
            Box(Modifier.offset(48.dp, (-22).dp).size(140.dp).clip(CircleShape).background(Color(0xFF2A2160)))
        }
    }
    Spacer(Modifier.height(24.dp))
    H(s.title, 26.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    M("${left / 60}:%02d от ${total / 60}:%02d".format(left % 60, total % 60), 12.sp, U.mute, Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp))
    Spacer(Modifier.weight(1f))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x1FFFFFFF)).padding(18.dp)) {
        when (s.kind) {
            3 -> ScanText(dark = true, paused = paused)
            1 -> {
                var t by remember { mutableStateOf(a.settings.tomorrow) }
                BasicTextField(
                    t, { t = it; a.save(a.settings.copy(tomorrow = it)) }, Modifier.fillMaxWidth().heightIn(min = 90.dp),
                    textStyle = TextStyle(color = U.text, fontSize = 16.sp, fontFamily = Body), cursorBrush = SolidColor(U.peach),
                    decorationBox = { inner -> if (t.isEmpty()) T("Какво остава за утре?", 16.sp, U.faint); inner() }
                )
            }
            else -> T(s.text, 16.sp, U.textSoft)
        }
    }
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Ic.PREV, Color(0x14FFFFFF), U.textSoft, 46.dp) { left = total }
        Spacer(Modifier.width(26.dp))
        Box(Modifier.press { paused = !paused }.size(68.dp).clip(CircleShape).background(U.moon), contentAlignment = Alignment.Center) {
            Ico(if (paused) Ic.PLAY else Ic.PAUSE, U.ink, 28.dp, 2.6f)
        }
        Spacer(Modifier.width(26.dp))
        RoundIconButton(Ic.NEXT, Color(0x14FFFFFF), U.textSoft, 46.dp) { onNext() }
    }
}

/** Дишане 4-7-8 с дишащ кръг. */
@Composable
fun Breathing(small: Boolean = false) {
    var phase by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(4) }
    var cycle by remember { mutableIntStateOf(1) }
    val sc = remember { Animatable(0.72f) }
    LaunchedEffect(Unit) {
        while (cycle <= 4) {
            phase = 0
            val j1 = launch { for (i in 4 downTo 1) { count = i; delay(1000) } }
            sc.animateTo(1f, tween(4000, easing = FastOutSlowInEasing)); j1.join()
            phase = 1; for (i in 7 downTo 1) { count = i; delay(1000) }
            phase = 2
            val j2 = launch { for (i in 8 downTo 1) { count = i; delay(1000) } }
            sc.animateTo(0.72f, tween(8000, easing = LinearOutSlowInEasing)); j2.join()
            cycle++
        }
        phase = 3
    }
    val label = listOf("Вдишай", "Задръж", "Издишай", "Готово")[phase]
    val d = if (small) 182.dp else 250.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(d), contentAlignment = Alignment.Center) {
            if (!small) {
                Box(Modifier.fillMaxSize().scale(sc.value).clip(CircleShape).background(U.lilac.copy(alpha = 0.10f)))
                Box(Modifier.fillMaxSize().padding(28.dp).scale(sc.value).clip(CircleShape).background(U.lilac.copy(alpha = 0.16f)))
            }
            Box(
                Modifier.fillMaxSize().padding(if (small) 0.dp else 58.dp).scale(if (small) sc.value else 0.85f + 0.15f * sc.value)
                    .shadow(30.dp, CircleShape, spotColor = U.peach).clip(CircleShape).background(U.orb),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(label, 17.sp, U.ink, 700)
                    if (phase < 3) T("$count", 38.sp, U.ink, 600, Display, lineHeight = 40.sp)
                }
            }
        }
        if (!small) {
            Spacer(Modifier.height(4.dp))
            T("Цикъл ${minOf(cycle, 4)} от 4 · около 2 мин", 13.sp, U.faint)
        }
    }
}

@Composable
private fun ScanText(dark: Boolean, paused: Boolean = false) {
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(paused) { while (!paused && i < scanLines.lastIndex) { delay(45_000); i++ } }
    AnimatedContent(i, transitionSpec = { fadeIn(tween(900)) togetherWith fadeOut(tween(600)) }, label = "scan") { k ->
        T(scanLines[k], 17.sp, if (dark) U.textSoft else U.plum, 500, lineHeight = 25.sp)
    }
}

/** Нощният екран: без часовник, почти черен. Две докосвания за изход. */
@Composable
fun NightScreen(onExit: () -> Unit) {
    val ctx = LocalContext.current
    var noise by remember { mutableStateOf(Noise.playing) }
    var taps by remember { mutableIntStateOf(0) }
    val fade = remember { Animatable(1f) }
    DisposableEffect(Unit) {
        val w = (ctx as? Activity)?.window
        val lp = w?.attributes
        val old = lp?.screenBrightness ?: -1f
        w?.let { it.attributes = it.attributes.apply { screenBrightness = 0.02f }; it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        onDispose { w?.let { it.attributes = it.attributes.apply { screenBrightness = old }; it.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    }
    LaunchedEffect(Unit) { delay(8000); fade.animateTo(0.25f, tween(6000)) }
    LaunchedEffect(taps) { if (taps == 1) { delay(1500); taps = 0 } }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerTap { taps++; if (taps >= 2) onExit() }, contentAlignment = Alignment.Center) {
        Column(Modifier.alpha(fade.value), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(90.dp).clip(CircleShape).background(Color(0xFF2A2140))) {
                Box(Modifier.offset(26.dp, (-12).dp).size(76.dp).clip(CircleShape).background(Color.Black))
            }
            Spacer(Modifier.height(24.dp))
            T("Лека нощ", 20.sp, Color(0xFF6B5F99), 600, Display)
            Spacer(Modifier.height(8.dp))
            T(if (taps == 1) "Докосни пак за изход" else "Не гледай часа. Сънят ще дойде.", 14.sp, Color(0xFF4F466F))
            Spacer(Modifier.height(30.dp))
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF15111F)).press { if (noise) Noise.stop() else Noise.start(); noise = !noise }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { Ico(Ic.MUSIC, Color(0xFF6B5F99), 18.dp); Spacer(Modifier.width(8.dp)); T(if (noise) "Розов шум · вкл." else "Розов шум", 14.sp, Color(0xFF6B5F99)) }
        }
    }
}
