package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class CardSoundEffect {
    CARD_DRAW,
    CARD_FLIP,
    CARD_PLAY,
    CARD_POWER_SLAM,
    CARD_SELECT,
    SLOT_TICK,
    CARD_INSERT,
    CARD_DISCARD,
    SHUFFLE_RIFFLE,
    JUNGO_CALL,
    ROUND_WIN
}

/**
 * Low-latency procedural PCM sound synthesizer loaded into Android SoundPool.
 * Generates organic paper-cardstock slides, crisp mid-air 3D flip snaps,
 * warm felt-on-wood table slaps, shuffle riffles, and marimba jungle fanfares.
 */
class JungoSoundEngine(private val context: Context) {

    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundIds = ConcurrentHashMap<CardSoundEffect, Int>()
    private val loadedSet = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    var enabled: Boolean = true

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSet.add(sampleId)
            }
        }
        scope.launch {
            synthesizeAllEffects()
        }
    }

    fun play(effect: CardSoundEffect, volume: Float = 0.85f, pitchVariance: Float = 0.04f) {
        if (!enabled) return
        val id = soundIds[effect] ?: return
        if (!loadedSet.contains(id)) return
        val rate = (1.0f + (Random.nextFloat() * 2f - 1f) * pitchVariance).coerceIn(0.85f, 1.2f)
        soundPool.play(id, volume, volume, 1, 0, rate)
    }

    fun release() {
        soundPool.release()
    }

    private fun synthesizeAllEffects() {
        val dir = File(context.cacheDir, "jungo_sfx_v1").apply { mkdirs() }
        val generators: Map<CardSoundEffect, () -> ShortArray> = mapOf(
            CardSoundEffect.CARD_DRAW to ::synthCardDraw,
            CardSoundEffect.CARD_FLIP to ::synthCardFlip,
            CardSoundEffect.CARD_PLAY to ::synthCardPlay,
            CardSoundEffect.CARD_POWER_SLAM to ::synthPowerSlam,
            CardSoundEffect.CARD_SELECT to ::synthCardSelect,
            CardSoundEffect.SLOT_TICK to ::synthSlotTick,
            CardSoundEffect.CARD_INSERT to ::synthCardInsert,
            CardSoundEffect.CARD_DISCARD to ::synthCardDiscard,
            CardSoundEffect.SHUFFLE_RIFFLE to ::synthShuffleRiffle,
            CardSoundEffect.JUNGO_CALL to ::synthJungoCall,
            CardSoundEffect.ROUND_WIN to ::synthRoundWin
        )

        generators.forEach { (effect, gen) ->
            val file = File(dir, "${effect.name.lowercase()}.wav")
            if (!file.exists() || file.length() < 64) {
                val pcm = gen()
                writeWavFile(file, pcm)
            }
            val id = soundPool.load(file.absolutePath, 1)
            soundIds[effect] = id
        }
    }

    // Crisp cardstock sliding off the draw deck
    private fun synthCardDraw(): ShortArray {
        val durationSec = 0.125
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(101)
        var lp1 = 0.0
        var lp2 = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val progress = t / durationSec
            val env = sin(PI * progress).coerceAtLeast(0.0) * exp(-3.5 * progress)
            val white = rng.nextDouble() * 2.0 - 1.0
            // Bandpass filter sweeping slightly upward as card clears the deck
            val alphaHigh = 0.20 + 0.25 * progress
            val alphaLow = 0.05 + 0.04 * progress
            lp1 += alphaHigh * (white - lp1)
            lp2 += alphaLow * (white - lp2)
            val papery = (lp1 - lp2) * 2.2
            // Subtle crisp release edge at the end
            val edgeSnap = if (progress > 0.72) {
                val et = (progress - 0.72) / 0.28
                sin(2.0 * PI * 1450.0 * t) * exp(-18.0 * et) * 0.14
            } else 0.0
            out[i] = (papery * env * 0.75 + edgeSnap)
        }
        return normalizeToPcm16(out, 0.78)
    }

    // Crisp 3D mid-air card flip snap
    private fun synthCardFlip(): ShortArray {
        val durationSec = 0.105
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(202)
        var prev = 0.0
        var smooth = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            // High-passed papery flutter
            val hp = white - 0.72 * prev
            prev = white
            smooth += 0.35 * (hp - smooth)

            // Early whoosh as card spins + sharp snap impulse at 26ms
            val whooshEnv = exp(-((t - 0.015) * (t - 0.015)) / (2.0 * 0.012 * 0.012)) * 0.45
            val snapDt = (t - 0.032).coerceAtLeast(0.0)
            val snapEnv = if (t >= 0.032) exp(-85.0 * snapDt) else 0.0
            val snapTone = (sin(2.0 * PI * 920.0 * snapDt) * 0.45 +
                sin(2.0 * PI * 2150.0 * snapDt) * 0.25) * snapEnv

            out[i] = smooth * (whooshEnv + snapEnv * 0.95) + snapTone * 0.55
        }
        return normalizeToPcm16(out, 0.85)
    }

    // Warm felt tabletop thud + crisp cardstock slap
    private fun synthCardPlay(): ShortArray {
        val durationSec = 0.13
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(303)
        var lp = 0.0
        var prev = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - 0.65 * prev
            prev = white
            lp += 0.32 * (hp - lp)

            // Warm table resonance pitch-drop (175Hz -> 64Hz)
            val freq = 64.0 + 111.0 * exp(-55.0 * t)
            val body = sin(2.0 * PI * freq * t) * exp(-34.0 * t) * 0.72
            // Card edge smack transient
            val slapEnv = exp(-95.0 * t)
            val airSlap = lp * slapEnv * 0.95
            // Soft felt settle
            val settle = lp * exp(-28.0 * (t - 0.014).coerceAtLeast(0.0)) * (if (t > 0.014) 0.22 else 0.0)

            out[i] = body + airSlap + settle
        }
        return normalizeToPcm16(out, 0.92)
    }

    // Richer multi-card combo slam (rapid fan ripple into resonant table slap)
    private fun synthPowerSlam(): ShortArray {
        val durationSec = 0.20
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(404)
        var lp = 0.0
        var prev = 0.0
        val hits = doubleArrayOf(0.0, 0.018, 0.036)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - 0.68 * prev
            prev = white
            lp += 0.30 * (hp - lp)

            var acc = 0.0
            for ((idx, start) in hits.withIndex()) {
                if (t >= start) {
                    val dt = t - start
                    val weight = if (idx == hits.lastIndex) 1.0 else 0.45
                    val freq = 52.0 + (125.0 - idx * 12.0) * exp(-48.0 * dt)
                    acc += sin(2.0 * PI * freq * dt) * exp(-26.0 * dt) * 0.68 * weight
                    acc += lp * exp(-80.0 * dt) * 0.85 * weight
                }
            }
            out[i] = acc
        }
        return normalizeToPcm16(out, 0.95)
    }

    // Tactile soft card pick-up click
    private fun synthCardSelect(): ShortArray {
        val durationSec = 0.042
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(505)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.4 * (white - lp)
            val env = exp(-120.0 * t)
            val click = sin(2.0 * PI * (680.0 + 420.0 * exp(-90.0 * t)) * t) * env * 0.55
            out[i] = click + lp * env * 0.35
        }
        return normalizeToPcm16(out, 0.58)
    }

    // Ultra-subtle wooden slot tick as dragged card glides across hand slots
    private fun synthSlotTick(): ShortArray {
        val durationSec = 0.026
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-180.0 * t)
            out[i] = (sin(2.0 * PI * 980.0 * t) * 0.65 + sin(2.0 * PI * 1960.0 * t) * 0.2) * env
        }
        return normalizeToPcm16(out, 0.42)
    }

    // Satisfying crisp tuck-into-hand sound
    private fun synthCardInsert(): ShortArray {
        val durationSec = 0.095
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(606)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            lp += 0.26 * (white - lp)
            val slide = lp * sin(PI * (t / durationSec).coerceAtMost(1.0)) * exp(-14.0 * t) * 0.6
            val tuckDt = (t - 0.032).coerceAtLeast(0.0)
            val tuck = if (t >= 0.032) {
                sin(2.0 * PI * (480.0 + 260.0 * exp(-70.0 * tuckDt)) * tuckDt) * exp(-62.0 * tuckDt) * 0.65
            } else 0.0
            out[i] = slide + tuck
        }
        return normalizeToPcm16(out, 0.72)
    }

    // Soft brushed discard sweep
    private fun synthCardDiscard(): ShortArray {
        val durationSec = 0.14
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(707)
        var lp1 = 0.0
        var lp2 = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val p = t / durationSec
            val white = rng.nextDouble() * 2.0 - 1.0
            lp1 += (0.28 - 0.14 * p) * (white - lp1)
            lp2 += 0.06 * (white - lp2)
            val env = sin(PI * p) * exp(-2.2 * p)
            out[i] = (lp1 - lp2) * env
        }
        return normalizeToPcm16(out, 0.68)
    }

    // Cascading card riffle shuffle
    private fun synthShuffleRiffle(): ShortArray {
        val durationSec = 0.28
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val rng = Random(808)
        val tickTimes = DoubleArray(10) { idx -> idx * 0.023 + (idx * idx) * 0.0004 }
        var prev = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - 0.75 * prev
            prev = white
            var acc = 0.0
            for ((idx, start) in tickTimes.withIndex()) {
                if (t >= start) {
                    val dt = t - start
                    if (dt < 0.03) {
                        val env = exp(-150.0 * dt)
                        val tone = sin(2.0 * PI * (560.0 + idx * 48.0) * dt) * 0.3
                        acc += (hp * 0.7 + tone) * env
                    }
                }
            }
            out[i] = acc
        }
        return normalizeToPcm16(out, 0.80)
    }

    // Warm tropical marimba stinger for calling JUNGO!
    private fun synthJungoCall(): ShortArray {
        val durationSec = 0.56
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val notes = listOf(
            0.00 to 523.25, // C5
            0.065 to 659.25, // E5
            0.130 to 783.99, // G5
            0.195 to 1046.50 // C6
        )
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val dt = t - start
                    val env = exp(-9.5 * dt) * (1.0 - exp(-280.0 * dt))
                    // Wooden marimba harmonic (fundamental + subtle 4th harmonic click)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val overtone = sin(2.0 * PI * (freq * 3.98) * dt) * exp(-36.0 * dt) * 0.28
                    sample += (fundamental + overtone) * env * 0.45
                }
            }
            // Playful warm conga double-tap underneath
            if (t < 0.16) {
                val c1 = sin(2.0 * PI * (210.0 + 70.0 * exp(-40.0 * t)) * t) * exp(-22.0 * t) * 0.35
                sample += c1
            }
            out[i] = sample
        }
        return normalizeToPcm16(out, 0.88)
    }

    // Celebratory marimba victory fanfare
    private fun synthRoundWin(): ShortArray {
        val durationSec = 0.88
        val n = (sampleRate * durationSec).toInt()
        val out = DoubleArray(n)
        val notes = listOf(
            0.00 to 523.25, // C5
            0.09 to 659.25, // E5
            0.18 to 783.99, // G5
            0.27 to 987.77, // B5
            0.36 to 1046.50, // C6
            0.36 to 1318.51  // E6 harmony
        )
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((idx, pair) in notes.withIndex()) {
                val (start, freq) = pair
                if (t >= start) {
                    val dt = t - start
                    val decay = if (idx >= 4) 4.2 else 7.5
                    val env = exp(-decay * dt) * (1.0 - exp(-260.0 * dt))
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val overtone = sin(2.0 * PI * (freq * 3.96) * dt) * exp(-32.0 * dt) * 0.24
                    sample += (fundamental + overtone) * env * 0.36
                }
            }
            out[i] = sample
        }
        return normalizeToPcm16(out, 0.90)
    }

    private fun normalizeToPcm16(samples: DoubleArray, peakGain: Double): ShortArray {
        var maxAbs = 0.0001
        for (v in samples) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (Short.MAX_VALUE * peakGain) / maxAbs
        return ShortArray(samples.size) { i ->
            (samples[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val byteRate = sampleRate * 2
        val baos = ByteArrayOutputStream(44 + dataSize)

        fun writeStr(s: String) = baos.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
            baos.write((v shr 16) and 0xFF)
            baos.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
        }

        writeStr("RIFF")
        writeIntLE(36 + dataSize)
        writeStr("WAVE")
        writeStr("fmt ")
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // PCM format
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // Block align
        writeShortLE(16) // Bits per sample
        writeStr("data")
        writeIntLE(dataSize)

        for (sample in pcm) {
            writeShortLE(sample.toInt())
        }
        FileOutputStream(file).use { it.write(baos.toByteArray()) }
    }
}
