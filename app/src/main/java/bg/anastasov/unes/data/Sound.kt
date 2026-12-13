package bg.anastasov.unes.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Мелодиите се генерират на място – без файлове и без лицензи. */
object Sound {
    const val RATE = 22050
    val names = listOf("Изгрев", "Камбанки", "Пиано", "Вълни", "Птици")
    val icons = listOf("sun", "bell", "music", "wave", "spark")

    private fun midi(n: Int) = 440.0 * 2.0.pow((n - 69) / 12.0)

    /** 16 секунди, безшевен кръг. */
    fun melody(i: Int): ShortArray {
        val secs = 16
        val n = RATE * secs
        val buf = FloatArray(n)
        when (i) {
            0 -> sunrise(buf)
            1 -> bells(buf)
            2 -> piano(buf)
            3 -> waves(buf)
            else -> birds(buf)
        }
        return finish(buf)
    }

    private fun addTone(buf: FloatArray, start: Double, dur: Double, f: Double, amp: Double, attack: Double, decay: Double, harm: DoubleArray = doubleArrayOf(1.0)) {
        val s0 = (start * RATE).toInt(); val len = (dur * RATE).toInt()
        for (k in 0 until len) {
            val idx = (s0 + k) % buf.size
            val t = k.toDouble() / RATE
            val env = (if (t < attack) t / attack else 1.0) * exp(-t / decay) * (if (t > dur - 0.05) ((dur - t) / 0.05).coerceAtLeast(0.0) else 1.0)
            var v = 0.0
            for (h in harm.indices) v += harm[h] * sin(2 * PI * f * (h + 1) * t)
            buf[idx] += (v * env * amp).toFloat()
        }
    }

    private fun sunrise(buf: FloatArray) {
        // мек акорд и арпеджио: C – Am – F – G, по 4 сек
        val chords = listOf(intArrayOf(60, 64, 67), intArrayOf(57, 60, 64), intArrayOf(53, 57, 60), intArrayOf(55, 59, 62))
        chords.forEachIndexed { ci, ch ->
            val t0 = ci * 4.0
            ch.forEach { addTone(buf, t0, 4.2, midi(it - 12), 0.07, 1.2, 6.0, doubleArrayOf(1.0, 0.3)) }
            for (k in 0 until 8) {
                val note = ch[k % 3] + if (k >= 3) 12 else 0
                addTone(buf, t0 + k * 0.5, 1.6, midi(note), 0.09, 0.02, 0.7, doubleArrayOf(1.0, 0.25, 0.08))
            }
        }
    }

    private fun bells(buf: FloatArray) {
        val pent = intArrayOf(72, 74, 76, 79, 81, 84)
        val rnd = Random(7)
        var t = 0.0
        while (t < 15.0) {
            val f = midi(pent[rnd.nextInt(pent.size)])
            val s0 = (t * RATE).toInt(); val len = (2.6 * RATE).toInt()
            for (k in 0 until len) {
                val idx = (s0 + k) % buf.size
                val tt = k.toDouble() / RATE
                val env = exp(-tt / 0.9) * (if (tt < 0.004) tt / 0.004 else 1.0)
                val mod = 2.2 * exp(-tt / 0.5) * sin(2 * PI * f * 3.5 * tt)
                buf[idx] += (0.14 * env * sin(2 * PI * f * tt + mod)).toFloat()
            }
            t += if (rnd.nextBoolean()) 0.5 else 1.0
        }
    }

    private fun piano(buf: FloatArray) {
        val line = intArrayOf(64, 67, 72, 71, 67, 64, 65, 69, 72, 74, 72, 69, 67, 64, 62, 60)
        val bass = intArrayOf(48, 48, 53, 55)
        line.forEachIndexed { k, n -> addTone(buf, k * 1.0, 2.2, midi(n), 0.12, 0.008, 0.9, doubleArrayOf(1.0, 0.45, 0.2, 0.1)) }
        bass.forEachIndexed { k, n -> addTone(buf, k * 4.0, 4.0, midi(n), 0.08, 0.01, 1.8, doubleArrayOf(1.0, 0.3)) }
    }

    private fun waves(buf: FloatArray) {
        val rnd = Random(3)
        var lp = 0.0; var lp2 = 0.0
        for (k in buf.indices) {
            val w = rnd.nextDouble() * 2 - 1
            lp += 0.06 * (w - lp); lp2 += 0.02 * (lp - lp2)
            val t = k.toDouble() / RATE
            val swell = 0.35 + 0.65 * (0.5 - 0.5 * kotlin.math.cos(2 * PI * t / 8.0)).pow(1.6)
            buf[k] += (lp * 1.6 * swell + lp2 * 1.2).toFloat()
        }
        // кротко пиано отгоре
        intArrayOf(76, 72, 79, 74).forEachIndexed { k, n -> addTone(buf, k * 4.0 + 1.0, 3.0, midi(n), 0.05, 0.02, 1.4, doubleArrayOf(1.0, 0.2)) }
    }

    private fun birds(buf: FloatArray) {
        val rnd = Random(11)
        // тих фон
        intArrayOf(60, 67, 64).forEach { addTone(buf, 0.0, 16.0, midi(it - 12), 0.03, 3.0, 40.0) }
        var t = 0.3
        while (t < 15.4) {
            val notes = 2 + rnd.nextInt(4)
            val base = 2600.0 + rnd.nextDouble() * 1400
            for (c in 0 until notes) {
                val s0 = ((t + c * 0.11) * RATE).toInt(); val len = (0.08 * RATE).toInt()
                val up = rnd.nextBoolean()
                for (k in 0 until len) {
                    val idx = (s0 + k) % buf.size
                    val x = k.toDouble() / len
                    val f = base * (if (up) 1 + 0.35 * x else 1.35 - 0.35 * x)
                    val env = sin(PI * x)
                    buf[idx] += (0.08 * env * sin(2 * PI * f * k / RATE)).toFloat()
                }
            }
            t += 0.7 + rnd.nextDouble() * 1.6
        }
    }

    /** Розов шум за заспиване, 10 сек кръг с плавен преход. */
    fun pinkNoise(): ShortArray {
        val n = RATE * 10
        val buf = FloatArray(n)
        val rnd = Random(5)
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
        for (k in 0 until n) {
            val w = rnd.nextDouble() * 2 - 1
            b0 = 0.99765 * b0 + w * 0.0990460; b1 = 0.96300 * b1 + w * 0.2965164; b2 = 0.57000 * b2 + w * 1.0526913
            buf[k] = ((b0 + b1 + b2 + w * 0.1848) * 0.11).toFloat()
        }
        // кръстосан преход за безшевен кръг
        val fade = RATE / 2
        for (k in 0 until fade) { val a = k.toFloat() / fade; buf[k] = buf[k] * a + buf[n - fade + k] * (1 - a) }
        return finish(buf.copyOf(n - fade))
    }

    private fun finish(buf: FloatArray): ShortArray {
        var peak = 0.0001f
        for (v in buf) if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
        val g = 0.85f / peak
        return ShortArray(buf.size) { (buf[it] * g * 32767).toInt().coerceIn(-32767, 32767).toShort() }
    }

    fun track(data: ShortArray, alarm: Boolean): AudioTrack {
        val attrs = AudioAttributes.Builder()
            .setUsage(if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val fmt = AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        val t = AudioTrack(attrs, fmt, data.size * 2, AudioTrack.MODE_STATIC, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
        t.write(data, 0, data.size)
        t.setLoopPoints(0, data.size, -1)
        return t
    }
}

/** Кратко прослушване на мелодия в настройките. */
object Preview {
    private var t: AudioTrack? = null
    private val h = android.os.Handler(android.os.Looper.getMainLooper())

    fun play(i: Int) {
        stop()
        Thread {
            val tr = Sound.track(Sound.melody(i), false)
            tr.setVolume(0.6f)
            t = tr; tr.play()
            h.postDelayed({ stop() }, 7000)
        }.start()
    }

    fun stop() { h.removeCallbacksAndMessages(null); runCatching { t?.stop(); t?.release() }; t = null }
}

/** Розов шум за нощния екран. */
object Noise {
    private var t: AudioTrack? = null
    val playing get() = t != null

    fun start() {
        if (t != null) return
        Thread { val tr = Sound.track(Sound.pinkNoise(), false); tr.setVolume(0.35f); t = tr; tr.play() }.start()
    }

    fun stop() { runCatching { t?.stop(); t?.release() }; t = null }
}
