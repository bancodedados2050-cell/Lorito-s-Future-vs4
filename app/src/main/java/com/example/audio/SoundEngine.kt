package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
    @Volatile
    var enabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastHitMs: Long = 0L
    private val sampleRate = 22050
    private val maxVoices = 12

    private class ActiveVoice(val pcm: ShortArray, var index: Int = 0)

    private val activeVoices = CopyOnWriteArrayList<ActiveVoice>()
    private val mixerLock = Any()
    private var mixerJob: Job? = null

    private val clickPcm by lazy { synthTone(0.06f, 640f, 920f, Wave.SINE, 0.22f) }
    private val laserPcm by lazy { synthTone(0.08f, 780f, 240f, Wave.TRIANGLE, 0.16f) }
    private val missilePcm by lazy { synthTone(0.18f, 210f, 620f, Wave.SAW, 0.24f) }
    private val hitEnemyPcm by lazy { synthNoiseImpact(0.10f, 0.28f) }
    private val hitObjPcm by lazy { synthNoiseImpact(0.13f, 0.34f) }
    private val bossShotNormalPcm by lazy { synthTone(0.20f, 290f, 88f, Wave.SAW, 0.30f) }
    private val bossShotOverdrivePcm by lazy { synthTone(0.20f, 360f, 88f, Wave.SAW, 0.34f) }
    private val bossChargePcm by lazy { synthTone(0.70f, 170f, 680f, Wave.TRIANGLE, 0.28f) }
    private val bossLaserPcm by lazy { synthTone(0.45f, 220f, 130f, Wave.SAW, 0.35f) }
    private val explosionSmallPcm by lazy { synthNoiseImpact(0.18f, 0.36f) }
    private val explosionLargePcm by lazy { synthNoiseImpact(0.42f, 0.65f) }
    private val pickupPcm by lazy { synthTone(0.10f, 520f, 1040f, Wave.SINE, 0.24f) }
    private val shieldPcm by lazy { synthTone(0.24f, 320f, 660f, Wave.SINE, 0.28f) }
    private val bossWarnPcm by lazy { synthBossWarning() }
    private val victoryPcm by lazy { synthArpeggio(floatArrayOf(440f, 554.37f, 659.25f, 880f), 0.09f, Wave.TRIANGLE) }
    private val defeatPcm by lazy { synthArpeggio(floatArrayOf(330f, 277.18f, 220f, 164.81f), 0.12f, Wave.SAW) }

    fun playClick() = playPcm(clickPcm)
    fun playLaser() = playPcm(laserPcm)
    fun playMissile() = playPcm(missilePcm)

    fun playHitExplosion(isObject: Boolean = false) {
        val now = System.currentTimeMillis()
        if (now - lastHitMs < 65L) return
        lastHitMs = now
        playPcm(if (isObject) hitObjPcm else hitEnemyPcm)
    }

    fun playBossShot(overdrive: Boolean = false) =
        playPcm(if (overdrive) bossShotOverdrivePcm else bossShotNormalPcm)

    fun playBossCharge() = playPcm(bossChargePcm)
    fun playBossLaser() = playPcm(bossLaserPcm)
    fun playExplosion(large: Boolean = false) = playPcm(if (large) explosionLargePcm else explosionSmallPcm)
    fun playPickup() = playPcm(pickupPcm)
    fun playShield() = playPcm(shieldPcm)
    fun playBossWarning() = playPcm(bossWarnPcm)
    fun playVictory() = playPcm(victoryPcm)
    fun playDefeat() = playPcm(defeatPcm)

    fun release() {
        activeVoices.clear()
        scope.cancel()
    }

    private fun playPcm(pcm: ShortArray) {
        if (!enabled) return
        if (activeVoices.size >= maxVoices) {
            activeVoices.removeFirstOrNull()
        }
        activeVoices.add(ActiveVoice(pcm))
        ensureMixerRunning()
    }

    private fun ensureMixerRunning() {
        synchronized(mixerLock) {
            if (mixerJob?.isActive == true) return
            mixerJob = scope.launch {
                var track: AudioTrack? = null
                try {
                    val minBufBytes = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ).coerceAtLeast(1024)
                    val chunkSamples = 512
                    val mixBuf = ShortArray(chunkSamples)

                    track = AudioTrack.Builder()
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
                        .setBufferSizeInBytes(max(minBufBytes, chunkSamples * 4))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    track.play()
                    var idleCycles = 0

                    while (idleCycles < 35) {
                        if (!enabled) {
                            activeVoices.clear()
                            break
                        }
                        if (activeVoices.isEmpty()) {
                            idleCycles++
                            delay(20L)
                            continue
                        }
                        idleCycles = 0

                        for (s in 0 until chunkSamples) {
                            var acc = 0
                            val it = activeVoices.iterator()
                            while (it.hasNext()) {
                                val v = it.next()
                                if (v.index < v.pcm.size) {
                                    acc += v.pcm[v.index++]
                                }
                            }
                            mixBuf[s] = acc.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                        activeVoices.removeIf { it.index >= it.pcm.size }
                        track.write(mixBuf, 0, chunkSamples)
                    }
                } catch (_: Exception) {
                    // Safe fallback on headless or audio-restricted environments
                } finally {
                    try {
                        track?.pause()
                        track?.flush()
                        track?.stop()
                        track?.release()
                    } catch (_: Exception) {
                        // Safe ignore
                    }
                }
            }
        }
    }

    private enum class Wave { SINE, TRIANGLE, SAW }

    private fun oscSample(phase: Double, wave: Wave): Double = when (wave) {
        Wave.SINE -> sin(phase * 2.0 * PI)
        Wave.TRIANGLE -> {
            val f = phase - phase.toInt()
            4.0 * abs(f - 0.5) - 1.0
        }
        Wave.SAW -> {
            val f = phase - phase.toInt()
            2.0 * f - 1.0
        }
    }

    private fun synthTone(
        durationSec: Float,
        startFreq: Float,
        endFreq: Float,
        wave: Wave,
        gain: Float,
    ): ShortArray {
        val count = max(1, (sampleRate * durationSec).toInt())
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += freq / sampleRate
            val env = exp(-t * 3.8)
            val v = oscSample(phase, wave) * gain * env
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }

    private fun synthNoiseImpact(durationSec: Float, gain: Float): ShortArray {
        val count = max(1, (sampleRate * durationSec).toInt())
        val out = ShortArray(count)
        var thumpPhase = 0.0
        var lowpass = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = (1.0 - t).let { it * it }
            val rawNoise = Random.nextDouble(-1.0, 1.0)
            lowpass = lowpass * 0.72 + rawNoise * 0.28
            thumpPhase += (180.0 - 120.0 * t) / sampleRate
            val thump = sin(thumpPhase * 2.0 * PI) * exp(-t * 6.0) * 0.6
            val v = (lowpass * env + thump) * gain
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }

    private fun synthBossWarning(): ShortArray {
        val total = (sampleRate * 0.44f).toInt()
        val out = ShortArray(total)
        val delays = intArrayOf(0, (sampleRate * 0.22f).toInt())
        val len = (sampleRate * 0.19f).toInt()
        for (startIdx in delays) {
            var phase = 0.0
            for (i in 0 until len) {
                val idx = startIdx + i
                if (idx >= total) break
                val t = i.toDouble() / len
                val freq = 280.0 - 110.0 * t
                phase += freq / sampleRate
                val env = exp(-t * 3.5)
                val v = oscSample(phase, Wave.SAW) * 0.28 * env
                out[idx] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()
            }
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, stepSec: Float, wave: Wave): ShortArray {
        val noteLen = (sampleRate * 0.25f).toInt()
        val step = (sampleRate * stepSec).toInt()
        val total = (notes.size - 1) * step + noteLen
        val acc = DoubleArray(total)
        notes.forEachIndexed { noteIdx, freq ->
            val start = noteIdx * step
            var phase = 0.0
            for (i in 0 until noteLen) {
                val t = i.toDouble() / noteLen
                phase += freq / sampleRate
                val env = exp(-t * 4.0)
                acc[start + i] += oscSample(phase, wave) * 0.22 * env
            }
        }
        return ShortArray(total) { i ->
            (acc[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }
}
