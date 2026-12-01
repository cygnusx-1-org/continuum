package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.content.res.TypedArray
import android.util.AttributeSet
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.font.TextSize

/** A slider over the [TextSize] steps, stored as the chosen step's name. */
class TextSizePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SliderPreference(context, attrs) {

    private val stepNames = context.resources.getStringArray(R.array.text_size_names)

    init {
        min = 0
        max = TextSize.values().lastIndex
    }

    var size: TextSize
        get() = TextSize.of(getPersistedString(null))
        set(value) {
            persistString(value.name)
        }

    override fun readValue(): Int = size.ordinal

    override fun writeValue(value: Int) {
        size = TextSize.values()[value]
    }

    override fun formatValue(value: Int): String = stepNames[value]

    // The default is always the normal size, whatever the XML says.
    override fun onSetInitialValue(defaultValue: Any?) {
        notifyChanged()
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any? = null
}
