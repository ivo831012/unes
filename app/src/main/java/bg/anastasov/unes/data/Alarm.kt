package bg.anastasov.unes.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import bg.anastasov.unes.MainActivity
import bg.anastasov.unes.R
import bg.anastasov.unes.WakeActivity
import java.time.LocalDateTime
import java.time.ZoneId

object Alarms {
    const val CH_ALARM = "alarm"
    const val CH_HINTS = "hints"
    const val CH_DAWN = "dawn"
    private const val RC_ALARM = 100
    private const val RC_DAWN = 101
    private const val RC_SNOOZE = 102
    private const val RC_NAP = 103

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_ALARM, "Будилник", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false); description = "Будилникът на Унес"
        })
        nm.createNotificationChannel(NotificationChannel(CH_DAWN, "Изгрев на екрана", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false)
        })
        nm.createNotificationChannel(NotificationChannel(CH_HINTS, "Подсказки през деня", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Тихи подсказки: светлина, кафе, вечеря, душ, ритуал"
        })
    }

    fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Следващото звънене според дните и часа за ставане. */
    fun nextRing(s: Settings, now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        if (!s.alarmOn || s.alarmDays == 0) return null
        for (k in 0..7) {
            val d = now.toLocalDate().plusDays(k.toLong())
            if (!Plan.isDay(s.alarmDays, d.dayOfWeek.value - 1)) continue
            val t = Plan.wakeAt(s, d)
            if (t.isAfter(now.plusSeconds(30))) return t
        }
        return null
    }

    private fun pi(ctx: Context, rc: Int, action: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, rc, Intent(ctx, AlarmReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(ctx: Context) {
        val s = Store.load(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pi(ctx, RC_ALARM, ACTION_RING)); am.cancel(pi(ctx, RC_DAWN, ACTION_DAWN))
        val t = nextRing(s) ?: return
        val show = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java).putExtra("open", "alarm"), PendingIntent.FLAG_IMMUTABLE)
        runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(ms(t), show), pi(ctx, RC_ALARM, ACTION_RING)) }
        if (s.sunrise) {
            val dawn = t.minusMinutes(20)
            if (dawn.isAfter(LocalDateTime.now())) runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms(dawn), pi(ctx, RC_DAWN, ACTION_DAWN)) }
        }
    }

    fun snooze(ctx: Context, minutes: Int = 9) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val t = System.currentTimeMillis() + minutes * 60_000L
        val show = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), pi(ctx, RC_SNOOZE, ACTION_SNOOZED)) }
    }

    fun nap(ctx: Context, minutes: Int = 20) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val t = System.currentTimeMillis() + minutes * 60_000L
        val show = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), pi(ctx, RC_NAP, ACTION_NAP)) }
    }

    fun ringNow(ctx: Context, action: String = ACTION_TEST) {
        val i = Intent(ctx, AlarmService::class.java).setAction(action)
        ctx.startForegroundService(i)
    }

    const val ACTION_RING = "bg.anastasov.unes.RING"
    const val ACTION_DAWN = "bg.anastasov.unes.DAWN"
    const val ACTION_SNOOZED = "bg.anastasov.unes.SNOOZED"
    const val ACTION_NAP = "bg.anastasov.unes.NAP"
    const val ACTION_TEST = "bg.anastasov.unes.TEST"
    const val ACTION_STOP = "bg.anastasov.unes.STOP"
    const val ACTION_SNOOZE = "bg.anastasov.unes.SNOOZE"

    fun canFullScreen(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 34) ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else true

    fun canExact(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() else true
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Alarms.ACTION_DAWN -> showDawn(ctx)
            Alarms.ACTION_RING, Alarms.ACTION_SNOOZED, Alarms.ACTION_NAP -> {
                runCatching { ctx.startForegroundService(Intent(ctx, AlarmService::class.java).setAction(intent.action)) }
                if (intent.action == Alarms.ACTION_RING) Alarms.schedule(ctx)
            }
        }
    }

    private fun showDawn(ctx: Context) {
        Alarms.channels(ctx)
        val full = PendingIntent.getActivity(ctx, 3, Intent(ctx, WakeActivity::class.java).putExtra("dawn", true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, Alarms.CH_DAWN)
            .setSmallIcon(R.drawable.ic_notif).setContentTitle("Изгрев").setContentText("Светлината се усилва – будилникът е след 20 мин")
            .setCategory(Notification.CATEGORY_ALARM).setFullScreenIntent(full, true).setContentIntent(full).setAutoCancel(true).build()
        ctx.getSystemService(NotificationManager::class.java).notify(7, n)
    }
}

/** Свири мелодията с плавно усилване, вибрира и показва екрана за събуждане. */
class AlarmService : Service() {
    private var track: AudioTrack? = null
    private val h = Handler(Looper.getMainLooper())
    private var wl: PowerManager.WakeLock? = null
    private var started = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Alarms.ACTION_STOP -> { stopAll(); return START_NOT_STICKY }
            Alarms.ACTION_SNOOZE -> { Alarms.snooze(this); stopAll(); return START_NOT_STICKY }
        }
        Alarms.channels(this)
        val s = Store.load(this)
        val nap = intent?.action == Alarms.ACTION_NAP
        val full = PendingIntent.getActivity(this, 4, Intent(this, WakeActivity::class.java).putExtra("nap", nap)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 5, Intent(this, AlarmService::class.java).setAction(Alarms.ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val b = Notification.Builder(this, Alarms.CH_ALARM)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(if (nap) "Дрямката свърши" else "Добро утро")
            .setContentText(Sound.names[s.melody.coerceIn(0, 4)] + " · звукът се усилва")
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .setFullScreenIntent(full, true).setContentIntent(full)
            .addAction(Notification.Action.Builder(null, "Добро утро", stop).build())
        if (s.snooze && !nap) {
            val sn = PendingIntent.getService(this, 6, Intent(this, AlarmService::class.java).setAction(Alarms.ACTION_SNOOZE), PendingIntent.FLAG_IMMUTABLE)
            b.addAction(Notification.Action.Builder(null, "Още 9 мин", sn).build())
        }
        val n = b.build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(8, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(8, n)
        runCatching { startActivity(Intent(this, WakeActivity::class.java).putExtra("nap", nap).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        getSystemService(NotificationManager::class.java).cancel(7)

        if (track == null) {
            wl = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "unes:alarm").apply { acquire(11 * 60_000L) }
            started = System.currentTimeMillis()
            Thread {
                val tr = Sound.track(Sound.melody(s.melody.coerceIn(0, 4)), true)
                tr.setVolume(if (s.smooth) 0.0f else 1f)
                track = tr; tr.play()
            }.start()
            if (s.smooth) ramp()
            if (s.vibrate) h.postDelayed({ vibrate() }, 60_000)
            h.postDelayed({ stopAll() }, 10 * 60_000L)
        }
        return START_NOT_STICKY
    }

    /** От тишина до пълна сила за 2 мин. */
    private fun ramp() {
        val k = ((System.currentTimeMillis() - started) / 120_000f).coerceIn(0f, 1f)
        track?.setVolume(0.02f + 0.98f * k * k)
        if (k < 1f) h.postDelayed({ ramp() }, 500)
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        runCatching { v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 900, 400, 2200), 0)) }
    }

    private fun stopAll() {
        h.removeCallbacksAndMessages(null)
        runCatching { track?.stop(); track?.release() }; track = null
        val v = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        runCatching { v.cancel() }
        runCatching { wl?.release() }
        sendBroadcast(Intent(WakeActivity.CLOSE).setPackage(packageName))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { h.removeCallbacksAndMessages(null); runCatching { track?.release() }; super.onDestroy() }
}

/** Тихи подсказки за стъпките от деня. */
object Reminders {
    fun scheduleAll(ctx: Context) {
        val s = Store.load(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (i in 0 until 12) am.cancel(pi(ctx, i, "", ""))
        if (!s.hints || !s.onboarded) return
        val now = LocalDateTime.now()
        val d = Plan.dayOf(s, now)
        val list = (Plan.steps(s, d) + Plan.steps(s, d.plusDays(1)))
            .filter { it.notify != null }
            .map { if (it.id == "coffee") it.copy(at = it.at.minusMinutes(30)) else it }
            .filter { it.at.isAfter(now) && it.at.isBefore(now.plusHours(26)) }
            .take(12)
        list.forEachIndexed { i, st ->
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Alarms.ms(st.at), pi(ctx, i, st.title, st.notify!!)) }
        }
    }

    private fun pi(ctx: Context, i: Int, title: String, text: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, 200 + i, Intent(ctx, ReminderReceiver::class.java).putExtra("t", title).putExtra("x", text),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Alarms.channels(ctx)
        val t = intent.getStringExtra("t") ?: return
        val open = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, Alarms.CH_HINTS).setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(t).setContentText(intent.getStringExtra("x")).setContentIntent(open).setAutoCancel(true).build()
        runCatching { ctx.getSystemService(NotificationManager::class.java).notify(t.hashCode(), n) }
        Reminders.scheduleAll(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Alarms.schedule(ctx)
        Reminders.scheduleAll(ctx)
    }
}
