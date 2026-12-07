package ml.docilealligator.infinityforreddit.adapters.navigationdrawer;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.RequestManager;
import java.util.ArrayList;
import java.util.List;
import jp.wasabeef.glide.transformations.RoundedCornersTransformation;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.activities.BaseActivity;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerAccountBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding;

@SuppressWarnings("NullAway.Init")
public class AccountManagementSectionRecyclerViewAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_ACCOUNT = 1;
    private static final int VIEW_TYPE_MENU_ITEM = 2;
    /** Add an account, Anonymous, Web login (or Web log out) and Log out. */
    private static final int LOGGED_IN_MENU_ITEMS = 4;
    /** Where Web login sits among the menu items that follow the accounts. */
    private static final int WEB_LOGIN_MENU_ITEM = 2;

    private final BaseActivity baseActivity;
    private ArrayList<Account> accounts;
    private final RequestManager glide;
    private final int primaryTextColor;
    private final int primaryIconColor;
    private final boolean isLoggedIn;
    /** Whether the account has its Web login, which turns Web login into Web log out. */
    private boolean webLoggedIn;
    private final NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener itemClickListener;

    public AccountManagementSectionRecyclerViewAdapter(BaseActivity baseActivity, CustomThemeWrapper customThemeWrapper,
                                                       RequestManager glide, boolean isLoggedIn,
                                                       NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener itemClickListener) {
        this.baseActivity = baseActivity;
        this.glide = glide;
        primaryTextColor = customThemeWrapper.getPrimaryTextColor();
        primaryIconColor = customThemeWrapper.getPrimaryIconColor();
        this.isLoggedIn = isLoggedIn;
        this.itemClickListener = itemClickListener;
    }

    @Override
    public int getItemViewType(int position) {
        if (position >= accounts.size()) {
            return VIEW_TYPE_MENU_ITEM;
        } else {
            return VIEW_TYPE_ACCOUNT;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_ACCOUNT) {
            return new AccountViewHolder(ItemNavDrawerAccountBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        return new MenuItemViewHolder(ItemNavDrawerMenuItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof AccountViewHolder) {
            glide.load(accounts.get(position).getProfileImageUrl())
                    .error(glide.load(R.drawable.subreddit_default_icon))
                    .transform(new RoundedCornersTransformation(128, 0))
                    .into(((AccountViewHolder) holder).binding.profileImageItemAccount);
            ((AccountViewHolder) holder).binding.usernameTextViewItemAccount.setText(accounts.get(position).getAccountName());
        } else if (holder instanceof MenuItemViewHolder) {
            int stringId = 0;
            int drawableId = 0;

            if (isLoggedIn) {
                int offset = accounts == null ? 0 : accounts.size();
                if (position == offset) {
                    stringId = R.string.add_account;
                    drawableId = R.drawable.ic_add_circle_outline_day_night_24dp;
                } else if (position == offset + 1) {
                    stringId = R.string.anonymous_account;
                    drawableId = R.drawable.ic_anonymous_day_night_24dp;
                } else if (position == offset + WEB_LOGIN_MENU_ITEM) {
                    // The account's own reddit.com sign-in, which Popular by country needs.
                    if (webLoggedIn) {
                        stringId = R.string.web_log_out;
                        drawableId = R.drawable.ic_logout_24dp;
                    } else {
                        stringId = R.string.web_login;
                        drawableId = R.drawable.ic_login_24dp;
                    }
                } else if (position == offset + 3) {
                    stringId = R.string.log_out;
                    drawableId = R.drawable.ic_log_out_day_night_24dp;
                }
            } else {
                stringId = R.string.add_account;
                drawableId = R.drawable.ic_add_circle_outline_day_night_24dp;
            }

            if (stringId != 0) {
                ((MenuItemViewHolder) holder).binding.textViewItemNavDrawerMenuItem.setText(stringId);
                ((MenuItemViewHolder) holder).binding.imageViewItemNavDrawerMenuItem.setImageDrawable(ContextCompat.getDrawable(baseActivity, drawableId));
            }
            int finalStringId = stringId;
            holder.itemView.setOnClickListener(view -> itemClickListener.onMenuClick(finalStringId));
            holder.itemView.setOnLongClickListener(view -> {
                itemClickListener.onMenuLongClick(finalStringId);
                return true;
            });
        }
    }

    @Override
    public int getItemCount() {
        if (isLoggedIn) {
            if (accounts != null && !accounts.isEmpty()) {
                return LOGGED_IN_MENU_ITEMS + accounts.size();
            } else {
                return LOGGED_IN_MENU_ITEMS;
            }
        } else {
            if (accounts != null && !accounts.isEmpty()) {
                return 1 + accounts.size();
            } else {
                return 1;
            }
        }
    }

    public void setWebLoggedIn(boolean webLoggedIn) {
        if (this.webLoggedIn == webLoggedIn) {
            // The observer feeding this emits on registration too.
            return;
        }
        this.webLoggedIn = webLoggedIn;
        if (isLoggedIn) {
            notifyItemChanged((accounts == null ? 0 : accounts.size()) + WEB_LOGIN_MENU_ITEM);
        }
    }

    public void changeAccountsDataset(List<Account> accounts) {
        this.accounts = (ArrayList<Account>) accounts;
        notifyDataSetChanged();
    }

    class AccountViewHolder extends RecyclerView.ViewHolder {
        ItemNavDrawerAccountBinding binding;

        AccountViewHolder(@NonNull ItemNavDrawerAccountBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            if (baseActivity.typeface != null) {
                binding.usernameTextViewItemAccount.setTypeface(baseActivity.typeface);
            }
            binding.usernameTextViewItemAccount.setTextColor(primaryTextColor);

            itemView.setOnClickListener(view ->
                    itemClickListener.onAccountClick(accounts.get(getBindingAdapterPosition()).getAccountName()));

            itemView.setOnLongClickListener(view -> {
                itemClickListener.onAccountLongClick(accounts.get(getBindingAdapterPosition()).getAccountName());
                return true;
            });
        }
    }

    class MenuItemViewHolder extends RecyclerView.ViewHolder {
        ItemNavDrawerMenuItemBinding binding;

        MenuItemViewHolder(@NonNull ItemNavDrawerMenuItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            if (baseActivity.typeface != null) {
                binding.textViewItemNavDrawerMenuItem.setTypeface(baseActivity.typeface);
            }
            binding.textViewItemNavDrawerMenuItem.setTextColor(primaryTextColor);
            binding.imageViewItemNavDrawerMenuItem.setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN);
        }
    }
}
