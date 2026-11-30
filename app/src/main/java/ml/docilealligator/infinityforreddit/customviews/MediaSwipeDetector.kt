package ml.docilealligator.infinityforreddit.customviews

import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.DefaultTimeBar
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import kotlin.math.abs

/**
 * Recognises a one-finger swipe across a full-screen media viewer. It only watches: feed it every
 * event from the activity's `dispatchTouchEvent`, which still goes on to the views.
 *
 * A gesture that starts on a zoomed-in picture is panning it, and one that starts on a video's time
 * bar is seeking, so neither counts.
 */
class MediaSwipeDetector(
    private val root: () -> View,
    /** Run as a finger goes down: the moment to note where a pager or list stands. */
    private val onStart: Runnable?,
    private val listener: Listener,
) {

    /** [Direction.UP] is a swipe towards the top of the screen. */
    enum class Direction { LEFT, RIGHT, UP, DOWN }

    fun interface Listener {
        fun onSwipe(direction: Direction)
    }

    private var startX = 0f
    private var startY = 0f
    private var tracking = false

    fun onTouchEvent(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                tracking = !ownsDrag(root(), startX.toInt(), startY.toInt())
                if (tracking) onStart?.run()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> tracking = false
            MotionEvent.ACTION_UP -> {
                if (!tracking) return
                tracking = false
                if (event.eventTime - event.downTime > MAX_DURATION_MS) return
                val minimum = MIN_DISTANCE_DP * root().resources.displayMetrics.density
                directionOf(event.rawX - startX, event.rawY - startY, minimum)?.let { listener.onSwipe(it) }
            }
        }
    }

    /** Whether the view under the finger needs the drag for itself. */
    @OptIn(markerClass = [UnstableApi::class])
    private fun ownsDrag(view: View, x: Int, y: Int): Boolean {
        val bounds = Rect()
        if (!view.isShown || !view.getGlobalVisibleRect(bounds) || !bounds.contains(x, y)) {
            return false
        }
        if (view is DefaultTimeBar) return true
        if (view is SubsamplingScaleImageView) {
            return view.isReady && view.scale > view.minScale * ZOOMED
        }
        if (view is ZoomableGifImageView) return view.zoom > ZOOMED
        return view is ViewGroup && (0 until view.childCount).any { ownsDrag(view.getChildAt(it), x, y) }
    }

    companion object {
        private const val MIN_DISTANCE_DP = 80
        private const val MAX_DURATION_MS = 800
        private const val ZOOMED = 1.05f

        /** The direction of a drag, or null for one too short or too diagonal to mean anything. */
        @JvmStatic
        fun directionOf(dx: Float, dy: Float, minimum: Float): Direction? = when {
            abs(dx) >= minimum && abs(dx) >= 2 * abs(dy) ->
                if (dx > 0) Direction.RIGHT else Direction.LEFT
            abs(dy) >= minimum && abs(dy) >= 2 * abs(dx) ->
                if (dy > 0) Direction.DOWN else Direction.UP
            else -> null
        }
    }
}
