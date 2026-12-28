package com.sleeppet.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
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
 * Incluye gestión de AudioFocus (pausa en llamadas/alarmas y baja volumen con ducking).
 */
class AmbientSoundPlayer(context: Context) {

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(Dispatchers.Default)
    private var playJob: Job? = null
    private var timerJob: Job? = null
    private var track: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null
    private var autoStopCallback: (() -> Unit)? = null

    @Volatile
    private var volume: Float = 0.45f

    @Volatile
    private var duckFactor: Float = 1.0f

    @Volatile
    private var pausedByFocus: Boolean = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                stop()
                autoStopCallback?.invoke()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pausedByFocus = true
                runCatching { track?.pause() }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duckFactor = 0.25f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                duckFactor = 1.0f
                if (pausedByFocus) {
                    pausedByFocus = false
                    runCatching { track?.play() }
                }
            }
        }
    }

    fun setVolume(value: Float) {
        volume = value.coerceIn(0.05f, 1f)
    }

    private fun requestFocus(attrs: AudioAttributes): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun start(type: AmbientSoundType, timerMinutes: Int?, onAutoStop: () -> Unit): Boolean {
        stop()
        autoStopCallback = onAutoStop

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        if (!requestFocus(attrs)) {
            return false
        }

        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(attrs)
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
        pausedByFocus = false
        duckFactor = 1.0f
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
                if (pausedByFocus) {
                    delay(120L)
                    continue
                }
                val vol = (volume * duckFactor).toDouble()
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
        return true
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        playJob?.cancel()
        playJob = null
        pausedByFocus = false
        duckFactor = 1.0f
        track?.let { t ->
            runCatching {
                t.pause()
                t.flush()
                t.release()
            }
        }
        track = null
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
    }
}
