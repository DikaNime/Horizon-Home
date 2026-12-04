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

                val dir = File(appContext.cacheDir, "ps5_sfx_v4").apply { mkdirs() }
                navTickId = loadOrCreate(dir, "nav_tick.wav") { buildNavTickSamples() }
                confirmId = loadOrCreate(dir, "confirm.wav") { buildConfirmSamples() }
                backId = loadOrCreate(dir, "back.wav") { buildBackSamples() }
                launchId = loadOrCreate(dir, "launch.wav") { buildLaunchSamples() }
            }
        }
    }

    fun playNavTick() {
        val v = (volume.coerceIn(0f, 1f)) * 0.88f
        if (!enabled || navTickId == 0 || v <= 0.005f) return
        val now = System.currentTimeMillis()
        if (now - lastNavTickMs < 40L) return
        lastNavTickMs = now
        soundPool.play(navTickId, v, v, 1, 0, 1.0f)
    }

    fun playConfirm() {
        val v = (volume.coerceIn(0f, 1f)) * 0.94f
        if (!enabled || confirmId == 0 || v <= 0.005f) return
        soundPool.play(confirmId, v, v, 1, 0, 1.0f)
    }

    fun playBack() {
        val v = (volume.coerceIn(0f, 1f)) * 0.90f
        if (!enabled || backId == 0 || v <= 0.005f) return
        soundPool.play(backId, v, v, 1, 0, 1.0f)
    }

    fun playLaunch() {
        val v = (volume.coerceIn(0f, 1f)) * 0.98f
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

    private fun toWarmShort(sample: Double, gain: Double): Short {
        val shaped = tanh(sample * gain)
        return (shaped * 0.94 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
    }

    private fun buildNavTickSamples(): ShortArray {
        // Ultra-soft velvety PS5 felt-drop tap (~84ms): warm mid frequencies, smooth onset, zero harsh ping
        val durationMs = 84
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val fadeOut = smoothRelease(total - i, 0.024)
            val env = smoothAttack(t, 0.009) * exp(-t * 42.0) * fadeOut
            val warmBody = 0.62 * sin(2.0 * PI * 329.63 * t) * exp(-t * 46.0)   // E4 warm felt core
            val fifthGlow = 0.34 * sin(2.0 * PI * 493.88 * t) * exp(-t * 58.0)  // B4 soft velvet
            val softAir = 0.14 * sin(2.0 * PI * 659.25 * t) * exp(-t * 82.0)    // E5 brief air halo
            toWarmShort((warmBody + fifthGlow + softAir) * env, gain = 1.05)
        }
    }

    private fun buildConfirmSamples(): ShortArray {
        // Gentle, warm PS5 dual-tone velvet chime (G4 -> D5) with rounded onset and silky decay
        val durationMs = 260
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.045)
            val env1 = smoothAttack(t, 0.015) * exp(-t * 17.5)
            val t2 = t - 0.048
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.016) * exp(-t2 * 11.5) else 0.0
            val tone1 = 0.72 * sin(2.0 * PI * 392.00 * t) + 0.24 * sin(2.0 * PI * 587.33 * t)
            val tone2 = 0.68 * sin(2.0 * PI * 587.33 * t) +
                0.24 * sin(2.0 * PI * 783.99 * t) * exp(-t2.coerceAtLeast(0.0) * 14.0) +
                0.10 * sin(2.0 * PI * 1174.66 * t) * exp(-t2.coerceAtLeast(0.0) * 26.0)
            toWarmShort((0.40 * tone1 * env1 + 0.60 * tone2 * env2) * tail, gain = 1.08)
        }
    }

    private fun buildBackSamples(): ShortArray {
        // Soft muted descending PS5 exhale tone (A4 -> D4), gentle and easy on ears
        val durationMs = 200
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.036)
            val env1 = smoothAttack(t, 0.013) * exp(-t * 20.0)
            val t2 = t - 0.038
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.014) * exp(-t2 * 15.0) else 0.0
            val tone1 = 0.76 * sin(2.0 * PI * 440.00 * t) + 0.18 * sin(2.0 * PI * 220.00 * t)
            val tone2 = 0.78 * sin(2.0 * PI * 293.66 * t) + 0.18 * sin(2.0 * PI * 146.83 * t)
            toWarmShort((0.46 * tone1 * env1 + 0.54 * tone2 * env2) * tail, gain = 1.02)
        }
    }

    private fun buildLaunchSamples(): ShortArray {
        // Dreamy, lush low-mid PS5 atmospheric chord swell (Cmaj9 warm pad, zero piercing highs)
        val durationMs = 680
        val total = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.120)
            val subPad = 0.36 * sin(2.0 * PI * 130.81 * t) * smoothAttack(t, 0.075) * exp(-t * 4.0)
            val fifth = 0.28 * sin(2.0 * PI * 196.00 * t) * smoothAttack(t, 0.065) * exp(-t * 4.3)
            val maj7 = 0.22 * sin(2.0 * PI * 246.94 * t) * smoothAttack(t - 0.03, 0.070) * exp(-(t - 0.03).coerceAtLeast(0.0) * 4.6)
            val add9 = 0.20 * sin(2.0 * PI * 293.66 * t) * smoothAttack(t - 0.06, 0.065) * exp(-(t - 0.06).coerceAtLeast(0.0) * 5.0)
            val halo = 0.14 * sin(2.0 * PI * 392.00 * t) * smoothAttack(t - 0.09, 0.060) * exp(-(t - 0.09).coerceAtLeast(0.0) * 5.8)
            toWarmShort((subPad + fifth + maj7 + add9 + halo) * tail, gain = 1.15)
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
