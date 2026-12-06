package ml.docilealligator.infinityforreddit.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.common.util.concurrent.SettableFuture
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Gets Reddit's website token the way a browser does: by opening reddit.com, in a WebView nobody
 * sees, and reading the `token_v2` cookie the site sets. A WebView rather than a plain request
 * because reddit.com answers those with a script the page has to run before it sets any cookie.
 *
 * The WebView runs in a profile of its own, [profileName], with its own cookies:
 * - [VISITOR_PROFILE] never signs in, so the token is a logged-out visitor's.
 * - One of an account's [accountProfiles] holds its reddit.com sign-in, made in
 *   [RedditWebSignInActivity], so the token is that account's ([keepsSession]). Which one is asked
 *   for each fetch: a new sign-in moves it to the other.
 *
 * The app's other WebViews share the default profile, where the WebView login leaves whichever
 * account signed in last (LoginActivity clears cookies before a login, not after it), so neither kind
 * is taken from there. Profiles need a WebView with [WebViewFeature.MULTI_PROFILE]; without one this
 * source refuses rather than fall back to the shared cookies.
 *
 * Profiles keep their cookies on disk, so a token fetched in one launch serves the next until it
 * lapses, and the page is only opened again once a day or so.
 *
 * [RedditWebSignInActivity]: ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity
 */
class WebViewRedditWebTokenSource(
    context: Context,
    private val profileName: () -> String,
    private val keepsSession: Boolean,
) : RedditWebTokenSource {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    // Main thread only, from here down.
    private var webView: WebView? = null
    private var pending: SettableFuture<String>? = null
    /** The cookies of the profile [pending]'s page runs in, read for its token. */
    private var pendingCookies: CookieManager? = null
    private val poll = object : Runnable {
        override fun run() {
            // The cookie can land without another page finishing: the token is set by a response
            // the page fetches on its own, not always by the page itself.
            deliverIfReady()
            if (pending != null) {
                mainHandler.postDelayed(this, POLL_INTERVAL_MILLIS)
            }
        }
    }

    override fun fetch(): String {
        check(Looper.myLooper() != Looper.getMainLooper()) { "fetch() blocks; call it off the main thread" }
        val result = SettableFuture.create<String>()
        mainHandler.post { start(result) }
        try {
            return result.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            throw RedditWebTokenException("reddit.com did not hand out a token in time", e)
        } catch (e: ExecutionException) {
            val cause = e.cause
            throw cause as? IOException ?: RedditWebTokenException("Could not load reddit.com", cause)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw RedditWebTokenException("Interrupted while waiting for reddit.com", e)
        } finally {
            // A fetch that timed out leaves its page loading, and nothing else would ever stop it.
            mainHandler.post {
                if (pending === result) {
                    tearDown()
                }
            }
        }
    }

    override fun discard() {
        // Posted, so it lands before the main-thread half of any fetch() that follows it.
        mainHandler.post {
            val cookies = profileOrNull(profileName())?.cookieManager ?: return@post
            if (keepsSession) {
                // Only the token: the sign-in next to it is what the page mints the next one from.
                cookies.setCookie(COOKIE_URL, EXPIRED_TOKEN_COOKIE)
                cookies.flush()
            } else {
                cookies.removeAllCookies(null)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled") // reddit.com sets no cookie until its script has run.
    private fun start(result: SettableFuture<String>) {
        // Read once: the page, and the cookies its token is read from, are this profile's even if a
        // new sign-in moves the account to its other profile meanwhile.
        val name = profileName()
        val profile = profileOrNull(name)
        if (profile == null) {
            result.setException(RedditWebTokenException(UNSUPPORTED_MESSAGE))
            return
        }
        val cookieHeader = profile.cookieManager.getCookie(COOKIE_URL)
        if (keepsSession && cookieFromHeader(cookieHeader, SESSION_COOKIE) == null) {
            // Nothing to mint an account's token from; the page would only hand out a visitor's.
            result.setException(RedditWebSignInRequiredException("Not signed in to reddit.com"))
            return
        }
        val stored = tokenFromCookieHeader(cookieHeader)
        if (stored != null) {
            result.set(stored)
            return
        }

        // One page at a time: a fetch that timed out can still be loading.
        tearDown()
        val view = try {
            WebView(appContext)
        } catch (e: RuntimeException) {
            // No WebView installed, or one that is being updated.
            result.setException(RedditWebTokenException("Could not start a WebView", e))
            return
        }
        try {
            // Before anything else touches the view: a WebView cannot change profile once it is used.
            WebViewCompat.setProfile(view, name)
        } catch (e: RuntimeException) {
            view.destroy()
            result.setException(RedditWebTokenException("Could not give the WebView its own profile", e))
            return
        }
        view.settings.javaScriptEnabled = true
        // Only the cookies matter, so skip the images, which are most of what the page weighs.
        view.settings.loadsImagesAutomatically = false
        view.settings.blockNetworkImage = true
        view.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                deliverIfReady()
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse,
            ) {
                if (view !== webView || !request.isForMainFrame) {
                    return
                }
                // The page itself was turned away, and no token comes on that. Say why now rather
                // than after the whole timeout; fetch() tears the page down once it has the answer.
                pageRefusal(errorResponse.statusCode, keepsSession)?.let { pending?.setException(it) }
            }

            // Left to the default, a renderer that crashes or is killed for memory takes the whole
            // app down with it -- for a page the user cannot even see. Give up on this fetch
            // instead; the feed shows a retry.
            @RequiresApi(Build.VERSION_CODES.O)
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (view === webView) {
                    pending?.setException(RedditWebTokenException("reddit.com's page stopped running"))
                    tearDown()
                } else {
                    // A view this source already let go of; it only needs destroying.
                    view.destroy()
                }
                return true
            }
        }
        pending = result
        pendingCookies = profile.cookieManager
        webView = view
        view.loadUrl(HOME_URL)
        mainHandler.postDelayed(poll, POLL_INTERVAL_MILLIS)
    }

    private fun deliverIfReady() {
        val result = pending ?: return
        val cookies = pendingCookies ?: return
        val token = tokenFromCookieHeader(cookies.getCookie(COOKIE_URL)) ?: return
        // Profiles write their cookies to disk only every so often. Write this one now, so the next
        // launch finds it instead of opening the page again.
        cookies.flush()
        result.set(token)
        tearDown()
    }

    private fun tearDown() {
        mainHandler.removeCallbacks(poll)
        pending = null
        pendingCookies = null
        webView?.let {
            it.stopLoading()
            it.destroy()
        }
        webView = null
    }

    private fun profileOrNull(name: String): Profile? {
        if (!isSupported()) {
            return null
        }
        return try {
            ProfileStore.getInstance().getOrCreateProfile(name)
        } catch (e: RuntimeException) {
            null
        }
    }

    companion object {
        /** The profile of the logged-out visitor's token, which the anonymous account uses. */
        const val VISITOR_PROFILE = "reddit_web_token"
        private const val ACCOUNT_PROFILE_PREFIX = "reddit_web_session_"
        // Not "reddit_web_session_" plus anything, which another account's name could complete.
        private const val SPARE_ACCOUNT_PROFILE_PREFIX = "reddit_web_session2_"
        private const val HOME_URL = "https://www.reddit.com/"
        const val COOKIE_URL = "https://www.reddit.com"
        private const val TOKEN_COOKIE = "token_v2"
        private const val SESSION_COOKIE = "reddit_session"
        private const val EXPIRED_TOKEN_COOKIE =
            "$TOKEN_COOKIE=; Domain=.reddit.com; Path=/; Max-Age=0; Secure; HttpOnly"
        private const val TIMEOUT_MILLIS = 30_000L
        private const val POLL_INTERVAL_MILLIS = 500L
        private const val HTTP_FORBIDDEN = 403
        private const val UNSUPPORTED_MESSAGE = "This WebView cannot keep reddit.com's cookies apart"

        /**
         * Whether this device's WebView can give the token its own cookies, which choosing a country
         * needs. Call it on the main thread.
         */
        @JvmStatic
        fun isSupported(): Boolean = try {
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        } catch (e: RuntimeException) {
            // No WebView installed at all.
            false
        }

        /**
         * The two profiles that take turns holding [accountName]'s reddit.com sign-in. A new sign-in
         * is made in the one not holding the current sign-in, which is left alone until the new one
         * has been made (see [WebLogin]). The first is where a sign-in starts out.
         */
        @JvmStatic
        fun accountProfiles(accountName: String): List<String> {
            val name = accountName.lowercase(Locale.ROOT)
            return listOf(ACCOUNT_PROFILE_PREFIX + name, SPARE_ACCOUNT_PROFILE_PREFIX + name)
        }

        /**
         * Deletes the sign-in, and everything else, held in profile [name]. Call it on the main
         * thread.
         */
        @JvmStatic
        fun clearProfile(name: String) {
            if (!isSupported()) {
                return
            }
            try {
                val cookies = ProfileStore.getInstance().getProfile(name)?.cookieManager ?: return
                cookies.removeAllCookies(null)
                cookies.flush()
            } catch (e: RuntimeException) {
                // No WebView to ask; there is nothing on disk to clear either.
            }
        }

        /** Whether [cookies] hold a reddit.com sign-in. Call it on the main thread. */
        @JvmStatic
        fun hasSession(cookies: CookieManager): Boolean =
            cookieFromHeader(cookies.getCookie(COOKIE_URL), SESSION_COOKIE) != null

        /**
         * Signs [accountName] out of reddit.com for continuum, for an account being removed. Safe from
         * any thread; the work is posted to the main one.
         */
        @JvmStatic
        fun forgetAccount(accountName: String) {
            Handler(Looper.getMainLooper()).post {
                if (!isSupported()) {
                    return@post
                }
                for (name in accountProfiles(accountName)) {
                    clearProfile(name)
                    try {
                        ProfileStore.getInstance().deleteProfile(name)
                    } catch (e: RuntimeException) {
                        // A WebView still on the profile keeps it from being deleted. Its cookies are
                        // gone, which is what signs the account out.
                    }
                }
            }
        }

        /**
         * What reddit.com answering the page itself with [statusCode] says about the fetch, or null
         * when it says nothing yet and the fetch waits on.
         *
         * reddit.com answers a sign-in it no longer accepts (signed out elsewhere, ended by a password
         * change) with a 403 "Blocked … Try logging in" page in place of its home page, and sets no
         * token on it. An account's fetch therefore ends there, asking for a new sign-in. A visitor's
         * does not: no 403 has been seen on a visitor's page, so nothing says it is final.
         */
        @JvmStatic
        internal fun pageRefusal(statusCode: Int, keepsSession: Boolean): RedditWebTokenException? =
            if (keepsSession && statusCode == HTTP_FORBIDDEN) {
                RedditWebSignInRequiredException("reddit.com turned the account's sign-in away (HTTP 403)")
            } else {
                null
            }

        /** The `token_v2` value in a `name=value; name=value` cookie string, or null. */
        @JvmStatic
        internal fun tokenFromCookieHeader(header: String?): String? = cookieFromHeader(header, TOKEN_COOKIE)

        /** The value of cookie [name] in a `name=value; name=value` cookie string, or null. */
        @JvmStatic
        internal fun cookieFromHeader(header: String?, name: String): String? {
            val prefix = "$name="
            return header?.splitToSequence(';')
                ?.map { it.trim() }
                ?.firstOrNull { it.startsWith(prefix) }
                ?.substring(prefix.length)
                ?.takeIf { it.isNotEmpty() }
        }
    }
}
