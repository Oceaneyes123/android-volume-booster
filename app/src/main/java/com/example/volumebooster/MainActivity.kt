package com.example.volumebooster

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import com.example.volumebooster.databinding.ActivityMainBinding
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val presets = Preset.values()

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            BoostForegroundService.sync(this)
        } else {
            Toast.makeText(
                this,
                getString(R.string.notification_permission_denied_toast),
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ensureNotificationPermissionAndStart()

        AudioEffectController.ensureInitialized()
        if (!AudioEffectController.isAvailable()) {
            Toast.makeText(this, "Audio effects are not available on this device.", Toast.LENGTH_LONG).show()
            binding.overrideSwitch.isEnabled = false
        }

        setupPresetSpinner()
        setupBoostSlider()
        setupOverrideSwitch()
        setupAdvancedButton()
        updateWarning()
    }

    override fun onResume() {
        super.onResume()
        val presetIndex = presets.indexOf(Preset.fromId(Prefs.getPresetId(this)))
        if (binding.presetSpinner.selectedItemPosition != presetIndex) {
            binding.presetSpinner.setSelection(presetIndex)
        }
        val isEnabled = Prefs.isOverrideEnabled(this)
        if (binding.overrideSwitch.isChecked != isEnabled) {
            binding.overrideSwitch.isChecked = isEnabled
        }
        ensureNotificationPermissionAndStart()
    }

    private fun setupPresetSpinner() {
        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            presets.map { it.label }
        )
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        binding.presetSpinner.adapter = adapter

        val selectedPreset = Preset.fromId(Prefs.getPresetId(this))
        binding.presetSpinner.setSelection(presets.indexOf(selectedPreset))

        binding.presetSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val preset = presets[position]
                Prefs.setPresetId(this@MainActivity, preset.id)
                if (preset != Preset.CUSTOM) {
                    Prefs.setBands(this@MainActivity, preset.low, preset.mid, preset.high)
                }
                if (Prefs.isOverrideEnabled(this@MainActivity)) {
                    ensureNotificationPermissionAndStart()
                }
                updateWarning()
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
    }

    private fun setupBoostSlider() {
        val boostPercent = Prefs.getBoostPercent(this)
        binding.boostSlider.value = boostPercent.toFloat()
        updateBoostValue(boostPercent)

        binding.boostSlider.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val percent = value.roundToInt()
            Prefs.setBoostPercent(this, percent)
            updateBoostValue(percent)
            if (Prefs.isOverrideEnabled(this)) {
                ensureNotificationPermissionAndStart()
            }
            updateWarning()
        }
    }

    private fun setupOverrideSwitch() {
        binding.overrideSwitch.isChecked = Prefs.isOverrideEnabled(this)
        binding.overrideSwitch.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setOverrideEnabled(this, isChecked)
            if (isChecked) ensureNotificationPermissionAndStart() else BoostForegroundService.stop(this)
            updateWarning()
        }
    }

    private fun setupAdvancedButton() {
        binding.advancedButton.setOnClickListener {
            startActivity(Intent(this, AdvancedSettingsActivity::class.java))
        }
    }

    private fun ensureNotificationPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // check runtime permission first
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                // also ensure system-level notifications are enabled for the app
                if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
                    BoostForegroundService.sync(this)
                } else {
                    Toast.makeText(this, getString(R.string.notification_disabled_system_toast), Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    })
                }
            } else {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            BoostForegroundService.sync(this)
        }
    }

    private fun updateBoostValue(percent: Int) {
        binding.boostValue.text = getString(R.string.boost_percent, percent)
    }

    private fun updateWarning() {
        val boost = Prefs.getBoostPercent(this)
        val low = Prefs.getLowBand(this)
        val mid = Prefs.getMidBand(this)
        val high = Prefs.getHighBand(this)
        val showWarning = boost >= 70 || low >= 75 || mid >= 75 || high >= 75
        binding.warningCard.visibility = if (showWarning) View.VISIBLE else View.GONE
    }

}
