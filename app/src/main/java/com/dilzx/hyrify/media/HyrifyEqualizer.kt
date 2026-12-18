package com.dilzx.hyrify.media

import android.media.audiofx.Equalizer

data class EqBand(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short
)

data class EqualizerState(
    val supported: Boolean = false,
    val enabled: Boolean = false,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bands: List<EqBand> = emptyList(),
    val activePreset: String = "Flat",
    val statusMessage: String = "Memeriksa dukungan perangkat..."
)

/**
 * Wraps Android's native Equalizer safely.
 * Honestly reports Unsupported if the device ROM does not expose audio effects.
 */
class HyrifyEqualizer {
    private var equalizer: Equalizer? = null

    fun attachToSession(audioSessionId: Int): EqualizerState {
        release()
        if (audioSessionId <= 0) {
            return EqualizerState(
                supported = false,
                statusMessage = "Putar lagu terlebih dahulu untuk mengaktifkan equalizer."
            )
        }
        return runCatching {
            val eq = Equalizer(0, audioSessionId).apply { enabled = false }
            equalizer = eq
            val range = eq.bandLevelRange
            val bands = (0 until eq.numberOfBands).map { i ->
                val idx = i.toShort()
                EqBand(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx) / 1000,
                    levelMb = eq.getBandLevel(idx)
                )
            }
            EqualizerState(
                supported = true,
                enabled = eq.enabled,
                minLevelMb = range[0],
                maxLevelMb = range[1],
                bands = bands,
                activePreset = "Flat",
                statusMessage = "Didukung oleh perangkat"
            )
        }.getOrElse {
            EqualizerState(
                supported = false,
                statusMessage = "Equalizer bawaan tidak didukung pada perangkat ini."
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        runCatching { equalizer?.setBandLevel(bandIndex, levelMb) }
    }

    fun applyPreset(presetName: String, state: EqualizerState): EqualizerState {
        val eq = equalizer ?: return state
        val bands = state.bands
        if (bands.isEmpty()) return state

        val updatedBands = bands.mapIndexed { idx, band ->
            val ratio = when (presetName) {
                "Bass Boost" -> when (idx) { 0 -> 0.7f; 1 -> 0.45f; else -> 0f }
                "Treble Boost" -> if (idx >= bands.size - 2) 0.65f else 0f
                "Vocal Clear" -> if (idx in 1..(bands.size - 2)) 0.5f else -0.15f
                else -> 0f
            }
            val target = (ratio * state.maxLevelMb).toInt()
                .coerceIn(state.minLevelMb.toInt(), state.maxLevelMb.toInt()).toShort()
            runCatching { eq.setBandLevel(band.index, target) }
            band.copy(levelMb = target)
        }
        return state.copy(bands = updatedBands, activePreset = presetName, enabled = true).also {
            setEnabled(true)
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }
}
