package ml.docilealligator.infinityforreddit.network

import ml.docilealligator.infinityforreddit.account.Account
import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reddit's website token, which r/popular needs for a country (issue #510): what is read out of it,
 * when the provider fetches another rather than hand out the one it holds, and whose it has to be.
 */
class RedditWebTokenTest {

    private val hour = 60 * 60 * 1000L

    @Test
    fun `a logged-out visitor's token is read as not signed in`() {
        // As reddit.com issues them: "loid" in sub, the visitor's id in lid, no account.
        val claims = RedditWebTokenClaims.parse(jwt("""{"sub":"loid","lid":"t2_visitor","exp":1796509605}"""))

        assertEquals(RedditWebTokenClaims("loid", null, 1796509605_000L), claims)
        assertFalse(claims!!.isSignedIn)
    }

    @Test
    fun `a signed-in token is read as signed in, though sub names no account`() {
        // As reddit.com issues them: "user" in sub and the account in aid.
        val claims = RedditWebTokenClaims.parse(jwt("""{"sub":"user","aid":"t2_xyz","exp":1796509605}"""))

        assertEquals(RedditWebTokenClaims("user", "t2_xyz", 1796509605_000L), claims)
        assertTrue(claims!!.isSignedIn)
        // Either sign alone is enough.
        assertTrue(RedditWebTokenClaims.parse(jwt("""{"sub":"user","exp":1796509605}"""))!!.isSignedIn)
        assertTrue(RedditWebTokenClaims.parse(jwt("""{"sub":"x","aid":"t2_xyz","exp":1796509605}"""))!!.isSignedIn)
    }

    @Test
    fun `a token missing either claim, or not a JWT at all, is not read`() {
        assertNull(RedditWebTokenClaims.parse(jwt("""{"sub":"loid_abc"}""")))
        assertNull(RedditWebTokenClaims.parse(jwt("""{"exp":1796509605}""")))
        assertNull(RedditWebTokenClaims.parse(jwt("""{"sub":"","exp":1796509605}""")))
        assertNull(RedditWebTokenClaims.parse(jwt("""{"sub":{"id":1},"exp":1796509605}""")))
        assertNull(RedditWebTokenClaims.parse(jwt("not json")))
        assertNull(RedditWebTokenClaims.parse("only.two"))
        assertNull(RedditWebTokenClaims.parse("a.%%%.c"))
    }

    @Test
    fun `the token is fetched once and then handed out from memory`() {
        val clock = FakeClock(0)
        val source = FakeSource(token("loid_1", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)

        val first = provider.get()
        val second = provider.get()

        assertEquals(first, second)
        assertEquals(1, source.fetches)
    }

    @Test
    fun `a token about to lapse is replaced before it is handed out`() {
        val clock = FakeClock(0)
        val source = FakeSource(token("loid_1", expiresAt = 24 * hour), token("loid_2", expiresAt = 48 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)
        provider.get()

        clock.millis = 24 * hour - RedditWebTokenProvider.EXPIRY_MARGIN_MILLIS

        assertEquals(token("loid_2", expiresAt = 48 * hour), provider.get())
        assertEquals(2, source.fetches)
    }

    @Test
    fun `a stored cookie that is about to lapse is discarded and a new token fetched`() {
        val clock = FakeClock(0)
        val source = FakeSource(token("loid_1", expiresAt = 60_000L), token("loid_2", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)

        assertEquals(token("loid_2", expiresAt = 24 * hour), provider.get())
        assertEquals(1, source.discards)
    }

    @Test
    fun `a signed-in token is never handed out for a visitor`() {
        val clock = FakeClock(0)
        val source = FakeSource(signedIn("t2_me", expiresAt = 24 * hour), token("loid_1", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)

        assertEquals(token("loid_1", expiresAt = 24 * hour), provider.get())
        assertEquals(1, source.discards)
    }

    @Test
    fun `it gives up after two unusable tokens`() {
        val clock = FakeClock(0)
        val source = FakeSource(signedIn("t2_me", expiresAt = 24 * hour), signedIn("t2_me", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)

        val error = assertThrows(RedditWebTokenException::class.java) { provider.get() }
        assertFalse(error is RedditWebSignInRequiredException)
        assertEquals(2, source.fetches)
    }

    @Test
    fun `an account's signed-in token is handed out once Reddit names that account`() {
        val source = FakeSource(signedIn("t2_me", expiresAt = 24 * hour))
        val checked = mutableListOf<String>()
        val provider = RedditWebTokenProvider(source, FakeClock(0)::now, "Tester_One") { token ->
            checked += token
            "tester_one"
        }

        assertEquals(signedIn("t2_me", expiresAt = 24 * hour), provider.get())
        provider.get()

        // Names match whatever the case, and a held token is not checked again.
        assertEquals(listOf(signedIn("t2_me", expiresAt = 24 * hour)), checked)
    }

    @Test
    fun `a sign-in that belongs to another account is not used`() {
        val provider = RedditWebTokenProvider(
            FakeSource(signedIn("t2_other", expiresAt = 24 * hour)), FakeClock(0)::now, "Tester_One"
        ) { "someone_else" }

        assertThrows(RedditWebSignInRequiredException::class.java) { provider.get() }
    }

    @Test
    fun `an account whose cookies only hand out a visitor's token has to sign in again`() {
        val source = FakeSource(token("loid", expiresAt = 24 * hour), token("loid", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, FakeClock(0)::now, "Tester_One") { "Tester_One" }

        assertThrows(RedditWebSignInRequiredException::class.java) { provider.get() }
        // The first could have been a leftover from before the sign-in; the page is asked once more.
        assertEquals(2, source.fetches)
    }

    @Test
    fun `a leftover visitor's token in an account's cookies is replaced by the signed-in one`() {
        val source = FakeSource(token("loid", expiresAt = 24 * hour), signedIn("t2_me", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, FakeClock(0)::now, "Tester_One") { "Tester_One" }

        assertEquals(signedIn("t2_me", expiresAt = 24 * hour), provider.get())
        assertEquals(1, source.discards)
    }

    @Test
    fun `an account's token about to lapse is replaced like a visitor's`() {
        val clock = FakeClock(0)
        val source = FakeSource(signedIn("t2_me", expiresAt = 60_000L), signedIn("t2_me", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now, "Tester_One") { "Tester_One" }

        assertEquals(signedIn("t2_me", expiresAt = 24 * hour), provider.get())
        assertEquals(1, source.discards)
    }

    @Test
    fun `the anonymous account gets the visitor's provider and every other account its own`() {
        val visitor = RedditWebTokenProvider(FakeSource(token("loid", expiresAt = 24 * hour)), FakeClock(0)::now)
        val made = mutableListOf<String>()
        val tokens = RedditWebTokens(visitor) { name ->
            made += name
            RedditWebTokenProvider(FakeSource(signedIn("t2_$name", expiresAt = 24 * hour)), FakeClock(0)::now)
        }

        assertSame(visitor, tokens.forAccount(Account.ANONYMOUS_ACCOUNT))
        assertSame(visitor, tokens.forAccount(""))
        val one = tokens.forAccount("Tester_One")
        assertSame(one, tokens.forAccount("tester_one"))
        assertNotSame(one, tokens.forAccount("Tester_Two"))
        assertEquals(listOf("Tester_One", "Tester_Two"), made)
    }

    @Test
    fun `an unreadable token is an error, not a token`() {
        val provider = RedditWebTokenProvider(FakeSource("garbage"), FakeClock(0)::now)

        assertThrows(RedditWebTokenException::class.java) { provider.get() }
    }

    @Test
    fun `a rejected token is dropped and the next get fetches another`() {
        val clock = FakeClock(0)
        val source = FakeSource(token("loid_1", expiresAt = 24 * hour), token("loid_2", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)
        val rejected = provider.get()

        provider.invalidate(rejected)

        assertEquals(token("loid_2", expiresAt = 24 * hour), provider.get())
        assertEquals(1, source.discards)
    }

    @Test
    fun `rejecting a token that was already replaced keeps the replacement`() {
        val clock = FakeClock(0)
        val source = FakeSource(token("loid_1", expiresAt = 24 * hour), token("loid_2", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, clock::now)
        val old = provider.get()
        provider.invalidate(old)
        val replacement = provider.get()

        // A second request that went out with the old token fails after the first replaced it.
        provider.invalidate(old)

        assertEquals(replacement, provider.get())
        assertEquals(1, source.discards)
        assertEquals(2, source.fetches)
    }

    @Test
    fun `the token_v2 cookie is picked out of the cookie string`() {
        assertEquals("abc.def.ghi",
            WebViewRedditWebTokenSource.tokenFromCookieHeader("loid=1; token_v2=abc.def.ghi; csv=2"))
        assertEquals("abc", WebViewRedditWebTokenSource.tokenFromCookieHeader("token_v2=abc"))
        assertNull(WebViewRedditWebTokenSource.tokenFromCookieHeader("loid=1; my_token_v2=abc"))
        assertNull(WebViewRedditWebTokenSource.tokenFromCookieHeader("loid=1; token_v2="))
        assertNull(WebViewRedditWebTokenSource.tokenFromCookieHeader(""))
        assertNull(WebViewRedditWebTokenSource.tokenFromCookieHeader(null))
    }

    @Test
    fun `any cookie is picked out of the cookie string by its exact name`() {
        val header = "loid=1; reddit_session=abc.def; token_v2=t"
        assertEquals("abc.def", WebViewRedditWebTokenSource.cookieFromHeader(header, "reddit_session"))
        assertNull(WebViewRedditWebTokenSource.cookieFromHeader("my_reddit_session=x", "reddit_session"))
        assertNull(WebViewRedditWebTokenSource.cookieFromHeader(null, "reddit_session"))
    }

    @Test
    fun `each account's sign-in has two profiles of its own, whatever the name's case`() {
        // The first is where a sign-in made before there were two still is.
        assertEquals(
            listOf("reddit_web_session_tester_one", "reddit_web_session2_tester_one"),
            WebViewRedditWebTokenSource.accountProfiles("Tester_One")
        )
        assertEquals(
            WebViewRedditWebTokenSource.accountProfiles("tester_one"),
            WebViewRedditWebTokenSource.accountProfiles("TESTER_ONE")
        )
        assertFalse(WebViewRedditWebTokenSource.VISITOR_PROFILE in WebViewRedditWebTokenSource.accountProfiles("x"))
    }

    @Test
    fun `no account's profiles are another account's`() {
        // Usernames are letters, digits, underscores and hyphens, so these are the near misses.
        val names = listOf("bob", "2_bob", "_bob", "bob_2", "2bob", "-bob")
        val all = names.flatMap { WebViewRedditWebTokenSource.accountProfiles(it) }
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun `after a new sign-in the held token is dropped and the next get fetches again`() {
        val source = FakeSource(signedIn("t2_me", expiresAt = 24 * hour), signedIn("t2_other", expiresAt = 24 * hour))
        val provider = RedditWebTokenProvider(source, FakeClock(0)::now, "Tester_One") { "Tester_One" }
        provider.get()

        provider.forget()

        assertEquals(signedIn("t2_other", expiresAt = 24 * hour), provider.get())
        assertEquals(2, source.fetches)
        // The cookies are the new sign-in's; only the memory of the old token goes.
        assertEquals(0, source.discards)
    }

    @Test
    fun `an account's page turned away with 403 asks for a new sign-in at once`() {
        // What reddit.com does with a sign-in it no longer accepts, seen on the emulator 2026-12-05.
        assertTrue(
            WebViewRedditWebTokenSource.pageRefusal(403, keepsSession = true) is RedditWebSignInRequiredException
        )
    }

    @Test
    fun `other page errors, and a visitor's 403, leave the fetch to wait for its token`() {
        assertNull(WebViewRedditWebTokenSource.pageRefusal(403, keepsSession = false))
        assertNull(WebViewRedditWebTokenSource.pageRefusal(404, keepsSession = true))
        assertNull(WebViewRedditWebTokenSource.pageRefusal(500, keepsSession = true))
        assertNull(WebViewRedditWebTokenSource.pageRefusal(429, keepsSession = true))
    }

    private fun token(subject: String, expiresAt: Long): String =
        jwt("""{"sub":"$subject","exp":${expiresAt / 1000}}""")

    /** A token as reddit.com issues one to the signed-in account [accountId]. */
    private fun signedIn(accountId: String, expiresAt: Long): String =
        jwt("""{"sub":"user","aid":"$accountId","exp":${expiresAt / 1000}}""")

    /** A JWT as Reddit sends one: Base64URL without padding. The signature is never checked. */
    private fun jwt(payload: String): String =
        """{"alg":"RS256"}""".encodeUtf8().base64Url().trimEnd('=') + "." +
            payload.encodeUtf8().base64Url().trimEnd('=') + ".signature"

    private class FakeClock(var millis: Long) {
        fun now(): Long = millis
    }

    /** Hands out [tokens] in order, then the last one again. */
    private class FakeSource(private vararg val tokens: String) : RedditWebTokenSource {
        var fetches = 0
        var discards = 0

        override fun fetch(): String = tokens[minOf(fetches++, tokens.size - 1)]

        override fun discard() {
            discards++
        }
    }
}
