package ml.docilealligator.infinityforreddit.network

import android.content.Context
import android.util.Log
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.utils.APIUtils
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.atomic.AtomicReference

class AnonymousAccessTokenInterceptor(
    private val context: Context,
    private val retrofit: Retrofit,
    private val redditDataRoomDatabase: RedditDataRoomDatabase
) : Interceptor {
    private val cachedAccessToken = AtomicReference<String?>(null)
    private val cachedDefaultIdentityAccessToken = AtomicReference<String?>(null)
    private val refreshLock = Any()

    internal companion object {
        private const val TAG = "AnonymousAccessTokenInterceptor"

        /**
         * Reddit's edge WAF refuses these endpoints for an overridden first-party client identity
         * (403 with an HTML block page) while the built-in identity is allowed. The anonymous
         * account's requests to them fall back to the built-in identity. Feeds and subreddit about
         * keep the overridden identity first (it can see mature content, which the built-in
         * identity cannot).
         */
        internal fun isBlockedDetailPath(path: String): Boolean =
            path.startsWith("/comments/")
                || path.contains("/comments/")
                || (path.startsWith("/user/") && path.contains("/about"))
                || path == "/search"
                || path.startsWith("/search.")
                || (path.startsWith("/r/") && (path.endsWith("/search") || path.contains("/search.")))

        internal fun isWafHtmlBlock(response: Response): Boolean =
            response.code == 403
                && response.header("Content-Type")?.contains("text/html", ignoreCase = true) == true
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath
        if (path.contains("/api/v1/access_token")
            || path.contains("/api/v1/authorize")
            || !originalRequest.url.host.equals("www.reddit.com")) {
            return chain.proceed(originalRequest)
        }

        val newUrl = originalRequest.url.newBuilder().host("oauth.reddit.com").build()

        val token = getOrFetchToken()

        val authenticatedRequest = buildPrimaryRequest(originalRequest, newUrl, token)

        val response = chain.proceed(authenticatedRequest)
        if (response.code == 401 || response.code == 403) {
            val fallbackEligible = shouldFallbackToDefaultIdentity(path, response)
            val expiredAccessToken = extractBearerToken(response.request.header("Authorization"))
            response.close()

            // Reddit's edge WAF blocks these endpoints for an overridden first-party client
            // identity. Before giving up on the identity the user chose, retry with the
            // built-in one (refreshing its 24h token once on expiry).
            if (fallbackEligible) {
                executeWithDefaultIdentity(chain, originalRequest, newUrl)?.let { return it }
            }

            val newAccessToken = synchronized(refreshLock) {
                val currentAccessToken = getOrFetchToken()

                if (currentAccessToken != expiredAccessToken && currentAccessToken != null) {
                    currentAccessToken
                } else {
                    try {
                        refreshToken()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        return chain.proceed(originalRequest)
                    }
                }
            }

            val retriedResponse = if (newAccessToken != null) {
                chain.proceed(buildPrimaryRequest(originalRequest, newUrl, newAccessToken))
            } else {
                chain.proceed(response.request.newBuilder().build())
            }

            // If the first request returned 401 (expired overridden token) and the freshly
            // refreshed overridden token now hits a WAF 403 on a blocked endpoint, fall back to
            // the built-in identity before surfacing the 403 to the caller.
            if (shouldFallbackToDefaultIdentity(path, retriedResponse)) {
                val fallbackResponse = executeWithDefaultIdentity(chain, originalRequest, newUrl)
                if (fallbackResponse != null) {
                    retriedResponse.close()
                    return fallbackResponse
                }
            }

            return retriedResponse
        } else {
            return response
        }
    }

    private fun shouldFallbackToDefaultIdentity(path: String, response: Response): Boolean =
        response.code == 403
            && APIUtils.isClientIdOverridden(context)
            && (isBlockedDetailPath(path) || isWafHtmlBlock(response))

    private fun extractBearerToken(authHeader: String?): String? {
        if (authHeader == null) return null
        return if (authHeader.startsWith("bearer ", ignoreCase = true)) {
            authHeader.substring(7)
        } else {
            authHeader
        }
    }

    private fun buildPrimaryRequest(
        originalRequest: Request,
        newUrl: HttpUrl,
        accessToken: String?
    ): Request {
        val builder = originalRequest.newBuilder()
            .url(newUrl)
            .header("Authorization", "bearer $accessToken")
        // Keep the User-Agent aligned with the overridden client token (prevents 403 WAF blocks
        // on endpoints such as anonymous multireddits that pass ANONYMOUS_USER_AGENT).
        if (APIUtils.isClientIdOverridden(context)) {
            builder.header("User-Agent", APIUtils.USER_AGENT)
        }
        return builder.build()
    }

    private fun buildDefaultIdentityRequest(
        originalRequest: Request,
        newUrl: HttpUrl,
        defaultIdentityToken: String
    ): Request =
        originalRequest.newBuilder()
            .url(newUrl)
            .header("Authorization", "bearer $defaultIdentityToken")
            .header("User-Agent", APIUtils.DEFAULT_USER_AGENT)
            .build()

    private fun executeWithDefaultIdentity(
        chain: Interceptor.Chain,
        originalRequest: Request,
        newUrl: HttpUrl
    ): Response? {
        val cachedBefore = cachedDefaultIdentityAccessToken.get()
        val token = cachedBefore ?: getOrFetchDefaultIdentityToken() ?: return null
        val usedCachedToken = cachedBefore != null

        val firstResponse = chain.proceed(buildDefaultIdentityRequest(originalRequest, newUrl, token))
        if (firstResponse.code != 401 && firstResponse.code != 403) {
            return firstResponse
        }
        val firstCode = firstResponse.code
        firstResponse.close()

        // Built-in anonymous tokens expire after 24h; if a cached token was rejected (401/403),
        // refresh once under refreshLock and retry once.
        if (!usedCachedToken && firstCode != 401) {
            return null
        }

        val refreshedToken = synchronized(refreshLock) {
            val current = cachedDefaultIdentityAccessToken.get()
            if (current != null && current != token) {
                current
            } else {
                cachedDefaultIdentityAccessToken.set(null)
                refreshDefaultIdentityToken()
            }
        } ?: return null

        val retryResponse = chain.proceed(buildDefaultIdentityRequest(originalRequest, newUrl, refreshedToken))
        if (retryResponse.code == 401 || retryResponse.code == 403) {
            retryResponse.close()
            return null
        }
        return retryResponse
    }

    private fun getOrFetchToken(): String? {
        return cachedAccessToken.get() ?: synchronized(refreshLock) {
            val accessToken = redditDataRoomDatabase.accountDaoKt().getAnonymousAccessToken()
            cachedAccessToken.set(accessToken)
            accessToken
        }
    }

    private fun refreshToken(): String? {
        return try {
            val params = mutableMapOf<String, String>()
            params[APIUtils.GRANT_TYPE_KEY] = "https://oauth.reddit.com/grants/installed_client"
            params["device_id"] = "DO_NOT_TRACK_THIS_DEVICE"

            val response = retrofit.create(RedditAPIKt::class.java).getAnonymousAccessToken(
                APIUtils.getHttpBasicAuthHeader(context), params
            ).execute()
            if (response.isSuccessful) {
                val newAccessToken = response.body()?.let {
                    JSONObject(it).getString(APIUtils.ACCESS_TOKEN_KEY)
                }
                if (newAccessToken == null) {
                    Log.w(TAG, "Anonymous token refresh succeeded but returned an empty body")
                } else {
                    redditDataRoomDatabase.accountDaoKt().setAnonymousAccessToken(newAccessToken)
                    cachedAccessToken.set(newAccessToken)
                }

                newAccessToken
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getOrFetchDefaultIdentityToken(): String? {
        return cachedDefaultIdentityAccessToken.get() ?: synchronized(refreshLock) {
            cachedDefaultIdentityAccessToken.get() ?: refreshDefaultIdentityToken()
        }
    }

    private fun refreshDefaultIdentityToken(): String? {
        return try {
            val params = mutableMapOf<String, String>()
            params[APIUtils.GRANT_TYPE_KEY] = "https://oauth.reddit.com/grants/installed_client"
            params["device_id"] = "DO_NOT_TRACK_THIS_DEVICE"

            val response = retrofit.create(RedditAPIKt::class.java).getAnonymousAccessToken(
                APIUtils.getDefaultHttpBasicAuthHeader(context), params
            ).execute()
            if (response.isSuccessful) {
                val newAccessToken = response.body()?.let {
                    JSONObject(it).getString(APIUtils.ACCESS_TOKEN_KEY)
                }
                if (newAccessToken == null) {
                    Log.w(TAG, "Default identity token refresh succeeded but returned an empty body")
                } else {
                    cachedDefaultIdentityAccessToken.set(newAccessToken)
                }

                newAccessToken
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
