package ml.docilealligator.infinityforreddit.settings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.customviews.preference.ThemedPreferenceFragmentCompat;
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import org.greenrobot.eventbus.EventBus;

/** The text size settings. */
public class FontPreferenceFragment extends ThemedPreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.font_preferences, rootKey);

        for (String key : new String[]{SharedPreferencesUtils.FONT_SIZE_KEY,
                SharedPreferencesUtils.TITLE_FONT_SIZE_KEY, SharedPreferencesUtils.CONTENT_FONT_SIZE_KEY}) {
            Preference preference = findPreference(key);
            if (preference != null) {
                // Every screen, this one included, is rebuilt to draw with the new size.
                preference.setOnPreferenceChangeListener((changed, newValue) -> {
                    // Posted, so the new value is stored before anything reads it.
                    new Handler(Looper.getMainLooper()).post(
                            () -> EventBus.getDefault().post(new RecreateActivityEvent()));
                    return true;
                });
            }
        }
    }
}
