package bg.anastasov.unes.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.data.*
import bg.anastasov.unes.ui.*

@Composable
fun AlarmScreen(look: Look) {
    val a = LocalApp.current
    val s = a.settings
    val ctx = LocalContext.current
    var free by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(look == Look.C) }
    DisposableEffect(Unit) { onDispose { Preview.stop() } }
    Column(
        Modifier.fillMaxSize().background(U.bg).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Ic.BACK, U.card2, U.mute, 40.dp) { a.overlay = null }
            Spacer(Modifier.width(12.dp))
            H("Будилник", if (look == Look.C) 30.sp else 24.sp, weight = if (look == Look.C) 700 else 600, modifier = Modifier.weight(1f))
            Toggle(s.alarmOn) { a.save(s.copy(alarmOn = it)) }
        }
        val workTime = free == 0
        if (look != Look.C) {
            Segmented(listOf("Делник", "Почивен ден"), free) { free = it; editing = false }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val t = if (workTime) s.wakeWork else s.wakeFree
                if (!editing) {
                    T(Plan.hm(t), 76.sp, U.text, 500, Display, Modifier.press { editing = true }, TextAlign.Center, spacing = (-2).sp, lineHeight = 80.sp)
                } else {
                    TimeWheels(t, 64, 28) { v -> a.save(if (workTime) s.copy(wakeWork = v) else s.copy(wakeFree = v)) }
                }
                Spacer(Modifier.height(10.dp))
                T("Легни до ${Plan.hm(t - s.sleepNeed)} → ${Plan.spanWords(s.sleepNeed.toLong())} сън, край на ${Plan.cycles(s.sleepNeed)}-ия цикъл", 14.sp, U.moon, align = TextAlign.Center)
                if (!editing) T("Докосни часа, за да го смениш", 12.sp, U.faint, modifier = Modifier.padding(top = 4.dp))
            }
            if (!workTime) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(U.card2).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T("Звъни и в почивните дни", 15.sp, weight = 600)
                        T("До ±1 ч от делника пази ритъма", 13.sp, U.mute)
                    }
                    val freeMask = 0b1111111 and s.workDays.inv()
                    Toggle(s.alarmDays and freeMask != 0) { on -> a.save(s.copy(alarmDays = if (on) s.alarmDays or freeMask else s.alarmDays and s.workDays)) }
                }
            }
        } else {
            // облик В: колела и дни
            TimeWheels(s.wakeWork, 72, 30) { v -> a.save(s.copy(wakeWork = v)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Plan.dayLetters.forEachIndexed { i, d ->
                    val on = Plan.isDay(s.alarmDays, i)
                    val bg by animateColorAsState(if (on) U.lilac else U.card, label = "d")
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(bg).press { a.save(s.copy(alarmDays = s.alarmDays xor (1 shl i))) }, contentAlignment = Alignment.Center) {
                        T(d, 14.sp, if (on) U.bg else U.mute, 700)
                    }
                }
            }
            T("В почивните дни звъни в ${Plan.hm(s.wakeFree)} – смени го от Аз → Режим.", 13.sp, U.mute)
        }

        T("Мелодия", 13.sp, U.mute, 600)
        if (look == Look.C) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Sound.names.forEachIndexed { i, n ->
                    val on = s.melody == i
                    Column(Modifier.press { a.save(s.copy(melody = i)); Preview.play(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(56.dp).clip(CircleShape).background(if (on) U.peach else U.card), contentAlignment = Alignment.Center) { Ico(iconOf(Sound.icons[i]), if (on) U.ink else U.lilac, 22.dp) }
                        Spacer(Modifier.height(6.dp)); T(n, 12.5.sp, if (on) U.peachSoft else U.textSoft, 600)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sound.names.forEachIndexed { i, n ->
                    val on = s.melody == i
                    Column(
                        Modifier.width(80.dp).height(78.dp).clip(RoundedCornerShape(20.dp)).background(if (on) U.peach.copy(alpha = 0.16f) else U.card)
                            .then(if (on) Modifier.border(1.5.dp, U.peach, RoundedCornerShape(20.dp)) else Modifier)
                            .press { a.save(s.copy(melody = i)); Preview.play(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Ico(iconOf(Sound.icons[i]), if (on) U.peach else U.textSoft, 22.dp)
                        Spacer(Modifier.height(6.dp)); T(n, 12.5.sp, if (on) U.peachSoft else U.textSoft, 600)
                    }
                }
            }
        }
        T("Докосни мелодия, за да я чуеш.", 12.sp, U.faint)

        Card(color = if (look == Look.C) U.card else U.card2, pad = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
            if (look == Look.C) {
                SetRow("Меко събуждане", "звук от тишина, изгрев на екрана", s.smooth && s.sunrise) { a.save(s.copy(smooth = it, sunrise = it)) }
                SetRow("Отлагане", "веднъж за 9 мин", s.snooze, last = true) { a.save(s.copy(snooze = it)) }
            } else {
                SetRow("Плавно усилване", "от тишина до 70 % за 2 мин", s.smooth) { a.save(s.copy(smooth = it)) }
                SetRow("Изгрев на екрана", "започва 20 мин преди", s.sunrise) { a.save(s.copy(sunrise = it)) }
                SetRow("Вибрация", "след 1 мин, ако още спиш", s.vibrate) { a.save(s.copy(vibrate = it)) }
                SetRow("Отлагане", "веднъж за 9 мин", s.snooze, last = true) { a.save(s.copy(snooze = it)) }
            }
        }

        Card(color = U.card2) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ico(Ic.WATCH, U.lilac, 22.dp); Spacer(Modifier.width(12.dp))
                T("Имаш часовник? Включи и неговия умен будилник – той вижда фазите в реално време и буди в лек сън малко преди този час.", 13.5.sp, U.textSoft)
            }
        }

        // разрешения за сигурно звънене
        if (!Alarms.canFullScreen(ctx)) {
            Warn("Разреши будилникът да се показва на заключен екран.", "Разреши") {
                if (Build.VERSION.SDK_INT >= 34) runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}"))) }
            }
        }
        if (Build.MANUFACTURER.lowercase().let { it.contains("xiaomi") || it.contains("redmi") || it.contains("poco") }) {
            Warn("На Xiaomi: в настройките на приложението включи „Автостарт“ и за батерията избери „Без ограничения“ – иначе системата може да спре будилника.", "Отвори настройките") {
                runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }
            }
        }

        PillButton("Пробвай сега", Modifier.fillMaxWidth(), outline = true, icon = Ic.BELL) { Alarms.ringNow(ctx) }
        val next = Alarms.nextRing(s, a.now)
        T(if (next != null) "Следващо звънене: ${Plan.dayName(next.toLocalDate())}, ${Plan.hm(next)}" else "Будилникът е изключен.", 13.sp, U.mute, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun Warn(text: String, action: String, onClick: () -> Unit) {
    Card(color = U.peach.copy(alpha = 0.14f)) {
        T(text, 14.sp, U.peachSoft)
        Spacer(Modifier.height(10.dp))
        PillButton(action, height = 42.dp, onClick = onClick)
    }
}
