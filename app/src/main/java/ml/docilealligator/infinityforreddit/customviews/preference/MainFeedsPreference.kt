package ml.docilealligator.infinityforreddit.customviews.preference

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Collections
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver
import ml.docilealligator.infinityforreddit.feed.MainFeed
import ml.docilealligator.infinityforreddit.feed.MainFeedSettings

/**
 * The main page's feeds as a short list to reorder by dragging, each with a switch to hide it.
 *
 * Whichever shown feed is first is the one the app opens on. The last shown feed cannot be hidden:
 * a main page with nothing on it has nothing to open. Nothing here goes through the preference
 * framework's own storage; every change is written to [MainFeedSettings] straight away and
 * announced to the listener given to [attach].
 */
class MainFeedsPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Preference(context, attrs), CustomThemeWrapperReceiver {

    private var customThemeWrapper: CustomThemeWrapper? = null
    private var preferences: SharedPreferences? = null
    private var onChanged: Runnable? = null
    private val order = mutableListOf<MainFeed>()
    private val hidden = mutableSetOf<MainFeed>()
    private val adapter = FeedAdapter()
    private val touchHelper = ItemTouchHelper(object : ItemTouchHelper.Callback() {
        override fun getMovementFlags(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
        ) = makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0)

        override fun isLongPressDragEnabled() = false

        override fun isItemViewSwipeEnabled() = false

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder,
        ): Boolean {
            val from = viewHolder.bindingAdapterPosition
            val to = target.bindingAdapterPosition
            if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) {
                return false
            }
            Collections.swap(order, from, to)
            adapter.notifyItemMoved(from, to)
            return true
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, viewHolder)
            save()
            recyclerView.post { adapter.notifyItemRangeChanged(0, order.size, PAYLOAD_STATE) }
        }
    })

    init {
        layoutResource = R.layout.preference_main_feeds
        isSelectable = false
        isPersistent = false
    }

    /** Starts from what [preferences] hold; [onChanged] runs after every change is written. */
    fun attach(preferences: SharedPreferences, onChanged: Runnable) {
        this.preferences = preferences
        this.onChanged = onChanged
        order.clear()
        order.addAll(MainFeedSettings.order(preferences))
        hidden.clear()
        hidden.addAll(MainFeedSettings.hidden(preferences))
        adapter.notifyDataSetChanged()
    }

    override fun setCustomThemeWrapper(customThemeWrapper: CustomThemeWrapper?) {
        this.customThemeWrapper = customThemeWrapper
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.isDividerAllowedAbove = false
        holder.isDividerAllowedBelow = false
        customThemeWrapper?.let {
            (holder.findViewById(android.R.id.title) as? TextView)?.setTextColor(it.primaryTextColor)
            (holder.findViewById(android.R.id.summary) as? TextView)?.setTextColor(it.secondaryTextColor)
        }
        val recyclerView = holder.findViewById(R.id.recycler_view_main_feeds) as? RecyclerView ?: return
        if (recyclerView.adapter !== adapter) {
            recyclerView.layoutManager = LinearLayoutManager(context)
            recyclerView.itemAnimator = null
            recyclerView.adapter = adapter
            touchHelper.attachToRecyclerView(recyclerView)
        }
    }

    private fun save() {
        val preferences = preferences ?: return
        MainFeedSettings.write(preferences, order, hidden)
        onChanged?.run()
    }

    private inner class FeedAdapter : RecyclerView.Adapter<FeedViewHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = FeedViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_main_feed_setting, parent, false))

        override fun getItemCount() = order.size

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: FeedViewHolder, position: Int) {
            holder.show(order[position])
            customThemeWrapper?.let {
                holder.name.setTextColor(it.primaryTextColor)
                holder.opensFirst.setTextColor(it.secondaryTextColor)
                holder.handle.setColorFilter(it.primaryIconColor, PorterDuff.Mode.SRC_IN)
            }
            holder.handle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    touchHelper.startDrag(holder)
                }
                false
            }
            holder.switch.setOnClickListener {
                val current = order.getOrNull(holder.bindingAdapterPosition) ?: return@setOnClickListener
                if (holder.switch.isChecked) hidden.remove(current) else hidden.add(current)
                save()
                notifyItemRangeChanged(0, order.size, PAYLOAD_STATE)
            }
        }

        override fun onBindViewHolder(holder: FeedViewHolder, position: Int, payloads: List<Any>) {
            if (payloads.isEmpty()) {
                super.onBindViewHolder(holder, position, payloads)
            } else {
                holder.show(order[position])
            }
        }
    }

    private inner class FeedViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val handle: ImageView = itemView.findViewById(R.id.image_view_drag_handle_item_main_feed_setting)
        val name: TextView = itemView.findViewById(R.id.text_view_name_item_main_feed_setting)
        val opensFirst: TextView = itemView.findViewById(R.id.text_view_opens_first_item_main_feed_setting)
        val switch: MaterialSwitch = itemView.findViewById(R.id.switch_item_main_feed_setting)

        /** What a row shows, which depends on the other rows: the first shown feed opens first. */
        fun show(feed: MainFeed) {
            val shown = feed !in hidden
            val shownFeeds = order.filter { it !in hidden }
            name.setText(feed.title)
            name.alpha = if (shown) 1f else 0.5f
            switch.isChecked = shown
            opensFirst.visibility = if (shownFeeds.firstOrNull() == feed) View.VISIBLE else View.GONE
            val onlyOne = shown && shownFeeds.size == 1
            switch.isEnabled = !onlyOne
            switch.alpha = if (onlyOne) 0.5f else 1f
        }
    }

    private companion object {
        const val PAYLOAD_STATE = "state"
    }
}
