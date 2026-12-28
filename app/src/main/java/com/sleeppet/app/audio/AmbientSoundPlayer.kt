package com.sleeppet.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundType(val label: String) {
    RAIN("Lluvia suave"),
    BROWN_NOISE("Ruido marrón"),
    PINK_NOISE("Ruido rosa")
}

/**
 * Sintetizador liviano 100% offline para la pestaña Ritual (sin archivos MP3).
 * Genera lluvia suave, ruido marrón o ruido rosa en streaming PCM mono 16-bit.
 */
class AmbientSoundPlayer {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var playJob: Job? = null
    private var timerJob: Job? = null
    private var track: AudioTrack? = null

    @Volatile
    private var volume: Float = 0.45f

    fun setVolume(value: Float) {
        volume = value.coerceIn(0.05f, 1f)
    }

    fun start(type: AmbientSoundType, timerMinutes: Int?, onAutoStop: () -> Unit) {
        stop()
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        track = audioTrack
        audioTrack.play()

        playJob = scope.launch {
            val buffer = ShortArray(1024)
            var brown = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var phase = 0.0
            var lp = 0.0

            while (isActive) {
                val vol = volume.toDouble()
                for (i in buffer.indices) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    val sample = when (type) {
                        AmbientSoundType.BROWN_NOISE -> {
                            brown = (brown + 0.02 * white) / 1.02
                            brown * 3.2
                        }
                        AmbientSoundType.PINK_NOISE -> {
                            b0 = 0.997 * b0 + white * 0.029
                            b1 = 0.985 * b1 + white * 0.032
                            b2 = 0.950 * b2 + white * 0.048
                            (b0 + b1 + b2 + white * 0.12) * 0.65
                        }
                        AmbientSoundType.RAIN -> {
                            lp = lp * 0.82 + white * 0.18
                            val swell = 0.72 + 0.28 * sin(phase)
                            phase += 0.00018
                            (lp * 1.9 + white * 0.10) * swell
                        }
                    }
                    val scaled = (sample * vol * 16000.0).coerceIn(-32767.0, 32767.0)
                    buffer[i] = scaled.toInt().toShort()
                }
                audioTrack.write(buffer, 0, buffer.size)
            }
        }

        if (timerMinutes != null && timerMinutes > 0) {
            timerJob = scope.launch {
                delay(timerMinutes * 60_000L)
                stop()
                onAutoStop()
            }
        }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        playJob?.cancel()
        playJob = null
        track?.let { t ->
            runCatching {
                t.pause()
                t.flush()
                t.release()
            }
        }
        track = null
    }
}
