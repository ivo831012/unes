@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package bg.anastasov.unes.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.Overlay
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

fun iconOf(k: String) = when (k) {
    "sun" -> Ic.SUN; "cup" -> Ic.CUP; "clock" -> Ic.CLOCK; "run" -> Ic.RUN; "food" -> Ic.FOOD; "lamp" -> Ic.LAMP
    "drop" -> Ic.DROP; "phone" -> Ic.PHONE; "moon" -> Ic.MOON; "bell" -> Ic.BELL; "music" -> Ic.MUSIC; "wave" -> Ic.WAVE
    "spark" -> Ic.SPARK; "temp" -> Ic.TEMP; "glass" -> Ic.GLASS; "leaf" -> Ic.LEAF; "bed" -> Ic.BED; "wind" -> Ic.WIND
    "heart" -> Ic.HEART; else -> Ic.SPARK
}

/** Отстъп за долната лента. */
val BottomGap = 120.dp

@Composable
fun Screen(bg: Color = Color.Transparent, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = BottomGap),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content
    )
}

fun hourAngle(h: Double) = Math.toRadians(h / 24.0 * 360.0 - 90.0)
fun hoursOf(t: LocalDateTime) = t.hour + t.minute / 60.0

/** 24-часовият циферблат: сън, ден, стъпки и стрелка „сега“. */
@Composable
fun Dial(size: Dp, a: bg.anastasov.unes.AppState = LocalApp.current) {
    val s = a.settings
    val now = a.now
    val d = Plan.dayOf(s, now)
    val steps = Plan.steps(s, d)
    val bed = Plan.nextBed(s, now)
    val wake = Plan.wakeAt(s, bed.toLocalDate().plusDays(if (bed.hour >= 12) 1 else 0))
    val toBed = Plan.until(now, bed)
    val pulse = rememberInfiniteTransition(label = "p").animateFloat(0f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "pp")
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val k = this.size.minDimension / 300f
            val c = Offset(this.size.width / 2, this.size.height / 2)
            val R = 118f * k; val sw = 24f * k
            fun pt(h: Double, r: Float) = Offset(c.x + r * cos(hourAngle(h)).toFloat(), c.y + r * sin(hourAngle(h)).toFloat())
            val box = Size(2 * R, 2 * R); val tl = Offset(c.x - R, c.y - R)
            drawCircle(U.card, R, c, style = Stroke(sw))
            val wH = hoursOf(wake); val bH = hoursOf(bed)
            val dayStart = wH; val daySweep = ((hoursOf(steps.first { it.id == "dim" }.at) - wH + 24) % 24)
            drawArc(U.moon.copy(alpha = 0.10f), (dayStart * 15 - 90).toFloat(), (daySweep * 15).toFloat(), false, tl, box, style = Stroke(sw))
            val sleepSweep = ((wH - bH + 24) % 24) * 15 * appear.value
            drawArc(Brush.linearGradient(listOf(U.lilac, U.pink), tl, Offset(tl.x + 2 * R, tl.y + 2 * R)), (bH * 15 - 90).toFloat(), sleepSweep.toFloat(), false, tl, box, style = Stroke(sw, cap = StrokeCap.Round))
            for (h in 0 until 24) {
                val p1 = pt(h.toDouble(), R - 22 * k); val p2 = pt(h.toDouble(), R - (if (h % 6 == 0) 33 else 27) * k)
                drawLine(U.track, p1, p2, 2f * k, StrokeCap.Round)
            }
            steps.filter { it.id !in setOf("wake", "sleep", "nap") }.forEach { st ->
                val col = when { st.id == "light" -> U.moon; st.evening && st.id != "dinner" -> U.peach; else -> U.lilac }
                val p = pt(hoursOf(st.at), R)
                drawCircle(U.bg, 7.5f * k, p); drawCircle(col, 5f * k, p)
            }
            val nh = hoursOf(now)
            val n1 = pt(nh, R - 36 * k); val n2 = pt(nh, R)
            drawLine(Color.White, n1, n2, 3f * k, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = 0.18f * pulse.value), 18f * k, n2)
            drawCircle(Color.White, 10f * k, n2)
        }
        // числата
        Box(Modifier.fillMaxSize()) {
            listOf(0 to "00", 6 to "06", 12 to "12", 18 to "18").forEach { (h, t) ->
                val r = (118 - 46) / 300f
                val x = 0.5f + r * cos(hourAngle(h.toDouble())).toFloat(); val y = 0.5f + r * sin(hourAngle(h.toDouble())).toFloat()
                Box(Modifier.fillMaxSize().wrapContentSize(Alignment.TopStart).offset(size * x - 9.dp, size * y - 8.dp)) { M(t, 11.sp, U.faint) }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val sleeping = toBed > s.sleepNeed + 120 || toBed < 0
            if (toBed in 0..(18 * 60)) {
                H(Plan.span(toBed), (34 * size.value / 300).sp)
                T("до лягане", 13.sp, U.mute)
            } else {
                H(Plan.hm(bed), (34 * size.value / 300).sp)
                T("лягане", 13.sp, U.mute)
            }
            Spacer(Modifier.height(4.dp))
            T("${Plan.spanWords(s.sleepNeed.toLong())} сън · ${Plan.cycles(s.sleepNeed)} цикъла", 12.5.sp, U.moon)
            if (sleeping) Unit
        }
    }
}

/** Звезди върху тъмен фон. */
@Composable
fun Stars(modifier: Modifier = Modifier, count: Int = 14, seed: Int = 3, maxY: Float = 1f) {
    val tw = rememberInfiniteTransition(label = "st").animateFloat(0.4f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "stt")
    val pts = remember { val r = kotlin.random.Random(seed); List(count) { Triple(r.nextFloat(), r.nextFloat() * maxY, 0.9f + r.nextFloat() * 0.9f) } }
    Canvas(modifier.fillMaxSize()) {
        pts.forEachIndexed { i, (x, y, rr) ->
            val a = if (i % 3 == 0) tw.value else 0.75f
            drawCircle(Color.White.copy(alpha = a * 0.85f), rr * density, Offset(x * size.width, y * size.height))
        }
    }
}

@Composable
fun StepIconBox(st: Step, size: Dp = 48.dp, bg: Color = U.peach, fg: Color = U.ink) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(bg), contentAlignment = Alignment.Center) { Ico(iconOf(st.icon), fg, size / 2) }
}

/** Карта „следваща стъпка“ (облик А). */
@Composable
fun NextStepRow(st: Step, now: LocalDateTime, onClick: () -> Unit) {
    val mins = Plan.until(now, st.at)
    Card(onClick = onClick, pad = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepIconBox(st)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T("След ${Plan.spanWords(mins)} · ${Plan.hm(st.at)}", 12.5.sp, U.peachSoft, 600)
                T(st.title, 16.sp, weight = 700)
                T(st.text.substringBefore('.') + ".", 13.sp, U.mute, maxLines = 2)
            }
            Ico(Ic.CHEV, U.faint, 20.dp)
        }
    }
}

/** Лист с подробности за стъпка. */
@Composable
fun StepSheet(id: String) {
    val a = LocalApp.current
    val st = (Plan.steps(a.settings, a.day()) + Plan.steps(a.settings, a.day().plusDays(1))).firstOrNull { it.id == id } ?: return
    Sheet({ a.overlay = null }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepIconBox(st, 56.dp)
            Spacer(Modifier.width(14.dp))
            Column { M(Plan.hm(st.at), 13.sp, U.peachSoft); H(st.title, 22.sp) }
        }
        Spacer(Modifier.height(14.dp))
        T(st.text, 16.sp, U.textSoft)
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            st.tags.forEach { Chip(it, U.textSoft, U.dim) }
        }
        Spacer(Modifier.height(20.dp))
        val done = a.isDone(st.id)
        if (st.id == "ritual" || st.id == "sleep") {
            PillButton("Започни ритуала", Modifier.fillMaxWidth(), icon = Ic.PLAY) { a.overlay = Overlay.Ritual() }
        } else {
            PillButton(if (done) "Отбелязано" else "Готово", Modifier.fillMaxWidth(), bg = if (done) U.lilac else U.peach, icon = Ic.CHECK) {
                a.markDone(st.id, !done); if (!done) a.overlay = null
            }
        }
    }
}

/** Колело за избор на число. */
@Composable
fun Wheel(values: List<Int>, value: Int, label: (Int) -> String, onChange: (Int) -> Unit, big: Int = 72, small: Int = 30) {
    val itemH = (big * 1.15).dp
    val start = values.indexOf(value).coerceAtLeast(0)
    val st = rememberLazyListState(start)
    val fling = rememberSnapFlingBehavior(st)
    val center by remember { derivedStateOf { st.firstVisibleItemIndex + if (st.firstVisibleItemScrollOffset > st.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.div(2) ?: 0) 1 else 0 } }
    val cb by rememberUpdatedState(onChange)
    val cur by rememberUpdatedState(value)
    LaunchedEffect(center, st.isScrollInProgress) {
        if (!st.isScrollInProgress) values.getOrNull(center)?.let { if (it != cur) cb(it) }
    }
    Box(Modifier.height(itemH * 3).width((big * 1.9).dp)) {
        LazyColumn(state = st, flingBehavior = fling, contentPadding = PaddingValues(vertical = itemH), horizontalAlignment = Alignment.CenterHorizontally) {
            items(values.size) { i ->
                val sel = i == center
                Box(Modifier.height(itemH).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    T(label(values[i]), if (sel) big.sp else small.sp, if (sel) U.text else U.track, 600, Display, align = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}

/** Часове и минути на колела. */
@Composable
fun TimeWheels(min: Int, big: Int = 72, small: Int = 30, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        Wheel((0..23).toList(), min / 60, { "%02d".format(it) }, { onChange(it * 60 + min % 60) }, big, small)
        T(":", (big * 0.7).sp, U.peach, 600, Display)
        Wheel((0..55 step 5).toList(), (min % 60) / 5 * 5, { "%02d".format(it) }, { onChange((min / 60) * 60 + it) }, big, small)
    }
}

@Composable
fun Stepper(text: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundIconButton(Ic.MINUS, U.card2, U.lilac, 38.dp) { onMinus() }
        T(text, 17.sp, U.text, 600, Display, Modifier.widthIn(min = 70.dp), align = TextAlign.Center)
        RoundIconButton(Ic.PLUS, U.card2, U.lilac, 38.dp) { onPlus() }
    }
}

/** Ръчно въвеждане на нощта. */
@Composable
fun AddNightSheet() {
    val a = LocalApp.current
    val s = a.settings
    val today = a.now.toLocalDate()
    var bed by remember { mutableIntStateOf(((Plan.wakeMin(s, today) - s.sleepNeed) + 1440) % 1440) }
    var wake by remember { mutableIntStateOf(Plan.wakeMin(s, today)) }
    var q by remember { mutableIntStateOf(a.lastNight()?.quality?.takeIf { it >= 0 } ?: 2) }
    Sheet({ a.overlay = null }) {
        H("Как спа снощи?", 22.sp)
        T("Приблизително е достатъчно. Не гледай часа нощем – въведи го сутрин.", 14.sp, U.mute)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            T("Легнах", 15.sp, weight = 600); Stepper(Plan.hm(bed), { bed = (bed - 15 + 1440) % 1440 }, { bed = (bed + 15) % 1440 })
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            T("Станах", 15.sp, weight = 600); Stepper(Plan.hm(wake), { wake = (wake - 15 + 1440) % 1440 }, { wake = (wake + 15) % 1440 })
        }
        Spacer(Modifier.height(16.dp))
        Faces(q, dark = true) { q = it }
        Spacer(Modifier.height(18.dp))
        PillButton("Запиши", Modifier.fillMaxWidth(), icon = Ic.CHECK) {
            val z = ZoneId.systemDefault()
            val wakeT = today.atStartOfDay().plusMinutes(wake.toLong())
            var bedT = today.atStartOfDay().plusMinutes(bed.toLong())
            if (!bedT.isBefore(wakeT)) bedT = bedT.minusDays(1)
            val old = a.nights.firstOrNull { it.key == today.toString() }
            if (old != null && old.source == "hc") a.upsertNight(old.copy(quality = q))
            else a.upsertNight(Night(today.toString(), bedT.atZone(z).toInstant().toEpochMilli(), wakeT.atZone(z).toInstant().toEpochMilli(), q))
            a.overlay = null
        }
    }
}

val faceNames = listOf("Зле", "Средно", "Добре", "Чудесно")

@Composable
fun Faces(q: Int, dark: Boolean, onPick: (Int) -> Unit) {
    val bgs = if (dark) listOf(U.card2, U.card2, U.card2, U.card2) else listOf(Color(0xFFF6D6D2), Color(0xFFF8E3CC), Color(0xFFFFD9BD), Color(0xFFE0D8FF))
    val ink = if (dark) U.text else U.plum
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        faceNames.forEachIndexed { i, n ->
            val sel = i == q
            val m = Modifier.weight(1f).height(92.dp).clip(RoundedCornerShape(24.dp))
                .background(if (dark && sel) U.lilac.copy(alpha = 0.22f) else bgs[i])
                .then(if (sel) Modifier.border(2.dp, if (dark) U.lilac else U.plum, RoundedCornerShape(24.dp)) else Modifier)
                .press { onPick(i) }
            Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Face(i, ink, if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                T(n, 13.sp, ink, 600)
            }
        }
    }
}

@Composable
fun Face(i: Int, ink: Color, fill: Color) {
    Canvas(Modifier.size(34.dp)) {
        val k = size.minDimension / 34f
        drawCircle(fill, 15 * k)
        drawCircle(ink, 1.8f * k, Offset(12 * k, 14 * k)); drawCircle(ink, 1.8f * k, Offset(22 * k, 14 * k))
        val p = Path()
        when (i) {
            0 -> { p.moveTo(11 * k, 24 * k); p.quadraticTo(17 * k, 19 * k, 23 * k, 24 * k) }
            1 -> { p.moveTo(11 * k, 22 * k); p.lineTo(23 * k, 22 * k) }
            2 -> { p.moveTo(11 * k, 21 * k); p.quadraticTo(17 * k, 25 * k, 23 * k, 21 * k) }
            else -> { p.moveTo(10 * k, 20 * k); p.quadraticTo(17 * k, 27 * k, 24 * k, 20 * k) }
        }
        drawPath(p, ink, style = Stroke(2 * k, cap = StrokeCap.Round))
    }
}

/** Хипнограма. */
@Composable
fun Hypno(n: Night, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(66.dp)) {
        if (n.stages.isEmpty()) return@Canvas
        val span = (n.wake - n.bed).toFloat()
        val rowH = size.height / 4
        n.stages.forEach { sg ->
            val x1 = (sg.start - n.bed) / span * size.width; val x2 = (sg.end - n.bed) / span * size.width
            val row = when (sg.stage) { 0 -> 0; 1 -> 1; 2 -> 2; else -> 3 }
            val col = when (sg.stage) { 0 -> U.mute; 1 -> U.peach; 2 -> U.lilac; else -> Color(0xFF6B4FD8) }
            drawRoundRect(col, Offset(x1, row * rowH + rowH * 0.2f), Size(maxOf(3f, x2 - x1 - 2f), rowH * 0.6f), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
        }
    }
}

@Composable
fun HypnoAxis(n: Night) {
    val span = n.wake - n.bed
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0..4) M(Plan.hm(n.bed + span * i / 4), 11.sp, U.faint)
    }
}

/** Празно състояние на „Сън“. */
@Composable
fun NoNight(light: Boolean = false) {
    val a = LocalApp.current
    Card(color = if (light) Color.White else U.card2) {
        Ico(Ic.MOON, if (light) U.violet else U.lilac, 30.dp)
        Spacer(Modifier.height(10.dp))
        T("Още няма данни за снощи", 17.sp, if (light) U.plum else U.text, 700)
        T(
            if (a.hcLinked) "Часовникът още не е синхронизирал. Отвори приложението му или добави нощта ръчно."
            else "Свържи часовника си или добави нощта ръчно – отнема 10 секунди.", 14.sp, if (light) U.plumSoft else U.mute
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Добави ръчно", Modifier.weight(1f), height = 48.dp, icon = Ic.EDIT) { a.overlay = Overlay.AddNight }
            if (!a.hcLinked && Watches.all.firstOrNull { it.id == a.settings.watch }?.hc != false)
                PillButton("Часовник", Modifier.weight(1f), bg = U.lilac, fg = U.bg, height = 48.dp, icon = Ic.WATCH) { a.overlay = Overlay.Watch }
        }
    }
}

@Composable
fun SmallPill(text: String, icon: String, bg: Color = U.card, fg: Color = U.moon, onClick: () -> Unit) {
    Row(
        Modifier.press(onClick = onClick).height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { Ico(icon, fg, 18.dp); Spacer(Modifier.width(8.dp)); T(text, 14.sp, fg, 600) }
}

fun nowNightKeyLabel(n: Night) = "${Plan.hm(n.bed)} – ${Plan.hm(n.wake)}"

@Composable
fun rememberCtx() = LocalContext.current
