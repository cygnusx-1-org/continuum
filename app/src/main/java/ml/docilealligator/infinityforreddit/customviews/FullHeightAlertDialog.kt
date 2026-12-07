package ml.docilealligator.infinityforreddit.customviews

import android.app.Dialog
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Shows a [MaterialAlertDialogBuilder] dialog in a window that spans the full height available to
 * it, with the card drawn on exactly the pixels a normal wrap-content dialog puts it on.
 *
 * This is for dialogs holding selectable text. Up to Android 15 the text selection toolbar
 * (`LocalFloatingToolbarPopup.refreshCoordinatesAndOverflowDirection`, `FloatingToolbar` before
 * that) converts its position into the dialog window's coordinates and clamps it to 0. The popup is
 * sized for its overflow menu and anchored by its bottom edge, so whenever the selection sits less
 * than a popup-height below the window's top (a one-line text, or the first lines of a longer one)
 * the clamp drags the toolbar down over the selection and its handles. Android 16 (the API 36.1
 * sources) lets the popup go above the window. A window whose top is the top of the usable screen
 * never needs to, on any version.
 *
 * Falls back to a plain [AlertDialog.show] if the dialog is not built the way this expects.
 */
object FullHeightAlertDialog {

    @JvmStatic
    fun show(builder: MaterialAlertDialogBuilder): AlertDialog {
        val dialog = builder.create()
        val card = builder.background
        val window = dialog.window
        if (card != null && window != null) {
            // Installs the AlertController layout now, so the window is rearranged before show()
            // lays out its first frame.
            dialog.create()
            stretchWindow(dialog, window, card)
        }
        dialog.show()
        return dialog
    }

    private fun stretchWindow(dialog: Dialog, window: Window, card: Drawable) {
        val decor = window.decorView as? ViewGroup ?: return
        // MaterialAlertDialogBuilder made the card the window background, inset by these insets.
        val windowBackground = decor.background ?: return
        val insets = Rect()
        windowBackground.getPadding(insets)
        val content = decor.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (content.childCount != 1) return
        val panel = content.getChildAt(0)
        val params = panel.layoutParams as? FrameLayout.LayoutParams ?: return

        // The content area becomes the full height minus the vertical insets. Centring the panel in
        // it gives top = insets.top + (height - insets.top - insets.bottom - panel) / 2, the same
        // integer the centred wrap-content window produced, and the same height limit.
        params.gravity = Gravity.CENTER_VERTICAL
        panel.layoutParams = params

        val background = CardBackground(card, insets)
        window.setBackgroundDrawable(background)
        window.setLayout(window.attributes.width, ViewGroup.LayoutParams.MATCH_PARENT)

        val panelBounds = Rect()
        decor.viewTreeObserver.addOnGlobalLayoutListener {
            panelBounds.set(0, 0, panel.width, panel.height)
            decor.offsetDescendantRectToMyCoords(panel, panelBounds)
            if (background.setCardBounds(panelBounds)) {
                // The window's shadow follows the outline, which is the card's.
                decor.invalidateOutline()
            }
        }
        // Replaces MaterialAlertDialogBuilder's listener, which counts everything inside the insets
        // as the card and would no longer cancel on a tap above or below it.
        decor.setOnTouchListener(CancelOutsideCardListener(dialog, background.cardBounds))
    }
}

/**
 * The window background: [card] drawn over the panel's bounds instead of over the window minus
 * fixed insets. It still reports the insets as padding, so the window's width and the content's
 * height limit come out as they did.
 */
private class CardBackground(private val card: Drawable, private val insets: Rect) :
    Drawable(), Drawable.Callback {

    /** In window coordinates; empty until the first layout. */
    val cardBounds = Rect()

    init {
        card.callback = this
    }

    /** Returns whether the bounds changed. */
    fun setCardBounds(bounds: Rect): Boolean {
        if (bounds == cardBounds) return false
        cardBounds.set(bounds)
        card.bounds = bounds
        invalidateSelf()
        return true
    }

    override fun draw(canvas: Canvas) {
        if (!cardBounds.isEmpty) card.draw(canvas)
    }

    override fun getPadding(padding: Rect): Boolean {
        padding.set(insets)
        return insets.left != 0 || insets.top != 0 || insets.right != 0 || insets.bottom != 0
    }

    override fun getOutline(outline: Outline) {
        if (cardBounds.isEmpty) outline.setEmpty() else card.getOutline(outline)
    }

    override fun isStateful(): Boolean = card.isStateful

    override fun onStateChange(state: IntArray): Boolean = card.setState(state)

    override fun setAlpha(alpha: Int) {
        card.alpha = alpha
    }

    override fun getAlpha(): Int = card.alpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        card.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun invalidateDrawable(who: Drawable) = invalidateSelf()

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) =
        scheduleSelf(what, `when`)

    override fun unscheduleDrawable(who: Drawable, what: Runnable) = unscheduleSelf(what)
}

/**
 * Cancels the dialog on a tap outside [card] the way a tap outside a wrap-content dialog's window
 * does, mirroring MaterialAlertDialogBuilder's own inset listener.
 */
private class CancelOutsideCardListener(private val dialog: Dialog, private val card: Rect) :
    View.OnTouchListener {

    private val prePieSlop = ViewConfiguration.get(dialog.context).scaledWindowTouchSlop

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        if (x >= card.left && x < card.right && y >= card.top && y < card.bottom) return false
        val outsideEvent = MotionEvent.obtain(event)
        if (event.action == MotionEvent.ACTION_UP) {
            outsideEvent.action = MotionEvent.ACTION_OUTSIDE
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            // Before P, Window.shouldCloseOnTouch only closes on an ACTION_DOWN outside the window.
            outsideEvent.action = MotionEvent.ACTION_DOWN
            outsideEvent.setLocation(-prePieSlop - 1f, -prePieSlop - 1f)
        }
        view.performClick()
        val handled = dialog.onTouchEvent(outsideEvent)
        outsideEvent.recycle()
        return handled
    }
}
