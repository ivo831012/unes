package bg.anastasov.unes.data

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/** Стъпка от деня. evening = част от „пътя до съня“. */
data class Step(
    val id: String,
    val at: LocalDateTime,
    val title: String,
    val text: String,
    val icon: String,
    val tags: List<String>,
    val evening: Boolean,
    val notify: String? = null,
)

object Plan {
    private val days = listOf("Понеделник", "Вторник", "Сряда", "Четвъртък", "Петък", "Събота", "Неделя")
    private val daysShort = listOf("ПОН", "ВТ", "СР", "ЧЕТ", "ПЕТ", "СЪБ", "НЕД")
    private val months = listOf("ЯНУ", "ФЕВ", "МАР", "АПР", "МАЙ", "ЮНИ", "ЮЛИ", "АВГ", "СЕП", "ОКТ", "НОЕ", "ДЕК")

    fun isWork(s: Settings, d: LocalDate) = (s.workDays shr (d.dayOfWeek.value - 1)) and 1 == 1
    fun wakeMin(s: Settings, d: LocalDate) = if (isWork(s, d)) s.wakeWork else s.wakeFree
    fun wakeAt(s: Settings, d: LocalDate): LocalDateTime = d.atStartOfDay().plusMinutes(wakeMin(s, d).toLong())

    /** Лягане в нощта след деня d – според часа за ставане на следващия ден. */
    fun bedAfter(s: Settings, d: LocalDate): LocalDateTime = wakeAt(s, d.plusDays(1)).minusMinutes(s.sleepNeed.toLong())

    /** „Денят“ – от ставането днес до лягането довечера. Ако вече е след полунощ, но преди ставане, това е вчерашният ден. */
    fun dayOf(s: Settings, now: LocalDateTime): LocalDate {
        val today = now.toLocalDate()
        val bedYesterday = bedAfter(s, today.minusDays(1))
        return if (now.isBefore(wakeAt(s, today).minusHours(3)) && !now.isBefore(bedYesterday.minusHours(6))) today.minusDays(1) else today
    }

    fun steps(s: Settings, d: LocalDate): List<Step> {
        val wake = wakeAt(s, d)
        val bed = bedAfter(s, d)
        val nap = d.atTime(15, 0).let { if (it.isAfter(bed.minusHours(7))) bed.minusHours(7) else it }
        return listOf(
            Step("wake", wake, "Ставане", "Винаги по едно и също време – до ±30 мин и в почивните дни. Това е котвата на целия ритъм.", "sun", listOf("котвата", "±30 мин"), false),
            Step("light", wake.plusMinutes(15), "Светлина навън", "10–30 мин дневна светлина в първия час. При облачно – по-дълго. Така вечерта ще ти се доспи навреме.", "sun", listOf("10–30 мин", "без очила"), false, "Излез за малко на светло – задава часовника за довечера."),
            Step("coffee", bed.minusHours(9), "Последно кафе", "Около 9 ч преди сън. Предтренировъчните добавки – още по-рано. Средно кофеинът отнема ~45 мин сън.", "cup", listOf("9 ч до сън", "и чай, и кола"), false, "До 30 мин е последното кафе за днес."),
            Step("nap", nap, "Дрямка – само до 20 мин", "Ако ти се спи: до 15–20 мин и не след този час. Уморен, но не сънлив? Почивка или разходка, не легло.", "clock", listOf("до 20 мин", "само ако се спи"), false),
            Step("move", bed.minusHours(5).minusMinutes(30), "Движение", "Тежките тренировки – до този час. Късно вечер по-добре аеробно, разходка или йога.", "run", listOf("тежкото – по-рано", "йога вечер"), false),
            Step("dinner", bed.minusMinutes(210), "Вечеря", "3–4 ч преди сън. Лека: зеленчуци и белтък, малко хляб. Последната цигара – с вечерята.", "food", listOf("лека", "белтък", "3–4 ч до сън"), true, "Време е за вечеря – лека, с белтък и зеленчуци."),
            Step("dim", bed.minusHours(2), "Приглуши светлината", "Лампи на ниско, топла светлина. Мелатонинът започва да се покачва.", "lamp", listOf("топла светлина", "без таван", "2 ч до сън"), true, "Приглуши светлината – мелатонинът тръгва нагоре."),
            Step("shower", bed.minusMinutes(90), "Топъл душ", "Топъл, около 10 мин и поне час преди сън. Охлаждането след него приспива. В гореща нощ – хладък.", "drop", listOf("около 10 мин", "топъл, не хладен"), true, "Топъл душ сега – след час тялото ще се е охладило."),
            Step("phone", bed.minusHours(1), "Телефонът – извън леглото", "Пречи не само светлината, а и съдържанието. Спалнята 18–22 °C, проветрена и тъмна.", "phone", listOf("18–22 °C", "тъмно", "проветри"), true, "Остави телефона настрана и проветри спалнята."),
            Step("ritual", bed.minusMinutes(30), "Ритуал", "Пижама, зъби, легло. Списък за утре, дишане, сканиране на тялото.", "moon", listOf("всяка вечер еднакво", "15–20 мин"), true, "Време за ритуала – натисни фенера."),
            Step("sleep", bed, "Сън", "Не заспиваш до ~20 мин? Стани, тиха дейност на слаба светлина, върни се, щом се приспи. Не гледай часа.", "moon", listOf("без часовник", "тъмно"), true),
        )
    }

    fun eveningSteps(s: Settings, d: LocalDate) = steps(s, d).filter { it.evening }

    fun next(s: Settings, now: LocalDateTime): Step? {
        val d = dayOf(s, now)
        return (steps(s, d) + steps(s, d.plusDays(1))).firstOrNull { it.at.isAfter(now) }
    }

    fun nextBed(s: Settings, now: LocalDateTime): LocalDateTime {
        val d = dayOf(s, now)
        val b = bedAfter(s, d)
        return if (b.isAfter(now)) b else bedAfter(s, d.plusDays(1))
    }

    fun nextWake(s: Settings, now: LocalDateTime): LocalDateTime {
        val t = wakeAt(s, now.toLocalDate())
        return if (t.isAfter(now)) t else wakeAt(s, now.toLocalDate().plusDays(1))
    }

    // ---- формати ----
    fun hm(min: Int): String { val m = ((min % 1440) + 1440) % 1440; return "%02d:%02d".format(m / 60, m % 60) }
    fun hm(t: LocalDateTime) = "%02d:%02d".format(t.hour, t.minute)
    fun hm(ms: Long) = hm(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), ZoneId.systemDefault()))
    fun span(min: Long): String { val m = maxOf(0, min); return if (m >= 60) "${m / 60}:%02d".format(m % 60) else "0:%02d".format(m) }
    fun spanWords(min: Long): String { val m = maxOf(0, min); val h = m / 60; val r = m % 60; return when { h == 0L -> "$r мин"; r == 0L -> "$h ч"; else -> "$h ч $r мин" } }
    fun until(now: LocalDateTime, t: LocalDateTime) = Duration.between(now, t).toMinutes()
    fun dateLine(d: LocalDate) = "${days[d.dayOfWeek.value - 1].uppercase()} · ${d.dayOfMonth} ${months[d.monthValue - 1]}"
    fun dayName(d: LocalDate) = days[d.dayOfWeek.value - 1]
    fun dayShort(d: LocalDate) = daysShort[d.dayOfWeek.value - 1]
    fun greeting(t: LocalTime) = when (t.hour) { in 4..10 -> "Добро утро"; in 11..17 -> "Добър ден"; else -> "Добър вечер" }
    fun partOfDay(t: LocalTime) = when (t.hour) { in 4..10 -> "утро"; in 11..17 -> "следобед"; else -> "вечер" }
    fun cycles(min: Int) = (min / 90.0).roundToInt()
    val dayLetters = listOf("П", "В", "С", "Ч", "П", "С", "Н")
    fun isDay(mask: Int, i: Int) = (mask shr i) and 1 == 1
    fun dow(i: Int): DayOfWeek = DayOfWeek.of(i + 1)

    // ---- оценка на нощта ----
    /** 0–100: продължителност (50), постоянство на ставането (20), фази или усещане (20), будност (10). */
    fun score(n: Night, s: Settings): Int {
        val dur = n.asleep.toDouble()
        val need = s.sleepNeed.toDouble()
        val durPts = 50.0 * (1.0 - (abs(dur - need) / need * 1.6).coerceIn(0.0, 1.0))
        val wakeT = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(n.wake), ZoneId.systemDefault())
        val target = wakeMin(s, wakeT.toLocalDate())
        val diff = abs(wakeT.hour * 60 + wakeT.minute - target)
        val regPts = 20.0 * (1.0 - ((diff - 30).coerceAtLeast(0) / 90.0).coerceIn(0.0, 1.0))
        val stagePts = if (n.hasStages && n.asleep > 0) {
            val deep = n.deep * 100.0 / n.asleep; val rem = n.rem * 100.0 / n.asleep
            20.0 - (abs(deep - 16) * 0.6 + abs(rem - 21) * 0.5).coerceAtMost(20.0)
        } else if (n.quality >= 0) n.quality / 3.0 * 20.0 else 14.0
        val awPts = if (n.awake >= 0 && n.minutes > 0) 10.0 * (1.0 - (n.awake * 100.0 / n.minutes / 20.0).coerceIn(0.0, 1.0)) else 7.0
        return (durPts + regPts + stagePts + awPts).roundToInt().coerceIn(0, 100)
    }

    fun verdict(score: Int) = when { score >= 85 -> "Отлична нощ"; score >= 70 -> "Добра нощ"; score >= 55 -> "Прилична нощ"; else -> "Трудна нощ" }

    fun pct(part: Int, n: Night): Int = if (n.minutes <= 0 || part < 0) 0 else (part * 100.0 / n.minutes).roundToInt()

    /** Кратко обяснение под оценката. */
    fun summary(n: Night, s: Settings): String {
        val wakeT = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(n.wake), ZoneId.systemDefault())
        val target = wakeMin(s, wakeT.toLocalDate())
        val diff = wakeT.hour * 60 + wakeT.minute - target
        val a = when {
            abs(diff) <= 30 -> "Стана в обичайния час"
            diff > 0 -> "Стана с ${spanWords(diff.toLong())} по-късно"
            else -> "Стана с ${spanWords((-diff).toLong())} по-рано"
        }
        val b = when {
            n.asleep >= s.sleepNeed - 20 -> " и спа достатъчно."
            n.asleep >= s.sleepNeed - 75 -> " – малко под нуждата ти."
            else -> " – сънят беше кратък."
        }
        return a + b
    }

    fun todayTip(s: Settings, now: LocalDateTime): String {
        val d = dayOf(s, now)
        val st = steps(s, d)
        val light = st.first { it.id == "light" }.at.plusMinutes(45)
        val coffee = st.first { it.id == "coffee" }.at
        return "Днес: светлина до ${hm(light)} и кафе до ${hm(coffee)}."
    }

    /** Наблюдения от последните нощи (честно – само от това, което знаем). */
    fun insight(nights: List<Night>, s: Settings): String? {
        val last = nights.takeLast(7)
        if (last.size < 3) return null
        val wakes = last.map { val t = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(it.wake), ZoneId.systemDefault()); t.hour * 60 + t.minute }
        val spread = (wakes.maxOrNull() ?: 0) - (wakes.minOrNull() ?: 0)
        val avg = last.map { it.asleep }.average().roundToInt()
        return when {
            spread > 90 -> "Ставането ти се разминава с ${spanWords(spread.toLong())} за седмицата. По-постоянен час е най-бързият път към по-лесно заспиване."
            avg < s.sleepNeed - 45 -> "Средно спиш ${spanWords(avg.toLong())} – под нуждата ти. Опитай лягане с 20 мин по-рано тази седмица."
            else -> "Средно ${spanWords(avg.toLong())} сън и стабилен час за ставане. Така се държи!"
        }
    }
}
