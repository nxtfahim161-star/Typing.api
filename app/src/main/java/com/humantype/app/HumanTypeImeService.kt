package com.humantype.app

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView

class HumanTypeImeService : InputMethodService() {

    private var rootView: View? = null
    private lateinit var tvStatus: TextView
    private lateinit var tvCounter: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnStartPause: Button
    private lateinit var keyBoxes: List<TextView>
    private lateinit var spaceBox: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var clusters: List<String> = emptyList()
    private var currentIndex = 0
    private var isTyping = false
    private var speedMode = 1

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        rootView = view

        tvStatus = view.findViewById(R.id.tvImeStatus)
        tvCounter = view.findViewById(R.id.tvImeCounter)
        progressBar = view.findViewById(R.id.imeProgressBar)
        btnStartPause = view.findViewById(R.id.btnImeStartPause)
        spaceBox = view.findViewById(R.id.kBoxSpace)

        keyBoxes = listOf(
            view.findViewById(R.id.kBox0),
            view.findViewById(R.id.kBox1),
            view.findViewById(R.id.kBox2),
            view.findViewById(R.id.kBox3),
            view.findViewById(R.id.kBox4),
            view.findViewById(R.id.kBox5)
        )

        btnStartPause.setOnClickListener {
            if (isTyping) {
                pauseTyping()
            } else {
                startTyping()
            }
        }

        view.findViewById<Button>(R.id.btnImeReset).setOnClickListener {
            resetTyping()
        }

        view.findViewById<Button>(R.id.btnImeSwitch).setOnClickListener {
            pauseTyping()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        loadSavedData()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!restarting) {
            loadSavedData()
        }
    }

    private fun loadSavedData() {
        pauseTyping()
        val savedText = TypingPrefs.getSavedText(this)
        speedMode = TypingPrefs.getSpeedMode(this)
        clusters = TypingEngine.splitGraphemes(savedText)
        currentIndex = 0
        updateProgressUi()
        tvStatus.text = if (clusters.isEmpty()) {
            "অ্যাপে কোনো লেখা সেভ করা নেই"
        } else {
            "প্রস্তুত: ${savedText.take(28)}${if (savedText.length > 28) "..." else ""}"
        }
    }

    private fun startTyping() {
        if (clusters.isEmpty()) {
            tvStatus.text = "আগে মূল অ্যাপে লেখা সেভ করুন"
            return
        }
        if (currentIndex >= clusters.size) {
            currentIndex = 0
        }
        isTyping = true
        btnStartPause.text = "থামান"
        tvStatus.text = "টাইপ হচ্ছে..."
        typeNextCluster()
    }

    private fun pauseTyping() {
        isTyping = false
        handler.removeCallbacksAndMessages(null)
        if (::btnStartPause.isInitialized) {
            btnStartPause.text = "টাইপ শুরু করুন"
        }
    }

    private fun resetTyping() {
        pauseTyping()
        currentIndex = 0
        updateProgressUi()
        tvStatus.text = "রিসেট করা হয়েছে"
    }

    private fun typeNextCluster() {
        if (!isTyping) return
        val ic = currentInputConnection
        if (ic == null) {
            pauseTyping()
            return
        }

        if (currentIndex >= clusters.size) {
            pauseTyping()
            tvStatus.text = "সম্পূর্ণ টাইপ হয়েছে!"
            return
        }

        val cluster = clusters[currentIndex]
        ic.commitText(cluster, 1)

        TypingEngine.animateBox(
            context = this,
            boxes = keyBoxes,
            spaceBox = spaceBox,
            cluster = cluster,
            stepIndex = currentIndex
        )

        currentIndex++
        updateProgressUi()

        val delay = TypingEngine.nextDelayMs(cluster, speedMode)
        handler.postDelayed({ typeNextCluster() }, delay)
    }

    private fun updateProgressUi() {
        val total = clusters.size
        tvCounter.text = "$currentIndex / $total"
        progressBar.progress = if (total == 0) 0 else ((currentIndex * 100) / total)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        pauseTyping()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
