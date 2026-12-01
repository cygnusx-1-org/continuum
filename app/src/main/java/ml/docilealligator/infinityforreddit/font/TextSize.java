package ml.docilealligator.infinityforreddit.font;

import android.content.SharedPreferences;
import android.content.res.Resources;
import androidx.annotation.Nullable;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;

/**
 * The text size steps, smallest first. Menus and labels, post titles, and posts and comments are
 * each set to one of them. The names are what the settings store.
 */
public enum TextSize {
    XSmall(R.style.FontStyle_XSmall, R.style.TitleFontStyle_XSmall, R.style.ContentFontStyle_XSmall),
    Small(R.style.FontStyle_Small, R.style.TitleFontStyle_Small, R.style.ContentFontStyle_Small),
    Normal(R.style.FontStyle_Normal, R.style.TitleFontStyle_Normal, R.style.ContentFontStyle_Normal),
    Large(R.style.FontStyle_Large, R.style.TitleFontStyle_Large, R.style.ContentFontStyle_Large),
    XLarge(R.style.FontStyle_XLarge, R.style.TitleFontStyle_XLarge, R.style.ContentFontStyle_XLarge),
    XXLarge(R.style.FontStyle_XXLarge, R.style.TitleFontStyle_XXLarge, R.style.ContentFontStyle_XXLarge);

    private final int interfaceStyle;
    private final int titleStyle;
    private final int contentStyle;

    TextSize(int interfaceStyle, int titleStyle, int contentStyle) {
        this.interfaceStyle = interfaceStyle;
        this.titleStyle = titleStyle;
        this.contentStyle = contentStyle;
    }

    /** The size a stored name stands for; the default size for an unknown name or none at all. */
    public static TextSize of(@Nullable String name) {
        for (TextSize size : values()) {
            if (size.name().equals(name)) {
                return size;
            }
        }
        return Normal;
    }

    /** Adds the three chosen sizes to {@code theme}. */
    public static void applyTo(Resources.Theme theme, SharedPreferences preferences) {
        theme.applyStyle(read(preferences, SharedPreferencesUtils.FONT_SIZE_KEY).interfaceStyle, true);
        theme.applyStyle(read(preferences, SharedPreferencesUtils.TITLE_FONT_SIZE_KEY).titleStyle, true);
        theme.applyStyle(read(preferences, SharedPreferencesUtils.CONTENT_FONT_SIZE_KEY).contentStyle, true);
    }

    private static TextSize read(SharedPreferences preferences, String key) {
        return of(preferences.getString(key, null));
    }
}
