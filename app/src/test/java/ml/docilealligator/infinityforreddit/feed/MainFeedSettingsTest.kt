package ml.docilealligator.infinityforreddit.feed

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** That the feeds the main page offers follow the saved order and hiding, and never run out. */
@RunWith(RobolectricTestRunner::class)
class MainFeedSettingsTest {

    private val preferences = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("main_feed_settings_test", Context.MODE_PRIVATE)
        .also { it.edit().clear().commit() }

    @Test
    fun `nothing saved lists every feed in its natural order`() {
        assertEquals(listOf(MainFeed.HOME, MainFeed.POPULAR, MainFeed.ALL),
            MainFeedSettings.visible(preferences))
    }

    @Test
    fun `the saved order decides which feed comes first`() {
        MainFeedSettings.write(preferences,
            listOf(MainFeed.ALL, MainFeed.HOME, MainFeed.POPULAR), emptySet())
        assertEquals(listOf(MainFeed.ALL, MainFeed.HOME, MainFeed.POPULAR),
            MainFeedSettings.visible(preferences))
    }

    @Test
    fun `a hidden feed is left out but keeps its place in the order`() {
        MainFeedSettings.write(preferences,
            listOf(MainFeed.POPULAR, MainFeed.HOME, MainFeed.ALL), setOf(MainFeed.POPULAR))
        assertEquals(listOf(MainFeed.HOME, MainFeed.ALL), MainFeedSettings.visible(preferences))
        assertEquals(listOf(MainFeed.POPULAR, MainFeed.HOME, MainFeed.ALL),
            MainFeedSettings.order(preferences))
        assertEquals(setOf(MainFeed.POPULAR), MainFeedSettings.hidden(preferences))
    }

    @Test
    fun `hiding every feed still leaves the first one`() {
        MainFeedSettings.write(preferences,
            listOf(MainFeed.POPULAR, MainFeed.HOME, MainFeed.ALL), MainFeed.values().toSet())
        assertEquals(listOf(MainFeed.POPULAR), MainFeedSettings.visible(preferences))
    }

    @Test
    fun `a feed missing from the saved order is appended and an unknown one is ignored`() {
        preferences.edit()
            .putString(SharedPreferencesUtils.MAIN_FEED_ORDER, "ALL,GONE,ALL")
            .commit()
        assertEquals(listOf(MainFeed.ALL, MainFeed.HOME, MainFeed.POPULAR),
            MainFeedSettings.order(preferences))
    }
}
