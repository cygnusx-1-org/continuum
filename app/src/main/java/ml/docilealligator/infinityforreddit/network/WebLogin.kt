package ml.docilealligator.infinityforreddit.network

import android.content.Context
import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

/**
 * An account's Web login: its own sign-in on reddit.com, kept in a WebView profile of its own, which
 * Popular by country needs when logged in (issue #510). The drawer offers "Web login" to an account
 * without one and "Web log out" to one with it.
 *
 * Whether an account has one is recorded here, so the drawer can tell without starting a WebView to
 * look at the cookies. It is recorded when the sign-in is made, and dropped when it is logged out,
 * when the account is removed, and when reddit.com stops honouring it.
 *
 * Also recorded is which of the account's two profiles
 * ([WebViewRedditWebTokenSource.accountProfiles]) holds the sign-in. A new sign-in is made in the
 * other one, so backing out of it, or failing it, leaves the current sign-in as it was.
 */
object WebLogin {

    private const val LOGGED_IN_BASE = "web_login"
    private const val PROFILE_BASE = "web_login_profile"

    /** Where the record is kept: app state, not a setting. */
    @JvmStatic
    fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)

    /** The key in [preferences] that says whether [accountName] has a Web login. */
    @JvmStatic
    fun key(accountName: String): String = AccountScope.key(accountName, LOGGED_IN_BASE)

    @JvmStatic
    fun setLoggedIn(context: Context, accountName: String, loggedIn: Boolean) {
        val editor = preferences(context).edit()
        if (loggedIn) {
            editor.putBoolean(key(accountName), true)
        } else {
            editor.remove(key(accountName))
        }
        editor.apply()
    }

    /** The profile holding [accountName]'s sign-in, if it has one: where its token is minted. */
    @JvmStatic
    fun activeProfile(context: Context, accountName: String): String {
        val profiles = WebViewRedditWebTokenSource.accountProfiles(accountName)
        val recorded = preferences(context).getString(AccountScope.key(accountName, PROFILE_BASE), null)
        return profiles.firstOrNull { it == recorded } ?: profiles[0]
    }

    /** The profile a new sign-in for [accountName] is made in: the one not holding its sign-in. */
    @JvmStatic
    fun spareProfile(context: Context, accountName: String): String {
        val active = activeProfile(context, accountName)
        return WebViewRedditWebTokenSource.accountProfiles(accountName).first { it != active }
    }

    /** [accountName] has signed in to reddit.com in [profile], which now holds its sign-in. */
    @JvmStatic
    fun signedIn(context: Context, accountName: String, profile: String) {
        preferences(context).edit()
            .putBoolean(key(accountName), true)
            .putString(AccountScope.key(accountName, PROFILE_BASE), profile)
            .apply()
    }

    /**
     * Logs [accountName] out of reddit.com: its sign-in is deleted and [tokens] forgets the token
     * made from it, so a country on Popular asks for a new Web login. Call it on the main thread.
     */
    @JvmStatic
    fun logOut(context: Context, tokens: RedditWebTokens, accountName: String) {
        setLoggedIn(context, accountName, false)
        // Posted to the main thread, so it lands before any fetch that follows could look at the
        // cookies (its start is posted there too).
        WebViewRedditWebTokenSource.forgetAccount(accountName)
        tokens.forAccount(accountName).forget()
    }
}
