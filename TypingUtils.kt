package com.humantype.app

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import java.text.BreakIterator
import kotlin.math.abs
import kotlin.random.Random

object TypingPrefs {
    const val PREFS_NAME = "humantype_prefs"
    const val KEY_TEXT = "saved_text"
    const val KEY_SPEED = "typing_speed" // 0 = slow, 1 = human, 2 = fast

    fun getSavedText(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TEXT, context.getString(R.string.default_sample_text)) ?: ""
    }

    fun getSpeedMode(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_SPEED, 1)
    }

    fun saveConfig(context: Context, text: String, speedMode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TEXT, text)
            .putInt(KEY_SPEED, speedMode)
            .apply()
    }
}

object TypingEngine {

    /**
     * Splits text into proper Unicode grapheme clusters so Bengali conjuncts/vowel signs stay intact.
     */
    fun splitGraphemes(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(text)
        val result = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            result.add(text.substring(start, end))
            start = end
            end = iterator.next()
        }
        return result
    }

    /**
     * Computes human-like delay in milliseconds for the given character and speed mode.
     */
    fun nextDelayMs(cluster: String, speedMode: Int): Long {
        val baseRange = when (speedMode) {
            0 -> 140L..260L   // Slow
            2 -> 35L..80L     // Fast
            else -> 70L..165L // Human-like
        }
        var delay = Random.nextLong(baseRange.first, baseRange.last + 1)

        // Natural pause after spaces or punctuation
        when {
            cluster == " " -> delay += Random.nextLong(40L, 120L)
            cluster in listOf(".", "।", "!", "?", "\n") -> delay += Random.nextLong(180L, 380L)
            cluster in listOf(",", ";", ":") -> delay += Random.nextLong(90L, 200L)
        }
        return delay
    }

    /**
     * Animates a key box with pop scale & active color highlight.
     */
    fun animateBox(
        context: Context,
        boxes: List<TextView>,
        spaceBox: TextView?,
        cluster: String,
        stepIndex: Int
    ) {
        val defaultTextColor = ContextCompat.getColor(context, R.color.text_primary)
        val activeTextColor = 0xFFFFFFFF.toInt()

        // Reset all boxes
        for (box in boxes) {
            box.setBackgroundResource(R.drawable.bg_key_box)
            box.setTextColor(defaultTextColor)
            box.text = ""
        }
        spaceBox?.let {
            it.setBackgroundResource(R.drawable.bg_key_box)
            it.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }

        if (cluster == " " && spaceBox != null) {
            spaceBox.setBackgroundResource(R.drawable.bg_key_box_active)
            spaceBox.setTextColor(activeTextColor)
            popView(spaceBox)
            return
        }

        if (boxes.isNotEmpty()) {
            val targetIdx = (abs(cluster.hashCode()) + stepIndex) % boxes.size
            val targetBox = boxes[targetIdx]
            targetBox.setBackgroundResource(R.drawable.bg_key_box_active)
            targetBox.setTextColor(activeTextColor)
            targetBox.text = if (cluster == "\n") "↵" else cluster
            popView(targetBox)
        }
    }

    private fun popView(view: View) {
        view.animate().cancel()
        view.scaleX = 0.92f
        view.scaleY = 0.92f
        view.animate()
            .scaleX(1.1f)
            .scaleY(1.1f)
            .setDuration(75L)
            .withEndAction {
                view.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(90L)
                    .start()
            }
            .start()
    }
}
