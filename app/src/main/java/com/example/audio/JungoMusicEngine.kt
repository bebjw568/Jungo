package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dual-track procedural tropical audio engine (100% offline, zero external audio files):
 * 1) Upbeat, catchy F-Major Marimba & Kalimba Opening Theme Overture (~6.4s @ 118 BPM)
 *    for the animated introduction sequence.
 * 2) Calm, cozy seamlessly looping Tropical Lounge Gameplay Theme (~20.4s @ 94 BPM)
 *    sharing the exact same Fmaj7 -> Dm9 -> Bbmaj7 -> C9 harmonic family & instruments!
 */
class JungoMusicEngine {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var introTrack: AudioTrack? = null
    private var loungeTrack: AudioTrack? = null
    private var duckJob: Job? = null
    private var fadeInJob: Job? = null

    @Volatile
    private var isEnabled: Boolean = true

    @Volatile
    private var isForeground: Boolean = true

    @Volatile
    private var inIntroMode: Boolean = true

    @Volatile
    private var introReady: Boolean = false

    @Volatile
    private var loungeReady: Boolean = false

    @Volatile
    private var introHasStartedOnce: Boolean = false

    private val introVolume = 0.48f
    private val loungeVolume = 0.34f
    private val duckedVolume = 0.11f

    init {
        scope.launch {
            // Synthesize the short Opening Theme first (~40ms) so it starts immediately on app launch!
            val introPcm = synthesizeIntroOverture()
            setupIntroTrack(introPcm)

            // Then synthesize the longer calm gameplay lounge loop in the background
            val loungePcm = synthesizeJungleLoungeLoop()
            setupLoungeTrack(loungePcm)
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
        val byteSize = pcm.size * 2
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return null
        track.write(pcm, 0, pcm.size)
        return track
    }

    private fun setupIntroTrack(pcm: ShortArray) {
        val track = buildStaticTrack(pcm) ?: return
        track.setVolume(introVolume)
        introTrack = track
        introReady = true
        syncPlaybackState()
    }

    private fun setupLoungeTrack(pcm: ShortArray) {
        val track = buildStaticTrack(pcm) ?: return
        track.setLoopPoints(0, pcm.size, -1)
        track.setVolume(loungeVolume)
        loungeTrack = track
        loungeReady = true
        syncPlaybackState()
    }

    fun startIntroTheme() {
        inIntroMode = true
        introHasStartedOnce = false
        fadeInJob?.cancel()
        runCatching {
            loungeTrack?.pause()
            introTrack?.let { t ->
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                t.reloadStaticData()
                t.setVolume(introVolume)
            }
        }
        syncPlaybackState()
    }

    /**
     * Smoothly hands off from the upbeat opening overture into the calm gameplay lounge loop.
     */
    fun transitionToLoungeMusic() {
        inIntroMode = false
        runCatching {
            introTrack?.let { t ->
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.pause()
                    t.stop()
                }
            }
        }
        if (isEnabled && isForeground && loungeReady) {
            fadeInLounge()
        } else {
            syncPlaybackState()
        }
    }

    private fun fadeInLounge() {
        val track = loungeTrack ?: return
        fadeInJob?.cancel()
        fadeInJob = scope.launch {
            runCatching {
                track.setVolume(0.04f)
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
            }
            val steps = 10
            for (s in 1..steps) {
                if (!isEnabled || !isForeground || inIntroMode) return@launch
                val vol = 0.04f + (loungeVolume - 0.04f) * (s.toFloat() / steps)
                runCatching { track.setVolume(vol) }
                delay(55)
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        syncPlaybackState()
    }

    fun onAppForeground() {
        isForeground = true
        syncPlaybackState()
    }

    fun onAppBackground() {
        isForeground = false
        syncPlaybackState()
    }

    fun duckForFanfare(durationMs: Long = 1100L) {
        if (!isEnabled || !loungeReady || inIntroMode) return
        val track = loungeTrack ?: return
        duckJob?.cancel()
        duckJob = scope.launch {
            runCatching { track.setVolume(duckedVolume) }
            delay(durationMs)
            val steps = 8
            for (s in 1..steps) {
                if (!isEnabled || !isForeground || inIntroMode) return@launch
                val frac = s.toFloat() / steps
                val vol = duckedVolume + (loungeVolume - duckedVolume) * frac
                runCatching { track.setVolume(vol) }
                delay(45)
            }
        }
    }

    fun release() {
        duckJob?.cancel()
        fadeInJob?.cancel()
        runCatching {
            introTrack?.stop()
            introTrack?.release()
        }
        runCatching {
            loungeTrack?.stop()
            loungeTrack?.release()
        }
        introTrack = null
        loungeTrack = null
        introReady = false
        loungeReady = false
    }

    private fun syncPlaybackState() {
        runCatching {
            if (!isEnabled || !isForeground) {
                if (introTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) introTrack?.pause()
                if (loungeTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) loungeTrack?.pause()
                return
            }

            if (inIntroMode) {
                if (loungeTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) loungeTrack?.pause()
                val itrack = introTrack
                if (introReady && itrack != null && !introHasStartedOnce) {
                    introHasStartedOnce = true
                    itrack.reloadStaticData()
                    itrack.setVolume(introVolume)
                    itrack.play()
                } else if (introReady && itrack != null && itrack.playState == AudioTrack.PLAYSTATE_PAUSED) {
                    itrack.play()
                }
            } else {
                if (introTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) introTrack?.pause()
                val ltrack = loungeTrack
                if (loungeReady && ltrack != null && ltrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    ltrack.setVolume(loungeVolume)
                    ltrack.play()
                }
            }
        }
    }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    // --- Shared Acoustic Instrument Renderers ---

    private fun renderMarimba(
        mix: DoubleArray,
        startSample: Int,
        midi: Int,
        gain: Double,
        decayRate: Double = 4.6,
        wrap: Boolean = true
    ) {
        val freq = midiToHz(midi)
        val len = (sampleRate * 0.95).toInt()
        val total = mix.size
        for (i in 0 until len) {
            val idx = if (wrap) ((startSample + i) % total + total) % total else startSample + i
            if (idx !in mix.indices) break
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-240.0 * t)) * exp(-decayRate * t)
            val body = sin(2.0 * PI * freq * t)
            val wood = sin(2.0 * PI * (freq * 3.98) * t) * exp(-28.0 * t) * 0.17
            mix[idx] += (body + wood) * env * gain
        }
    }

    private fun renderKalimba(
        mix: DoubleArray,
        startSample: Int,
        midi: Int,
        gain: Double,
        decayRate: Double = 5.4,
        wrap: Boolean = true
    ) {
        val freq = midiToHz(midi)
        val len = (sampleRate * 0.90).toInt()
        val total = mix.size
        for (i in 0 until len) {
            val idx = if (wrap) ((startSample + i) % total + total) % total else startSample + i
            if (idx !in mix.indices) break
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-360.0 * t)) * exp(-decayRate * t)
            val fund = sin(2.0 * PI * freq * t)
            val tine = sin(2.0 * PI * (freq * 2.756) * t) * exp(-22.0 * t) * 0.18
            val sparkle = sin(2.0 * PI * (freq * 2.0) * t) * exp(-10.0 * t) * 0.15
            mix[idx] += (fund + tine + sparkle) * env * gain
        }
    }

    private fun renderBass(
        mix: DoubleArray,
        startSample: Int,
        midi: Int,
        durationSec: Double,
        gain: Double,
        wrap: Boolean = true
    ) {
        val freq = midiToHz(midi)
        val len = (durationSec * sampleRate).toInt().coerceAtMost(sampleRate * 2)
        val total = mix.size
        for (i in 0 until len) {
            val idx = if (wrap) ((startSample + i) % total + total) % total else startSample + i
            if (idx !in mix.indices) break
            val t = i.toDouble() / sampleRate
            val prog = i.toDouble() / len
            val fadeOut = if (prog > 0.85) (1.0 - prog) / 0.15 else 1.0
            val env = (1.0 - exp(-70.0 * t)) * exp(-1.5 * t) * fadeOut
            val wave = sin(2.0 * PI * freq * t) + 0.20 * sin(4.0 * PI * freq * t) * exp(-4.0 * t)
            mix[idx] += wave * env * gain
        }
    }

    private fun renderBongo(
        mix: DoubleArray,
        startSample: Int,
        baseHz: Double,
        gain: Double,
        wrap: Boolean = true
    ) {
        val len = (sampleRate * 0.18).toInt()
        val total = mix.size
        for (i in 0 until len) {
            val idx = if (wrap) ((startSample + i) % total + total) % total else startSample + i
            if (idx !in mix.indices) break
            val t = i.toDouble() / sampleRate
            val pitch = baseHz + baseHz * 0.48 * exp(-38.0 * t)
            val env = (1.0 - exp(-440.0 * t)) * exp(-19.0 * t)
            mix[idx] += sin(2.0 * PI * pitch * t) * env * gain
        }
    }

    private fun renderShaker(
        mix: DoubleArray,
        startSample: Int,
        gain: Double,
        rng: Random,
        wrap: Boolean = true
    ) {
        val len = (sampleRate * 0.062).toInt()
        val total = mix.size
        var prev = 0.0
        for (i in 0 until len) {
            val idx = if (wrap) ((startSample + i) % total + total) % total else startSample + i
            if (idx !in mix.indices) break
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / len
            val white = rng.nextDouble() * 2.0 - 1.0
            val hp = white - 0.78 * prev
            prev = white
            val env = sin(PI * p) * exp(-16.0 * t)
            mix[idx] += hp * env * gain
        }
    }

    /**
     * Upbeat, catchy 6.5-second Opening Introduction Theme in F Major (@ 118 BPM).
     * Mirrors the exact instruments & chord DNA of the calm gameplay music so the handoff feels seamless!
     */
    private fun synthesizeIntroOverture(): ShortArray {
        val bpm = 118.0
        val beatSec = 60.0 / bpm
        val totalSec = 6.6
        val totalSamples = (totalSec * sampleRate).toInt()
        val mix = DoubleArray(totalSamples)
        val rng = Random(4242)

        fun beatToSample(beat: Double): Int = (beat * beatSec * sampleRate).toInt()

        // 1) Beat 0.0 - 1.0: Playful jungle bongo pickup + rising marimba flourish!
        renderBongo(mix, beatToSample(0.0), 170.0, 0.24, wrap = false)
        renderBongo(mix, beatToSample(0.25), 220.0, 0.20, wrap = false)
        renderBongo(mix, beatToSample(0.50), 260.0, 0.25, wrap = false)
        renderBongo(mix, beatToSample(0.75), 185.0, 0.22, wrap = false)

        val pickupScale = listOf(60, 62, 65, 67, 69) // C4 D4 F4 G4 A4
        pickupScale.forEachIndexed { idx, midi ->
            renderMarimba(mix, beatToSample(0.15 + idx * 0.16), midi, gain = 0.19, decayRate = 6.2, wrap = false)
        }

        // 2) Catchy 8-beat main theme groove (Beats 1.0 -> 9.0: Fmaj7 | Dm9 | Bbmaj7 | C7)
        data class IntroBar(val startBeat: Double, val bassRoot: Int, val bassFifth: Int, val chord: List<Int>)
        val bars = listOf(
            IntroBar(1.0, 41, 48, listOf(53, 57, 60, 64)), // Fmaj7
            IntroBar(3.0, 38, 45, listOf(53, 57, 60, 64)), // Dm9
            IntroBar(5.0, 46, 41, listOf(53, 58, 62, 65)), // Bbmaj7
            IntroBar(7.0, 48, 43, listOf(55, 58, 60, 64))  // C7
        )

        for (bar in bars) {
            // Bouncy bass
            renderBass(mix, beatToSample(bar.startBeat), bar.bassRoot, beatSec * 1.1, 0.34, wrap = false)
            renderBass(mix, beatToSample(bar.startBeat + 1.25), bar.bassFifth, beatSec * 0.75, 0.26, wrap = false)

            // Syncopated wooden marimba comping
            bar.chord.forEachIndexed { idx, midi ->
                renderMarimba(mix, beatToSample(bar.startBeat + idx * 0.03), midi, 0.15, decayRate = 5.5, wrap = false)
                renderMarimba(mix, beatToSample(bar.startBeat + 1.0 + idx * 0.02), midi, 0.11, decayRate = 6.2, wrap = false)
            }

            // Energetic tropical bongo + shaker rhythm
            renderBongo(mix, beatToSample(bar.startBeat), 155.0, 0.18, wrap = false)
            renderBongo(mix, beatToSample(bar.startBeat + 0.75), 240.0, 0.16, wrap = false)
            renderBongo(mix, beatToSample(bar.startBeat + 1.50), 210.0, 0.15, wrap = false)
            for (s in 0 until 4) {
                renderShaker(mix, beatToSample(bar.startBeat + s * 0.5), if (s % 2 == 0) 0.08 else 0.045, rng, wrap = false)
            }
        }

        // 3) Upbeat joyful Kalimba + Marimba lead melody (echoes the gameplay motif!)
        val leadMelody = listOf(
            // Fmaj7 bounce (monkeys pop up!)
            1.0 to 72, 1.5 to 74, 1.75 to 77, 2.25 to 81, 2.75 to 79,
            // Dm9 playful answer (cards flip 3D!)
            3.0 to 77, 3.5 to 74, 3.75 to 72, 4.25 to 74, 4.75 to 77,
            // Bbmaj7 soaring climb
            5.0 to 82, 5.5 to 81, 5.75 to 79, 6.25 to 77, 6.75 to 74,
            // C7 jubilant lead-in to JUNGO title slam!
            7.0 to 76, 7.25 to 77, 7.5 to 79, 8.0 to 81, 8.5 to 84
        )
        for ((beat, midi) in leadMelody) {
            renderKalimba(mix, beatToSample(beat), midi, gain = 0.25, decayRate = 5.0, wrap = false)
            renderMarimba(mix, beatToSample(beat), midi - 12, gain = 0.14, decayRate = 5.8, wrap = false)
        }

        // 4) Beat 9.0 -> end: Big joyful Fmaj9 JUNGO! finale chord + sparkling kalimba arpeggio
        renderBass(mix, beatToSample(9.0), 41, beatSec * 3.0, 0.36, wrap = false)
        renderBongo(mix, beatToSample(9.0), 145.0, 0.24, wrap = false)
        renderBongo(mix, beatToSample(9.25), 255.0, 0.20, wrap = false)
        val finaleChord = listOf(65, 69, 72, 76, 79, 84) // F4 A4 C5 E5 G5 C6
        finaleChord.forEachIndexed { idx, midi ->
            renderMarimba(mix, beatToSample(9.0 + idx * 0.08), midi, gain = 0.19, decayRate = 2.4, wrap = false)
            renderKalimba(mix, beatToSample(9.12 + idx * 0.10), midi + 12.coerceAtMost(89 - midi), gain = 0.16, decayRate = 2.8, wrap = false)
        }

        // Gentle tail fade-out over the last 0.55s for a silky handoff to lounge music
        val fadeSamples = (0.55 * sampleRate).toInt()
        for (i in 0 until fadeSamples) {
            val idx = totalSamples - fadeSamples + i
            if (idx in mix.indices) {
                val frac = 1.0 - (i.toDouble() / fadeSamples)
                mix[idx] *= frac
            }
        }

        return normalize(mix, 0.86)
    }

    /**
     * Cozy 8-bar (32 beats @ 94 BPM ≈ 20.4s) tropical marimba & kalimba loop for relaxed gameplay.
     */
    private fun synthesizeJungleLoungeLoop(): ShortArray {
        val bpm = 94.0
        val beatSec = 60.0 / bpm
        val totalBeats = 32
        val totalSamples = (totalBeats * beatSec * sampleRate).toInt()
        val mix = DoubleArray(totalSamples)
        val rng = Random(777)

        fun beatToSample(beat: Double): Int = (beat * beatSec * sampleRate).toInt()

        data class BarChord(val bassRoot: Int, val bassFifth: Int, val marimbaNotes: List<Int>)
        val chords = listOf(
            BarChord(41, 48, listOf(53, 57, 60, 64)), // Fmaj7
            BarChord(38, 45, listOf(53, 57, 60, 64)), // Dm9
            BarChord(46, 41, listOf(53, 58, 62, 65)), // Bbmaj7
            BarChord(48, 43, listOf(55, 58, 62, 64)), // C9
            BarChord(41, 48, listOf(53, 57, 60, 64)), // Fmaj7
            BarChord(38, 45, listOf(53, 57, 62, 64)), // Dm9
            BarChord(46, 41, listOf(53, 58, 62, 65)), // Bbmaj7
            BarChord(48, 43, listOf(55, 58, 60, 64))  // C7
        )

        chords.forEachIndexed { barIdx, chord ->
            val b0 = barIdx * 4.0
            chord.marimbaNotes.forEachIndexed { nIdx, midi ->
                renderMarimba(mix, beatToSample(b0 + nIdx * 0.045), midi, gain = 0.145)
            }
            chord.marimbaNotes.drop(1).forEachIndexed { nIdx, midi ->
                renderMarimba(mix, beatToSample(b0 + 1.5 + nIdx * 0.03), midi, gain = 0.105, decayRate = 5.4)
            }
            chord.marimbaNotes.take(3).forEachIndexed { nIdx, midi ->
                renderMarimba(mix, beatToSample(b0 + 3.0 + nIdx * 0.03), midi, gain = 0.095, decayRate = 5.6)
            }

            renderBass(mix, beatToSample(b0 + 0.0), chord.bassRoot, 2.2 * beatSec, gain = 0.30)
            renderBass(mix, beatToSample(b0 + 2.5), chord.bassFifth, 1.4 * beatSec, gain = 0.22)

            renderBongo(mix, beatToSample(b0 + 0.0), 150.0, gain = 0.14)
            renderBongo(mix, beatToSample(b0 + 1.5), 225.0, gain = 0.11)
            renderBongo(mix, beatToSample(b0 + 2.5), 165.0, gain = 0.09)
            renderBongo(mix, beatToSample(b0 + 3.5), 240.0, gain = 0.10)

            for (eighth in 0 until 8) {
                val accent = if (eighth % 2 == 0) 0.055 else 0.032
                renderShaker(mix, beatToSample(b0 + eighth * 0.5), gain = accent, rng = rng)
            }
        }

        val kalimbaHook = listOf(
            0.5 to 72, 1.0 to 74, 1.5 to 77, 2.5 to 76, 3.0 to 72,
            4.5 to 69, 5.0 to 72, 5.5 to 74, 6.5 to 72, 7.5 to 69,
            8.5 to 74, 9.0 to 77, 9.5 to 79, 10.5 to 77, 11.0 to 74,
            12.5 to 76, 13.0 to 74, 13.5 to 72, 14.5 to 69, 15.5 to 72,
            16.5 to 77, 17.0 to 79, 17.5 to 81, 18.5 to 79, 19.0 to 77, 19.5 to 74,
            20.5 to 72, 21.0 to 74, 21.5 to 77, 22.5 to 76, 23.0 to 72,
            24.5 to 74, 25.0 to 77, 26.0 to 76, 26.5 to 74, 27.0 to 72,
            28.5 to 74, 29.0 to 72, 29.5 to 69, 30.5 to 67, 31.25 to 69
        )
        for ((beat, midi) in kalimbaHook) {
            renderKalimba(mix, beatToSample(beat), midi, gain = 0.21)
        }

        return normalize(mix, 0.80)
    }

    private fun normalize(mix: DoubleArray, peakGain: Double): ShortArray {
        var maxAbs = 0.001
        for (v in mix) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (Short.MAX_VALUE * peakGain) / maxAbs
        return ShortArray(mix.size) { i ->
            (mix[i] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
