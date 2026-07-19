package com.montierth.classroompicker

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

const val SAMPLE_RATE = 44100
const val RECORDING_MS = 1500
const val GROUP_GAP_MS = 1000L

private const val BEEP_FREQ = 880.0
private const val BEEP_DURATION = 0.22

/**
 * All raw-PCM audio work: beep generation, fixed-length mic capture,
 * silence trimming, and clip playback. Clips live only in memory as
 * 16-bit mono ShortArrays — nothing is ever written to disk.
 */
class AudioEngine {

    @Volatile
    private var currentTrack: AudioTrack? = null

    private val beep: ShortArray by lazy { buildBeep() }

    private fun buildBeep(): ShortArray {
        val n = (BEEP_DURATION * SAMPLE_RATE).toInt()
        val out = ShortArray(n)
        val attack = 0.010
        val release = 0.040
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var env = 1.0
            if (t < attack) env = t / attack
            else if (t > BEEP_DURATION - release) env = (BEEP_DURATION - t) / release
            out[i] = (sin(2 * PI * BEEP_FREQ * t) * 0.35 * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    suspend fun playBeep() = play(beep)

    /**
     * Plays a clip and suspends until it has finished (or the coroutine is
     * cancelled, which stops playback immediately).
     */
    suspend fun play(samples: ShortArray) {
        if (samples.isEmpty()) return
        withContext(Dispatchers.IO) {
            stopPlayback()
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            currentTrack = track
            try {
                track.write(samples, 0, samples.size)
                track.play()
                delay(samples.size * 1000L / SAMPLE_RATE + 60L)
            } finally {
                if (currentTrack === track) currentTrack = null
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    /** Immediately silences whatever clip is playing. */
    fun stopPlayback() {
        val track = currentTrack ?: return
        currentTrack = null
        runCatching { track.pause() }
        runCatching { track.flush() }
    }

    /**
     * Records exactly [durationMs] of mono 16-bit PCM. [onUpdate] fires every
     * ~50 ms with the chunk's normalized loudness (0..1) and overall progress
     * (0..1). Caller must hold RECORD_AUDIO permission.
     */
    @SuppressLint("MissingPermission")
    suspend fun record(durationMs: Int, onUpdate: (level: Float, progress: Float) -> Unit): ShortArray =
        withContext(Dispatchers.IO) {
            val total = SAMPLE_RATE * durationMs / 1000
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf * 2, SAMPLE_RATE) // at least ~0.5 s of headroom
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                throw IllegalStateException("Microphone unavailable")
            }
            val out = ShortArray(total)
            var offset = 0
            val chunkSize = SAMPLE_RATE / 20 // ~50 ms
            try {
                recorder.startRecording()
                while (offset < total && isActive) {
                    val toRead = min(chunkSize, total - offset)
                    val n = recorder.read(out, offset, toRead)
                    if (n <= 0) break
                    onUpdate(rmsLevel(out, offset, n), (offset + n).toFloat() / total)
                    offset += n
                }
            } finally {
                runCatching { recorder.stop() }
                recorder.release()
            }
            out
        }

    private fun rmsLevel(buf: ShortArray, start: Int, len: Int): Float {
        if (len <= 0) return 0f
        var sum = 0.0
        for (i in start until start + len) {
            val v = buf[i] / 32768.0
            sum += v * v
        }
        val rms = sqrt(sum / len)
        return min(1.0, rms * 4.0).toFloat()
    }

    /**
     * Same algorithm as the web app: find first/last sample above the
     * threshold, pad 80 ms before and 180 ms after, and keep the original
     * clip if the result would be under 100 ms.
     */
    fun trimSilence(samples: ShortArray, threshold: Double = 0.015): ShortArray {
        val thr = (threshold * 32768).toInt()
        var start = 0
        for (i in samples.indices) {
            if (abs(samples[i].toInt()) > thr) { start = i; break }
        }
        var end = samples.size - 1
        for (i in samples.indices.reversed()) {
            if (abs(samples[i].toInt()) > thr) { end = i; break }
        }
        start = max(0, start - (SAMPLE_RATE * 0.08).toInt())
        end = min(samples.size - 1, end + (SAMPLE_RATE * 0.18).toInt())
        val length = end - start + 1
        if (length <= SAMPLE_RATE / 10) return samples
        return samples.copyOfRange(start, start + length)
    }
}
