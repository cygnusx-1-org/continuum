package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Toast
import ml.docilealligator.infinityforreddit.R

/**
 * What a screen built around one WebView does when that WebView's renderer crashes or is killed for
 * memory. Unless `WebViewClient.onRenderProcessGone` says it handled that, Android kills the whole
 * app; but the WebView cannot be used again either. So the dead view is taken out and destroyed, as
 * the platform asks, and the screen closes with a word to the user. Its client returns true after
 * calling this.
 */
object WebViewRenderProcessGone {

    @JvmStatic
    fun closeScreen(activity: Activity, deadView: WebView) {
        (deadView.parent as? ViewGroup)?.removeView(deadView)
        deadView.destroy()
        if (!activity.isFinishing) {
            Toast.makeText(activity, R.string.webview_render_process_gone, Toast.LENGTH_SHORT).show()
            activity.finish()
        }
    }
}
