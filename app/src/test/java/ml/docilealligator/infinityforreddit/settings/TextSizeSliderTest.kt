package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.slider.Slider
import ml.docilealligator.infinityforreddit.TestInfinity
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.customviews.preference.TextSizePreference
import ml.docilealligator.infinityforreddit.font.TextSize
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
 * A text size is applied by rebuilding the screens, so a slider must report a change only once the
 * finger lifts. Reporting it any earlier tears the slider away in the middle of the drag.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class, shadows = [ShadowContextImplWithDisplay::class],
    qualifiers = "w400dp-h2000dp")
class TextSizeSliderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var controller: ActivityController<SettingsActivity>
    private lateinit var slider: Slider
    private val changes = mutableListOf<Any>()

    @Before
    fun setUp() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
        controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val fragment = FontPreferenceFragment()
        controller.get().navigateToSettingsFragment(fragment, "Text size")
        idle()
        fragment.findPreference<TextSizePreference>(SharedPreferencesUtils.FONT_SIZE_KEY)!!
            .setOnPreferenceChangeListener { _, value -> changes.add(value) }
        // The first slider on the screen is the one for menus and labels.
        slider = findSlider(fragment.requireView())!!
    }

    @After
    fun tearDown() {
        controller.close()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun findSlider(view: View): Slider? {
        if (view is Slider) {
            return view
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findSlider(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun touch(action: Int, fraction: Float) {
        val now = SystemClock.uptimeMillis()
        val x = slider.trackSidePadding + slider.trackWidth * fraction
        val event = MotionEvent.obtain(now, now, action, x, slider.height / 2f, 0)
        slider.dispatchTouchEvent(event)
        event.recycle()
        idle()
    }

    private fun stored(): String? = PreferenceManager.getDefaultSharedPreferences(context).getString(
        AccountScope.key(Account.ANONYMOUS_ACCOUNT, SharedPreferencesUtils.FONT_SIZE_KEY), null)

    @Test
    fun `a drag reports its size once, when the finger lifts`() {
        touch(MotionEvent.ACTION_DOWN, 0.4f)
        touch(MotionEvent.ACTION_MOVE, 0.7f)
        touch(MotionEvent.ACTION_MOVE, 1f)
        assertEquals("nothing is reported while the finger is down", emptyList<Any>(), changes)

        touch(MotionEvent.ACTION_UP, 1f)

        assertEquals(listOf<Any>(TextSize.values().lastIndex), changes)
        assertEquals(TextSize.XXLarge.name, stored())
    }

    @Test
    fun `a tap reports its size once`() {
        touch(MotionEvent.ACTION_DOWN, 0f)
        touch(MotionEvent.ACTION_UP, 0f)

        assertEquals(listOf<Any>(0), changes)
        assertEquals(TextSize.XSmall.name, stored())
    }
}
