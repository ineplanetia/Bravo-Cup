package kz.bravocup.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack

// Фоновая музыка: генерируется кодом (без файлов), играет по кругу
object Music {
    var enabled = true
    private const val SR = 22050
    private var track: AudioTrack? = null
    private var data: ShortArray? = null
    @Volatile private var wanted = false
    @Volatile private var busy = false

    @Synchronized
    fun start() {
        wanted = true
        if (!enabled || track != null || busy) return
        busy = true
        Thread {
            try {
                val d = data ?: synth().also { data = it }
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
                    d.size * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                t.write(d, 0, d.size)
                t.setLoopPoints(0, d.size, -1)
                t.setVolume(0.3f)
                synchronized(Music) {
                    if (wanted && enabled) { t.play(); track = t } else t.release()
                    busy = false
                }
            } catch (e: Exception) {
                busy = false
            }
        }.start()
    }

    @Synchronized
    fun stop() {
        wanted = false
        try {
            track?.stop()
            track?.release()
        } catch (e: Exception) {
        }
        track = null
    }

    private fun synth(): ShortArray {
        val beat = SR * 60 / 92
        val bars = 8
        val total = beat * 4 * bars
        val buf = FloatArray(total)
        fun note(start: Int, freq: Double, len: Int, amp: Float) {
            for (i in 0 until len) {
                val env = Math.exp(-3.5 * i / len).toFloat() * minOf(1f, i / 200f)
                val s = Math.sin(2.0 * Math.PI * freq * i / SR).toFloat() +
                        0.3f * Math.sin(4.0 * Math.PI * freq * i / SR).toFloat()
                buf[(start + i) % total] += s * env * amp
            }
        }
        val roots = doubleArrayOf(220.0, 174.61, 261.63, 196.0)
        val minor = intArrayOf(0, 3, 7)
        val major = intArrayOf(0, 4, 7)
        val pattern = intArrayOf(0, 1, 2, 1, 2, 1, 0, 1)
        for (bar in 0 until bars) {
            val ci = (bar / 2) % 4
            val root = roots[ci]
            val tri = if (ci == 0) minor else major
            note(bar * 4 * beat, root / 2, beat * 2, 0.30f)
            note(bar * 4 * beat + beat * 2, root / 2, beat * 2, 0.22f)
            for (step in 0 until 8) {
                val f = root * Math.pow(2.0, (tri[pattern[step]] + 12) / 12.0)
                note(bar * 4 * beat + step * beat / 2, f, beat, 0.16f)
            }
        }
        var max = 0.01f
        for (v in buf) if (Math.abs(v) > max) max = Math.abs(v)
        return ShortArray(total) { (buf[it] / max * 0.8f * Short.MAX_VALUE).toInt().toShort() }
    }
}
