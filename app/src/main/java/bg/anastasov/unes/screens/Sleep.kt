package bg.anastasov.unes.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.Overlay
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*
import java.time.LocalDate

@Composable
fun SleepScreen(look: Look) {
    when (look) {
        Look.A -> SleepA()
        Look.C -> SleepC()
        else -> SleepB()
    }
}

@Composable
private fun AddPill(light: Boolean = false) {
    val a = LocalApp.current
    SmallPill("Ръчно", Ic.EDIT, if (light) Color.White else U.card, if (light) U.plum else U.moon) { a.overlay = Overlay.AddNight }
}

@Composable
private fun StageTile(name: String, v: Int, color: Color, norm: String, modifier: Modifier) {
    Card(modifier, U.card2, 20.dp, PaddingValues(12.dp)) {
        T(name, 12.sp, U.mute)
        H("$v%", 20.sp, color, 500)
        T(norm, 11.5.sp, U.faint)
    }
}

@Composable
private fun Insight(bg: Color = U.card, fg: Color = U.text, icon: Color = U.peach, title: String? = null) {
    val a = LocalApp.current
    val text = Plan.insight(a.nights, a.settings) ?: "След 3 нощи тук ще видиш какво ти помага да спиш по-добре."
    Card(color = bg, radius = 22.dp, pad = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Ico(Ic.SPARK, icon, 22.dp); Spacer(Modifier.width(12.dp))
            Column {
                if (title != null) T(title, 15.sp, fg, 700)
                T(text, 14.sp, fg)
            }
        }
    }
}

// ---------- А ----------
@Composable
fun SleepA() {
    val a = LocalApp.current
    val n = a.lastNight()
    Screen(U.bg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                M(if (n != null) "СНОЩИ · ${nowNightKeyLabel(n)}" else "СНОЩИ", 12.sp)
                Spacer(Modifier.height(4.dp))
                H(if (n != null) Plan.verdict(Plan.score(n, a.settings)) else "Сън", 24.sp)
            }
            AddPill()
        }
        if (n == null) { NoNight(); Insight(); return@Screen }
        val sc = Plan.score(n, a.settings)
        val anim = remember { Animatable(0f) }
        LaunchedEffect(sc) { anim.animateTo(sc / 100f, tween(1200, easing = FastOutSlowInEasing)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(118.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 13.dp.toPx()
                    drawCircle(U.card, size.minDimension / 2 - sw / 2, style = Stroke(sw))
                    drawArc(U.lilac, -90f, 360f * anim.value, false, androidx.compose.ui.geometry.Offset(sw / 2, sw / 2),
                        androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Butt))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { H("$sc", 32.sp); T("от 100", 12.sp, U.mute) }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                T(Plan.summary(n, a.settings), 15.sp, lineHeight = 21.sp)
                T(Plan.todayTip(a.settings, a.now), 15.sp, U.peachSoft, lineHeight = 21.sp)
            }
        }
        if (n.hasStages) {
            Card(color = U.card2, radius = 24.dp) {
                Row { T("Фази", 13.sp, U.mute, modifier = Modifier.weight(1f)); T("от ${Health.sourceName(a.settings.watch)}", 13.sp, U.mute) }
                Spacer(Modifier.height(10.dp))
                Hypno(n)
                Spacer(Modifier.height(8.dp))
                HypnoAxis(n)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StageTile("Лек", Plan.pct(n.light, n), U.lilac, "норма 50–60", Modifier.weight(1f))
                StageTile("Дълбок", Plan.pct(n.deep, n), U.peach, "норма ~15", Modifier.weight(1f))
                StageTile("REM", Plan.pct(n.rem, n), U.moon, "норма ~20", Modifier.weight(1f))
            }
        } else {
            Card(color = U.card2, radius = 24.dp) {
                Row { T("Продължителност", 13.sp, U.mute, modifier = Modifier.weight(1f)); T(if (n.source == "hc") "от часовника" else "ръчно", 13.sp, U.mute) }
                H(Plan.spanWords(n.asleep.toLong()), 26.sp)
                T("Фазите идват от часовник през Health Connect.", 13.sp, U.faint)
            }
        }
        Insight()
    }
}

// ---------- В ----------
@Composable
fun SleepC() {
    val a = LocalApp.current
    val n = a.lastNight()
    Screen(U.bg) {
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) { H("Снощи", 30.sp, weight = 700, modifier = Modifier.weight(1f)); AddPill() }
        if (n == null) { NoNight(); return@Screen }
        val sc = Plan.score(n, a.settings)
        NotchCard(U.lilacCard, Plan.verdict(sc), Ic.MOON, 250.dp, Modifier.padding(horizontal = 6.dp)) {
            M(nowNightKeyLabel(n), 13.sp, Color(0xFF2B2056), Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 22.dp))
            Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 64.dp), verticalAlignment = Alignment.Bottom) {
                T("$sc", 86.sp, U.bg, 700, Display, lineHeight = 80.sp)
                Spacer(Modifier.width(10.dp))
                T("от 100\n${Plan.spanWords(n.asleep.toLong())} сън", 15.sp, Color(0xFF2B2056), modifier = Modifier.padding(bottom = 8.dp))
            }
            Row(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, end = 24.dp, bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (n.hasStages) {
                    Tag("Лек ${Plan.pct(n.light, n)} %", U.bg, U.text)
                    Tag("Дълбок ${Plan.pct(n.deep, n)} %", U.bg, U.peach)
                    Tag("REM ${Plan.pct(n.rem, n)} %", U.bg, U.moon)
                } else Tag(if (n.quality >= 0) "Усещане: ${faceNames[n.quality]}" else "без фази", U.bg, U.text)
            }
        }
        // седмицата
        Row(
            Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(110.dp).clip(RoundedCornerShape(24.dp)).background(U.card2).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom
        ) {
            val today = a.now.toLocalDate()
            for (k in 6 downTo 0) {
                val d = today.minusDays(k.toLong())
                val nn = a.nights.firstOrNull { it.key == d.toString() }
                val h = nn?.let { (it.asleep / 540f).coerceIn(0.12f, 1f) } ?: 0.08f
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height((62 * h).dp).clip(RoundedCornerShape(8.dp)).background(if (k == 0) U.peach else U.track))
                    Spacer(Modifier.height(6.dp))
                    T(Plan.dayLetters[d.dayOfWeek.value - 1], 11.sp, U.faint)
                }
            }
        }
        Box(Modifier.padding(horizontal = 6.dp)) { Insight(U.peach, U.ink, U.ink, "Какво ти помага") }
    }
}

// ---------- Б / Г ----------
@Composable
fun SleepB() {
    val a = LocalApp.current
    val n = a.lastNight()
    Box(Modifier.fillMaxSize().background(U.paper)) {
        Box(Modifier.fillMaxWidth().height(230.dp).background(Brush.verticalGradient(listOf(Color(0xFFFFD9BD), Color(0xFFFBE6D8), U.paper))))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = BottomGap),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("${Plan.dayName(a.now.toLocalDate())} · ${Plan.hm(a.now)}", 14.sp, U.rose)
                    Spacer(Modifier.height(4.dp))
                    H("Как се наспа?", 27.sp, U.plum)
                }
                AddPill(light = true)
            }
            Faces(n?.quality ?: -1, dark = false) { q ->
                if (n == null) a.overlay = Overlay.AddNight else a.setQuality(q)
            }
            if (n == null) NoNight(light = true)
            else {
                val sc = Plan.score(n, a.settings)
                Column(Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(26.dp), spotColor = Color(0x33784659)).clip(RoundedCornerShape(26.dp)).background(Color.White).padding(18.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        T("Нощта", 16.sp, U.plum, 700, modifier = Modifier.weight(1f))
                        H("$sc", 26.sp, U.violet)
                    }
                    if (n.hasStages) {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))) {
                            listOf(n.light to Color(0xFFC9BDFF), n.deep to U.violet, n.rem to U.peach, n.awake.coerceAtLeast(0) to U.sand).forEach { (v, c) ->
                                if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(c))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            T("Лек ${Plan.pct(n.light, n)} %", 13.sp, U.plumSoft); T("Дълбок ${Plan.pct(n.deep, n)} %", 13.sp, U.plumSoft)
                            T("REM ${Plan.pct(n.rem, n)} %", 13.sp, U.plumSoft); T("Буден ${Plan.pct(n.awake, n)} %", 13.sp, U.plumSoft)
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        T("${nowNightKeyLabel(n)} · ${Plan.spanWords(n.asleep.toLong())} сън", 14.sp, U.plumSoft)
                    }
                    Spacer(Modifier.height(8.dp))
                    T(Plan.summary(n, a.settings), 14.sp, U.plumSoft)
                }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(U.plum).padding(18.dp)) {
                T("Първият час", 13.sp, U.peachSoft, 600)
                Spacer(Modifier.height(10.dp))
                listOf(Triple(Ic.SUN, U.peach, "Светлина навън · 10–30 мин"), Triple(Ic.CUP, U.moon, "Кафе – след като се разсъниш"), Triple(Ic.RUN, U.lilac, "Малко движение или разтягане")).forEach { (ic, c, t) ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Ico(ic, c, 20.dp); Spacer(Modifier.width(10.dp)); T(t, 15.sp, U.paper) }
                }
            }
            if (a.nights.size >= 3) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White).padding(18.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Ico(Ic.SPARK, U.peach, 22.dp); Spacer(Modifier.width(12.dp))
                        T(Plan.insight(a.nights, a.settings) ?: "", 14.sp, U.plum)
                    }
                }
            }
        }
    }
}
