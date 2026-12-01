package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.Context
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.TestInfinity
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.feed.MainFeed
import ml.docilealligator.infinityforreddit.shadows.ShadowContextImplWithDisplay
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** That the main page's feeds head the drawer, appear once, and open when tapped. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class, shadows = [ShadowContextImplWithDisplay::class])
class NavigationDrawerFeedsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `each feed is listed once, at the top, and reports its taps`() {
        Robolectric.buildActivity(SettingsActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            val listener = mock<NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener>()
            val preferences = context.getSharedPreferences("drawer_test", Context.MODE_PRIVATE)
            val drawer = NavigationDrawerRecyclerViewMergedAdapter(
                activity, preferences, preferences, preferences, preferences, CustomThemeWrapper(),
                Account.ANONYMOUS_ACCOUNT, listener)
            drawer.setSubscribedSubreddits(arrayListOf(
                SubscribedSubredditData("1", "pics", "", Account.ANONYMOUS_ACCOUNT, false)))

            val adapter = drawer.concatAdapter
            val parent = FrameLayout(activity)
            val rows = (0 until adapter.itemCount).map { position ->
                val holder = adapter.createViewHolder(parent, adapter.getItemViewType(position))
                adapter.bindViewHolder(holder, position)
                holder.itemView
            }
            val labels = rows.map {
                it.findViewById<TextView>(R.id.text_view_item_nav_drawer_menu_item)?.text?.toString()
            }

            MainFeed.values().forEach { feed ->
                val title = context.getString(feed.title)
                assertEquals("$title rows", 1, labels.count { it == title })
                // The header is the only row above the feeds.
                val position = 1 + feed.ordinal
                assertEquals(title, labels[position])
                rows[position].performClick()
                verify(listener).onFeedClick(feed)
            }
        }
    }
}
