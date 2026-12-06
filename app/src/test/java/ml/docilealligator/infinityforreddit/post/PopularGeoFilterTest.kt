package ml.docilealligator.infinityforreddit.post

import com.google.common.util.concurrent.MoreExecutors
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.network.RedditWebTokenProvider
import ml.docilealligator.infinityforreddit.network.RedditWebTokenSource
import ml.docilealligator.infinityforreddit.thing.SortType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import retrofit2.Call
import retrofit2.Response
import java.util.Locale

/** r/popular narrowed to a country (issue #510): which countries, and how a page is fetched. */
class PopularGeoFilterTest {

    @Test
    fun `a known country is kept, in Reddit's casing`() {
        assertEquals("DE", PopularGeoFilter.normalize("DE"))
        assertEquals("DE", PopularGeoFilter.normalize(" de "))
    }

    @Test
    fun `anything else is Everywhere`() {
        assertNull(PopularGeoFilter.normalize(null))
        assertNull(PopularGeoFilter.normalize(""))
        assertNull(PopularGeoFilter.normalize("GLOBAL"))
        // Reddit accepts state codes and returns the worldwide list for codes it does not know;
        // neither is offered.
        assertNull(PopularGeoFilter.normalize("US_CA"))
        assertNull(PopularGeoFilter.normalize("BR"))
    }

    @Test
    fun `countries are listed by their name in the reader's language`() {
        val countries = PopularGeoFilter.countriesByName(Locale.US)

        assertEquals(PopularGeoFilter.COUNTRY_CODES.toSet(), countries.toSet())
        assertEquals(PopularGeoFilter.COUNTRY_CODES.size, countries.size)
        assertEquals("AR", countries.first())
        assertEquals("US", countries.last())
        assertEquals("Germany", PopularGeoFilter.displayName("DE", Locale.US))
        assertEquals("Deutschland", PopularGeoFilter.displayName("DE", Locale.GERMANY))
    }

    @Test
    fun `only Best and Hot are narrowed to a country`() {
        assertTrue(PopularGeoFilter.appliesTo(SortType.Type.BEST))
        assertTrue(PopularGeoFilter.appliesTo(SortType.Type.HOT))
        for (other in listOf(SortType.Type.NEW, SortType.Type.TOP, SortType.Type.RISING, SortType.Type.CONTROVERSIAL)) {
            assertFalse(other.name, PopularGeoFilter.appliesTo(other))
        }
    }

    @Test
    fun `a page goes out for r_popular with the country and the website token`() {
        val call = call(Response.success("{}"))
        val api = mock<RedditAPI> {
            on { getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any()) } doReturn call
        }
        val fetcher = fetcher(api, token("loid_1"))

        val response = fetcher.fetch("Tester_One", SortType.Type.TOP, SortType.Time.DAY, "t3_after", 25, "DE")

        assertEquals(200, response.code())
        val headers = argumentCaptor<Map<String, String>>()
        verify(api).getSubredditPostsWithGeoFilter(eq("popular"), eq(SortType.Type.TOP), eq(SortType.Time.DAY),
            eq("t3_after"), eq(25), eq("DE"), headers.capture())
        assertEquals("bearer " + token("loid_1"), headers.firstValue["Authorization"])
    }

    @Test
    fun `a token Reddit turns down is replaced and the page asked for again`() {
        val unauthorized = call(Response.error(401, "{}".toResponseBody()))
        val ok = call(Response.success("{}"))
        val api = mock<RedditAPI> {
            on { getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any()) }
                .doReturn(unauthorized, ok)
        }
        val fetcher = fetcher(api, token("loid_1"), token("loid_2"))

        val response = fetcher.fetch("Tester_One", SortType.Type.HOT, null, null, 100, "JP")

        assertEquals(200, response.code())
        val headers = argumentCaptor<Map<String, String>>()
        verify(api, times(2)).getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(),
            any(), headers.capture())
        assertEquals("bearer " + token("loid_1"), headers.firstValue["Authorization"])
        assertEquals("bearer " + token("loid_2"), headers.secondValue["Authorization"])
    }

    @Test
    fun `it asks only once more, and other errors are not retried`() {
        val unauthorized = call(Response.error(401, "{}".toResponseBody()))
        val api = mock<RedditAPI> {
            on { getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any()) }
                .doReturn(unauthorized)
        }
        assertEquals(401, fetcher(api, token("loid_1"), token("loid_2")).fetch("Tester_One", SortType.Type.HOT, null, null, 100, "JP").code())
        verify(api, times(2)).getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any())

        val serverError = call(Response.error(500, "{}".toResponseBody()))
        val api2 = mock<RedditAPI> {
            on { getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any()) }
                .doReturn(serverError)
        }
        assertEquals(500, fetcher(api2, token("loid_1")).fetch("Tester_One", SortType.Type.HOT, null, null, 100, "JP").code())
        verify(api2, times(1)).getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any())
    }

    @Test
    fun `each account's page goes out with that account's token`() {
        val first = call(Response.success("{}"))
        val second = call(Response.success("{}"))
        val api = mock<RedditAPI> {
            on { getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(), any(), any()) }
                .doReturn(first, second)
        }
        val providers = mapOf("One" to provider(token("one")), "Two" to provider(token("two")))
        val fetcher = PopularGeoFetcher(api, { providers.getValue(it) }, MoreExecutors.newDirectExecutorService())

        fetcher.fetch("Two", SortType.Type.BEST, null, null, 25, "DE")
        fetcher.fetch("One", SortType.Type.BEST, null, null, 25, "DE")

        val headers = argumentCaptor<Map<String, String>>()
        verify(api, times(2)).getSubredditPostsWithGeoFilter(any(), any(), anyOrNull(), anyOrNull(), any(),
            any(), headers.capture())
        assertEquals("bearer " + token("two"), headers.firstValue["Authorization"])
        assertEquals("bearer " + token("one"), headers.secondValue["Authorization"])
    }

    private fun fetcher(api: RedditAPI, vararg tokens: String): PopularGeoFetcher {
        val provider = provider(*tokens)
        return PopularGeoFetcher(api, { provider }, MoreExecutors.newDirectExecutorService())
    }

    private fun provider(vararg tokens: String): RedditWebTokenProvider {
        var fetches = 0
        val source = object : RedditWebTokenSource {
            override fun fetch(): String = tokens[minOf(fetches++, tokens.size - 1)]
            override fun discard() {}
        }
        return RedditWebTokenProvider(source, { 0L })
    }

    private fun call(response: Response<String>): Call<String> = mock { on { execute() } doReturn response }

    private fun token(subject: String): String =
        "e30." + """{"sub":"$subject","exp":1796509605}""".encodeUtf8().base64Url().trimEnd('=') + ".sig"
}
