package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency synthesized PS5-style console UI sound effects powered by SoundPool.
 * Generates compact cached 24 kHz mono PCM WAV buffers once on Dispatchers.IO.
 */
class ConsoleSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var navTickId: Int = 0

    @Volatile
    private var confirmId: Int = 0

    @Volatile
    private var backId: Int = 0

    @Volatile
    private var launchId: Int = 0

    @Volatile
    private var lastNavTickMs: Long = 0L

    init {
        scope.launch {
            runCatching {
                val dir = File(appContext.cacheDir, "ps5_sfx_v1").apply { mkdirs() }
                navTickId = loadOrCreate(dir, "nav_tick.wav") { buildNavTickSamples() }
                confirmId = loadOrCreate(dir, "confirm.wav") { buildConfirmSamples() }
                backId = loadOrCreate(dir, "back.wav") { buildBackSamples() }
                launchId = loadOrCreate(dir, "launch.wav") { buildLaunchSamples() }
            }
        }
    }

    fun playNavTick() {
        if (!enabled || navTickId == 0) return
        val now = System.currentTimeMillis()
        if (now - lastNavTickMs < 28L) return
        lastNavTickMs = now
        soundPool.play(navTickId, 0.36f, 0.36f, 1, 0, 1.0f)
    }

    fun playConfirm() {
        if (!enabled || confirmId == 0) return
        soundPool.play(confirmId, 0.50f, 0.50f, 1, 0, 1.0f)
    }

    fun playBack() {
        if (!enabled || backId == 0) return
        soundPool.play(backId, 0.44f, 0.44f, 1, 0, 1.0f)
    }

    fun playLaunch() {
        if (!enabled || launchId == 0) return
        soundPool.play(launchId, 0.65f, 0.65f, 2, 0, 1.0f)
    }

    fun release() {
        scope.cancel()
        runCatching { soundPool.release() }
    }

    private fun loadOrCreate(dir: File, name: String, generator: () -> ShortArray): Int {
        val file = File(dir, name)
        if (!file.exists() || file.length() < 44L) {
            val samples = generator()
            val wavBytes = encodeWavPcm16(samples, SAMPLE_RATE)
            FileOutputStream(file).use { it.write(wavBytes) }
        }
        return soundPool.load(file.absolutePath, 1)
    }

    private fun buildNavTickSamples(): ShortArray {
        val durationMs = 52
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.0025)).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * 82.0)
            val wave =
                0.68 * sin(2.0 * PI * 1174.66 * t) + // D6 crystalline glass
                    0.32 * sin(2.0 * PI * 1760.0 * t) // A6 harmonic shimmer
            (wave * env * 0.48 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildConfirmSamples(): ShortArray {
        val durationMs = 175
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = (i / (SAMPLE_RATE * 0.004)).coerceIn(0.0, 1.0) * exp(-t * 28.0)
            val t2 = (t - 0.036).coerceAtLeast(0.0)
            val env2 = if (t >= 0.036) {
                ((t - 0.036) / 0.005).coerceIn(0.0, 1.0) * exp(-t2 * 18.0)
            } else {
                0.0
            }
            val tone1 = sin(2.0 * PI * 587.33 * t) + 0.28 * sin(2.0 * PI * 1174.66 * t)
            val tone2 = sin(2.0 * PI * 880.0 * t) + 0.25 * sin(2.0 * PI * 1760.0 * t)
            val mixed = 0.46 * tone1 * env1 + 0.54 * tone2 * env2
            (mixed * 0.50 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildBackSamples(): ShortArray {
        val durationMs = 135
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = (i / (SAMPLE_RATE * 0.004)).coerceIn(0.0, 1.0) * exp(-t * 34.0)
            val t2 = (t - 0.030).coerceAtLeast(0.0)
            val env2 = if (t >= 0.030) {
                ((t - 0.030) / 0.005).coerceIn(0.0, 1.0) * exp(-t2 * 24.0)
            } else {
                0.0
            }
            val tone1 = sin(2.0 * PI * 739.99 * t)
            val tone2 = sin(2.0 * PI * 554.37 * t)
            val mixed = 0.50 * tone1 * env1 + 0.50 * tone2 * env2
            (mixed * 0.46 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildLaunchSamples(): ShortArray {
        val durationMs = 420
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.018)).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * 7.8)
            val c4 = 0.34 * sin(2.0 * PI * 261.63 * t)
            val g4 = 0.28 * sin(2.0 * PI * 392.00 * t)
            val d5 = 0.24 * sin(2.0 * PI * 587.33 * t) * ((t - 0.025).coerceAtLeast(0.0) / 0.03).coerceIn(0.0, 1.0)
            val e5 = 0.20 * sin(2.0 * PI * 659.25 * t) * ((t - 0.055).coerceAtLeast(0.0) / 0.04).coerceIn(0.0, 1.0)
            val mixed = (c4 + g4 + d5 + e5) * env
            (mixed * 0.62 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun encodeWavPcm16(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeString(s: String) {
            out.write(s.toByteArray(Charsets.US_ASCII))
        }

        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }

        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeString("RIFF")
        writeIntLE(36 + dataSize)
        writeString("WAVE")
        writeString("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2)
        writeShortLE(16)
        writeString("data")
        writeIntLE(dataSize)
        for (sample in samples) {
            writeShortLE(sample.toInt())
        }
        return out.toByteArray()
    }

    private companion object {
        const val SAMPLE_RATE = 24000
    }
}
