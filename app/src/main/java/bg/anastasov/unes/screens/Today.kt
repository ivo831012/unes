@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package bg.anastasov.unes.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.AppState
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.Overlay
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*

@Composable
fun TodayScreen(look: Look) {
    when (look) {
        Look.A -> TodayA()
        Look.B -> TodayB()
        Look.C -> TodayC()
        Look.D -> TodayD()
    }
}

/** Стъпките, които остават до лягане (или първите за утре). */
fun upcoming(a: AppState): List<Step> {
    val d = a.day()
    val all = Plan.steps(a.settings, d) + Plan.steps(a.settings, d.plusDays(1))
    return all.filter { it.at.isAfter(a.now.minusMinutes(20)) && !a.isDoneAt(it) && it.id != "sleep" && it.id != "wake" }.take(5)
}

fun AppState.isDoneAt(st: Step) = done.contains("${st.at.toLocalDate().let { if (st.at.hour < 5) it.minusDays(1) else it }}:${st.id}")

@Composable
private fun AlarmPill(bg: Color = U.card) {
    val a = LocalApp.current
    val t = Alarms.nextRing(a.settings, a.now)
    SmallPill(if (t != null) Plan.hm(t) else "Будилник", Ic.BELL, bg, if (t != null) U.moon else U.mute) { a.overlay = Overlay.Alarm }
}

@Composable
private fun Header(dateColor: Color = U.mute, pillBg: Color = U.card) {
    val a = LocalApp.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            M(Plan.dateLine(a.now.toLocalDate()), 12.sp, dateColor)
            Spacer(Modifier.height(4.dp))
            H(Plan.greeting(a.now.toLocalTime()), 24.sp)
        }
        AlarmPill(pillBg)
    }
}

// ---------------- А · Циферблат ----------------
@Composable
fun TodayA() {
    val a = LocalApp.current
    Screen(U.bg) {
        Header()
        Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) { Dial(300.dp) }
        upcoming(a).firstOrNull()?.let { st -> NextStepRow(st, a.now) { a.overlay = Overlay.Step(st.id) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val n = a.lastNight()
            Card(Modifier.weight(1f), U.card2, 22.dp, PaddingValues(14.dp), onClick = { a.tab = Tab.SLEEP }) {
                T("Снощи", 12.5.sp, U.mute)
                if (n != null) {
                    val sc = Plan.score(n, a.settings)
                    Row(verticalAlignment = Alignment.Bottom) { H("$sc", 26.sp); T(" /100", 13.sp, U.mute, modifier = Modifier.padding(bottom = 4.dp)) }
                    T(Plan.verdict(sc), 12.5.sp, U.lilac)
                } else {
                    H("—", 26.sp); T("добави нощта", 12.5.sp, U.lilac)
                }
            }
            Card(Modifier.weight(1f), U.card2, 22.dp, PaddingValues(14.dp)) {
                val h = a.hrv
                if (h != null) {
                    T("Възстановяване", 12.5.sp, U.mute)
                    Row(verticalAlignment = Alignment.Bottom) { H("${h.first.toInt()}", 26.sp); T(" ms", 13.sp, U.mute, modifier = Modifier.padding(bottom = 4.dp)) }
                    val diff = ((h.first - h.second) / h.second * 100).toInt()
                    T(if (diff >= 0) "HRV над обичайното" else "HRV с $diff % под обичайното", 12.5.sp, U.lilac)
                } else {
                    T("Довечера", 12.5.sp, U.mute)
                    H(Plan.hm(Plan.nextBed(a.settings, a.now)), 26.sp)
                    T("лягане", 12.5.sp, U.lilac)
                }
            }
        }
    }
}

// ---------------- Б · Небосвод ----------------
@Composable
fun SkyHeader(height: androidx.compose.ui.unit.Dp) {
    val glow = rememberInfiniteTransition(label = "g").animateFloat(0.55f, 0.8f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "gg")
    val rise = remember { Animatable(30f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, tween(1400, easing = FastOutSlowInEasing)) }
    Box(Modifier.fillMaxWidth().height(height).background(Brush.verticalGradient(listOf(Color(0xFF221A4F), Color(0xFF5B3A82), Color(0xFFB4628C), U.peach)))) {
        Canvas(Modifier.fillMaxSize()) {
            val h = size.height; val w = size.width; val k = w / 390f
            val sun = Offset(196f * k, h - 72f * k + rise.value * k)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD9BD).copy(alpha = glow.value), Color.Transparent), sun, 90f * k), 90f * k, sun)
            drawCircle(Color(0xFFFFD9BD), 46f * k, sun)
            fun hill(y0: Float, c1x: Float, c1y: Float, x1: Float, y1: Float, x2: Float, y2: Float, col: Color) {
                val p = Path().apply {
                    moveTo(0f, h - y0 * k)
                    quadraticTo(c1x * k, h - c1y * k, x1 * k, h - y1 * k)
                    quadraticTo((2 * x1 - c1x) * k, h - (2 * y1 - c1y) * k, x2 * k, h - y2 * k)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(p, col)
            }
            hill(80f, 100f, 130f, 200f, 90f, 390f, 104f, Color(0xFF7D4A85))
            hill(44f, 130f, 98f, 250f, 54f, 390f, 60f, Color(0xFF4A2F6E))
            val p = Path().apply { moveTo(0f, h - 14f * k); quadraticTo(190f * k, h - 50f * k, w, h - 20f * k); lineTo(w, h); lineTo(0f, h); close() }
            drawPath(p, Color(0xFF1D1838))
            // луна
            drawCircle(Color(0xFFFFF3E6), 13f * k, Offset(308f * k, 95f * k))
            drawCircle(Color(0xFF3A2766), 11f * k, Offset(314f * k, 90f * k))
        }
        Stars(Modifier.fillMaxSize(), 10, 5, 0.5f)
    }
}

@Composable
fun TodayB() {
    val a = LocalApp.current
    val s = a.settings
    val bed = Plan.nextBed(s, a.now)
    val alarm = Alarms.nextRing(s, a.now)
    Box(Modifier.fillMaxSize().background(Color(0xFF17132F))) {
        SkyHeader(372.dp)
        Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 26.dp)) {
            T("${Plan.dayName(a.now.toLocalDate())} ${Plan.partOfDay(a.now.toLocalTime())}", 14.sp, Color.White.copy(alpha = 0.8f))
            T(Plan.hm(a.now), 64.sp, U.text, 500, Display, spacing = (-2).sp, lineHeight = 66.sp)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x5917132F)).press { a.overlay = Overlay.Alarm }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ico(Ic.MOON, U.text, 16.dp); Spacer(Modifier.width(8.dp))
                T("Сън след ${Plan.spanWords(Plan.until(a.now, bed))}" + (alarm?.let { " · будилник ${Plan.hm(it)}" } ?: ""), 14.sp)
            }
        }
        Column(
            Modifier.fillMaxSize().padding(top = 344.dp).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(Color(0xFF17132F))
                .verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = BottomGap)
        ) {
            val d = a.day()
            val evening = a.now.hour >= 14 || a.now.isAfter(Plan.steps(s, d).first { it.id == "move" }.at)
            H(if (evening) "Пътят до съня" else "Денят", 19.sp)
            Spacer(Modifier.height(16.dp))
            val list = if (evening) Plan.eveningSteps(s, d) else Plan.steps(s, d).filter { !it.evening || it.id == "dinner" }
            val nowId = list.firstOrNull { it.at.isAfter(a.now) && !a.isDoneAt(it) }?.id
            list.forEachIndexed { i, st ->
                val state = when { a.isDoneAt(st) || (st.at.isBefore(a.now) && st.id != nowId) -> 0; st.id == nowId -> 1; else -> 2 }
                TimelineRow(st, state, i == list.lastIndex) { a.overlay = Overlay.Step(st.id) }
            }
        }
    }
}

@Composable
private fun TimelineRow(st: Step, state: Int, last: Boolean, onClick: () -> Unit) {
    val col = when (state) { 0 -> U.faint; 1 -> U.text; else -> U.textSoft }
    Box(Modifier.fillMaxWidth().press(haptic = false, onClick = onClick)) {
        if (!last) Box(Modifier.padding(start = 6.dp, top = 20.dp).width(2.dp).height(30.dp).background(U.line))
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.Top) {
            val dotMod = Modifier.padding(top = 4.dp).size(14.dp).clip(CircleShape)
            when (state) {
                0 -> Box(dotMod.background(U.lilac))
                1 -> Box(Modifier.padding(top = 4.dp).size(14.dp)) {
                    Box(Modifier.requiredSize(26.dp).clip(CircleShape).background(U.peach.copy(alpha = 0.22f)).align(Alignment.Center))
                    Box(Modifier.size(14.dp).clip(CircleShape).background(U.peach))
                }
                else -> Box(dotMod.background(Color.Transparent).then(Modifier.drawRing(U.track)))
            }
            Spacer(Modifier.width(14.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                T(st.title, 15.5.sp, col, if (state == 1) 700 else 500, modifier = Modifier.weight(1f, fill = false))
                if (state == 1) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(U.peach.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp)) { T("сега", 12.sp, U.peachSoft) }
                }
                Spacer(Modifier.weight(1f))
                M(Plan.hm(st.at), 13.sp, col)
            }
        }
    }
}

fun Modifier.drawRing(c: Color) = this.drawBehind {
    drawCircle(c, size.minDimension / 2 - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
}

// ---------------- В · Карти ----------------
@Composable
fun StepCardBody(st: Step, a: AppState, big: Boolean) {
    Box(Modifier.fillMaxSize()) {
        M("${Plan.hm(st.at)} · " + (Plan.until(a.now, st.at).let { if (it >= 0) "след ${Plan.spanWords(it)}" else "сега" }), 13.sp, Color(0xFF3A2440),
            Modifier.align(Alignment.TopEnd).padding(top = if (big) 18.dp else 14.dp, end = 22.dp))
        Column(Modifier.padding(start = if (big) 24.dp else 22.dp, end = if (big) 24.dp else 22.dp, top = if (big) 70.dp else 62.dp), verticalArrangement = Arrangement.spacedBy(if (big) 12.dp else 6.dp)) {
            H(st.title, if (big) 28.sp else 23.sp, U.ink)
            T(if (big) st.text else st.text.substringBefore('.') + ".", if (big) 15.sp else 14.sp, U.inkSoft, maxLines = if (big) 4 else 2)
            if (big) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { st.tags.forEach { Chip(it) } }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(if (big) 18.dp else 16.dp).fillMaxWidth().height(if (big) 56.dp else 52.dp)
                .clip(RoundedCornerShape(28.dp)).background(U.cream).press {
                    if (st.id == "ritual") a.overlay = Overlay.Ritual() else a.markDone(st.id)
                },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
        ) {
            Ico(if (st.id == "ritual") Ic.PLAY else Ic.CHECK, U.ink, 20.dp, 2.4f); Spacer(Modifier.width(10.dp))
            T(if (st.id == "ritual") "Започни" else "Готово", 16.sp, U.ink, 700)
        }
    }
}

@Composable
fun TodayC() {
    val a = LocalApp.current
    val s = a.settings
    val bed = Plan.nextBed(s, a.now)
    val list = upcoming(a)
    Screen(U.bg) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Bottom) {
            H(if (a.now.hour in 4..14) "Днес\nсутрин" else "Тази\nвечер", 32.sp, weight = 700, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                H(Plan.span(Plan.until(a.now, bed)), 22.sp, U.moon)
                T("до лягане", 12.5.sp, U.mute)
            }
        }
        if (list.isEmpty()) {
            NotchCard(U.peachCard, "Лека нощ", Ic.MOON, 360.dp, Modifier.padding(horizontal = 6.dp)) {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 70.dp)) { H("Време за сън", 28.sp, U.ink); T("Всичко за днес е готово.", 15.sp, U.inkSoft) }
            }
        } else {
            val pager = rememberPagerState { list.size }
            HorizontalPager(pager, pageSpacing = 12.dp, contentPadding = PaddingValues(horizontal = 6.dp)) { p ->
                NotchCard(U.peachCard, if (p == 0) "Следва" else "После", iconOf(list[p].icon), 360.dp) { StepCardBody(list[p], a, true) }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Dots(list.size, pager.currentPage) }
        }
        Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(Modifier.weight(1f), U.lilac, 26.dp, PaddingValues(horizontal = 16.dp, vertical = 14.dp), onClick = { a.overlay = Overlay.Step("sleep") }) {
                T("Сън", 13.sp, U.bg, 600); H(Plan.hm(bed), 24.sp, U.bg)
            }
            val alarm = Alarms.nextRing(s, a.now)
            Card(Modifier.weight(1f), U.card, 26.dp, PaddingValues(horizontal = 16.dp, vertical = 14.dp), onClick = { a.overlay = Overlay.Alarm }) {
                T("Будилник", 13.sp, U.mute, 600); H(alarm?.let { Plan.hm(it) } ?: "изкл.", 24.sp)
            }
        }
    }
}

// ---------------- Г · Комбинация ----------------
@Composable
fun TodayD() {
    val a = LocalApp.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFF3A2A6A), 0.34f to Color(0xFF241C4E), 0.6f to U.bg, 1f to U.bg))) {
        Stars(Modifier.fillMaxWidth().height(300.dp), 8, 9)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
                .padding(start = 28.dp, end = 28.dp, top = 22.dp, bottom = BottomGap),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Header(Color(0xFFC9BFFF), Color(0xD92B2452))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Dial(262.dp) }
            val st = upcoming(a).firstOrNull()
            if (st != null) NotchCard(U.peachCard, "Следва", iconOf(st.icon), 236.dp) { StepCardBody(st, a, false) }
        }
    }
}
