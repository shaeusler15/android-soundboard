package com.github.shaeusler15.soundboard

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

class SoundEngine {
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var currentTrack: AudioTrack? = null

    @Volatile
    private var currentPlayer: MediaPlayer? = null

    @Volatile
    private var generation: Int = 0

    fun play(sound: SoundItem, volume: Float, onFinished: () -> Unit) {
        stopCurrent()
        val playGeneration = ++generation

        executor.execute {
            val samples = SoundSynth.render(sound.kind)
            if (playGeneration != generation) return@execute

            val track = createTrack(samples.size)
            currentTrack = track

            try {
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                var offset = 0
                while (offset < samples.size && playGeneration == generation) {
                    val written = track.write(
                        samples,
                        offset,
                        min(4096, samples.size - offset),
                        AudioTrack.WRITE_BLOCKING
                    )
                    if (written <= 0) break
                    offset += written
                }
                if (playGeneration == generation && offset == samples.size) {
                    waitForPlayback(track, samples.size, playGeneration)
                }
                if (playGeneration == generation) {
                    onFinished()
                }
            } catch (_: IllegalStateException) {
                // Stopping a track while it is writing is expected.
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                if (currentTrack === track) {
                    currentTrack = null
                }
                try {
                    track.stop()
                } catch (_: IllegalStateException) {
                    // Already stopped.
                }
                track.release()
            }
        }
    }

    private fun waitForPlayback(track: AudioTrack, frameCount: Int, playGeneration: Int) {
        // write() only copies samples into the AudioTrack buffer. Without waiting
        // for the playback head, stop()/release() in the finally block would cut
        // the sound off after a few milliseconds.
        val durationMillis = frameCount * 1_000L / SoundSynth.SAMPLE_RATE
        val deadlineNanos = System.nanoTime() + (durationMillis + 1_000L) * 1_000_000L

        while (
            playGeneration == generation &&
            track.playbackHeadPosition < frameCount &&
            System.nanoTime() < deadlineNanos
        ) {
            Thread.sleep(10L)
        }
    }

    /** Spielt eine eigene Sound-Datei (Aufnahme oder Import) ab. */
    fun playFile(file: File, volume: Float, onFinished: () -> Unit) {
        stopCurrent()
        val playGeneration = ++generation
        try {
            val player = MediaPlayer()
            currentPlayer = player
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
            player.setOnCompletionListener {
                if (currentPlayer === player) currentPlayer = null
                player.release()
                if (playGeneration == generation) onFinished()
            }
            player.setOnErrorListener { _, _, _ ->
                if (currentPlayer === player) currentPlayer = null
                player.release()
                if (playGeneration == generation) onFinished()
                true
            }
            player.prepare()
            player.start()
        } catch (_: Exception) {
            currentPlayer = null
            if (playGeneration == generation) onFinished()
        }
    }

    fun stop() {
        generation++
        stopCurrent()
    }

    fun release() {
        stop()
        executor.shutdownNow()
    }

    private fun stopCurrent() {
        currentPlayer?.let { player ->
            currentPlayer = null
            try {
                player.stop()
            } catch (_: IllegalStateException) {
                // Already stopped.
            }
            player.release()
        }
        val track = currentTrack ?: return
        currentTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: IllegalStateException) {
            // The playback thread may already have stopped it.
        }
    }

    private fun createTrack(sampleCount: Int): AudioTrack {
        val minBufferSize = AudioTrack.getMinBufferSize(
            SoundSynth.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = max(minBufferSize, sampleCount * 2)

        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SoundSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}

private enum class Waveform {
    SINE,
    SOFT_SQUARE,
    SAW,
    TRIANGLE
}

private object SoundSynth {
    const val SAMPLE_RATE = 44_100

    fun render(kind: SoundKind): ShortArray {
        val samples = when (kind) {
            SoundKind.AIRHORN -> airhorn()
            SoundKind.APPLAUSE -> applause()
            SoundKind.DRUMROLL -> drumroll()
            SoundKind.FANFARE -> fanfare()
            SoundKind.FAIL -> fail()
            SoundKind.BOING -> boing()
            SoundKind.LASER -> laser()
            SoundKind.BELL -> bell()
            SoundKind.SIREN -> siren()
            SoundKind.COIN -> coin()
            SoundKind.BUZZER -> buzzer()
            SoundKind.WHISTLE -> whistle()
        }
        return normalize(samples)
    }

    private fun airhorn(): FloatArray {
        val buffer = buffer(0.95)
        listOf(370.0, 466.16, 554.37).forEach { frequency ->
            addTone(buffer, 0.0, 0.9, frequency, frequency * 0.985, 0.24, Waveform.SAW)
        }
        return buffer
    }

    private fun applause(): FloatArray {
        val buffer = buffer(1.8)
        val random = Random(42)
        repeat(130) {
            val start = random.nextDouble(0.0, 1.55)
            val amplitude = random.nextDouble(0.10, 0.34).toFloat()
            addNoiseBurst(buffer, start, 0.035, amplitude, random)
        }
        addNoiseBurst(buffer, 0.0, 1.7, 0.035f, random)
        return buffer
    }

    private fun drumroll(): FloatArray {
        val buffer = buffer(1.65)
        val random = Random(7)
        var time = 0.0
        var interval = 0.16
        while (time < 1.25) {
            addDrumHit(buffer, time, 0.28f, random)
            time += interval
            interval = max(0.045, interval * 0.88)
        }
        addDrumHit(buffer, 1.32, 0.75f, random)
        addNoiseBurst(buffer, 1.32, 0.28, 0.30f, random)
        return buffer
    }

    private fun fanfare(): FloatArray {
        val buffer = buffer(1.25)
        val notes = listOf(523.25, 659.25, 783.99, 1046.50)
        notes.forEachIndexed { index, frequency ->
            val start = index * 0.16
            val duration = if (index == notes.lastIndex) 0.62 else 0.22
            addTone(buffer, start, duration, frequency, frequency, 0.30, Waveform.SOFT_SQUARE)
            addTone(buffer, start, duration, frequency / 2, frequency / 2, 0.13, Waveform.TRIANGLE)
        }
        return buffer
    }

    private fun fail(): FloatArray {
        val buffer = buffer(1.45)
        val notes = listOf(311.13, 293.66, 277.18, 261.63)
        notes.forEachIndexed { index, frequency ->
            val start = index * 0.30
            val duration = if (index == notes.lastIndex) 0.52 else 0.32
            addTone(buffer, start, duration, frequency, frequency * 0.96, 0.34, Waveform.SAW)
            addTone(buffer, start, duration, frequency / 2, frequency / 2, 0.16, Waveform.SINE)
        }
        return buffer
    }

    private fun boing(): FloatArray {
        val buffer = buffer(0.75)
        addTone(buffer, 0.0, 0.68, 320.0, 72.0, 0.55, Waveform.SINE)
        addTone(buffer, 0.0, 0.68, 640.0, 144.0, 0.16, Waveform.TRIANGLE)
        return buffer
    }

    private fun laser(): FloatArray {
        val buffer = buffer(0.48)
        addTone(buffer, 0.0, 0.42, 1480.0, 180.0, 0.42, Waveform.SOFT_SQUARE)
        addTone(buffer, 0.0, 0.42, 2960.0, 360.0, 0.10, Waveform.SINE)
        return buffer
    }

    private fun bell(): FloatArray {
        val buffer = buffer(1.6)
        addTone(buffer, 0.0, 1.5, 1567.98, 1567.98, 0.48, Waveform.SINE, decay = 3.2)
        addTone(buffer, 0.0, 1.2, 2093.0, 2093.0, 0.22, Waveform.SINE, decay = 4.5)
        addTone(buffer, 0.0, 0.8, 2637.0, 2637.0, 0.12, Waveform.SINE, decay = 6.0)
        return buffer
    }

    private fun siren(): FloatArray {
        val buffer = buffer(1.55)
        repeat(3) { index ->
            val start = index * 0.48
            addTone(buffer, start, 0.24, 720.0, 1240.0, 0.36, Waveform.SINE)
            addTone(buffer, start + 0.24, 0.24, 1240.0, 720.0, 0.36, Waveform.SINE)
        }
        return buffer
    }

    private fun coin(): FloatArray {
        val buffer = buffer(0.55)
        addTone(buffer, 0.0, 0.11, 1318.51, 1318.51, 0.42, Waveform.SOFT_SQUARE)
        addTone(buffer, 0.10, 0.38, 1975.53, 1975.53, 0.42, Waveform.SOFT_SQUARE, decay = 2.0)
        return buffer
    }

    private fun buzzer(): FloatArray {
        val buffer = buffer(0.8)
        addTone(buffer, 0.0, 0.72, 155.56, 155.56, 0.46, Waveform.SOFT_SQUARE)
        addTone(buffer, 0.0, 0.72, 233.08, 233.08, 0.18, Waveform.SAW)
        return buffer
    }

    private fun whistle(): FloatArray {
        val buffer = buffer(0.9)
        repeat(2) { index ->
            val start = index * 0.42
            addTone(buffer, start, 0.34, 1850.0, 2450.0, 0.34, Waveform.SINE)
            addNoiseBurst(buffer, start, 0.34, 0.05f, Random(100 + index))
        }
        return buffer
    }

    private fun buffer(durationSeconds: Double): FloatArray =
        FloatArray((durationSeconds * SAMPLE_RATE).toInt())

    private fun addTone(
        buffer: FloatArray,
        startSeconds: Double,
        durationSeconds: Double,
        startFrequency: Double,
        endFrequency: Double,
        amplitude: Double,
        waveform: Waveform,
        decay: Double = 0.0
    ) {
        val startIndex = (startSeconds * SAMPLE_RATE).toInt()
        val sampleCount = (durationSeconds * SAMPLE_RATE).toInt()
        var phase = 0.0

        for (index in 0 until sampleCount) {
            val targetIndex = startIndex + index
            if (targetIndex !in buffer.indices) continue

            val progress = index.toDouble() / sampleCount
            val frequency = startFrequency + (endFrequency - startFrequency) * progress
            phase += frequency / SAMPLE_RATE

            val attack = min(1.0, index / (0.012 * SAMPLE_RATE))
            val release = min(1.0, (sampleCount - index) / (0.045 * SAMPLE_RATE))
            val envelope = attack * release * exp(-decay * index / SAMPLE_RATE)

            val value = when (waveform) {
                Waveform.SINE -> sin(2 * PI * phase)
                Waveform.SOFT_SQUARE -> tanh(2.4 * sin(2 * PI * phase))
                Waveform.SAW -> 2.0 * (phase - kotlin.math.floor(phase + 0.5))
                Waveform.TRIANGLE -> 2.0 * abs(2.0 * (phase - kotlin.math.floor(phase + 0.5))) - 1.0
            }

            buffer[targetIndex] += (value * amplitude * envelope).toFloat()
        }
    }

    private fun addNoiseBurst(
        buffer: FloatArray,
        startSeconds: Double,
        durationSeconds: Double,
        amplitude: Float,
        random: Random
    ) {
        val startIndex = (startSeconds * SAMPLE_RATE).toInt()
        val sampleCount = (durationSeconds * SAMPLE_RATE).toInt()
        var previous = 0f

        for (index in 0 until sampleCount) {
            val targetIndex = startIndex + index
            if (targetIndex !in buffer.indices) continue

            val noise = random.nextFloat() * 2f - 1f
            val highPassed = noise - previous * 0.72f
            previous = noise
            val progress = index.toFloat() / sampleCount
            val envelope = (1f - progress) * min(1f, index / 180f)
            buffer[targetIndex] += highPassed * amplitude * envelope
        }
    }

    private fun addDrumHit(
        buffer: FloatArray,
        startSeconds: Double,
        amplitude: Float,
        random: Random
    ) {
        addTone(
            buffer = buffer,
            startSeconds = startSeconds,
            durationSeconds = 0.12,
            startFrequency = 165.0,
            endFrequency = 58.0,
            amplitude = amplitude.toDouble(),
            waveform = Waveform.SINE,
            decay = 18.0
        )
        addNoiseBurst(buffer, startSeconds, 0.055, amplitude * 0.55f, random)
    }

    private fun normalize(samples: FloatArray): ShortArray {
        val peak = samples.maxOfOrNull { abs(it) } ?: 0f
        val scale = if (peak > 0.92f) 0.92f / peak else 1f
        return ShortArray(samples.size) { index ->
            (samples[index] * scale * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
