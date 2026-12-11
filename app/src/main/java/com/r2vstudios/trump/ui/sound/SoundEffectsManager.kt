package com.r2vstudios.trump.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.r2vstudios.trump.data.local.BackgroundMusicTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and plays crisp procedural card-game sound effects (card deal riffle,
 * felt snap, bid click, round-win chime, and game fanfare) without external audio files.
 */
class SoundEffectsManager {

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    @Volatile
    private var requestedMusic: BackgroundMusicTrack? = null

    @Volatile
    private var appInForeground = true

    private var musicTrack: AudioTrack? = null
    private var playingMusic: BackgroundMusicTrack? = null

    private val executor = Executors.newSingleThreadExecutor()
    private val musicExecutor = Executors.newSingleThreadExecutor()

    private val dealBuffer: ShortArray by lazy { buildDealRiffleBuffer() }
    private val cardSnapBuffer: ShortArray by lazy { buildCardSnapBuffer() }
    private val bidTapBuffer: ShortArray by lazy { buildBidTapBuffer() }
    private val trickWinBuffer: ShortArray by lazy { buildChimeBuffer(listOf(523.25, 659.25), 110) }
    private val matchCompleteBuffer: ShortArray by lazy { buildChimeBuffer(listOf(523.25, 659.25, 783.99), 130) }
    private val incorrectAnswerBuffer: ShortArray by lazy { buildChimeBuffer(listOf(392.00, 311.13), 90) }
    private val coinRewardBuffer: ShortArray by lazy { buildChimeBuffer(listOf(987.77, 1318.51), 85) }
    private val pianoAndBassLoop by lazy { buildPianoAndBassLoop() }
    private val classicLoungeLoop by lazy { buildAmbientLoungeLoop() }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
    }

    fun setBackgroundMusic(track: BackgroundMusicTrack?) {
        requestedMusic = track
        updateMusicPlayback()
    }

    fun setAppForeground(inForeground: Boolean) {
        appInForeground = inForeground
        updateMusicPlayback()
    }

    private fun updateMusicPlayback() {
        musicExecutor.execute {
            val requestedTrack = requestedMusic.takeIf { appInForeground }
            if (requestedTrack == playingMusic) return@execute

            musicTrack?.let { track -> runCatching { track.release() } }
            musicTrack = null
            playingMusic = null
            if (requestedTrack == null) return@execute

            runCatching {
                val samples = when (requestedTrack) {
                    BackgroundMusicTrack.PIANO_AND_BASS -> pianoAndBassLoop
                    BackgroundMusicTrack.CLASSIC_LOUNGE -> classicLoungeLoop
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                try {
                    check(track.write(samples, 0, samples.size) == samples.size)
                    check(track.setLoopPoints(0, samples.size, -1) == AudioTrack.SUCCESS)
                    if (requestedMusic == requestedTrack && appInForeground) {
                        track.play()
                        musicTrack = track
                        playingMusic = requestedTrack
                    }
                } finally {
                    if (musicTrack !== track) track.release()
                }
            }
        }
    }

    fun playDealCards() {
        playBuffer(dealBuffer)
    }

    fun playCardSnap() {
        playBuffer(cardSnapBuffer)
    }

    fun playBidTap() {
        playBuffer(bidTapBuffer)
    }

    fun playTrickWin() {
        playBuffer(trickWinBuffer)
    }

    fun playMatchComplete() {
        playBuffer(matchCompleteBuffer)
    }

    fun playIncorrectAnswer() {
        playBuffer(incorrectAnswerBuffer)
    }

    fun playCoinReward() {
        playBuffer(coinRewardBuffer)
    }

    private fun playBuffer(samples: ShortArray) {
        if (!appInForeground || _isMuted.value || samples.isEmpty()) return
        executor.execute {
            runCatching {
                val byteSize = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE
                Thread.sleep(durationMs + 80L)
                track.stop()
                track.release()
            }
        }
    }

    private fun buildDealRiffleBuffer(): ShortArray {
        val flickCount = 7
        val spacingSamples = (SAMPLE_RATE * 0.052).toInt()
        val flickSamples = (SAMPLE_RATE * 0.036).toInt()
        val totalSamples = flickCount * spacingSamples + flickSamples
        val out = ShortArray(totalSamples)
        val rng = Random(42)

        for (flick in 0 until flickCount) {
            val offset = flick * spacingSamples
            var prevNoise = 0.0
            for (i in 0 until flickSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 95.0) * (0.65 + 0.05 * flick)
                val white = rng.nextDouble(-1.0, 1.0)
                // High-pass filtered crisp paper flick
                val hp = white - prevNoise * 0.85
                prevNoise = white
                val thump = sin(2.0 * PI * (240.0 + flick * 18.0) * t) * exp(-t * 160.0) * 0.35
                val sample = ((hp * 0.42 + thump) * env * Short.MAX_VALUE * 0.48)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                val idx = offset + i
                val mixed = (out[idx] + sample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[idx] = mixed.toShort()
            }
        }
        return out
    }

    private fun buildCardSnapBuffer(): ShortArray {
        val count = (SAMPLE_RATE * 0.055).toInt()
        val out = ShortArray(count)
        val rng = Random(7)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val snapEnv = exp(-t * 130.0)
            val white = rng.nextDouble(-1.0, 1.0)
            val paper = (white - prev * 0.78) * 0.48
            prev = white
            val feltThud = sin(2.0 * PI * 190.0 * t) * exp(-t * 110.0) * 0.55
            val v = (paper + feltThud) * snapEnv * Short.MAX_VALUE * 0.55
            out[i] = v.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun buildBidTapBuffer(): ShortArray {
        val count = (SAMPLE_RATE * 0.045).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 120.0)
            val tone = sin(2.0 * PI * 680.0 * t) * 0.45 + sin(2.0 * PI * 1020.0 * t) * 0.25
            out[i] = (tone * env * Short.MAX_VALUE * 0.4).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun buildChimeBuffer(frequencies: List<Double>, noteDurationMs: Int): ShortArray {
        val noteSamples = (SAMPLE_RATE * noteDurationMs) / 1000
        val tailSamples = (SAMPLE_RATE * 0.14).toInt()
        val out = ShortArray(frequencies.size * noteSamples + tailSamples)

        frequencies.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val len = noteSamples + tailSamples
            for (i in 0 until len) {
                val target = start + i
                if (target >= out.size) break
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                val decay = exp(-t * 11.0)
                val tone = sin(2.0 * PI * freq * t) * 0.65 + sin(2.0 * PI * freq * 2.0 * t) * 0.18
                val sample = (tone * attack * decay * Short.MAX_VALUE * 0.35).toInt()
                out[target] = (out[target] + sample)
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }

    private fun buildPianoAndBassLoop(): ShortArray {
        val barSeconds = 2.8
        val chords = listOf(
            listOf(55.00, 261.63, 329.63, 493.88),  // Am(add9)
            listOf(65.41, 246.94, 329.63, 392.00),  // Cmaj7
            listOf(43.65, 220.00, 261.63, 329.63),  // Fmaj7
            listOf(49.00, 220.00, 293.66, 392.00),  // Gsus2
            listOf(55.00, 261.63, 329.63, 440.00),  // Am
            listOf(73.42, 261.63, 349.23, 440.00),  // Dm7
            listOf(43.65, 220.00, 329.63, 392.00),  // Fmaj9
            listOf(49.00, 246.94, 293.66, 392.00)   // G
        )
        val mix = DoubleArray((SAMPLE_RATE * barSeconds * chords.size).toInt())

        fun addNote(startSeconds: Double, frequency: Double, volume: Double, isBass: Boolean) {
            val start = (startSeconds * SAMPLE_RATE).toInt()
            val length = (SAMPLE_RATE * if (isBass) 1.45 else 1.8).toInt()
            val decay = if (isBass) 3.4 else 2.8
            for (i in 0 until minOf(length, mix.size - start)) {
                val t = i.toDouble() / SAMPLE_RATE
                val phase = 2 * PI * frequency * t
                val attack = (t / 0.012).coerceAtMost(1.0)
                val release = ((length - i) / (SAMPLE_RATE * 0.18)).coerceAtMost(1.0)
                val tone = sin(phase) * exp(-t * decay) +
                    sin(phase * 2.0) * exp(-t * (decay + 2.5)) * 0.22 +
                    sin(phase * 3.001) * exp(-t * (decay + 7.0)) * 0.09
                mix[start + i] += tone * attack * release * volume
            }
        }

        chords.forEachIndexed { bar, notes ->
            val start = bar * barSeconds
            addNote(start, notes[0], volume = 0.047, isBass = true)
            addNote(start + 0.18, notes[1], volume = 0.050, isBass = false)
            addNote(start + 0.24, notes[2], volume = 0.035, isBass = false)
            addNote(start + if (bar % 2 == 0) 1.08 else 0.92, notes[3], volume = 0.038, isBass = false)
        }

        return ShortArray(mix.size) { i -> (mix[i] * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun buildAmbientLoungeLoop(): ShortArray {
        val barSec = 2.0
        val chords = listOf(
            listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
            listOf(220.00, 261.63, 329.63, 392.00), // Am7
            listOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            listOf(196.00, 246.94, 293.66, 329.63)  // G6
        )
        val totalSamples = (SAMPLE_RATE * barSec * chords.size).toInt()
        val out = ShortArray(totalSamples)
        val barSamples = (SAMPLE_RATE * barSec).toInt()

        chords.forEachIndexed { chordIdx, freqs ->
            val barStart = chordIdx * barSamples
            for (i in 0 until barSamples) {
                val target = barStart + i
                if (target >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val fadeIn = (t / 0.25).coerceAtMost(1.0)
                val fadeOut = ((barSec - t) / 0.35).coerceIn(0.0, 1.0)
                val env = fadeIn * fadeOut
                var sum = 0.0
                freqs.forEachIndexed { noteIdx, f ->
                    val noteStart = noteIdx * 0.14
                    if (t >= noteStart) {
                        val nt = t - noteStart
                        val noteEnv = (nt / 0.12).coerceAtMost(1.0) * exp(-nt * 0.55)
                        sum += sin(2.0 * PI * f * t) * noteEnv
                    }
                }
                val sample = (sum / freqs.size) * env * Short.MAX_VALUE * 0.085
                out[target] = sample.toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }

    private companion object {
        const val SAMPLE_RATE = 44100
    }
}
