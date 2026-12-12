package com.redeq.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var storage: EqStorage
    private lateinit var switchEnabled: MaterialSwitch
    private lateinit var tvStatus: TextView
    private lateinit var tvPresetDesc: TextView
    private lateinit var tvPreampVal: TextView
    private lateinit var seekPreamp: SeekBar
    private val presetButtons = mutableMapOf<String, MaterialButton>()

    private val bandSeekBars = arrayOfNulls<SeekBar>(10)
    private val bandValueLabels = arrayOfNulls<TextView>(10)
    private var suppressCallbacks = false

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            syncUiFromStorage()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        storage = EqStorage(this)

        switchEnabled = findViewById(R.id.switchEnabled)
        tvStatus = findViewById(R.id.tvStatus)
        tvPresetDesc = findViewById(R.id.tvPresetDesc)
        tvPreampVal = findViewById(R.id.tvPreampVal)
        seekPreamp = findViewById(R.id.seekPreamp)

        presetButtons[EqPresets.MUSIC.id] = findViewById(R.id.btnMusic)
        presetButtons[EqPresets.HYBRID.id] = findViewById(R.id.btnHybrid)
        presetButtons[EqPresets.MOVIES.id] = findViewById(R.id.btnMovies)
        presetButtons[EqPresets.STOCK.id] = findViewById(R.id.btnStock)

        buildGenrePresetButtons()
        buildBandSliders()
        setupListeners()
        requestNotificationPermissionIfNeeded()

        syncUiFromStorage()
        startEqService()
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(EqService.ACTION_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateReceiver, filter)
        }
        syncUiFromStorage()
    }

    override fun onPause() {
        try {
            unregisterReceiver(stateReceiver)
        } catch (_: Exception) {
        }
        super.onPause()
    }

    private fun buildGenrePresetButtons() {
        val container = findViewById<LinearLayout>(R.id.genrePresetsContainer)
        val genres = EqPresets.GENRES
        val textLight = ContextCompat.getColor(this, R.color.text_primary)
        val soft = ContextCompat.getColor(this, R.color.accent_soft)

        var i = 0
        while (i < genres.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = if (i == 0) 0 else dp(6)
                }
            }

            for (col in 0 until 2) {
                val idx = i + col
                if (idx >= genres.size) break
                val preset = genres[idx]
                val btn = MaterialButton(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                        if (col == 0) marginEnd = dp(6) else marginStart = dp(6)
                    }
                    text = preset.name
                    textSize = 12f
                    isAllCaps = false
                    cornerRadius = dp(12)
                    insetTop = 0
                    insetBottom = 0
                    strokeWidth = 0
                    elevation = 0f
                    stateListAnimator = null
                    backgroundTintList = ColorStateList.valueOf(soft)
                    setTextColor(textLight)
                }
                row.addView(btn)
                presetButtons[preset.id] = btn
            }

            container.addView(row)
            i += 2
        }
    }

    private fun buildBandSliders() {
        val container = findViewById<LinearLayout>(R.id.bandsContainer)
        val colorPrimary = ContextCompat.getColor(this, R.color.text_primary)
        val colorAccent = ContextCompat.getColor(this, R.color.accent)

        for (i in 0 until 10) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 6, 0, 6)
            }

            val freqLabel = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
                text = "${EqPresets.FREQ_LABELS[i]} Hz"
                setTextColor(colorPrimary)
                textSize = 12f
            }

            val seek = SeekBar(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                max = 240
                progress = 120
            }

            val valLabel = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT)
                gravity = Gravity.END
                text = "0.0 dB"
                setTextColor(colorAccent)
                textSize = 12f
            }

            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val db = (progress - 120) / 10f
                    valLabel.text = formatDb(db)
                    if (!suppressCallbacks && fromUser) {
                        val bands = storage.getBands()
                        bands[i] = db
                        storage.saveBands(bands)
                        storage.activePresetId = "custom"
                        updatePresetButtonHighlight()
                        tvPresetDesc.text = "Ручная настройка"
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    if (!suppressCallbacks) {
                        startEqService()
                    }
                }
            })

            row.addView(freqLabel)
            row.addView(seek)
            row.addView(valLabel)
            container.addView(row)

            bandSeekBars[i] = seek
            bandValueLabels[i] = valLabel
        }
    }

    private fun setupListeners() {
        switchEnabled.setOnCheckedChangeListener { _, isChecked ->
            if (!suppressCallbacks) {
                storage.enabled = isChecked
                startEqService()
                tvStatus.text = EqService.lastStatus
            }
        }

        presetButtons.forEach { (id, button) ->
            button.setOnClickListener {
                val preset = EqPresets.byId(id)
                storage.applyPreset(preset)
                storage.enabled = (id != EqPresets.STOCK.id)
                syncUiFromStorage()
                startEqService()
            }
        }

        seekPreamp.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val db = (progress - 120) / 10f
                tvPreampVal.text = formatDb(db)
                if (!suppressCallbacks && fromUser) {
                    storage.preampDb = db
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                if (!suppressCallbacks) {
                    startEqService()
                }
            }
        })
    }

    private fun syncUiFromStorage() {
        suppressCallbacks = true

        switchEnabled.isChecked = storage.enabled
        tvStatus.text = EqService.lastStatus

        val preamp = storage.preampDb.coerceIn(-12f, 6f)
        seekPreamp.progress = ((preamp + 12f) * 10f).toInt()
        tvPreampVal.text = formatDb(preamp)

        val bands = storage.getBands()
        for (i in 0 until 10) {
            val db = bands[i].coerceIn(-12f, 12f)
            bandSeekBars[i]?.progress = ((db + 12f) * 10f).toInt()
            bandValueLabels[i]?.text = formatDb(db)
        }

        val activeId = storage.activePresetId
        tvPresetDesc.text = if (activeId == "custom") {
            "Ручная настройка"
        } else {
            EqPresets.byId(activeId).description
        }

        updatePresetButtonHighlight()
        suppressCallbacks = false
    }

    private fun updatePresetButtonHighlight() {
        val accent = ContextCompat.getColor(this, R.color.accent)
        val soft = ContextCompat.getColor(this, R.color.accent_soft)
        val textLight = ContextCompat.getColor(this, R.color.text_primary)
        val activeId = storage.activePresetId

        presetButtons.forEach { (id, btn) ->
            val isActive = (id == activeId)
            btn.backgroundTintList = ColorStateList.valueOf(if (isActive) accent else soft)
            btn.setTextColor(textLight)
        }
    }

    private fun startEqService() {
        val intent = Intent(this, EqService::class.java).apply {
            action = EqService.ACTION_APPLY
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }

    private fun formatDb(value: Float): String {
        val sign = if (value > 0f) "+" else ""
        return String.format(Locale.US, "%s%.1f dB", sign, value)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
