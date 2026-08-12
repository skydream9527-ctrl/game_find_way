package com.gameway.data.audio

import kotlin.math.PI
import kotlin.math.sin

class Oscillator(private val sampleRate: Int = 44100) {
    // phase 為共享可變狀態；多執行緒同時呼叫 generateTone/reset 會造成資料競爭。
    // 用 @Synchronized 確保同一時間只有一個執行緒能修改 phase。
    private var phase = 0.0

    @Synchronized
    fun generateTone(frequency: Float, durationMs: Int, volume: Float = 0.3f): ByteArray {
        val numSamples = (sampleRate * durationMs / 1000)
        val buffer = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val sample = (sin(phase * 2 * PI) * 32767 * volume).toInt().coerceIn(-32768, 32767).toShort()
            buffer[i * 2] = (sample.toInt() and 0xFF).toByte()
            buffer[i * 2 + 1] = (sample.toInt() shr 8 and 0xFF).toByte()
            phase += frequency / sampleRate
            if (phase > 1.0) phase -= 1.0
        }
        return buffer
    }

    @Synchronized
    fun reset() {
        phase = 0.0
    }
}

data class Note(val frequency: Float, val durationMs: Int)