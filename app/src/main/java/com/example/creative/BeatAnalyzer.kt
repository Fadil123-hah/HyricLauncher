package com.example.creative

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.data.network.NetworkModule
import com.example.domain.model.BeatMarker
import com.example.domain.model.BeatSensitivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class BeatAnalysisResult(
    val durationMs: Long,
    val estimatedBpm: Int,
    val waveform: List<Float>,
    val markers: List<BeatMarker>
)

object BeatAnalyzer {

    suspend fun analyze(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        sensitivity: BeatSensitivity
    ): Result<BeatAnalysisResult> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = MediaExtractor()
            var tempAudioFile: File? = null
            try {
                if (uri.scheme == "http" || uri.scheme == "https") {
                    val req = Request.Builder().url(uri.toString()).build()
                    val tmp = File(context.cacheDir, "beat_tmp_${System.currentTimeMillis()}.audio")
                    NetworkModule.backendOkHttpClient.newCall(req).execute().use { res ->
                        require(res.isSuccessful) { "Gagal mengunduh stream audio (${res.code})" }
                        val body = res.body ?: error("Stream audio kosong")
                        body.byteStream().use { input ->
                            FileOutputStream(tmp).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    tempAudioFile = tmp
                    extractor.setDataSource(tmp.absolutePath)
                } else {
                    extractor.setDataSource(context, uri, null)
                }
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = fmt
                        break
                    }
                }
                require(audioTrackIndex >= 0 && audioFormat != null) { "Track audio tidak ditemukan" }

                extractor.selectTrack(audioTrackIndex)
                val mime = audioFormat.getString(MediaFormat.KEY_MIME)!!
                val sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                val channels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                val totalDurationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    audioFormat.getLong(MediaFormat.KEY_DURATION)
                } else {
                    (endMs * 1000L).coerceAtLeast(30_000_000L)
                }
                val totalDurationMs = totalDurationUs / 1000L

                val effectiveStartUs = startMs.coerceAtLeast(0L) * 1000L
                val effectiveEndUs = minOf(
                    totalDurationUs,
                    (endMs.takeIf { it > startMs } ?: totalDurationMs) * 1000L
                )
                extractor.seekTo(effectiveStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                val codec = MediaCodec.createDecoderByType(mime)
                val windowEnergies = mutableListOf<Pair<Long, Float>>()

                try {
                    codec.configure(audioFormat, null, null, 0)
                    codec.start()

                    val info = MediaCodec.BufferInfo()
                    var inputDone = false
                    var outputDone = false

                    val windowSizeSamples = (sampleRate * channels * 20) / 1000 // 20ms RMS frames
                    var sampleAccum = 0.0
                    var sampleCount = 0
                    var windowStartMs = startMs

                    while (!outputDone) {
                        if (!inputDone) {
                            val inIdx = codec.dequeueInputBuffer(10_000)
                            if (inIdx >= 0) {
                                val buf = codec.getInputBuffer(inIdx)!!
                                val sampleSize = extractor.readSampleData(buf, 0)
                                val ptsUs = extractor.sampleTime
                                if (sampleSize < 0 || ptsUs > effectiveEndUs) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                    extractor.advance()
                                }
                            }
                        }

                        val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                        if (outIdx >= 0) {
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputDone = true
                            }
                            if (info.size > 0) {
                                val outBuf = codec.getOutputBuffer(outIdx)!!
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val frameMs = info.presentationTimeUs / 1000L
                                while (shortBuf.hasRemaining()) {
                                    val normalized = shortBuf.get() / 32768.0
                                    sampleAccum += normalized * normalized
                                    sampleCount++
                                    if (sampleCount >= windowSizeSamples) {
                                        val rms = sqrt(sampleAccum / sampleCount).toFloat()
                                        windowEnergies.add(windowStartMs to rms)
                                        windowStartMs = frameMs.coerceAtLeast(startMs)
                                        sampleAccum = 0.0
                                        sampleCount = 0
                                    }
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                        }
                    }
                } finally {
                    codec.stop()
                    codec.release()
                }

                detectOnsetsFromEnergy(
                    energies = windowEnergies,
                    totalDurationMs = totalDurationMs,
                    sensitivity = sensitivity
                )
            } finally {
                extractor.release()
                runCatching { tempAudioFile?.delete() }
            }
        }
    }

    /**
     * Pure-Kotlin onset/energy-flux beat detection and BPM estimator (also unit testable!).
     */
    fun detectOnsetsFromEnergy(
        energies: List<Pair<Long, Float>>,
        totalDurationMs: Long,
        sensitivity: BeatSensitivity
    ): BeatAnalysisResult {
        if (energies.isEmpty()) {
            return BeatAnalysisResult(totalDurationMs, 0, emptyList(), emptyList())
        }
        val maxEnergy = energies.maxOf { it.second }.coerceAtLeast(0.0001f)
        val normalizedWaveform = downsampleWaveform(energies.map { (it.second / maxEnergy).coerceIn(0f, 1f) }, 120)

        val markers = mutableListOf<BeatMarker>()
        val historyWindow = 16
        val minGapMs = 240L
        var lastBeatMs = -minGapMs

        for (i in 1 until energies.size) {
            val (ts, current) = energies[i]
            val prev = energies[i - 1].second
            val startIdx = max(0, i - historyWindow)
            val localMean = energies.subList(startIdx, i).map { it.second }.average().toFloat().coerceAtLeast(0.001f)
            val flux = current - prev

            if (current > localMean * sensitivity.thresholdMultiplier &&
                flux > localMean * 0.25f &&
                (ts - lastBeatMs) >= minGapMs
            ) {
                val strength = (current / maxEnergy).coerceIn(0.2f, 1.0f)
                markers.add(
                    BeatMarker(
                        id = "beat_${markers.size + 1}",
                        timestampMs = ts,
                        label = "Beat ${markers.size + 1}",
                        strength = strength,
                        isManual = false
                    )
                )
                lastBeatMs = ts
            }
        }

        val bpm = estimateBpm(markers)
        return BeatAnalysisResult(
            durationMs = totalDurationMs,
            estimatedBpm = bpm,
            waveform = normalizedWaveform,
            markers = markers
        )
    }

    fun estimateBpm(markers: List<BeatMarker>): Int {
        if (markers.size < 3) return 0
        val intervals = markers.zipWithNext { a, b -> b.timestampMs - a.timestampMs }
            .filter { it in 250L..2000L }
            .sorted()
        if (intervals.isEmpty()) return 0
        val medianMs = intervals[intervals.size / 2].toFloat()
        var bpm = (60_000f / medianMs).toInt()
        while (bpm < 70 && bpm > 0) bpm *= 2
        while (bpm > 185) bpm /= 2
        return bpm
    }

    private fun downsampleWaveform(samples: List<Float>, targetCount: Int): List<Float> {
        if (samples.size <= targetCount) return samples
        val step = samples.size.toFloat() / targetCount
        return (0 until targetCount).map { idx ->
            val from = (idx * step).toInt().coerceIn(0, samples.lastIndex)
            val to = (((idx + 1) * step).toInt()).coerceIn(from + 1, samples.size)
            var peak = 0f
            for (i in from until to) {
                peak = max(peak, abs(samples[i]))
            }
            peak
        }
    }
}
