package bg.anastasov.unes.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.LocalApp
import bg.anastasov.unes.Overlay
import bg.anastasov.unes.data.Alarms
import bg.anastasov.unes.ui.*

data class Know(val icon: String, val title: String, val badge: String, val points: List<String>)

val knowledge = listOf(
    Know("sun", "Циркаден ритъм", "±30 мин", listOf("Постоянният час за ставане е по-важен от часа за лягане.", "Сутрешна светлина 10–30 мин в първия час след събуждане.", "Хронотип: „чучулига“, „сова“ или по средата – планът се измества с него.", "Социален джетлаг: разликата между делник и уикенд – целта е под 1 ч.")),
    Know("moon", "Светлина вечер", "2 ч преди", listOf("Приглушаване около 2 ч преди сън – тогава започва мелатонинът.", "Топла светлина (под ~3000 K), лампи на ниско.", "Екраните – поне 30–60 мин преди сън; ако трябва, нощен режим и ниска яркост.", "През нощта: пълна тъмнина, при нужда слаба червена светлина.")),
    Know("temp", "Стая и тяло", "18–22 °C", listOf("Спалнята около 18–22 °C – средата за повечето хора. Будиш се сгорещен – по-ниско.", "Тялото е най-студено между 4 и 6 ч. Тогава, в REM съня, то не си регулира температурата – затова се будим от студ, ако завивката се е смъкнала.", "Двойка с различни предпочитания – отделни завивки.", "Топъл душ – да, около 10 мин и поне час преди сън: охлаждането след него приспива. Хладък – само в гореща нощ.", "Влажност 40–60 %, проветряване.")),
    Know("cup", "Кофеин", "≈ 9 ч", listOf("Чаша кафе – поне ~9 ч преди сън; предтренировъчна добавка – ~13 ч.", "Полуживот около 5 ч, но варира от 2 до 10 ч според човека.", "Енергийни напитки и кола – особено опасни при тийнейджъри.", "Средно кофеинът отнема ~45 мин сън.")),
    Know("glass", "Алкохол и никотин", "3–4 ч", listOf("„Една ракия“ приспива по-бързо, но разбърква структурата на съня – не се будиш отпочинал.", "Отпуска мускулите и потиска дишането – засилва хъркането и апнеята.", "Никотинът събужда мозъка; бездимните изделия често имат повече никотин.", "Последната цигара – с вечерята.")),
    Know("food", "Хранене", "3–4 ч", listOf("Медицинската препоръка: последно хранене 3–4 ч преди сън.", "Вечерята – лека: салата, бяло месо, яйца, млечни. По-малко хляб и тестени.", "Много въглехидрати вечер → втори скок на инсулина → нощен глад и „тайна вечеря“.", "Ако все пак огладнееш – малко белтък: яйце, кисело мляко, шепа ядки.")),
    Know("leaf", "Напитки", "1 ч преди", listOf("Лайка, маточина, липа, топло мляко – лек ефект, по-скоро ритуал.", "Сок от кисели вишни – малки проучвания показват ефект.", "„Чаша вода преди сън“ не помага – по-скоро мит.", "Ставаш нощем до тоалетна често? Причината обикновено не е водата – кажи на лекар.")),
    Know("run", "Движение", "150 мин/седм.", listOf("Редовното движение задълбочава съня.", "Тежка тренировка късно (фитнес, футбол в 22:00) вдига хормоните на стреса и забавя заспиването.", "Вечер – по-добре аеробно; лека йога преди сън се препоръчва.", "Сутрешното навън дава и светлина.")),
    Know("clock", "Дрямка", "15–20 мин", listOf("15–20 мин е дрямка. Над 30 мин е сън през деня – не се препоръчва.", "Първо: умора или сънливост? Сънливостта иска сън. Умората – почивка (NSDR, разходка), не легло.", "При безсъние – без дрямки.")),
    Know("bed", "Колко и как", "7–9 ч", listOf("Възрастните имат нужда от 7–9 ч, в редовен режим.", "Гледай пропорциите, не минутите: лек сън ~50–60 %, дълбок ~15 %, REM ~20 %.", "Дълбокият сън е повече в първата половина на нощта, REM – във втората. Важен е целият комплект.", "Часовникът смята фазите по пулса – ориентир, не диагноза.")),
    Know("wind", "Практики преди сън", "5–20 мин", listOf("Ритуалът е сигнал за мозъка: пижама, зъби, оправено легло – всяка вечер еднакво.", "NSDR / йога нидра (15 мин): сканиране на тялото и бавно издишване като през сламка.", "Списък със задачите за утре (5 мин) – „остави утре за утре“.", "Не гледай часа нощем – мозъкът свиква да се буди точно тогава.")),
    Know("moon", "Мелатонин", "2 ч преди", listOf("Не е хапче за сън, а сигнал за часовника – помага да се измести ритъмът.", "Пие се около 2 ч преди желания час (за 22:00 – в 20:00), не в леглото.", "Не лекува безсъние; за това – лекар.")),
    Know("sun", "При безсъние", "3 нощи/седм.", listOf("Като болест: 3 и повече лоши нощи седмично.", "Не „наваксвай“ с повече време в леглото – обратното помага: по-малко време в леглото, после постепенно повече (КПТ-И).", "Хората с безсъние често спят на парчета и не го усещат като сън.", "Дневният знак е умора, а не сънливост.")),
    Know("heart", "Кога към лекар", "червен флаг", listOf("Силно хъркане с паузи в дишането, сутрешно главоболие.", "Чести спадове на кислорода (SpO₂) нощем.", "Безсъние над 3 нощи седмично повече от 3 месеца.", "Хъркането на запис помага на лекаря повече от данните за фазите.", "Унес подсказва, не поставя диагнози.")),
)

val myths = listOf(
    "Нощем – без часовник" to "Гледането на часа нощем създава фиксация и мозъкът почва да се буди в същия час.",
    "Не наваксвай в леглото" to "Повече време в леглото след лоша нощ е грешка. Помага обратното – по-малко, после постепенно повече.",
    "Фазите в проценти" to "Важни са пропорциите – около 15 % дълбок и 20 % REM, а не минутите. Часовникът е ориентир.",
    "Умора ≠ сънливост" to "Умората не е нужда от сън. Дрямка над 30 мин е сън – не се препоръчва.",
    "Водата преди сън – мит" to "Не помага. Честото ставане до тоалетна обикновено има друга причина.",
    "Мелатонинът не приспива" to "Той мести часовника и се пие ~2 ч преди желания час, не в леглото.",
    "Хъркането на запис" to "Лекарите ценят аудиозапис. Сън на една страна и отслабване помагат на част от хората.",
)

@Composable
fun GuideScreen() {
    val a = LocalApp.current
    Screen(U.bg) {
        H("Наръчник", 26.sp)
        T("Кратко и по същество – какво казва науката за съня.", 15.sp, U.mute)
        Card(color = U.lilac, onClick = { a.overlay = Overlay.Tired }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("Уморен или сънлив?", 17.sp, U.bg, 700)
                    T("Две различни неща – две различни решения.", 14.sp, U.bg)
                }
                Ico(Ic.CHEV, U.bg, 22.dp)
            }
        }
        knowledge.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { j, k ->
                    val idx = row * 2 + j
                    Card(Modifier.weight(1f).height(128.dp), U.card2, 22.dp, PaddingValues(14.dp), onClick = { a.overlay = Overlay.Knowledge(idx) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(U.card), contentAlignment = Alignment.Center) { Ico(iconOf(k.icon), U.lilac, 20.dp) }
                            Spacer(Modifier.weight(1f))
                            M(k.badge, 11.sp, U.peachSoft)
                        }
                        Spacer(Modifier.weight(1f))
                        T(k.title, 15.sp, weight = 700, maxLines = 2)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        H("Митове и факти", 19.sp)
        T("От разговора с д-р Петър Чипев за съня.", 13.sp, U.mute)
        myths.forEach { (t, d) ->
            Card(color = U.card2, radius = 22.dp, pad = PaddingValues(16.dp)) {
                T(t, 15.sp, U.peachSoft, 700)
                T(d, 14.sp, U.textSoft)
            }
        }
        T("Унес подсказва, не поставя диагнози. При съмнение – говори с лекар.", 12.sp, U.faint)
    }
}

@Composable
fun KnowledgeSheet(i: Int) {
    val a = LocalApp.current
    val k = knowledge.getOrNull(i) ?: return
    Sheet({ a.overlay = null }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(U.card), contentAlignment = Alignment.Center) { Ico(iconOf(k.icon), U.lilac, 26.dp) }
            Spacer(Modifier.width(14.dp))
            Column { M(k.badge, 13.sp, U.peachSoft); H(k.title, 22.sp) }
        }
        Spacer(Modifier.height(16.dp))
        k.points.forEach { p ->
            Row(Modifier.padding(vertical = 6.dp)) {
                Box(Modifier.padding(top = 8.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(U.peach))
                Spacer(Modifier.width(12.dp))
                T(p, 15.5.sp, U.textSoft, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
fun TiredSheet() {
    val a = LocalApp.current
    val ctx = rememberCtx()
    Sheet({ a.overlay = null }) {
        H("Уморен или сънлив?", 22.sp)
        Spacer(Modifier.height(8.dp))
        T("Сънлив си, ако очите ти се затварят и би заспал веднага. Уморен си, ако нямаш сили, но сън не идва.", 15.sp, U.textSoft)
        Spacer(Modifier.height(16.dp))
        Card(color = U.card) {
            T("Сънлив", 16.sp, U.moon, 700)
            T("Дрямка до 20 мин – и не след 15 ч. Ще те събудя внимателно.", 14.sp, U.mute)
            Spacer(Modifier.height(10.dp))
            PillButton("Дрямка 20 мин", Modifier.fillMaxWidth(), height = 48.dp, icon = Ic.BELL) { Alarms.nap(ctx); a.overlay = null }
        }
        Spacer(Modifier.height(10.dp))
        Card(color = U.card) {
            T("Уморен", 16.sp, U.lilac, 700)
            T("Не легло, а почивка: NSDR – сканиране на тялото с бавно издишване.", 14.sp, U.mute)
            Spacer(Modifier.height(10.dp))
            PillButton("Сканиране на тялото", Modifier.fillMaxWidth(), bg = U.lilac, fg = U.bg, height = 48.dp, icon = Ic.PLAY) { a.overlay = Overlay.Ritual(3, single = true) }
        }
    }
}
