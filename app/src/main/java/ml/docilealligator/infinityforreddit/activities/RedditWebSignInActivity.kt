package ml.docilealligator.infinityforreddit.activities

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.RedditLoginPage
import ml.docilealligator.infinityforreddit.customviews.WebViewRenderProcessGone
import ml.docilealligator.infinityforreddit.databinding.ActivityRedditWebSignInBinding
import ml.docilealligator.infinityforreddit.events.RedditWebSignInEvent
import ml.docilealligator.infinityforreddit.network.RedditWebTokens
import ml.docilealligator.infinityforreddit.network.WebLogin
import ml.docilealligator.infinityforreddit.network.WebViewRedditWebTokenSource
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus

/**
 * Signs an account in to reddit.com itself, for the one thing continuum needs that for: r/popular
 * narrowed to a country (issue #510). Reddit applies the country only to its own website's token, so
 * the account's OAuth sign-in cannot fetch it, and a logged-out visitor's token fetches it without
 * the account's votes and saves. This sign-in lands in a WebView profile of the account's own, apart
 * from the app's other WebViews, and only the Popular listing is ever fetched with it.
 *
 * It is made in the account's spare profile ([WebLogin.spareProfile]), not the one holding its
 * current sign-in, which stays as it was until this one has been made: backing out of this screen
 * changes nothing.
 *
 * Opened from the drawer's "Web login", and from a Popular feed that stopped for want of this
 * sign-in. The screen closes itself once reddit.com has set its sign-in cookie, and tells the feeds
 * ([RedditWebSignInEvent]). Whether that sign-in is the account's is checked when it is first used,
 * against the account Reddit names.
 */
class RedditWebSignInActivity : BaseActivity() {

    @Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @Inject
    lateinit var mCustomThemeWrapper: CustomThemeWrapper

    @Inject
    lateinit var redditWebTokens: RedditWebTokens

    private lateinit var binding: ActivityRedditWebSignInBinding
    private lateinit var signInAccountName: String
    private lateinit var signInProfileName: String
    private val handler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var profile: Profile? = null

    private val poll = object : Runnable {
        override fun run() {
            // reddit.com signs in with a request of its own, not always with a page load, so the
            // cookie is looked for on a timer as well as after each page.
            finishIfSignedIn()
            if (!isFinishing) {
                handler.postDelayed(this, POLL_INTERVAL_MILLIS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)

        setImmersiveModeNotApplicableBelowAndroid16()

        super.onCreate(savedInstanceState)

        binding = ActivityRedditWebSignInBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyCustomTheme()

        setUpInsets()

        setSupportActionBar(binding.toolbarRedditWebSignInActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setTitle(R.string.web_login)

        val accountName = intent.getStringExtra(EXTRA_ACCOUNT_NAME)
        if (accountName.isNullOrEmpty()) {
            finish()
            return
        }
        signInAccountName = accountName
        binding.infoTextViewRedditWebSignInActivity.text =
            getString(R.string.reddit_web_sign_in_explanation, accountName)

        if (!WebViewRedditWebTokenSource.isSupported()) {
            Toast.makeText(this, R.string.popular_country_unsupported, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        signInProfileName = WebLogin.spareProfile(this, accountName)
        startSignIn(signInProfileName)
    }

    @SuppressLint("SetJavaScriptEnabled") // reddit.com's sign-in page is a script.
    private fun startSignIn(profileName: String) {
        val signInProfile: Profile
        val view: WebView
        try {
            signInProfile = ProfileStore.getInstance().getOrCreateProfile(profileName)
            view = WebView(this)
        } catch (e: RuntimeException) {
            // No WebView installed, or one that is being updated.
            Toast.makeText(this, R.string.no_system_webview_error, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        try {
            // Before anything else touches the view: a WebView cannot change profile once it is used.
            WebViewCompat.setProfile(view, profileName)
        } catch (e: RuntimeException) {
            view.destroy()
            Toast.makeText(this, R.string.popular_country_unsupported, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        profile = signInProfile
        webView = view
        binding.webViewContainerRedditWebSignInActivity.addView(
            view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        view.settings.javaScriptEnabled = true
        view.settings.userAgentString = RedditLoginPage.chromeUserAgent(view.settings)
        RedditLoginPage.hideConsentBanner(view)
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // Web pages stay in the WebView. Anything else (the Reddit app's own links, intent:
                // URLs) would leave the sign-in, so it is not followed.
                val scheme = request.url.scheme
                return scheme != "https" && scheme != "http"
            }

            override fun onPageFinished(view: WebView, url: String?) {
                finishIfSignedIn()
            }

            @RequiresApi(Build.VERSION_CODES.O)
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (view === webView) {
                    webView = null
                }
                WebViewRenderProcessGone.closeScreen(this@RedditWebSignInActivity, view)
                return true
            }
        }

        // Start from nothing, so the sign-in this screen ends on is the one made here, not one
        // left in the spare profile from before: another account's, or one reddit.com has since
        // let lapse. The account's current sign-in is in its other profile, untouched.
        signInProfile.cookieManager.removeAllCookies {
            if (!isFinishing && webView === view) {
                view.loadUrl(SIGN_IN_URL)
                handler.postDelayed(poll, POLL_INTERVAL_MILLIS)
            }
        }
    }

    private fun finishIfSignedIn() {
        val cookies = profile?.cookieManager ?: return
        if (isFinishing || !WebViewRedditWebTokenSource.hasSession(cookies)) {
            return
        }
        // Profiles write their cookies to disk only every so often. Write the sign-in now, so it
        // is there for the hidden WebView that mints the account's token from it.
        cookies.flush()
        val replaced = WebLogin.activeProfile(this, signInAccountName)
        WebLogin.signedIn(this, signInAccountName, signInProfileName)
        // A token from the sign-in this one replaced must not outlive it, and nor must that sign-in.
        redditWebTokens.forAccount(signInAccountName).forget()
        if (replaced != signInProfileName) {
            WebViewRedditWebTokenSource.clearProfile(replaced)
        }
        EventBus.getDefault().post(RedditWebSignInEvent(signInAccountName))
        finish()
    }

    private fun setUpInsets() {
        if (!isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            return
        }
        if (isChangeStatusBarIconColor()) {
            addOnOffsetChangedListener(binding.appbarLayoutRedditWebSignInActivity)
        }
        // As LoginActivity does, so the two sign-in screens sit the same way under the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val allInsets = Utils.getInsets(insets, true, isForcedImmersiveInterface())
            setMargins(
                binding.toolbarRedditWebSignInActivity,
                allInsets.left, allInsets.top, allInsets.right, IGNORE_MARGIN
            )
            binding.linearLayoutRedditWebSignInActivity.setPadding(
                allInsets.left, 0, allInsets.right, allInsets.bottom
            )
            WindowInsetsCompat.CONSUMED
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        webView?.let {
            binding.webViewContainerRedditWebSignInActivity.removeView(it)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return false
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences

    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences

    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper

    override fun applyCustomTheme() {
        // LoginActivity's, for the parts the two screens share.
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutRedditWebSignInActivity, null, binding.toolbarRedditWebSignInActivity
        )
        binding.infoTextViewRedditWebSignInActivity.setTextColor(mCustomThemeWrapper.primaryTextColor)
        val infoDrawable = Utils.getTintedDrawable(
            this, R.drawable.ic_info_preference_day_night_24dp, mCustomThemeWrapper.primaryIconColor
        )
        binding.infoTextViewRedditWebSignInActivity.setCompoundDrawablesWithIntrinsicBounds(infoDrawable, null, null, null)
        typeface?.let { binding.infoTextViewRedditWebSignInActivity.typeface = it }
    }

    companion object {
        private const val EXTRA_ACCOUNT_NAME = "EAN"

        private const val SIGN_IN_URL = "https://www.reddit.com/login/?dest=https%3A%2F%2Fwww.reddit.com%2F"
        private const val POLL_INTERVAL_MILLIS = 500L

        /** Signs [accountName] in to reddit.com. */
        @JvmStatic
        fun intent(context: Context, accountName: String): Intent =
            Intent(context, RedditWebSignInActivity::class.java)
                .putExtra(EXTRA_ACCOUNT_NAME, accountName)
    }
}
