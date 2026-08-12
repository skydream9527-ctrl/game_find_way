package com.gameway.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.gameway.domain.engine.GameSound
import com.gameway.domain.engine.SoundPlayer
import kotlin.math.PI
import kotlin.math.sin

/**
 * 透過程序化合成播放簡短音效，不依賴 res/raw 音檔資源。
 */
class AndroidSoundPlayer(context: Context) : SoundPlayer {
    private val sampleRate = 44100
    private var volume: Float = 1.0f
    private var muted: Boolean = false
    private val soundCache = java.util.concurrent.ConcurrentHashMap<GameSound, ByteArray>()

    private val soundSpecs: Map<GameSound, SoundSpec> = mapOf(
        GameSound.JUMP to SoundSpec(frequency = 660f, endFrequency = 990f, durationMs = 120, waveform = Waveform.SINE),
        GameSound.LAND to SoundSpec(frequency = 220f, endFrequency = 110f, durationMs = 100, waveform = Waveform.SINE),
        GameSound.COIN to SoundSpec(frequency = 880f, endFrequency = 1320f, durationMs = 90, waveform = Waveform.SQUARE),
        GameSound.POWERUP to SoundSpec(frequency = 440f, endFrequency = 1320f, durationMs = 200, waveform = Waveform.SINE),
        GameSound.FAIL to SoundSpec(frequency = 330f, endFrequency = 110f, durationMs = 400, waveform = Waveform.SAW),
        GameSound.COMPLETE to SoundSpec(frequency = 523f, endFrequency = 1046f, durationMs = 350, waveform = Waveform.SINE),
        GameSound.COUNTDOWN_TICK to SoundSpec(frequency = 880f, endFrequency = 880f, durationMs = 80, waveform = Waveform.SQUARE)
    )

    override fun play(sound: GameSound) {
        if (muted) return
        val spec = soundSpecs[sound] ?: return
        val buffer = soundCache.getOrPut(sound) { synthesize(spec) }
        playBuffer(buffer)
    }

    private fun synthesize(spec: SoundSpec): ByteArray {
        val numSamples = sampleRate * spec.durationMs / 1000
        val buffer = ByteArray(numSamples * 2)
        val vol = (volume * 0.4f).coerceIn(0f, 1f)
        for (i in 0 until numSamples) {
            val progress = i.toFloat() / numSamples
            val freq = spec.frequency + (spec.endFrequency - spec.frequency) * progress
            val phase = (i.toFloat() * freq / sampleRate) * 2.0 * PI
            val sampleValue = when (spec.waveform) {
                Waveform.SINE -> sin(phase)
                Waveform.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
                Waveform.SAW -> ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
            }
            // 簡單 envelope（fade out 尾段 20%）
            val envelope = if (progress > 0.8f) (1f - (progress - 0.8f) / 0.2f) else 1f
            val sample = (sampleValue * 32767 * vol * envelope).toInt().coerceIn(-32768, 32767).toShort()
            buffer[i * 2] = (sample.toInt() and 0xFF).toByte()
            buffer[i * 2 + 1] = (sample.toInt() shr 8 and 0xFF).toByte()
        }
        return buffer
    }

    private fun playBuffer(buffer: ByteArray) {
        try {
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            audioTrack.write(buffer, 0, buffer.size)
            audioTrack.play()
            // 短音效直接釋放；靜態模式播放完即停止
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
            }, (buffer.size * 1000L / sampleRate / 2) + 50L)
        } catch (_: Exception) {
            // 忽略音效播放失敗，不阻斷遊戲
        }
    }

    override fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
    }

    override fun mute() { muted = true }
    override fun unmute() { muted = false }
    override fun isMuted(): Boolean = muted
}

private data class SoundSpec(
    val frequency: Float,
    val endFrequency: Float,
    val durationMs: Int,
    val waveform: Waveform
)

private enum class Waveform { SINE, SQUARE, SAW }
