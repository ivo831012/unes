package bg.anastasov.unes.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Четене (само) от Health Connect: сън с фази и HRV. */
object Health {
    val permissions = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
    )

    /** 0 = има, 1 = трябва да се инсталира/обнови, 2 = не се поддържа. */
    fun status(ctx: Context): Int = when (HealthConnectClient.getSdkStatus(ctx)) {
        HealthConnectClient.SDK_AVAILABLE -> 0
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> 1
        else -> if (android.os.Build.VERSION.SDK_INT < 34) 1 else 2
    }

    fun install(ctx: Context) {
        val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding")
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    fun openSettings(ctx: Context) {
        val action = if (android.os.Build.VERSION.SDK_INT >= 34) "android.health.connect.action.HEALTH_HOME_SETTINGS" else "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
        runCatching { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    suspend fun granted(ctx: Context): Boolean = runCatching {
        if (status(ctx) != 0) return false
        HealthConnectClient.getOrCreate(ctx).permissionController.getGrantedPermissions()
            .contains(HealthPermission.getReadPermission(SleepSessionRecord::class))
    }.getOrDefault(false)

    private fun stageOf(t: Int): Int = when (t) {
        SleepSessionRecord.STAGE_TYPE_DEEP -> 3
        SleepSessionRecord.STAGE_TYPE_LIGHT, SleepSessionRecord.STAGE_TYPE_SLEEPING -> 2
        SleepSessionRecord.STAGE_TYPE_REM -> 1
        SleepSessionRecord.STAGE_TYPE_AWAKE, SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> 0
        else -> -1
    }

    /** Нощите от последните дни. Ключът е датата на ставане. */
    suspend fun nights(ctx: Context, days: Long = 14): List<Night> = runCatching {
        val c = HealthConnectClient.getOrCreate(ctx)
        val end = Instant.now(); val start = end.minus(days, ChronoUnit.DAYS)
        val res = c.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(start, end)))
        res.records
            .filter { java.time.Duration.between(it.startTime, it.endTime).toMinutes() >= 180 }
            .map { r ->
                val segs = r.stages.mapNotNull { st ->
                    val k = stageOf(st.stage); if (k < 0) null else Seg(st.startTime.toEpochMilli(), st.endTime.toEpochMilli(), k)
                }
                fun sum(k: Int) = segs.filter { it.stage == k }.sumOf { (it.end - it.start) / 60000L }.toInt()
                val has = segs.any { it.stage == 3 } || segs.any { it.stage == 1 }
                val key = LocalDateTime.ofInstant(r.endTime, ZoneId.systemDefault()).toLocalDate().toString()
                Night(
                    key, r.startTime.toEpochMilli(), r.endTime.toEpochMilli(), -1, "hc",
                    if (has) sum(2) else -1, if (has) sum(3) else -1, if (has) sum(1) else -1, if (segs.isNotEmpty()) sum(0) else -1,
                    if (has) segs else emptyList()
                )
            }
            .groupBy { it.key }.map { (_, v) -> v.maxBy { it.minutes } }
    }.getOrDefault(emptyList())

    /** HRV: последна стойност и средна за 14 дни. */
    suspend fun hrv(ctx: Context): Pair<Double, Double>? = runCatching {
        val c = HealthConnectClient.getOrCreate(ctx)
        val end = Instant.now(); val start = end.minus(14, ChronoUnit.DAYS)
        val r = c.readRecords(ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, TimeRangeFilter.between(start, end))).records
        if (r.isEmpty()) null else {
            val last = r.maxBy { it.time }
            if (java.time.Duration.between(last.time, end).toHours() > 36) null
            else last.heartRateVariabilityMillis to r.map { it.heartRateVariabilityMillis }.average()
        }
    }.getOrNull()

    /** Име на източника за етикета „от …“. */
    fun sourceName(watch: String) = Watches.all.firstOrNull { it.id == watch }?.name ?: "часовника"
}

data class Watch(val id: String, val name: String, val hc: Boolean, val how: String)

object Watches {
    val all = listOf(
        Watch("amazfit", "Amazfit", true, "В Zepp: Профил → Свързване с приложения → Health Connect → включи „Сън“. После натисни „Свържи“ тук."),
        Watch("garmin", "Garmin", true, "В Garmin Connect: Още → Настройки → Health Connect → разреши „Сън“. Ако опцията липсва – обнови Garmin Connect; дотогава въвеждай ръчно."),
        Watch("samsung", "Samsung", true, "В Samsung Health: Настройки → Health Connect → разреши запис на „Сън“."),
        Watch("xiaomi", "Xiaomi", true, "В Mi Fitness: Профил → Health Connect → включи. Данните идват след синхронизиране сутрин."),
        Watch("fitbit", "Fitbit / Pixel", true, "Fitbit и Pixel Watch пишат в Health Connect автоматично – само разреши достъпа тук."),
        Watch("huawei", "Huawei", false, "Huawei Health не пише в Health Connect. Засега въвеждай нощта ръчно – отнема 10 секунди. Внасяне от екранна снимка идва в следваща версия."),
        Watch("none", "Нямам часовник", false, "Няма проблем: сутрин отбелязваш кога си легнал, кога си станал и как се чувстваш. Планът и будилникът работят и така."),
    )
}
