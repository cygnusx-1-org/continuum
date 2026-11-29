package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.view.View
import android.widget.Toast
import androidx.core.content.edit
import ml.docilealligator.infinityforreddit.R

/**
 * The one rotate button of the media viewers: a tap turns the picture 90 degrees clockwise and a
 * long press turns it back the other way.
 */
object RotateButton {

    private const val PREFERENCES = "rotate_button"
    private const val HINT_SHOWN = "long_press_hint_shown"

    @JvmStatic
    fun bind(button: View, clockwise: Runnable, counterClockwise: Runnable) {
        button.setOnClickListener {
            clockwise.run()
            showHintOnce(it.context)
        }
        // Returning true makes the view give the long press its usual haptic feedback.
        button.setOnLongClickListener {
            markHintShown(it.context)
            counterClockwise.run()
            true
        }
    }

    /** A long press cannot be seen, so the first tap mentions it. */
    private fun showHintOnce(context: Context) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        if (!preferences.getBoolean(HINT_SHOWN, false)) {
            Toast.makeText(context, R.string.rotate_long_press_hint, Toast.LENGTH_SHORT).show()
            markHintShown(context)
        }
    }

    private fun markHintShown(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit { putBoolean(HINT_SHOWN, true) }
    }
}
