package ml.docilealligator.infinityforreddit.customviews.compose

import android.content.res.Resources
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.font.TextSize

val LocalAppTheme = staticCompositionLocalOf<CustomThemeWrapper> {
    error("No default theme values")
}

val LocalTypography = staticCompositionLocalOf<Typography> {
    error("No default typography values")
}

class Typography(
    val fontSize: FontSize,
    val titleFontSize: TitleFontSize,
    val contentFontSize: ContentFontSize
)

class FontSize(
    val default: TextUnit,
    val size10: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

class TitleFontSize(
    val default: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

class ContentFontSize(
    val default: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

@Composable
fun AppTheme(themeType: Int, content: @Composable () -> Unit) {
    val theme = LocalContext.current.theme
    val typography = remember(theme) { getTypography(theme) }

    val customThemeWrapper = remember(themeType) {
        CustomThemeWrapper().apply { setThemeType(themeType) }
    }

    CompositionLocalProvider(
        LocalAppTheme provides customThemeWrapper,
        LocalTypography provides typography
    ) {
        MaterialTheme {
            content()
        }
    }
}

/** The text sizes of the activity's theme, which has the chosen [TextSize] steps applied. */
private fun getTypography(theme: Resources.Theme): Typography {
    fun size(@AttrRes attribute: Int): TextUnit {
        val value = TypedValue()
        theme.resolveAttribute(attribute, value, true)
        // The text size styles give every size in sp.
        return TypedValue.complexToFloat(value.data).sp
    }

    return Typography(
        FontSize(
            size(R.attr.font_default), size(R.attr.font_10), size(R.attr.font_12),
            size(R.attr.font_16), size(R.attr.font_18), size(R.attr.font_20)
        ),
        TitleFontSize(
            size(R.attr.title_font_default), size(R.attr.title_font_12), size(R.attr.title_font_16),
            size(R.attr.title_font_18), size(R.attr.title_font_20)
        ),
        ContentFontSize(
            size(R.attr.content_font_default), size(R.attr.content_font_12), size(R.attr.content_font_16),
            size(R.attr.content_font_18), size(R.attr.content_font_20)
        )
    )
}
