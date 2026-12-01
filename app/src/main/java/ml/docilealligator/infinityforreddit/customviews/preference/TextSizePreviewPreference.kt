package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.util.AttributeSet
import android.widget.TextView
import androidx.preference.PreferenceViewHolder
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R

/**
 * A sample post and comment drawn with the activity's text sizes, so it shows the chosen sizes as
 * soon as the settings screen is recreated with them.
 */
class TextSizePreviewPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : androidx.preference.Preference(context, attrs) {

    private val customThemeWrapper = (context.applicationContext as? Infinity)?.customThemeWrapper

    init {
        layoutResource = R.layout.preference_text_size_preview
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val colors = customThemeWrapper ?: return
        fun color(id: Int, color: Int) = (holder.findViewById(id) as TextView).setTextColor(color)
        color(R.id.text_size_preview_label, colors.secondaryTextColor)
        color(R.id.text_size_preview_title, colors.postTitleColor)
        color(R.id.text_size_preview_post, colors.postContentColor)
        color(R.id.text_size_preview_author, colors.secondaryTextColor)
        color(R.id.text_size_preview_comment, colors.commentColor)
    }
}
