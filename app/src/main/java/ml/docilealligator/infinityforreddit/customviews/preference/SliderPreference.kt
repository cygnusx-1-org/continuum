package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.TypedArray
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.widget.ImageView
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.Preference.SummaryProvider
import androidx.preference.PreferenceViewHolder
import com.google.android.material.slider.Slider
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.utils.deriveContrastingColor

open class SliderPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    var min: Int
    var max: Int
    var stepSize: Int
    var defaultValue: Int = 0
    private val customThemeWrapper: CustomThemeWrapper?

    init {
        layoutResource = R.layout.preference_slider
        val app = context.applicationContext
        if (app is Infinity) {
            customThemeWrapper = app.customThemeWrapper
        } else {
            customThemeWrapper = null
        }

        summaryProvider = SummaryProvider<SliderPreference> { preference ->
            preference.formatValue(preference.readValue())
        }

        context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.SliderPreference,
            0, 0
        ).let {
            try {
                min = it.getInt(R.styleable.SliderPreference_sliderMin, 0)
                max = it.getInt(R.styleable.SliderPreference_sliderMax, 100)
                stepSize = it.getInt(R.styleable.SliderPreference_sliderStepSize, 1)
            } finally {
                it.recycle()
            }
        }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)

        val slider = holder.findViewById(R.id.slider_preference_slider) as? Slider
        slider?.apply {
            // The row is recycled between preferences, so drop what the last one attached.
            clearOnChangeListeners()
            clearOnSliderTouchListeners()
            valueFrom = min.toFloat()
            valueTo = max.toFloat()
            stepSize = this@SliderPreference.stepSize.toFloat()
            value = readValue().toFloat()
            setLabelFormatter { formatValue(it.toInt()) }

            var dragging = false
            addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
                override fun onStartTrackingTouch(slider: Slider) {
                    dragging = true
                }

                override fun onStopTrackingTouch(slider: Slider) {
                    dragging = false
                    commit(slider.value.toInt())
                }
            })
            // Changes made without touching, by keyboard or an accessibility service.
            addOnChangeListener { _, newValue, fromUser ->
                if (fromUser && !dragging) {
                    commit(newValue.toInt())
                }
            }
        }

        val iconImageView = holder.findViewById(android.R.id.icon)
        val titleTextView = holder.findViewById(android.R.id.title)
        val summaryTextView = holder.findViewById(android.R.id.summary)

        customThemeWrapper?.let {
            if (iconImageView is ImageView) {
                if (isEnabled) {
                    iconImageView.setColorFilter(
                        it.primaryIconColor,
                        PorterDuff.Mode.SRC_IN
                    )
                } else {
                    iconImageView.setColorFilter(
                        it.secondaryTextColor,
                        PorterDuff.Mode.SRC_IN
                    )
                }
            }
            if (titleTextView is TextView) {
                titleTextView.setTextColor(it.primaryTextColor)
            }
            if (summaryTextView is TextView) {
                summaryTextView.setTextColor(it.secondaryTextColor)
            }

            slider?.thumbTintList = ColorStateList.valueOf(it.colorAccent)
            slider?.trackActiveTintList = ColorStateList.valueOf(it.colorAccent)
            slider?.trackInactiveTintList = ColorStateList.valueOf(deriveContrastingColor(it.colorAccent))
        }
    }

    protected open fun readValue(): Int = getPersistedInt(defaultValue)

    protected open fun writeValue(value: Int) {
        persistInt(value)
    }

    protected open fun formatValue(value: Int): String = value.toString()

    private fun commit(value: Int) {
        if (value != readValue() && callChangeListener(value)) {
            writeValue(value)
            notifyChanged()
        }
    }

    override fun onSetInitialValue(defaultValue: Any?) {
        if (defaultValue is Int) {
            this.defaultValue = defaultValue
        } else {
            this.defaultValue = 0
        }
        notifyChanged()
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any? {
        return a.getInt(index, 0)
    }

    fun setSummaryTemplate(stringResId: Int) {
        summaryProvider = SummaryProvider<SliderPreference> { preference ->
            context.getString(
                stringResId,
                preference.getPersistedInt(defaultValue))
        }
    }
}