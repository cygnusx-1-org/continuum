package ml.docilealligator.infinityforreddit.managers

import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

/**
 * Decides whether a video starts silent, in the feed, in a post and in the full-screen players:
 *
 * 1. **Remember Mute**, when on, lets the reader's last tap on any mute button decide.
 * 2. Otherwise **Mute Videos** decides, which is on until switched off. With Remember Mute on it
 *    also sets the state before the first tap.
 *
 * Mute Videos is a starting state, not a lock: it would otherwise silence a video the reader had
 * just unmuted the next time it came back on screen, which defeats Remember Mute.
 *
 * Holds the preferences rather than values read out of them once: these settings are per-account, so
 * a value cached at construction would keep the previous account's choice for the life of the
 * process.
 */
class VideoMuteManager(private val sharedPreferences: SharedPreferences) {

    /** Where an unremembered video starts: "Mute Videos". */
    private val mutesByDefault: Boolean
        get() {
            // There used to be two switches, one for the full-screen player (off by default) and
            // one for autoplay (on by default). Someone who had switched the first on wanted
            // everything quiet, so that carries over to the one switch that is left.
            if (sharedPreferences.getBoolean(SharedPreferencesUtils.LEGACY_MUTE_FULLSCREEN_VIDEOS, false)) {
                sharedPreferences.edit()
                    .putBoolean(SharedPreferencesUtils.MUTE_VIDEOS, true)
                    .remove(SharedPreferencesUtils.LEGACY_MUTE_FULLSCREEN_VIDEOS)
                    .apply()
                return true
            }
            return sharedPreferences.getBoolean(SharedPreferencesUtils.MUTE_VIDEOS, true)
        }

    /**
     * The reader's last mute choice. Kept under a key of its own: it used to be written over the
     * mute setting, so a tap on a mute button silently flipped a switch in
     * Settings > Video. Until there has been a tap it is the starting state.
     */
    var isMuted: Boolean
        get() = sharedPreferences.getBoolean(
            SharedPreferencesUtils.REMEMBERED_MUTE_STATE, mutesByDefault)
        set(value) {
            // The post detail's mute button calls this on every tap, unlike the feed, which asks
            // first. Nothing is lost by skipping it with the option off: every read of isMuted is
            // already behind the same condition.
            if (!rememberMuteOption) {
                return
            }
            sharedPreferences.edit()
                .putBoolean(SharedPreferencesUtils.REMEMBERED_MUTE_STATE, value)
                .apply()
        }

    var rememberMuteOption: Boolean
        get() = sharedPreferences.getBoolean(
            SharedPreferencesUtils.REMEMBER_MUTING_OPTION_IN_POST_FEED, false)
        set(value) {
            // Turning it on starts from the setting, not from whatever was tapped long ago.
            sharedPreferences.edit()
                .putBoolean(SharedPreferencesUtils.REMEMBER_MUTING_OPTION_IN_POST_FEED, value)
                .remove(SharedPreferencesUtils.REMEMBERED_MUTE_STATE)
                .apply()
        }

    /** Drops the remembered choice, so [isMuted] follows "Mute Videos" again. */
    fun forgetRememberedMute() {
        sharedPreferences.edit().remove(SharedPreferencesUtils.REMEMBERED_MUTE_STATE).apply()
    }

    fun getMasterMutingOption(): Boolean? = if (rememberMuteOption) isMuted else null

    fun startsMuted(): Boolean = getMasterMutingOption() ?: mutesByDefault
}
