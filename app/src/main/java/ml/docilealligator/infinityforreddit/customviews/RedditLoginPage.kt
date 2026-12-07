package ml.docilealligator.infinityforreddit.customviews

import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** What a WebView needs for reddit.com's sign-in page to work in it, shared by the screens that show one. */
object RedditLoginPage {

    /**
     * Hides Reddit's cookie consent wrapper before any page script runs. It can appear behind the
     * login form and steal focus from inputs. Injected at document-start, so the CSS rule and
     * MutationObserver land before Reddit's own scripts mount the element.
     */
    @JvmStatic
    fun hideConsentBanner(webView: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            return
        }
        WebViewCompat.addDocumentStartJavaScript(webView, HIDE_CONSENT_SCRIPT, setOf("https://*.reddit.com"))
    }

    /**
     * The WebView's own User-Agent with the parts that mark it as a WebView taken out, so the page
     * treats it as Chrome.
     */
    @JvmStatic
    fun chromeUserAgent(settings: WebSettings): String =
        settings.userAgentString
            .replace("; wv)", ")")
            .replace("Version/4.0 ", "")

    private const val HIDE_CONSENT_SCRIPT = "(function(){" +
        "var ID='data-protection-consent-wrapper';" +
        "var addStyle=function(){" +
        "if(document.getElementById('_dpcStyle'))return;" +
        "var s=document.createElement('style');" +
        "s.id='_dpcStyle';" +
        "s.textContent='#'+ID+'{display:none!important}';" +
        "(document.head||document.documentElement||document)" +
        ".appendChild(s);" +
        "};" +
        "var kill=function(){" +
        "var el=document.getElementById(ID);" +
        "if(el)el.remove();" +
        "};" +
        "addStyle();kill();" +
        "new MutationObserver(function(){addStyle();kill();})" +
        ".observe(document.documentElement||document," +
        "{childList:true,subtree:true});" +
        "})()"
}
