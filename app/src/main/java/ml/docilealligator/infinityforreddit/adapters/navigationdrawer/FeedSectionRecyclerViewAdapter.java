package ml.docilealligator.infinityforreddit.adapters.navigationdrawer;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding;
import ml.docilealligator.infinityforreddit.feed.MainFeed;

/** The main page's feeds, listed first in the navigation drawer. */
class FeedSectionRecyclerViewAdapter extends RecyclerView.Adapter<MenuItemViewHolder> {

    private final CustomThemeWrapper customThemeWrapper;
    private final NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener itemClickListener;

    FeedSectionRecyclerViewAdapter(CustomThemeWrapper customThemeWrapper,
                                   NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener itemClickListener) {
        this.customThemeWrapper = customThemeWrapper;
        this.itemClickListener = itemClickListener;
    }

    @NonNull
    @Override
    public MenuItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new MenuItemViewHolder(ItemNavDrawerMenuItemBinding
                .inflate(LayoutInflater.from(parent.getContext()), parent, false), customThemeWrapper);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuItemViewHolder holder, int position) {
        MainFeed feed = MainFeed.values()[position];
        holder.binding.textViewItemNavDrawerMenuItem.setText(feed.getTitle());
        holder.binding.imageViewItemNavDrawerMenuItem.setImageResource(feed.getIcon());
        holder.itemView.setOnClickListener(view -> itemClickListener.onFeedClick(feed));
    }

    @Override
    public int getItemCount() {
        return MainFeed.values().length;
    }
}
