package ml.docilealligator.infinityforreddit.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnonymousAccessTokenInterceptorTest {
    private fun fakeResponse(code: Int, contentType: String?): Response {
        val request = Request.Builder()
            .url("https://oauth.reddit.com/comments/abc123.json")
            .build()
        val builder = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_2)
            .code(code)
            .message("test")
            .body("".toResponseBody((contentType ?: "application/json").toMediaType()))
        if (contentType != null) {
            builder.header("Content-Type", contentType)
        }
        return builder.build()
    }

    @Test
    fun blockedDetailPathsMatchCommentsUserAboutAndSearch() {
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/comments/abc123.json"))
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/r/linux/comments/abc123/title.json"))
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/user/example/about.json"))
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/search"))
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/search.json"))
        assertTrue(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/r/linux/search.json"))
    }

    @Test
    fun feedAndSubredditAboutPathsStayOnPrimaryIdentity() {
        assertFalse(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/r/linux/hot.json"))
        assertFalse(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/r/linux/about.json"))
        assertFalse(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/subreddits/search.json"))
        assertFalse(AnonymousAccessTokenInterceptor.isBlockedDetailPath("/best.json"))
    }

    @Test
    fun wafHtmlBlockRequires403WithHtmlContentType() {
        assertTrue(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(403, "text/html; charset=UTF-8")))
        assertTrue(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(403, "TEXT/HTML")))
        assertFalse(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(403, "application/json")))
        assertFalse(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(403, null)))
        assertFalse(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(200, "text/html")))
        assertFalse(AnonymousAccessTokenInterceptor.isWafHtmlBlock(fakeResponse(401, "text/html")))
    }
}
