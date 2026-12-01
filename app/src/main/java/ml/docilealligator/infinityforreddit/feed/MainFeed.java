package ml.docilealligator.infinityforreddit.feed;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import ml.docilealligator.infinityforreddit.R;

/**
 * The feeds the main page can show, in the order of its pages and of the navigation drawer. The
 * names are saved by "Resume where I left off".
 */
public enum MainFeed {
    HOME(R.string.home, R.drawable.ic_home_day_night_24dp, null),
    POPULAR(R.string.popular, R.drawable.ic_upvote_day_night_24dp, "popular"),
    ALL(R.string.all, R.drawable.ic_subreddit_day_night_24dp, "all");

    @StringRes
    private final int title;
    @DrawableRes
    private final int icon;
    @Nullable
    private final String subredditName;

    MainFeed(@StringRes int title, @DrawableRes int icon, @Nullable String subredditName) {
        this.title = title;
        this.icon = icon;
        this.subredditName = subredditName;
    }

    @StringRes
    public int getTitle() {
        return title;
    }

    @DrawableRes
    public int getIcon() {
        return icon;
    }

    /** The subreddit that makes up this feed, or null for the account's own front page. */
    @Nullable
    public String getSubredditName() {
        return subredditName;
    }
}
