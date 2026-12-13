package bg.anastasov.unes.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Настройките. Часовете са в минути от полунощ. Дните са битове: пн = 0 … нд = 6. */
data class Settings(
    val onboarded: Boolean = false,
    val look: String = "A",
    val wakeWork: Int = 7 * 60,
    val wakeFree: Int = 8 * 60,
    val workDays: Int = 0b0011111,
    val sleepNeed: Int = 8 * 60,
    val watch: String = "",
    val alarmOn: Boolean = false,
    val alarmDays: Int = 0b0011111,
    val melody: Int = 0,
    val smooth: Boolean = true,
    val sunrise: Boolean = true,
    val vibrate: Boolean = true,
    val snooze: Boolean = false,
    val hints: Boolean = true,
    val tomorrow: String = "",
)

/** Една нощ. bed/wake са epoch милисекунди. Фазите са в минути, -1 = няма. quality: -1 няма, 0 зле … 3 чудесно. */
data class Night(
    val key: String,
    val bed: Long,
    val wake: Long,
    val quality: Int = -1,
    val source: String = "manual",
    val light: Int = -1,
    val deep: Int = -1,
    val rem: Int = -1,
    val awake: Int = -1,
    val stages: List<Seg> = emptyList(),
) {
    val minutes: Int get() = ((wake - bed) / 60000L).toInt()
    val asleep: Int get() = if (awake >= 0) minutes - awake else minutes
    val hasStages: Boolean get() = deep >= 0 && rem >= 0 && light >= 0
}

/** Отрязък от хипнограмата: stage 0 буден, 1 REM, 2 лек, 3 дълбок. */
data class Seg(val start: Long, val end: Long, val stage: Int)

object Store {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("unes", Context.MODE_PRIVATE)

    fun load(ctx: Context): Settings {
        val o = runCatching { JSONObject(prefs(ctx).getString("settings", "{}")!!) }.getOrDefault(JSONObject())
        val d = Settings()
        return Settings(
            onboarded = o.optBoolean("onboarded", d.onboarded),
            look = o.optString("look", d.look),
            wakeWork = o.optInt("wakeWork", d.wakeWork),
            wakeFree = o.optInt("wakeFree", d.wakeFree),
            workDays = o.optInt("workDays", d.workDays),
            sleepNeed = o.optInt("sleepNeed", d.sleepNeed),
            watch = o.optString("watch", d.watch),
            alarmOn = o.optBoolean("alarmOn", d.alarmOn),
            alarmDays = o.optInt("alarmDays", d.alarmDays),
            melody = o.optInt("melody", d.melody),
            smooth = o.optBoolean("smooth", d.smooth),
            sunrise = o.optBoolean("sunrise", d.sunrise),
            vibrate = o.optBoolean("vibrate", d.vibrate),
            snooze = o.optBoolean("snooze", d.snooze),
            hints = o.optBoolean("hints", d.hints),
            tomorrow = o.optString("tomorrow", d.tomorrow),
        )
    }

    fun save(ctx: Context, s: Settings) {
        val o = JSONObject()
            .put("onboarded", s.onboarded).put("look", s.look).put("wakeWork", s.wakeWork).put("wakeFree", s.wakeFree)
            .put("workDays", s.workDays).put("sleepNeed", s.sleepNeed).put("watch", s.watch).put("alarmOn", s.alarmOn)
            .put("alarmDays", s.alarmDays).put("melody", s.melody).put("smooth", s.smooth).put("sunrise", s.sunrise)
            .put("vibrate", s.vibrate).put("snooze", s.snooze).put("hints", s.hints).put("tomorrow", s.tomorrow)
        prefs(ctx).edit().putString("settings", o.toString()).apply()
    }

    fun nights(ctx: Context): List<Night> = runCatching {
        val a = JSONArray(prefs(ctx).getString("nights", "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val st = o.optJSONArray("st")
            Night(
                o.getString("k"), o.getLong("b"), o.getLong("w"), o.optInt("q", -1), o.optString("s", "manual"),
                o.optInt("l", -1), o.optInt("d", -1), o.optInt("r", -1), o.optInt("a", -1),
                if (st == null) emptyList() else (0 until st.length()).map { j ->
                    val x = st.getJSONArray(j); Seg(x.getLong(0), x.getLong(1), x.getInt(2))
                }
            )
        }.sortedBy { it.key }
    }.getOrDefault(emptyList())

    fun saveNights(ctx: Context, list: List<Night>) {
        val a = JSONArray()
        list.sortedBy { it.key }.takeLast(120).forEach { n ->
            val st = JSONArray(); n.stages.forEach { st.put(JSONArray().put(it.start).put(it.end).put(it.stage)) }
            a.put(
                JSONObject().put("k", n.key).put("b", n.bed).put("w", n.wake).put("q", n.quality).put("s", n.source)
                    .put("l", n.light).put("d", n.deep).put("r", n.rem).put("a", n.awake).put("st", st)
            )
        }
        prefs(ctx).edit().putString("nights", a.toString()).apply()
    }

    /** Отбелязани стъпки за деня, напр. "2026-12-13:dim". */
    fun done(ctx: Context): Set<String> = prefs(ctx).getStringSet("done", emptySet())!!.toSet()

    fun saveDone(ctx: Context, set: Set<String>) {
        // пазим само последните дни
        val keep = set.sortedDescending().take(80).toSet()
        prefs(ctx).edit().putStringSet("done", keep).apply()
    }
}
