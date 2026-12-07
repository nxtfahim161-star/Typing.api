package com.humantype.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private lateinit var etInputText: TextInputEditText
    private lateinit var rgSpeed: RadioGroup
    private lateinit var tvPreviewOutput: TextView
    private lateinit var previewBoxes: List<TextView>

    private val handler = Handler(Looper.getMainLooper())
    private var isPreviewRunning = false
    private var previewClusters: List<String> = emptyList()
    private var previewIndex = 0
    private val previewBuilder = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etInputText = findViewById(R.id.etInputText)
        rgSpeed = findViewById(R.id.rgSpeed)
        tvPreviewOutput = findViewById(R.id.tvPreviewOutput)

        previewBoxes = listOf(
            findViewById(R.id.pBox0),
            findViewById(R.id.pBox1),
            findViewById(R.id.pBox2),
            findViewById(R.id.pBox3),
            findViewById(R.id.pBox4),
            findViewById(R.id.pBox5)
        )

        etInputText.setText(TypingPrefs.getSavedText(this))
        when (TypingPrefs.getSpeedMode(this)) {
            0 -> rgSpeed.check(R.id.rbSlow)
            2 -> rgSpeed.check(R.id.rbFast)
            else -> rgSpeed.check(R.id.rbHuman)
        }

        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            saveCurrentSettings()
            Toast.makeText(this, "লেখা সেভ হয়েছে!", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.btnPreview).setOnClickListener {
            if (isPreviewRunning) {
                stopPreview()
            } else {
                startPreview()
            }
        }

        findViewById<MaterialButton>(R.id.btnEnableIme).setOnClickListener {
            saveCurrentSettings()
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<MaterialButton>(R.id.btnPickIme).setOnClickListener {
            saveCurrentSettings()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
    }

    private fun selectedSpeedMode(): Int {
        return when (rgSpeed.checkedRadioButtonId) {
            R.id.rbSlow -> 0
            R.id.rbFast -> 2
            else -> 1
        }
    }

    private fun saveCurrentSettings() {
        val text = etInputText.text?.toString() ?: ""
        TypingPrefs.saveConfig(this, text, selectedSpeedMode())
    }

    private fun startPreview() {
        val text = etInputText.text?.toString() ?: ""
        if (text.isEmpty()) {
            Toast.makeText(this, "আগে কিছু লেখা লিখুন বা পেস্ট করুন", Toast.LENGTH_SHORT).show()
            return
        }
        saveCurrentSettings()
        previewClusters = TypingEngine.splitGraphemes(text)
        previewIndex = 0
        previewBuilder.clear()
        tvPreviewOutput.text = ""
        isPreviewRunning = true
        findViewById<MaterialButton>(R.id.btnPreview).text = "প্রিভিউ থামান"
        runNextPreviewStep()
    }

    private fun runNextPreviewStep() {
        if (!isPreviewRunning) return
        if (previewIndex >= previewClusters.size) {
            stopPreview()
            return
        }

        val cluster = previewClusters[previewIndex]
        previewBuilder.append(cluster)
        tvPreviewOutput.text = previewBuilder.toString()

        TypingEngine.animateBox(
            context = this,
            boxes = previewBoxes,
            spaceBox = null,
            cluster = cluster,
            stepIndex = previewIndex
        )

        previewIndex++
        val delay = TypingEngine.nextDelayMs(cluster, selectedSpeedMode())
        handler.postDelayed({ runNextPreviewStep() }, delay)
    }

    private fun stopPreview() {
        isPreviewRunning = false
        handler.removeCallbacksAndMessages(null)
        findViewById<MaterialButton>(R.id.btnPreview).text = "প্রিভিউ দেখুন"
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
