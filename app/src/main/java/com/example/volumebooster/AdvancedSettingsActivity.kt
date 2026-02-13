package com.example.volumebooster

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.volumebooster.databinding.ActivityAdvancedBinding
import kotlin.math.roundToInt

class AdvancedSettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdvancedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdvancedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        AudioEffectController.ensureInitialized()
        setupSliders()
        setupResetButton()
        updateWarning()
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.isOverrideEnabled(this)) {
            BoostForegroundService.sync(this)
        }
    }

    private fun setupSliders() {
        val low = Prefs.getLowBand(this)
        val mid = Prefs.getMidBand(this)
        val high = Prefs.getHighBand(this)

        binding.lowSlider.value = low.toFloat()
        binding.midSlider.value = mid.toFloat()
        binding.highSlider.value = high.toFloat()

        updateBandValues(low, mid, high)

        binding.lowSlider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val newLow = value.roundToInt()
            val newMid = binding.midSlider.value.roundToInt()
            val newHigh = binding.highSlider.value.roundToInt()
            onBandsChanged(newLow, newMid, newHigh)
        }

        binding.midSlider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val newLow = binding.lowSlider.value.roundToInt()
            val newMid = value.roundToInt()
            val newHigh = binding.highSlider.value.roundToInt()
            onBandsChanged(newLow, newMid, newHigh)
        }

        binding.highSlider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val newLow = binding.lowSlider.value.roundToInt()
            val newMid = binding.midSlider.value.roundToInt()
            val newHigh = value.roundToInt()
            onBandsChanged(newLow, newMid, newHigh)
        }
    }

    private fun setupResetButton() {
        binding.resetButton.setOnClickListener {
            onBandsChanged(50, 50, 50)
            binding.lowSlider.value = 50f
            binding.midSlider.value = 50f
            binding.highSlider.value = 50f
        }
    }

    private fun onBandsChanged(low: Int, mid: Int, high: Int) {
        Prefs.setBands(this, low, mid, high)
        Prefs.setPresetId(this, Preset.CUSTOM.id)
        updateBandValues(low, mid, high)
        if (Prefs.isOverrideEnabled(this)) {
            BoostForegroundService.sync(this)
        }
        updateWarning()
    }

    private fun updateBandValues(low: Int, mid: Int, high: Int) {
        binding.lowValue.text = getString(R.string.boost_percent, low)
        binding.midValue.text = getString(R.string.boost_percent, mid)
        binding.highValue.text = getString(R.string.boost_percent, high)
    }

    private fun updateWarning() {
        val low = Prefs.getLowBand(this)
        val mid = Prefs.getMidBand(this)
        val high = Prefs.getHighBand(this)
        val showWarning = low >= 75 || mid >= 75 || high >= 75
        binding.advancedWarningCard.visibility = if (showWarning) View.VISIBLE else View.GONE
    }

}
