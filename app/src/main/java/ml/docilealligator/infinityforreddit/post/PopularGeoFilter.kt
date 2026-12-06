package ml.docilealligator.infinityforreddit.post

import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.network.RedditWebTokenProvider
import ml.docilealligator.infinityforreddit.network.RedditWebTokens
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Response
import retrofit2.Retrofit
import java.io.IOException
import java.text.Collator
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** The countries r/popular can be narrowed to (issue #510). */
object PopularGeoFilter {

    /**
     * Reddit's codes for them, as `geo_filter` takes them: the list in reddit.com's own Popular
     * dropdown. Reddit accepts a few more (US states), but returns the worldwide list for any code
     * it does not know, so only these are offered. Everywhere is no code at all.
     */
    @JvmField
    val COUNTRY_CODES: List<String> = listOf(
        "US", "AR", "AU", "BG", "CA", "CL", "CO", "HR", "CZ", "FI", "FR", "DE", "GR", "HU", "IS",
        "IN", "IE", "IT", "JP", "MY", "MX", "NZ", "PH", "PL", "PT", "PR", "RO", "RS", "SG", "ES",
        "SE", "TW", "TH", "TR", "GB",
    )

    /**
     * [code] as one of [COUNTRY_CODES], or null for Everywhere. Anything else is Everywhere too: an
     * empty value, or a code a later build dropped, read back from settings or a restored backup.
     */
    @JvmStatic
    fun normalize(code: String?): String? =
        code?.trim()?.uppercase(Locale.ROOT)?.takeIf { it in COUNTRY_CODES }

    /** The name of the country [code] in [locale]. */
    @JvmStatic
    fun displayName(code: String, locale: Locale): String =
        Locale.Builder().setRegion(code).build().getDisplayCountry(locale).ifEmpty { code }

    /**
     * Whether Reddit narrows r/popular to a country for [sortType]. Only Best and Hot: for Top,
     * Rising and Controversial it drops the country and sends the worldwide list, and New it refuses
     * (403) for the website's token altogether. Those sorts are fetched the ordinary way.
     */
    @JvmStatic
    fun appliesTo(sortType: SortType.Type): Boolean =
        sortType == SortType.Type.BEST || sortType == SortType.Type.HOT

    /** [COUNTRY_CODES] in the order of their names in [locale], for a picker to list. */
    @JvmStatic
    fun countriesByName(locale: Locale): List<String> {
        val collator = Collator.getInstance(locale)
        return COUNTRY_CODES.sortedWith { a, b -> collator.compare(displayName(a, locale), displayName(b, locale)) }
    }
}

/**
 * Fetches r/popular narrowed to a country. Reddit applies `geo_filter` only to a request made with
 * its website's token, so these go out with that ([RedditWebTokens]) rather than the account's OAuth
 * token, through a client with no account authenticator that could swap that token back in on a 401:
 * the account's own reddit.com sign-in when logged in, so the posts keep its votes and saves, and a
 * logged-out visitor's for the anonymous account. Only the listing is fetched this way: voting,
 * saving and everything else done to the posts still goes through the account.
 */
@Singleton
class PopularGeoFetcher internal constructor(
    private val api: RedditAPI,
    private val tokens: (String) -> RedditWebTokenProvider,
    private val executor: ListeningExecutorService,
) {

    @Inject
    constructor(
        @Named("oauth_without_authenticator") retrofit: Retrofit,
        tokens: RedditWebTokens,
    ) : this(
        retrofit.create(RedditAPI::class.java),
        tokens::forAccount,
        // Threads of its own: the first page of the day waits on reddit.com loading in a WebView,
        // which would otherwise hold one of the app's four shared threads for that long.
        MoreExecutors.listeningDecorator(Executors.newCachedThreadPool { runnable ->
            Thread(runnable, "PopularGeoFetcher").apply { isDaemon = true }
        }),
    )

    /** [fetch], off the caller's thread. */
    fun fetchAsync(
        accountName: String,
        sortType: SortType.Type,
        sortTime: SortType.Time?,
        after: String?,
        limit: Int,
        geoFilter: String,
    ): ListenableFuture<Response<String>> =
        executor.submit(Callable { fetch(accountName, sortType, sortTime, after, limit, geoFilter) })

    /**
     * One page of r/popular in [geoFilter]'s country, for [accountName]. A token Reddit turns down is
     * replaced and the page asked for once more, as the account's own authenticator does.
     */
    @Throws(IOException::class)
    fun fetch(
        accountName: String,
        sortType: SortType.Type,
        sortTime: SortType.Time?,
        after: String?,
        limit: Int,
        geoFilter: String,
    ): Response<String> {
        val tokenProvider = tokens(accountName)
        val token = tokenProvider.get()
        val response = request(token, sortType, sortTime, after, limit, geoFilter)
        if (response.code() != HTTP_UNAUTHORIZED) {
            return response
        }
        response.errorBody()?.close()
        tokenProvider.invalidate(token)
        return request(tokenProvider.get(), sortType, sortTime, after, limit, geoFilter)
    }

    private fun request(
        token: String,
        sortType: SortType.Type,
        sortTime: SortType.Time?,
        after: String?,
        limit: Int,
        geoFilter: String,
    ): Response<String> = api.getSubredditPostsWithGeoFilter(
        POPULAR, sortType, sortTime, after, limit, geoFilter, APIUtils.getOAuthHeader(token)
    ).execute()

    private companion object {
        const val POPULAR = "popular"
        const val HTTP_UNAUTHORIZED = 401
    }
}
