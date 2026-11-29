package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.min
import ml.docilealligator.infinityforreddit.R

/**
 * A frame that sizes its single child to a square, bounded by [maxHeight].
 *
 * This exists for the video autoplay previews, which sit in an
 * `androidx.media3.ui.AspectRatioFrameLayout`. That class is `final`, so its height cannot be
 * capped from a subclass the way [AspectRatioGifImageView] caps an image preview. Wrapping it puts
 * the decision in a parent that knows its own width at measure time.
 *
 * When [squarePreview] is on, the child is measured to exactly `min(width, maxHeight)` and the
 * inner view is expected to have had its aspect ratio cleared (`setAspectRatio(0)`), which makes it
 * honour that measurement instead of imposing a shape of its own. When it is off, this is an
 * ordinary [FrameLayout] and the inner view sizes itself from the video's real aspect ratio, except
 * on a tablet: there a tall video at full width would run off the screen, so one taller than
 * [TABLET_MAX_SCREEN_FRACTION] of it is narrowed until it fits. The child centres itself with
 * `layout_gravity`.
 *
 * It also reports double taps ([onDoubleTap]), being the one parent that sees a video's touches
 * before the player and its controls do.
 */
class MaxHeightSquareFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** Height ceiling in pixels, or `0` to let the square run to the full width. */
    var maxHeight: Int = 0
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    /** Whether the child is a square "Fixed Height in Card" preview rather than a real video shape. */
    var squarePreview: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    /** Run when the video is double tapped. The second tap does not reach the controls. */
    var onDoubleTap: Runnable? = null

    private var secondTap = false
    private var secondTapX = 0f
    private var secondTapY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val doubleTapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                secondTap = true
                secondTapX = e.x
                secondTapY = e.y
                return true
            }
        },
    )

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val listener = onDoubleTap ?: return super.dispatchTouchEvent(ev)
        val wasSecondTap = secondTap
        doubleTapDetector.onTouchEvent(ev)
        if (!secondTap) {
            return super.dispatchTouchEvent(ev)
        }
        // From the second finger-down on, the gesture is this frame's.
        if (wasSecondTap) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_UP -> {
                    secondTap = false
                    if (abs(ev.x - secondTapX) <= touchSlop && abs(ev.y - secondTapY) <= touchSlop) {
                        listener.run()
                    }
                }
                MotionEvent.ACTION_CANCEL -> secondTap = false
            }
        }
        return true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // getChildAt returns null for an out-of-range index, so this covers the empty case.
        val child = getChildAt(0)
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (!squarePreview || child == null || width <= 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            if (child != null && width > 0 && resources.getBoolean(R.bool.isTablet)) {
                narrowTallChild(child, width, heightMeasureSpec)
            }
            return
        }

        val cap = maxHeight
        val height = if (cap > 0) min(width, cap) else width
        child.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        setMeasuredDimension(width, height)
    }

    private fun narrowTallChild(child: View, width: Int, heightMeasureSpec: Int) {
        val cap = (resources.displayMetrics.heightPixels * TABLET_MAX_SCREEN_FRACTION).toInt()
        val height = child.measuredHeight
        if (cap <= 0 || height <= cap) {
            return
        }
        child.measure(
            MeasureSpec.makeMeasureSpec((width.toLong() * cap / height).toInt(), MeasureSpec.EXACTLY),
            getChildMeasureSpec(heightMeasureSpec, 0, child.layoutParams.height),
        )
        setMeasuredDimension(width, child.measuredHeight)
    }

    private companion object {
        const val TABLET_MAX_SCREEN_FRACTION = 0.7f
    }
}
