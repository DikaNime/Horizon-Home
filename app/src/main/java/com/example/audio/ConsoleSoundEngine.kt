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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Ultra-soft, velvety 48 kHz synthesized PS5-style console UI sound effects powered by SoundPool.
 * Uses warm mid-low harmonic envelopes with cosine-rounded attacks and zero harsh high transients,
 * routed through Android's Media stream so volume naturally follows system Media volume.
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
                File(appContext.cacheDir, "ps5_sfx_v1").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v2").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v3").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v4").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v5").deleteRecursively()

                val dir = File(appContext.cacheDir, "ps5_sfx_v6").apply { mkdirs() }
                navTickId = loadOrCreate(dir, "nav_tick.wav") { buildNavTickSamples() }
                confirmId = loadOrCreate(dir, "confirm.wav") { buildConfirmSamples() }
                backId = loadOrCreate(dir, "back.wav") { buildBackSamples() }
                launchId = loadOrCreate(dir, "launch.wav") { buildLaunchSamples() }
            }
        }
    }

    fun playNavTick() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || navTickId == 0 || v <= 0.005f) return
        val now = System.currentTimeMillis()
        if (now - lastNavTickMs < 40L) return
        lastNavTickMs = now
        soundPool.play(navTickId, v, v, 1, 0, 1.0f)
    }

    fun playConfirm() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || confirmId == 0 || v <= 0.005f) return
        soundPool.play(confirmId, v, v, 1, 0, 1.0f)
    }

    fun playBack() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || backId == 0 || v <= 0.005f) return
        soundPool.play(backId, v, v, 1, 0, 1.0f)
    }

    fun playLaunch() {
        val v = volume.coerceIn(0f, 1f)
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
        val u = 0.5 * (1.0 - cos(PI * (t / attackSec)))
        return u * u
    }

    private fun smoothRelease(remainingSamples: Int, releaseSec: Double): Double {
        val releaseSamples = SAMPLE_RATE * releaseSec
        if (remainingSamples >= releaseSamples) return 1.0
        if (remainingSamples <= 0) return 0.0
        return 0.5 * (1.0 - cos(PI * (remainingSamples / releaseSamples)))
    }

    private fun finalizeWarmLoudness(raw: DoubleArray, drive: Double, targetPeak: Double = 0.56): ShortArray {
        var peak = 1e-6
        for (v in raw) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val preNormScale = 1.0 / peak
        val normDenom = tanh(drive)
        return ShortArray(raw.size) { i ->
            val normalized = raw[i] * preNormScale
            val shaped = tanh(normalized * drive) / normDenom
            (shaped * targetPeak * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildNavTickSamples(): ShortArray {
        // Louder, clear yet velvety PS5 felt-drop tap (~105ms) optimized for phone speakers
        val durationMs = 105
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val fadeOut = smoothRelease(total - i, 0.028)
            val env = smoothAttack(t, 0.008) * exp(-t * 28.0) * fadeOut
            val warmBody = 0.56 * sin(2.0 * PI * 440.00 * t) * exp(-t * 32.0)
            val fifthGlow = 0.38 * sin(2.0 * PI * 659.25 * t) * exp(-t * 42.0)
            val lowFelt = 0.24 * sin(2.0 * PI * 293.66 * t) * exp(-t * 30.0)
            (warmBody + fifthGlow + lowFelt) * env
        }
        return finalizeWarmLoudness(raw, drive = 1.35)
    }

    private fun buildConfirmSamples(): ShortArray {
        // Full, crisp & warm PS5 dual-tone chime (G4 -> D5 -> G5 halo) with rounded onset
        val durationMs = 270
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.048)
            val env1 = smoothAttack(t, 0.013) * exp(-t * 15.0)
            val t2 = t - 0.046
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.014) * exp(-t2 * 10.2) else 0.0
            val tone1 = 0.72 * sin(2.0 * PI * 392.00 * t) + 0.28 * sin(2.0 * PI * 587.33 * t)
            val tone2 = 0.66 * sin(2.0 * PI * 587.33 * t) +
                0.28 * sin(2.0 * PI * 783.99 * t) * exp(-t2.coerceAtLeast(0.0) * 12.0) +
                0.12 * sin(2.0 * PI * 1174.66 * t) * exp(-t2.coerceAtLeast(0.0) * 22.0)
            (0.42 * tone1 * env1 + 0.62 * tone2 * env2) * tail
        }
        return finalizeWarmLoudness(raw, drive = 1.40)
    }

    private fun buildBackSamples(): ShortArray {
        // Clear, smooth descending PS5 exhale tone (A4 -> D4)
        val durationMs = 210
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.040)
            val env1 = smoothAttack(t, 0.012) * exp(-t * 17.5)
            val t2 = t - 0.036
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.013) * exp(-t2 * 13.0) else 0.0
            val tone1 = 0.74 * sin(2.0 * PI * 440.00 * t) + 0.24 * sin(2.0 * PI * 587.33 * t)
            val tone2 = 0.76 * sin(2.0 * PI * 293.66 * t) + 0.26 * sin(2.0 * PI * 440.00 * t)
            (0.48 * tone1 * env1 + 0.56 * tone2 * env2) * tail
        }
        return finalizeWarmLoudness(raw, drive = 1.35)
    }

    private fun buildLaunchSamples(): ShortArray {
        // Rich, audible PS5 atmospheric chord swell (Cmaj9) voiced cleanly for device speakers
        val durationMs = 680
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.130)
            val rootLow = 0.28 * sin(2.0 * PI * 196.00 * t) * smoothAttack(t, 0.060) * exp(-t * 3.6)
            val root = 0.36 * sin(2.0 * PI * 261.63 * t) * smoothAttack(t, 0.055) * exp(-t * 3.8)
            val third = 0.30 * sin(2.0 * PI * 329.63 * t) * smoothAttack(t - 0.02, 0.055) * exp(-(t - 0.02).coerceAtLeast(0.0) * 4.0)
            val fifth = 0.28 * sin(2.0 * PI * 392.00 * t) * smoothAttack(t - 0.04, 0.055) * exp(-(t - 0.04).coerceAtLeast(0.0) * 4.2)
            val maj7 = 0.24 * sin(2.0 * PI * 493.88 * t) * smoothAttack(t - 0.06, 0.055) * exp(-(t - 0.06).coerceAtLeast(0.0) * 4.6)
            val add9 = 0.20 * sin(2.0 * PI * 587.33 * t) * smoothAttack(t - 0.08, 0.055) * exp(-(t - 0.08).coerceAtLeast(0.0) * 5.0)
            (rootLow + root + third + fifth + maj7 + add9) * tail
        }
        return finalizeWarmLoudness(raw, drive = 1.45)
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
