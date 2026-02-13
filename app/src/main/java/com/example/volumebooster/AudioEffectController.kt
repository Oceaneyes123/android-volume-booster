package com.example.volumebooster

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlin.math.roundToInt

object AudioEffectController {
    private const val MAX_BOOST_MB = 4500
    private var bandPeakPercent = 50
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var initialized = false

    fun ensureInitialized() {
        if (initialized) return
        initialized = true

        try {
            loudnessEnhancer = LoudnessEnhancer(0).apply { enabled = false }
        } catch (_: Exception) {
            loudnessEnhancer = null
        }

        try {
            equalizer = Equalizer(0, 0).apply { enabled = false }
        } catch (_: Exception) {
            equalizer = null
        }
    }

    fun isAvailable(): Boolean = loudnessEnhancer != null || equalizer != null

    fun setEnabled(enabled: Boolean) {
        loudnessEnhancer?.enabled = enabled
        equalizer?.enabled = enabled
    }

    fun applyBoostPercent(percent: Int) {
        val safePercent = percent.coerceIn(0, 100)
        val limitedPercent = applyLimiter(safePercent, bandPeakPercent)
        val targetGain = (limitedPercent / 100f * MAX_BOOST_MB).roundToInt()
        loudnessEnhancer?.setTargetGain(targetGain)
    }

    fun applyBands(low: Int, mid: Int, high: Int) {
        val eq = equalizer ?: return
        val bands = eq.numberOfBands.toInt()
        if (bands <= 0) return

        bandPeakPercent = maxOf(low, mid, high).coerceIn(0, 100)
        val lowBand = 0
        val midBand = bands / 2
        val highBand = bands - 1

        eq.setBandLevel(lowBand.toShort(), toBandLevel(eq.bandLevelRange, low))
        eq.setBandLevel(midBand.toShort(), toBandLevel(eq.bandLevelRange, mid))
        eq.setBandLevel(highBand.toShort(), toBandLevel(eq.bandLevelRange, high))
    }

    private fun toBandLevel(range: ShortArray, percent: Int): Short {
        val minLevel = range[0].toInt()
        val maxLevel = range[1].toInt()
        val safePercent = percent.coerceIn(0, 100)
        val level = if (safePercent >= 50) {
            ((safePercent - 50) / 50f * maxLevel).roundToInt()
        } else {
            ((50 - safePercent) / 50f * minLevel).roundToInt()
        }
        return level.coerceIn(minLevel, maxLevel).toShort()
    }

    private fun applyLimiter(boostPercent: Int, bandPeakPercent: Int): Int {
        val excessBand = (bandPeakPercent - 50).coerceAtLeast(0)
        val reduction = (excessBand / 50f) * 0.35f
        val limited = (boostPercent * (1f - reduction)).roundToInt()
        return limited.coerceIn(0, 100)
    }

    fun release() {
        loudnessEnhancer?.release()
        equalizer?.release()
        loudnessEnhancer = null
        equalizer = null
        initialized = false
    }
}
