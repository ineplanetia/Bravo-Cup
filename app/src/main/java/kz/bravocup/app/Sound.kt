package kz.bravocup.app

import android.media.AudioManager
import android.media.ToneGenerator

// Простые звуки без файлов: системный генератор тонов
object Sound {
    var enabled = true
    private var gen: ToneGenerator? = null

    private fun play(tone: Int, ms: Int) {
        if (!enabled) return
        try {
            if (gen == null) gen = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            gen?.startTone(tone, ms)
        } catch (e: Exception) {
            // звук не критичен, игнорируем ошибки
        }
    }

    fun click() = play(ToneGenerator.TONE_PROP_BEEP, 60)
    fun ok() = play(ToneGenerator.TONE_PROP_ACK, 150)
    fun bad() = play(ToneGenerator.TONE_PROP_NACK, 200)
    fun tap() = play(ToneGenerator.TONE_DTMF_1, 40)
    fun win() = play(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
}
