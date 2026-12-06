package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.util.AttributeSet

/**
 * One level of a swipe side's actions, which unlocks the level after it only once it has an
 * action of its own.
 *
 * A swipe stops at the first empty level on a side, so nothing past it can ever be reached (see
 * [ml.docilealligator.infinityforreddit.utils.SwipeActionLevels]). The screen says the same: each
 * deeper level names this one as its `app:dependency` and is greyed out while this one is None.
 * Because the levels are chained, one empty level disables every level after it. The first level
 * hangs off the screen's switch, so turning the switch off disables the whole chain.
 *
 * A disabled level keeps its stored action and still shows it, so choosing an action for the level
 * above brings the rest back as they were.
 */
class SwipeLevelListPreference(context: Context, attrs: AttributeSet?) :
    CustomFontListPreference(context, attrs) {

    /**
     * Empty is None, or an id that is not on this list -- a value restored from a build with a
     * different list, which the swipe reads as empty as well.
     */
    override fun shouldDisableDependents(): Boolean {
        val action = value
        return action == null || action == NONE || findIndexOfValue(action) < 0 ||
            super.shouldDisableDependents()
    }

    /**
     * [androidx.preference.ListPreference.setValue] stores the value but never tells dependents,
     * so picking None here would leave the next level enabled until the screen was reopened.
     */
    override fun setValue(value: String?) {
        val disabledBefore = shouldDisableDependents()
        super.setValue(value)
        val disabledAfter = shouldDisableDependents()
        if (disabledAfter != disabledBefore) {
            notifyDependencyChange(disabledAfter)
        }
    }

    private companion object {
        /** The None entry, shared by the post and comment lists. */
        const val NONE = "-1"
    }
}
