package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.SharedPreferences
import android.os.Looper
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreference
import androidx.test.core.app.ApplicationProvider
import ml.docilealligator.infinityforreddit.TestInfinity
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.shadows.ShadowContextImplWithDisplay
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/**
 * That each swipe level unlocks the next one: the first unlocks the second, the second the third,
 * the third the fourth (issue #512).
 *
 * A swipe never reaches past an empty level, so a level after a None one can be set but never
 * used. The screen used to let you set it anyway -- First = None, Second = Downvote looked like a
 * longer swipe to downvote and was a side that did nothing. These drive the real screens, so the
 * XML chain and the preference that notifies it are tested together.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class, shadows = [ShadowContextImplWithDisplay::class])
class SwipeLevelChainTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private lateinit var controller: ActivityController<SettingsActivity>
    private lateinit var activity: SettingsActivity
    private lateinit var defaultPreferences: SharedPreferences

    private val postLeft = listOf(
        SharedPreferencesUtils.SWIPE_LEFT_ACTION,
        SharedPreferencesUtils.SWIPE_LEFT_ACTION_LEVEL_2,
        SharedPreferencesUtils.SWIPE_LEFT_ACTION_LEVEL_3,
        SharedPreferencesUtils.SWIPE_LEFT_ACTION_LEVEL_4,
    )
    private val postRight = listOf(
        SharedPreferencesUtils.SWIPE_RIGHT_ACTION,
        SharedPreferencesUtils.SWIPE_RIGHT_ACTION_LEVEL_2,
        SharedPreferencesUtils.SWIPE_RIGHT_ACTION_LEVEL_3,
        SharedPreferencesUtils.SWIPE_RIGHT_ACTION_LEVEL_4,
    )
    private val commentLeft = listOf(
        SharedPreferencesUtils.COMMENT_SWIPE_LEFT_ACTION,
        SharedPreferencesUtils.COMMENT_SWIPE_LEFT_ACTION_LEVEL_2,
        SharedPreferencesUtils.COMMENT_SWIPE_LEFT_ACTION_LEVEL_3,
    )
    private val commentRight = listOf(
        SharedPreferencesUtils.COMMENT_SWIPE_RIGHT_ACTION,
        SharedPreferencesUtils.COMMENT_SWIPE_RIGHT_ACTION_LEVEL_2,
        SharedPreferencesUtils.COMMENT_SWIPE_RIGHT_ACTION_LEVEL_3,
    )

    private val none = SharedPreferencesUtils.SWIPE_ACITON_NONE.toString()
    private val upvote = SharedPreferencesUtils.SWIPE_ACITON_UPVOTE.toString()
    private val downvote = SharedPreferencesUtils.SWIPE_ACITON_DOWNVOTE.toString()
    private val save = SharedPreferencesUtils.SWIPE_ACITON_SAVE.toString()
    private val hide = SharedPreferencesUtils.SWIPE_ACITON_HIDE.toString()
    private val commentNone = SharedPreferencesUtils.COMMENT_SWIPE_ACITON_NONE.toString()
    private val commentUpvote = SharedPreferencesUtils.COMMENT_SWIPE_ACITON_UPVOTE.toString()
    private val commentDownvote = SharedPreferencesUtils.COMMENT_SWIPE_ACITON_DOWNVOTE.toString()
    private val commentSave = SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SAVE.toString()

    @Before
    fun setUp() {
        defaultPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        defaultPreferences.edit().clear().commit()
        context.getSharedPreferences(
            SharedPreferencesUtils.CURRENT_ACCOUNT_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(SharedPreferencesUtils.ACCOUNT_NAME, ACCOUNT)
            .commit()
    }

    @After
    fun tearDown() {
        if (::controller.isInitialized) {
            controller.close()
        }
    }

    // ------------------------------------------------------------------------------ post screen

    @Test
    fun `with the switch off every level is greyed out`() {
        val screen = openPostScreen()

        assertEquals(listOf(false, false, false, false), screen.enabled(postLeft))
        assertEquals(listOf(false, false, false, false), screen.enabled(postRight))
    }

    @Test
    fun `a fresh screen opens the first two levels and no more`() {
        // The first level has its default vote, so the second is open; the second starts None,
        // so the third and fourth are not.
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)

        val screen = openPostScreen()

        assertEquals(listOf(true, true, false, false), screen.enabled(postLeft))
        assertEquals(listOf(true, true, false, false), screen.enabled(postRight))
    }

    @Test
    fun `the setup from the issue leaves only the first level open, with its saved actions kept`() {
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)
        store(postLeft[0] to none, postLeft[1] to downvote, postRight[0] to none, postRight[1] to upvote)

        val screen = openPostScreen()

        assertEquals(listOf(true, false, false, false), screen.enabled(postLeft))
        assertEquals(listOf(true, false, false, false), screen.enabled(postRight))
        assertEquals("a greyed-out level still shows its action", downvote, screen.level(postLeft[1]).value)
        assertEquals("a greyed-out level still shows its action", upvote, screen.level(postRight[1]).value)
    }

    @Test
    fun `picking None greys out every level after it, and picking an action opens them again`() {
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)
        store(postLeft[0] to downvote, postLeft[1] to save, postLeft[2] to hide, postLeft[3] to upvote)
        val screen = openPostScreen()
        assertEquals(listOf(true, true, true, true), screen.enabled(postLeft))

        screen.level(postLeft[1]).value = none
        idle()
        assertEquals(listOf(true, true, false, false), screen.enabled(postLeft))

        screen.level(postLeft[1]).value = save
        idle()
        assertEquals(listOf(true, true, true, true), screen.enabled(postLeft))
    }

    @Test
    fun `None on the first level greys out the rest of that side and keeps what they were set to`() {
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)
        store(postLeft[0] to downvote, postLeft[1] to save, postLeft[2] to hide, postLeft[3] to upvote,
            postRight[0] to upvote, postRight[1] to save)
        val screen = openPostScreen()

        screen.level(postLeft[0]).value = none
        idle()

        assertEquals(listOf(true, false, false, false), screen.enabled(postLeft))
        assertEquals("the other side is its own chain",
            listOf(true, true, true, false), screen.enabled(postRight))
        assertEquals(listOf(save, hide, upvote), postLeft.drop(1).map { stored(it) })

        screen.level(postLeft[0]).value = downvote
        idle()
        assertEquals(listOf(true, true, true, true), screen.enabled(postLeft))
    }

    @Test
    fun `the switch still greys out and reopens a whole chain`() {
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)
        store(postLeft[0] to downvote, postLeft[1] to save, postLeft[2] to hide, postLeft[3] to upvote)
        val screen = openPostScreen()
        val switch = screen.findPreference<SwitchPreference>(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)!!

        switch.isChecked = false
        idle()
        assertEquals(listOf(false, false, false, false), screen.enabled(postLeft))

        switch.isChecked = true
        idle()
        assertEquals(listOf(true, true, true, true), screen.enabled(postLeft))
    }

    @Test
    fun `an action this list does not offer counts as empty, as it does for the swipe`() {
        // A value restored from a build with a different list: the swipe reads it as None, so the
        // levels after it are as out of reach as they are after a real None.
        switchOn(SharedPreferencesUtils.ENABLE_SWIPE_ACTION)
        store(postLeft[0] to "99", postLeft[1] to save)

        val screen = openPostScreen()

        assertEquals(listOf(true, false, false, false), screen.enabled(postLeft))
    }

    // --------------------------------------------------------------------------- comment screen

    @Test
    fun `the comment screen chains its three levels the same way`() {
        switchOn(SharedPreferencesUtils.ENABLE_COMMENT_SWIPE_ACTION)
        store(commentLeft[0] to commentDownvote, commentLeft[1] to commentSave, commentLeft[2] to commentUpvote)
        val screen = openCommentScreen()
        assertEquals(listOf(true, true, true), screen.enabled(commentLeft))
        assertEquals("fresh: the default vote opens the second level only",
            listOf(true, true, false), screen.enabled(commentRight))

        screen.level(commentLeft[0]).value = commentNone
        idle()
        assertEquals(listOf(true, false, false), screen.enabled(commentLeft))

        screen.level(commentLeft[0]).value = commentDownvote
        screen.level(commentLeft[1]).value = commentNone
        idle()
        assertEquals(listOf(true, true, false), screen.enabled(commentLeft))
    }

    @Test
    fun `with the comment switch off every comment level is greyed out`() {
        val screen = openCommentScreen()

        assertEquals(listOf(false, false, false), screen.enabled(commentLeft))
        assertEquals(listOf(false, false, false), screen.enabled(commentRight))
    }

    // -------------------------------------------------------------------------------- helpers

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch() {
        controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        activity = controller.get()
        idle()
    }

    private fun openPostScreen(): PostSwipeActionPreferenceFragment {
        launch()
        val fragment = PostSwipeActionPreferenceFragment()
        activity.navigateToSettingsFragment(fragment, "Post Swipe Actions")
        idle()
        return fragment
    }

    private fun openCommentScreen(): CommentSwipeActionPreferenceFragment {
        launch()
        val fragment = CommentSwipeActionPreferenceFragment()
        activity.navigateToSettingsFragment(fragment, "Comment Swipe Actions")
        idle()
        return fragment
    }

    /** The screens read and write the signed-in account's copy, so that is where these go. */
    private fun switchOn(key: String) {
        defaultPreferences.edit().putBoolean(AccountScope.key(ACCOUNT, key), true).commit()
    }

    private fun store(vararg levels: Pair<String, String>) {
        val editor = defaultPreferences.edit()
        for ((key, value) in levels) {
            editor.putString(AccountScope.key(ACCOUNT, key), value)
        }
        editor.commit()
    }

    private fun stored(key: String): String? =
        defaultPreferences.getString(AccountScope.key(ACCOUNT, key), null)

    private fun PreferenceFragmentCompat.level(key: String): ListPreference =
        findPreference<ListPreference>(key)!!

    private fun PreferenceFragmentCompat.enabled(keys: List<String>): List<Boolean> =
        keys.map { level(it).isEnabled }

    private companion object {
        const val ACCOUNT = "alice"
    }
}
