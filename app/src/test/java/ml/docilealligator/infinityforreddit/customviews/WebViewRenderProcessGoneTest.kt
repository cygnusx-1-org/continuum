package ml.docilealligator.infinityforreddit.customviews

import android.app.Activity
import android.webkit.WebView
import android.widget.FrameLayout
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.TestInfinity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * A screen whose WebView renderer died. Android kills the whole app unless the client handles it,
 * and the WebView cannot be used again, so the screen gives it up and closes instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class)
class WebViewRenderProcessGoneTest {

    @Test
    fun `the dead WebView is taken out and destroyed, and the screen closes with a word`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val container = FrameLayout(activity)
        activity.setContentView(container)
        val webView = WebView(activity)
        container.addView(webView)

        WebViewRenderProcessGone.closeScreen(activity, webView)

        assertNull(webView.parent)
        assertTrue(shadowOf(webView).wasDestroyCalled())
        assertTrue(activity.isFinishing)
        assertEquals(activity.getString(R.string.webview_render_process_gone), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `a screen already closing is not told twice`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val webView = WebView(activity)
        activity.finish()

        WebViewRenderProcessGone.closeScreen(activity, webView)

        assertTrue(shadowOf(webView).wasDestroyCalled())
        assertNull(ShadowToast.getLatestToast())
    }
}
