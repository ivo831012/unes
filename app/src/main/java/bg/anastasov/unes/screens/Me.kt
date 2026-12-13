@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package bg.anastasov.unes.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.Overlay
import bg.anastasov.unes.cleanNotes
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*

@Composable
private fun Section(title: String) { T(title, 13.sp, U.mute, 600, modifier = Modifier.padding(top = 6.dp, start = 4.dp)) }

@Composable
fun MeScreen() {
    val a = LocalApp.current
    val s = a.settings
    val ctx = rememberCtx()
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { a.save(a.settings.copy(hints = it || a.settings.hints)) }
    Screen(U.bg) {
        H("Аз", 26.sp)

        Section("Облик")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Look.entries.forEach { l ->
                val on = a.look == l
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) U.peach.copy(alpha = 0.14f) else U.card2)
                        .then(if (on) Modifier.border(1.5.dp, U.peach, RoundedCornerShape(20.dp)) else Modifier)
                        .press { a.save(s.copy(look = l.name)) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LookThumb(l)
                    Spacer(Modifier.height(6.dp))
                    T(l.title, 10.5.sp, if (on) U.peachSoft else U.textSoft, 600, maxLines = 1)
                }
            }
        }
        T(a.look.about + (if (a.look == Look.A) " · по подразбиране" else ""), 13.sp, U.faint, modifier = Modifier.padding(start = 4.dp))

        Section("Режим")
        Card(color = U.card2, pad = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            RowItem("Ставане в делник") { Stepper(Plan.hm(s.wakeWork), { a.save(s.copy(wakeWork = (s.wakeWork - 15 + 1440) % 1440)) }, { a.save(s.copy(wakeWork = (s.wakeWork + 15) % 1440)) }) }
            RowItem("Ставане в почивен ден") { Stepper(Plan.hm(s.wakeFree), { a.save(s.copy(wakeFree = (s.wakeFree - 15 + 1440) % 1440)) }, { a.save(s.copy(wakeFree = (s.wakeFree + 15) % 1440)) }) }
            RowItem("Нужда от сън") { Stepper(Plan.spanWords(s.sleepNeed.toLong()), { a.save(s.copy(sleepNeed = (s.sleepNeed - 15).coerceAtLeast(360))) }, { a.save(s.copy(sleepNeed = (s.sleepNeed + 15).coerceAtMost(600))) }) }
            Spacer(Modifier.height(4.dp))
            T("Работни дни", 15.sp, weight = 600)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Plan.dayLetters.forEachIndexed { i, d ->
                    val on = Plan.isDay(s.workDays, i)
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(if (on) U.lilac else U.card).press { a.save(s.copy(workDays = s.workDays xor (1 shl i))) }, contentAlignment = Alignment.Center) {
                        T(d, 14.sp, if (on) U.bg else U.mute, 700)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val diff = kotlin.math.abs(s.wakeFree - s.wakeWork)
            T(if (diff > 60) "Разликата делник – почивен ден е ${Plan.spanWords(diff.toLong())}. Под 1 ч пази ритъма по-добре." else "Лягане довечера: ${Plan.hm(Plan.nextBed(s, a.now))}.", 13.sp, if (diff > 60) U.peachSoft else U.mute)
            Spacer(Modifier.height(8.dp))
        }

        Section("Часовник")
        WatchCard()

        Section("Будилник и подсказки")
        Card(color = U.card2, pad = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth().press { a.overlay = Overlay.Alarm }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.BELL, U.lilac, 22.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    T("Будилник", 15.sp, weight = 600)
                    val n = Alarms.nextRing(s, a.now)
                    T(if (n != null) "${Plan.dayName(n.toLocalDate())}, ${Plan.hm(n)} · ${Sound.names[s.melody.coerceIn(0, 4)]}" else "изключен", 13.sp, U.mute)
                }
                Ico(Ic.CHEV, U.faint, 20.dp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(U.line))
            SetRow("Тихи подсказки през деня", "светлина, кафе, вечеря, душ, ритуал", s.hints, last = true) { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    notif.launch(Manifest.permission.POST_NOTIFICATIONS)
                a.save(s.copy(hints = on))
            }
        }

        Section("Обновяване")
        Card(color = U.card2) {
            val u = a.update
            if (u != null) {
                T("Нова версия ${u.version}", 16.sp, U.peachSoft, 700)
                val notes = cleanNotes(u.notes)
                if (notes.isNotBlank()) T(notes, 14.sp, U.textSoft, maxLines = 8)
                Spacer(Modifier.height(10.dp))
                if (a.updateProgress >= 0f) {
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(U.card)) {
                        Box(Modifier.fillMaxWidth(a.updateProgress).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(U.peach))
                    }
                    T("Свалям… ${(a.updateProgress * 100).toInt()} %", 13.sp, U.mute, modifier = Modifier.padding(top = 6.dp))
                } else PillButton("Свали и инсталирай", Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.DOWNLOAD) { a.installUpdate() }
            } else {
                PillButton("Провери за нова версия", Modifier.fillMaxWidth(), outline = true, height = 48.dp, icon = Ic.REFRESH) { a.checkUpdate(true) }
            }
            if (a.updateMsg.isNotBlank()) T(a.updateMsg, 13.sp, U.mute, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Lantern(U.peach, 40.dp)
            Spacer(Modifier.height(6.dp))
            H("Унес", 18.sp)
            T("Версия ${a.version()}", 13.sp, U.mute)
            T("Разработено от Ивайло Анастасов", 13.sp, U.mute)
            Spacer(Modifier.height(6.dp))
            T("Без реклами и без проследяване. Данните остават на телефона.", 12.sp, U.faint, align = TextAlign.Center)
        }
    }
}

@Composable
private fun RowItem(title: String, right: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        T(title, 15.sp, weight = 600, modifier = Modifier.weight(1f)); right()
    }
}

/** Малък преглед на облика. */
@Composable
fun LookThumb(l: Look) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(0.6f).clip(RoundedCornerShape(12.dp))) {
        val w = size.width; val h = size.height
        when (l) {
            Look.A -> {
                drawRect(U.bg)
                drawCircle(U.card, w * 0.32f, Offset(w / 2, h * 0.32f), style = Stroke(w * 0.07f))
                drawArc(Brush.linearGradient(listOf(U.lilac, U.pink)), 255f, 120f, false, Offset(w * 0.18f, h * 0.32f - w * 0.32f), Size(w * 0.64f, w * 0.64f), style = Stroke(w * 0.07f))
                drawRoundRect(U.card, Offset(w * 0.1f, h * 0.62f), Size(w * 0.8f, h * 0.12f), CornerRadius(w * 0.06f))
                drawRoundRect(U.peach, Offset(w * 0.14f, h * 0.64f), Size(w * 0.14f, h * 0.08f), CornerRadius(w * 0.04f))
                drawRoundRect(U.card2, Offset(w * 0.1f, h * 0.78f), Size(w * 0.38f, h * 0.12f), CornerRadius(w * 0.06f))
                drawRoundRect(U.card2, Offset(w * 0.52f, h * 0.78f), Size(w * 0.38f, h * 0.12f), CornerRadius(w * 0.06f))
            }
            Look.B -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF221A4F), Color(0xFF5B3A82), Color(0xFFB4628C), U.peach), 0f, h * 0.45f))
                drawCircle(Color(0xFFFFD9BD), w * 0.12f, Offset(w / 2, h * 0.38f))
                drawRoundRect(Color(0xFF17132F), Offset(0f, h * 0.42f), Size(w, h * 0.6f), CornerRadius(w * 0.1f))
                for (i in 0..3) {
                    drawCircle(if (i == 1) U.peach else U.lilac, w * 0.03f, Offset(w * 0.14f, h * (0.52f + i * 0.1f)))
                    drawRoundRect(U.track, Offset(w * 0.24f, h * (0.51f + i * 0.1f)), Size(w * 0.5f, h * 0.02f), CornerRadius(4f))
                }
            }
            Look.C -> {
                drawRect(U.bg)
                drawRoundRect(Brush.linearGradient(listOf(U.peachLight, U.peach, U.coral)), Offset(w * 0.08f, h * 0.2f), Size(w * 0.84f, h * 0.48f), CornerRadius(w * 0.1f))
                drawRoundRect(U.cream, Offset(w * 0.14f, h * 0.58f), Size(w * 0.72f, h * 0.07f), CornerRadius(w * 0.05f))
                drawRoundRect(U.lilac, Offset(w * 0.08f, h * 0.76f), Size(w * 0.4f, h * 0.12f), CornerRadius(w * 0.06f))
                drawRoundRect(U.card, Offset(w * 0.52f, h * 0.76f), Size(w * 0.4f, h * 0.12f), CornerRadius(w * 0.06f))
            }
            Look.D -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A6A), Color(0xFF241C4E), U.bg), 0f, h * 0.6f))
                drawCircle(U.card, w * 0.27f, Offset(w / 2, h * 0.3f), style = Stroke(w * 0.06f))
                drawArc(Brush.linearGradient(listOf(U.lilac, U.pink)), 255f, 120f, false, Offset(w * 0.23f, h * 0.3f - w * 0.27f), Size(w * 0.54f, w * 0.54f), style = Stroke(w * 0.06f))
                drawRoundRect(Brush.linearGradient(listOf(U.peachLight, U.peach, U.coral)), Offset(w * 0.08f, h * 0.56f), Size(w * 0.84f, h * 0.32f), CornerRadius(w * 0.1f))
                drawRoundRect(U.cream, Offset(w * 0.14f, h * 0.78f), Size(w * 0.72f, h * 0.06f), CornerRadius(w * 0.05f))
            }
        }
    }
}

/** Часовник: марка, свързване с Health Connect и указания. */
@Composable
fun WatchCard() {
    val a = LocalApp.current
    val s = a.settings
    val ctx = rememberCtx()
    val req = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { a.refreshHealth() }
    Card(color = U.card2) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Watches.all.forEach { w ->
                val on = s.watch == w.id
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) U.lilac else U.card).press { a.save(s.copy(watch = w.id)) }.padding(horizontal = 12.dp, vertical = 7.dp)
                ) { T(w.name, 13.sp, if (on) U.bg else U.textSoft, 600) }
            }
        }
        val w = Watches.all.firstOrNull { it.id == s.watch }
        if (w != null) {
            Spacer(Modifier.height(12.dp))
            T(w.how, 14.sp, U.textSoft)
            if (w.hc) {
                Spacer(Modifier.height(12.dp))
                when {
                    a.hcLinked -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(U.lilac), contentAlignment = Alignment.Center) { Ico(Ic.CHECK, U.bg, 16.dp, 2.6f) }
                        Spacer(Modifier.width(10.dp)); T("Свързан с Health Connect", 15.sp, U.lilac, 600, modifier = Modifier.weight(1f))
                        T("Настройки", 14.sp, U.mute, 600, modifier = Modifier.press { Health.openSettings(ctx) })
                    }
                    Health.status(ctx) == 1 -> PillButton("Инсталирай Health Connect", Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.DOWNLOAD) { Health.install(ctx) }
                    Health.status(ctx) == 2 -> T("Този телефон не поддържа Health Connect.", 14.sp, U.peachSoft)
                    else -> PillButton("Свържи", Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.WATCH) { runCatching { req.launch(Health.permissions) } }
                }
                Spacer(Modifier.height(6.dp))
                T("Само четене: сън и HRV. Нищо не излиза от телефона.", 12.sp, U.faint)
            }
        }
    }
}

@Composable
fun WatchSheet() {
    val a = LocalApp.current
    Sheet({ a.overlay = null }) {
        H("Часовник", 22.sp)
        Spacer(Modifier.height(12.dp))
        WatchCard()
    }
}

// ---------------- Първо пускане ----------------
@Composable
fun Onboarding(askNotifications: () -> Unit) {
    val a = LocalApp.current
    var step by remember { mutableIntStateOf(0) }
    var s by remember { mutableStateOf(a.settings) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFF3A2A6A), 0.45f to U.bg, 1f to U.bg))) {
        Stars(Modifier.fillMaxWidth().height(320.dp), 12, 4)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(5) { i -> Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (i <= step) U.peach else U.card)) }
            }
            AnimatedContent(step, transitionSpec = {
                (fadeIn(tween(300)) + slideInHorizontally(tween(340)) { it / 6 }) togetherWith (fadeOut(tween(200)) + slideOutHorizontally(tween(300)) { -it / 6 })
            }, label = "ob", modifier = Modifier.weight(1f)) { k ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 30.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (k) {
                        0 -> {
                            Spacer(Modifier.height(40.dp))
                            Box(Modifier.size(110.dp).clip(RoundedCornerShape(32.dp)).background(U.peach), contentAlignment = Alignment.Center) { Lantern(U.ink, 76.dp) }
                            H("Унес", 40.sp, weight = 700)
                            T("Подрежда деня около часа, в който искаш да станеш: светлина, кафе, вечеря, душ и ритуал – всичко навреме. После чете часовника и сутрин казва какво проработи.", 16.sp, U.textSoft, lineHeight = 23.sp)
                        }
                        1 -> {
                            H("Кога ставаш в делник?", 26.sp)
                            T("Това е котвата на целия ритъм. Планът се смята назад от този час.", 15.sp, U.mute)
                            TimeWheels(s.wakeWork, 64, 28) { s = s.copy(wakeWork = it) }
                            T("Легни до ${Plan.hm(s.wakeWork - s.sleepNeed)} за ${Plan.spanWords(s.sleepNeed.toLong())} сън.", 15.sp, U.moon, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        2 -> {
                            H("А в почивните дни?", 26.sp)
                            T("Най-добре до 1 ч по-късно – иначе получаваш „социален джетлаг“.", 15.sp, U.mute)
                            TimeWheels(s.wakeFree, 64, 28) { s = s.copy(wakeFree = it) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                T("Нужда от сън", 15.sp, weight = 600)
                                Stepper(Plan.spanWords(s.sleepNeed.toLong()), { s = s.copy(sleepNeed = (s.sleepNeed - 15).coerceAtLeast(360)) }, { s = s.copy(sleepNeed = (s.sleepNeed + 15).coerceAtMost(600)) })
                            }
                        }
                        3 -> {
                            H("Какъв часовник имаш?", 26.sp)
                            T("Унес чете съня през Health Connect. Ако часовникът не може – въвеждаш нощта ръчно за 10 секунди.", 15.sp, U.mute)
                            Watches.all.forEach { w ->
                                val on = s.watch == w.id
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (on) U.lilac.copy(alpha = 0.18f) else U.card2)
                                        .then(if (on) Modifier.border(1.5.dp, U.lilac, RoundedCornerShape(20.dp)) else Modifier)
                                        .press { s = s.copy(watch = w.id) }.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    T(w.name, 16.sp, weight = 600, modifier = Modifier.weight(1f))
                                    T(if (w.hc) "Health Connect" else if (w.id == "none") "ръчно" else "ръчно засега", 12.sp, U.mute)
                                }
                            }
                        }
                        else -> {
                            H("Тихи подсказки", 26.sp)
                            T("Кратки известия навреме: светлина сутрин, последно кафе, вечеря, душ, ритуал. Без звук и без натрапване.", 15.sp, U.mute)
                            Card(color = U.card2) {
                                listOf(Ic.SUN to "Светлина навън", Ic.CUP to "Последно кафе", Ic.LAMP to "Приглуши светлината", Ic.MOON to "Ритуал").forEach { (ic, t) ->
                                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ico(ic, U.lilac, 20.dp); Spacer(Modifier.width(12.dp)); T(t, 15.sp) }
                                }
                            }
                            T("Будилника ще включиш от екрана „Днес“.", 14.sp, U.faint)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) PillButton("Назад", Modifier.weight(1f), outline = true) { step-- }
                PillButton(
                    when (step) { 0 -> "Започни"; 4 -> "Позволи и влез"; else -> "Напред" },
                    Modifier.weight(2f)
                ) {
                    if (step < 4) step++ else {
                        askNotifications()
                        a.save(s.copy(onboarded = true, watch = s.watch.ifBlank { "none" }))
                    }
                }
            }
        }
    }
}
