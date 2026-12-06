package ml.docilealligator.infinityforreddit.network

import android.content.Context
import com.google.gson.JsonParser
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import okio.ByteString.Companion.decodeBase64
import retrofit2.Retrofit
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * What continuum reads from a token reddit.com hands its own website (the `token_v2` cookie, a
 * JWT): whether it was issued to someone signed in, and when it stops working.
 *
 * Reddit narrows r/popular to a country (`geo_filter`) only for this token. Every token issued to a
 * third-party app, logged in or not, gets the worldwide list whatever country is asked for, which is
 * why continuum fetches the country-filtered Popular feed with this one (issue #510).
 *
 * A logged-out visitor's token has `sub` "loid" and names no account. A signed-in one has `sub`
 * "user" and the account (`t2_…`) in `aid`. Neither puts the account in `sub`.
 */
data class RedditWebTokenClaims(
    val subject: String,
    val accountId: String?,
    val expiresAtMillis: Long,
) {

    /** Whether the token was issued to an account signed in to reddit.com. */
    val isSignedIn: Boolean
        get() = subject == SIGNED_IN_SUBJECT || accountId != null

    companion object {
        private const val SIGNED_IN_SUBJECT = "user"

        /** The claims of [token], or null when it is not a JWT that carries `sub` and `exp`. */
        @JvmStatic
        fun parse(token: String): RedditWebTokenClaims? {
            val parts = token.split('.')
            if (parts.size != 3) {
                return null
            }
            // okio reads both Base64 alphabets and does without padding, which is how JWTs come.
            val payload = parts[1].decodeBase64()?.utf8() ?: return null
            return try {
                val json = JsonParser.parseString(payload).asJsonObject
                val subject = json.get("sub")?.takeIf { it.isJsonPrimitive }?.asString
                val accountId = json.get("aid")?.takeIf { it.isJsonPrimitive }?.asString
                val expiresAtSeconds = json.get("exp")?.takeIf { it.isJsonPrimitive }?.asLong
                if (subject.isNullOrEmpty() || expiresAtSeconds == null) {
                    null
                } else {
                    RedditWebTokenClaims(subject, accountId?.ifEmpty { null }, expiresAtSeconds * 1000)
                }
            } catch (e: RuntimeException) {
                // Malformed JSON, or a claim of the wrong type.
                null
            }
        }
    }
}

/**
 * Reddit's website token could not be had. An [IOException], so a feed that needed it shows a load
 * error with a retry, the way it does for a network failure, instead of crashing paging.
 */
open class RedditWebTokenException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * The account has no sign-in on reddit.com that continuum can use: it never signed in there, the
 * sign-in lapsed or was signed out, or it belongs to another account. Only the user can fix that,
 * by signing in again ([ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity]).
 */
class RedditWebSignInRequiredException(message: String) : RedditWebTokenException(message)

/** Where [RedditWebTokenProvider] gets a token from. The app's is [WebViewRedditWebTokenSource]. */
interface RedditWebTokenSource {

    /** Blocks until reddit.com hands out a token and returns it. Never called on the main thread. */
    @Throws(IOException::class)
    fun fetch(): String

    /** Drops the token [fetch] last returned, so the next [fetch] gets a new one. */
    fun discard()
}

/**
 * Hands out one kind of reddit.com website token, fetching a new one when the one it holds is about
 * to lapse (they last a day) and when Reddit has turned it down.
 *
 * With [account] null the token is a logged-out visitor's, and a signed-in one is refused. Otherwise
 * it is [account]'s own: signed in, and confirmed by [accountOf] to be that account's, so the posts
 * it fetches come back with the account's votes and saves on them. [accountOf] answers null when
 * Reddit turns the token down outright.
 */
class RedditWebTokenProvider internal constructor(
    private val source: RedditWebTokenSource,
    private val clock: () -> Long,
    private val account: String? = null,
    private val accountOf: (String) -> String? = { throw IllegalStateException("no account to check") },
) {

    private class Held(val token: String, val expiresAtMillis: Long)

    private val lock = Any()

    @Volatile
    private var held: Held? = null

    /** A token with at least [EXPIRY_MARGIN_MILLIS] left on it. Blocks while one is fetched. */
    @Throws(IOException::class)
    fun get(): String {
        usable()?.let { return it }
        synchronized(lock) {
            // Whoever held the lock before us may have fetched one already.
            usable()?.let { return it }
            val fresh = fetchUsable()
            held = fresh
            return fresh.token
        }
    }

    /**
     * Reddit turned [rejected] down. Drop it, so the next [get] fetches another, unless it has
     * already been replaced: a second request failing with the old token must not throw away the
     * new one.
     */
    fun invalidate(rejected: String) {
        synchronized(lock) {
            if (held?.token == rejected) {
                held = null
                source.discard()
            }
        }
    }

    /**
     * The sign-in the held token came from has just been replaced (see
     * [ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity]) or logged out
     * ([WebLogin.logOut]), so the next [get] fetches again, from whatever sign-in there is now. Not
     * under [lock], which a fetch can hold for up to a minute: this is called on the main thread.
     */
    fun forget() {
        held = null
    }

    private fun usable(): String? {
        val current = held ?: return null
        return if (clock() < current.expiresAtMillis - EXPIRY_MARGIN_MILLIS) current.token else null
    }

    private fun fetchUsable(): Held {
        // Two tries. The source hands back the cookie it already has when it has one, and that can
        // be minutes from lapsing, or not the kind asked for: a leftover visitor's token in an
        // account's cookies, say. Either way it is discarded and the second fetch has to come from
        // reddit.com itself.
        // Set when the last token tried says the account's sign-in is no good: reddit.com handed
        // out a visitor's token in its place, or Reddit refused the account's token outright (a
        // sign-in ended on reddit.com's side, by a password change, say). Retrying cannot fix that.
        var signInGone = false
        repeat(2) {
            val token = source.fetch()
            val claims = RedditWebTokenClaims.parse(token)
                ?: throw RedditWebTokenException("reddit.com handed out a token continuum cannot read")
            val fresh = clock() < claims.expiresAtMillis - EXPIRY_MARGIN_MILLIS
            signInGone = false
            if (account == null) {
                if (!claims.isSignedIn && fresh) {
                    return Held(token, claims.expiresAtMillis)
                }
            } else if (claims.isSignedIn && fresh) {
                val owner = accountOf(token)
                if (owner != null) {
                    if (!owner.equals(account, ignoreCase = true)) {
                        throw RedditWebSignInRequiredException("reddit.com is signed in to another account")
                    }
                    return Held(token, claims.expiresAtMillis)
                }
                signInGone = true
            } else {
                signInGone = !claims.isSignedIn
            }
            source.discard()
        }
        if (signInGone) {
            throw RedditWebSignInRequiredException("reddit.com no longer honours the account's sign-in")
        }
        throw RedditWebTokenException("reddit.com did not hand out a usable token")
    }

    companion object {
        /** How long before it lapses a token stops being handed out, so none expires mid-request. */
        const val EXPIRY_MARGIN_MILLIS = 5 * 60 * 1000L
    }
}

/**
 * The website tokens r/popular's country needs, one per account: a logged-out visitor's for the
 * anonymous account, and each account's own reddit.com sign-in for the rest. Only the listing is
 * fetched with these; voting, saving and everything else still goes through the account's own token.
 */
@Singleton
class RedditWebTokens internal constructor(
    private val visitor: RedditWebTokenProvider,
    private val forSignedIn: (String) -> RedditWebTokenProvider,
) {

    @Inject
    constructor(
        context: Context,
        @Named("oauth_without_authenticator") retrofit: Retrofit,
    ) : this(context.applicationContext, retrofit.create(RedditAPI::class.java))

    private constructor(appContext: Context, api: RedditAPI) : this(
        RedditWebTokenProvider(
            WebViewRedditWebTokenSource(appContext, { WebViewRedditWebTokenSource.VISITOR_PROFILE }, keepsSession = false),
            System::currentTimeMillis,
        ),
        { accountName ->
            RedditWebTokenProvider(
                WebViewRedditWebTokenSource(
                    appContext, { WebLogin.activeProfile(appContext, accountName) }, keepsSession = true
                ),
                System::currentTimeMillis,
                accountName,
            ) { token -> ownerOf(api, token) }
        },
    )

    private val accounts = ConcurrentHashMap<String, RedditWebTokenProvider>()

    /** The provider for [accountName]'s Popular, the visitor's for the anonymous account. */
    fun forAccount(accountName: String): RedditWebTokenProvider =
        if (accountName.isEmpty() || accountName == Account.ANONYMOUS_ACCOUNT) {
            visitor
        } else {
            accounts.computeIfAbsent(accountName.lowercase(Locale.ROOT)) { forSignedIn(accountName) }
        }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401

        /**
         * Whose token [token] is, as Reddit names the account, or null when Reddit refuses the token
         * itself (401). Any other failure, a 403 included, says nothing about the sign-in, so it is
         * an error to retry rather than a reason to sign in again.
         */
        @Throws(IOException::class)
        fun ownerOf(api: RedditAPI, token: String): String? {
            val response = api.getMyInfo(APIUtils.getOAuthHeader(token)).execute()
            val body = response.body()
            if (response.code() == HTTP_UNAUTHORIZED) {
                response.errorBody()?.close()
                return null
            }
            if (!response.isSuccessful || body == null) {
                response.errorBody()?.close()
                throw RedditWebTokenException("Could not tell which account reddit.com is signed in to (HTTP ${response.code()})")
            }
            return try {
                JsonParser.parseString(body).asJsonObject.get("name")?.asString
            } catch (e: RuntimeException) {
                null
            } ?: throw RedditWebTokenException("Could not tell which account reddit.com is signed in to")
        }
    }
}
