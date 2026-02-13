package com.example.volumebooster

import android.content.Context

object Prefs {
    private const val FILE_NAME = "volume_booster_prefs"
    private const val KEY_ENABLED = "override_enabled"
    private const val KEY_BOOST = "boost_percent"
    private const val KEY_PRESET = "preset_id"
    private const val KEY_LOW = "band_low"
    private const val KEY_MID = "band_mid"
    private const val KEY_HIGH = "band_high"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun isOverrideEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setOverrideEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getBoostPercent(context: Context): Int =
        prefs(context).getInt(KEY_BOOST, 0)

    fun setBoostPercent(context: Context, percent: Int) {
        prefs(context).edit().putInt(KEY_BOOST, percent).apply()
    }

    fun getPresetId(context: Context): String =
        prefs(context).getString(KEY_PRESET, Preset.CUSTOM.id) ?: Preset.CUSTOM.id

    fun setPresetId(context: Context, presetId: String) {
        prefs(context).edit().putString(KEY_PRESET, presetId).apply()
    }

    fun getLowBand(context: Context): Int =
        prefs(context).getInt(KEY_LOW, 50)

    fun getMidBand(context: Context): Int =
        prefs(context).getInt(KEY_MID, 50)

    fun getHighBand(context: Context): Int =
        prefs(context).getInt(KEY_HIGH, 50)

    fun setBands(context: Context, low: Int, mid: Int, high: Int) {
        prefs(context).edit()
            .putInt(KEY_LOW, low)
            .putInt(KEY_MID, mid)
            .putInt(KEY_HIGH, high)
            .apply()
    }
}
