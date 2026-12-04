package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Silky 48 kHz synthesized PS5-style console UI sound effects powered by SoundPool.
 * Routed to Android's Media stream so volume naturally follows system Media volume.
 */
class ConsoleSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setLegacyStreamType(AudioManager.STREAM_MUSIC)
                .build()
        )
        .build()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var volume: Float = 1.0f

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
                // Clean up older cache version if present
                File(appContext.cacheDir, "ps5_sfx_v1").deleteRecursively()

                val dir = File(appContext.cacheDir, "ps5_sfx_v2").apply { mkdirs() }
                navTickId = loadOrCreate(dir, "nav_tick.wav") { buildNavTickSamples() }
                confirmId = loadOrCreate(dir, "confirm.wav") { buildConfirmSamples() }
                backId = loadOrCreate(dir, "back.wav") { buildBackSamples() }
                launchId = loadOrCreate(dir, "launch.wav") { buildLaunchSamples() }
            }
        }
    }

    fun playNavTick() {
        val v = (volume.coerceIn(0f, 1f)) * 0.45f
        if (!enabled || navTickId == 0 || v <= 0.005f) return
        val now = System.currentTimeMillis()
        if (now - lastNavTickMs < 35L) return
        lastNavTickMs = now
        soundPool.play(navTickId, v, v, 1, 0, 1.0f)
    }

    fun playConfirm() {
        val v = (volume.coerceIn(0f, 1f)) * 0.62f
        if (!enabled || confirmId == 0 || v <= 0.005f) return
        soundPool.play(confirmId, v, v, 1, 0, 1.0f)
    }

    fun playBack() {
        val v = (volume.coerceIn(0f, 1f)) * 0.56f
        if (!enabled || backId == 0 || v <= 0.005f) return
        soundPool.play(backId, v, v, 1, 0, 1.0f)
    }

    fun playLaunch() {
        val v = (volume.coerceIn(0f, 1f)) * 0.78f
        if (!enabled || launchId == 0 || v <= 0.005f) return
        soundPool.play(launchId, v, v, 2, 0, 1.0f)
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

    private fun smoothAttack(t: Double, attackSec: Double): Double {
        if (t <= 0.0) return 0.0
        if (t >= attackSec) return 1.0
        return 0.5 * (1.0 - cos(PI * (t / attackSec)))
    }

    private fun buildNavTickSamples(): ShortArray {
        // Silky PS5 crystalline wooden-glass tap (~72ms) with warm sub & airy sheen
        val durationMs = 72
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val fadeOut = ((total - i).toDouble() / (SAMPLE_RATE * 0.012)).coerceIn(0.0, 1.0)
            val env = smoothAttack(t, 0.0045) * exp(-t * 54.0) * fadeOut
            val body = 0.52 * sin(2.0 * PI * 440.0 * t) * exp(-t * 68.0)
            val glass = 0.58 * sin(2.0 * PI * 1046.5 * t) // C6 smooth crystal
            val shimmer = 0.20 * sin(2.0 * PI * 1567.98 * t) * exp(-t * 72.0) // G6 halo
            val mixed = (body + glass + shimmer) * env
            (mixed * 0.48 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildConfirmSamples(): ShortArray {
        // Delicate PS5 dual crystalline harmonic shimmer (D5 -> A5 + warm F#5 cushion)
        val durationMs = 230
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = ((total - i).toDouble() / (SAMPLE_RATE * 0.025)).coerceIn(0.0, 1.0)
            val env1 = smoothAttack(t, 0.008) * exp(-t * 20.0)
            val t2 = t - 0.042
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.010) * exp(-t2 * 13.5) else 0.0
            val tone1 = 0.65 * sin(2.0 * PI * 587.33 * t) + 0.30 * sin(2.0 * PI * 880.0 * t)
            val tone2 = 0.62 * sin(2.0 * PI * 880.0 * t) +
                0.24 * sin(2.0 * PI * 1174.66 * t) +
                0.16 * sin(2.0 * PI * 1760.0 * t) * exp(-t2.coerceAtLeast(0.0) * 18.0)
            val mixed = (0.42 * tone1 * env1 + 0.58 * tone2 * env2) * tail
            (mixed * 0.48 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildBackSamples(): ShortArray {
        // Gentle muted descending glass tone (A5 -> E5)
        val durationMs = 175
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = ((total - i).toDouble() / (SAMPLE_RATE * 0.020)).coerceIn(0.0, 1.0)
            val env1 = smoothAttack(t, 0.006) * exp(-t * 24.0)
            val t2 = t - 0.032
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.008) * exp(-t2 * 18.0) else 0.0
            val tone1 = 0.72 * sin(2.0 * PI * 783.99 * t) + 0.20 * sin(2.0 * PI * 392.0 * t)
            val tone2 = 0.74 * sin(2.0 * PI * 523.25 * t) + 0.22 * sin(2.0 * PI * 261.63 * t)
            val mixed = (0.46 * tone1 * env1 + 0.54 * tone2 * env2) * tail
            (mixed * 0.44 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildLaunchSamples(): ShortArray {
        // Lush atmospheric PS5 game/boot chord swell (warm bass pad + crystalline Dmaj9 halo)
        val durationMs = 620
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = ((total - i).toDouble() / (SAMPLE_RATE * 0.060)).coerceIn(0.0, 1.0)
            val subPad = 0.34 * sin(2.0 * PI * 146.83 * t) * smoothAttack(t, 0.040) * exp(-t * 4.6)
            val fifth = 0.28 * sin(2.0 * PI * 220.00 * t) * smoothAttack(t, 0.035) * exp(-t * 4.8)
            val maj9 = 0.24 * sin(2.0 * PI * 329.63 * t) * smoothAttack(t - 0.03, 0.045) * exp(-(t - 0.03).coerceAtLeast(0.0) * 5.2)
            val shimmer1 = 0.20 * sin(2.0 * PI * 587.33 * t) * smoothAttack(t - 0.05, 0.030) * exp(-(t - 0.05).coerceAtLeast(0.0) * 6.0)
            val shimmer2 = 0.16 * sin(2.0 * PI * 880.00 * t) * smoothAttack(t - 0.08, 0.035) * exp(-(t - 0.08).coerceAtLeast(0.0) * 6.5)
            val mixed = (subPad + fifth + maj9 + shimmer1 + shimmer2) * tail
            (mixed * 0.60 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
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
        const val SAMPLE_RATE = 48000
    }
}
