package ml.docilealligator.infinityforreddit.feed

import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

/**
 * Which of the main page's feeds are offered, and in what order.
 *
 * The first feed offered is the one the app opens on. Both choices are kept in the account's
 * navigation drawer preferences as comma-separated [MainFeed] names, so a feed added later is
 * simply absent from a saved order and is appended to it rather than lost.
 */
object MainFeedSettings {

    /** Every feed, in the saved order, whether hidden or not. */
    @JvmStatic
    fun order(preferences: SharedPreferences): List<MainFeed> {
        val saved = names(preferences.getString(SharedPreferencesUtils.MAIN_FEED_ORDER, null))
            .mapNotNull { name -> MainFeed.values().firstOrNull { it.name == name } }
            .distinct()
        return saved + MainFeed.values().filter { it !in saved }
    }

    @JvmStatic
    fun hidden(preferences: SharedPreferences): Set<MainFeed> {
        val saved = names(preferences.getString(SharedPreferencesUtils.MAIN_FEED_HIDDEN, null))
        return MainFeed.values().filter { it.name in saved }.toSet()
    }

    /**
     * The feeds the main page shows, in order. Never empty: hiding every feed leaves the first one
     * in the order, since a main page with nothing on it has nothing to open.
     */
    @JvmStatic
    fun visible(preferences: SharedPreferences): List<MainFeed> {
        val order = order(preferences)
        val hidden = hidden(preferences)
        return order.filter { it !in hidden }.ifEmpty { listOf(order.first()) }
    }

    @JvmStatic
    fun write(preferences: SharedPreferences, order: List<MainFeed>, hidden: Set<MainFeed>) {
        preferences.edit()
            .putString(SharedPreferencesUtils.MAIN_FEED_ORDER, order.joinToString(",") { it.name })
            .putString(SharedPreferencesUtils.MAIN_FEED_HIDDEN,
                order.filter { it in hidden }.joinToString(",") { it.name })
            .apply()
    }

    private fun names(value: String?): List<String> =
        value?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}
