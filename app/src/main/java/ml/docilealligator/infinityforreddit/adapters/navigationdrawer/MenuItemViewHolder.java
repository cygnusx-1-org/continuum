package ml.docilealligator.infinityforreddit.adapters.navigationdrawer;

import android.graphics.PorterDuff;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding;

/** An icon and a label: one tappable row of the navigation drawer. */
class MenuItemViewHolder extends RecyclerView.ViewHolder {
    final ItemNavDrawerMenuItemBinding binding;

    MenuItemViewHolder(@NonNull ItemNavDrawerMenuItemBinding binding, CustomThemeWrapper customThemeWrapper) {
        super(binding.getRoot());
        this.binding = binding;
        binding.textViewItemNavDrawerMenuItem.setTextColor(customThemeWrapper.getPrimaryTextColor());
        binding.imageViewItemNavDrawerMenuItem.setColorFilter(customThemeWrapper.getPrimaryIconColor(), PorterDuff.Mode.SRC_IN);
    }
}
