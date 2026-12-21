package kz.bravocup.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

// Фоновая музыка: каждый раз генерируется новая спокойная мелодия (без файлов).
// 5 стилей, случайная тональность и прогрессия, трек меняется каждые 70-100 секунд.
object Music {
    var enabled = true
    private const val SR = 22050
    private const val KINDS = 5
    private const val VOL = 0.3f
    private val lock = Any()
    @Volatile private var wanted = false
    @Volatile private var gen = 0
    @Volatile private var skip = false
    private var runningGen = -1
    private var thread: Thread? = null
    @Volatile private var cur: AudioTrack? = null

    fun start() {
        synchronized(lock) {
            wanted = true
            if (!enabled || runningGen == gen) return
            runningGen = gen
            val g = gen
            thread = Thread { loop(g) }.also { it.isDaemon = true; it.start() }
        }
    }

    fun stop() {
        synchronized(lock) {
            wanted = false
            gen++
            thread?.interrupt()
            thread = null
            try { cur?.stop(); cur?.release() } catch (e: Exception) { }
            cur = null
        }
    }

    // сменить мелодию прямо сейчас (например, при входе в игру)
    fun next() {
        if (!enabled) return
        skip = true
        start()
    }

    private fun alive(g: Int) = g == gen && wanted && enabled

    private fun loop(g: Int) {
        var last = -1
        try {
            while (alive(g)) {
                var kind: Int
                do { kind = Random.nextInt(KINDS) } while (kind == last)
                last = kind
                val data = synth(kind, Random(System.nanoTime()))
                if (!alive(g)) break
                val t = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                    AudioFormat.Builder()
                        .setSampleRate(SR)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    data.size * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                t.write(data, 0, data.size)
                t.setLoopPoints(0, data.size, -1)
                t.setVolume(0f)
                cur = t
                t.play()
                skip = false
                for (i in 1..30) { if (!alive(g)) break; t.setVolume(VOL * i / 30f); Thread.sleep(100) }
                var el = 0
                val playMs = 70_000 + Random.nextInt(30_000)
                while (alive(g) && !skip && el < playMs) { Thread.sleep(200); el += 200 }
                if (alive(g)) for (i in 19 downTo 0) { t.setVolume(VOL * i / 20f); Thread.sleep(100) }
                try { t.stop() } catch (e: Exception) { }
                t.release()
                if (cur === t) cur = null
            }
        } catch (e: InterruptedException) {
        } catch (e: Exception) {
        } finally {
            synchronized(lock) { if (runningGen == g) runningGen = -1 }
        }
    }

    private fun synth(kind: Int, rnd: Random): ShortArray {
        val bpm = intArrayOf(76, 66, 72, 74, 58)[kind] + rnd.nextInt(-4, 5)
        val beat = SR * 60 / bpm
        val total = beat * 4 * 8
        val buf = FloatArray(total)
        val root = doubleArrayOf(196.0, 220.0, 246.94, 261.63, 293.66)[rnd.nextInt(5)]
        val progs = listOf(
            listOf(0 to false, 7 to false, 9 to true, 5 to false),
            listOf(9 to true, 5 to false, 0 to false, 7 to false),
            listOf(0 to false, 5 to false, 9 to true, 7 to false),
            listOf(5 to false, 0 to false, 7 to false, 9 to true)
        )
        val prog = progs[rnd.nextInt(progs.size)]
        val pent = intArrayOf(0, 2, 4, 7, 9)
        fun fr(base: Double, semis: Int) = base * 2.0.pow(semis / 12.0)
        fun chord(minor: Boolean) = intArrayOf(0, if (minor) 3 else 4, 7)
        fun pluck(start: Int, f: Double, len: Int, amp: Float, decay: Double, harm: Float) {
            for (i in 0 until len) {
                val env = min(1f, i / 150f) * exp(-decay * i / len).toFloat()
                val x = 2.0 * PI * f * i / SR
                val s = sin(x).toFloat() + harm * sin(2 * x).toFloat() + harm * 0.5f * sin(3 * x).toFloat()
                buf[(start + i) % total] += s * env * amp
            }
        }
        fun bell(start: Int, f: Double, len: Int, amp: Float) {
            for (i in 0 until len) {
                val env = min(1f, i / 60f) * exp(-5.0 * i / len).toFloat()
                val x = 2.0 * PI * f * i / SR
                val s = sin(x).toFloat() + 0.45f * sin(2.76 * x).toFloat() + 0.2f * sin(5.4 * x).toFloat()
                buf[(start + i) % total] += s * env * amp
            }
        }
        fun pad(start: Int, f: Double, len: Int, amp: Float) {
            for (i in 0 until len) {
                val e = sin(PI * i / len).toFloat()
                val x = 2.0 * PI * f * i / SR
                val s = sin(x).toFloat() + 0.8f * sin(x * 1.004).toFloat() + 0.3f * sin(x * 2).toFloat()
                buf[(start + i) % total] += s * e * e * amp
            }
        }

        when (kind) {
            0 -> { // арпеджио, как фортепиано
                val pat = intArrayOf(0, 1, 2, 3, 2, 1, 2, 1)
                for (bar in 0 until 8) {
                    val (deg, mn) = prog[bar % 4]
                    val ch = chord(mn)
                    val notes = intArrayOf(ch[0], ch[1], ch[2], ch[0] + 12)
                    val b0 = bar * 4 * beat
                    pluck(b0, fr(root / 2, deg), beat * 4, 0.30f, 2.0, 0.2f)
                    for (step in 0 until 8) pluck(b0 + step * beat / 2, fr(root, deg + notes[pat[step]]), beat, 0.15f, 3.5, 0.3f)
                }
            }
            1 -> { // мягкие пэды и редкие колокольчики
                for (seg in 0 until 4) {
                    val (deg, mn) = prog[seg]
                    for (c in chord(mn)) pad(seg * 8 * beat, fr(root, deg + c), beat * 9, 0.11f)
                    pad(seg * 8 * beat, fr(root / 2, deg), beat * 9, 0.14f)
                }
                for (b in 0 until 32 step 2) if (rnd.nextInt(100) < 40) {
                    bell(b * beat, fr(root * 2, pent[rnd.nextInt(5)] + 12 * rnd.nextInt(2)), beat * 4, 0.09f)
                }
            }
            2 -> { // музыкальная шкатулка
                var idx = 5
                for (step in 0 until 64) if (rnd.nextInt(100) < 70) {
                    idx = (idx + rnd.nextInt(-2, 3)).coerceIn(0, 9)
                    bell(step * beat / 2, fr(root * 2, pent[idx % 5] + 12 * (idx / 5)), beat * 3, 0.13f)
                }
                for (seg in 0 until 4) {
                    val (deg, mn) = prog[seg]
                    for (c in chord(mn)) pad(seg * 8 * beat, fr(root, deg + c), beat * 9, 0.05f)
                }
            }
            3 -> { // лоу-фай
                for (bar in 0 until 8) {
                    val (deg, mn) = prog[bar % 4]
                    val ch = chord(mn)
                    val b0 = bar * 4 * beat
                    pluck(b0, fr(root / 2, deg), beat * 2, 0.32f, 3.0, 0.15f)
                    pluck(b0 + 2 * beat, fr(root / 2, deg + 7), beat * 2, 0.22f, 3.0, 0.15f)
                    for (c in ch) {
                        pluck(b0 + beat * 3 / 2, fr(root, deg + c), beat, 0.09f, 4.0, 0.1f)
                        pluck(b0 + beat * 7 / 2, fr(root, deg + c), beat, 0.07f, 4.0, 0.1f)
                    }
                    for (step in 0 until 8) {
                        val off = b0 + step * beat / 2 + (if (step % 2 == 1) beat / 10 else 0)
                        if (rnd.nextInt(100) < 45) pluck(off, fr(root * 2, pent[rnd.nextInt(5)]), beat, 0.12f, 3.0, 0.15f)
                        for (i in 0 until 600) buf[(off + i) % total] += (rnd.nextFloat() * 2f - 1f) * 0.03f * exp(-8.0 * i / 600).toFloat()
                    }
                }
            }
            else -> { // эмбиент: гул и редкие колокольчики
                val f0 = Math.round(root / 2 * total / SR.toDouble()) * SR.toDouble() / total
                val f1 = Math.round(root / 2 * 1.5 * total / SR.toDouble()) * SR.toDouble() / total
                for (i in 0 until total) {
                    val lfo = 0.75f + 0.25f * sin(2.0 * PI * 4 * i / total).toFloat()
                    buf[i] += (0.20f * sin(2.0 * PI * f0 * i / SR).toFloat() + 0.12f * sin(2.0 * PI * f1 * i / SR).toFloat()) * lfo
                }
                for (b in 0 until 32 step 3) if (rnd.nextInt(100) < 55) {
                    bell(b * beat, fr(root * 2, pent[rnd.nextInt(5)] + 12 * rnd.nextInt(2)), beat * 6, 0.12f)
                }
                for (seg in 0 until 4) pad(seg * 8 * beat, fr(root, prog[seg].first), beat * 9, 0.08f)
            }
        }

        // лёгкое эхо, чтобы звучало объёмнее
        val d = SR * 3 / 10
        val out = buf.copyOf()
        var g = 0.38f
        for (pass in 1..3) {
            for (i in 0 until total) out[(i + d * pass) % total] += buf[i] * g
            g *= 0.38f
        }
        var max = 0.01f
        for (v in out) if (Math.abs(v) > max) max = Math.abs(v)
        return ShortArray(total) { (out[it] / max * 0.8f * Short.MAX_VALUE).toInt().toShort() }
    }
}
