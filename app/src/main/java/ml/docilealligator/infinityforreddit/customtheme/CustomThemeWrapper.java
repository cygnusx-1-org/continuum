package ml.docilealligator.infinityforreddit.customtheme;


import android.graphics.Color;

public class CustomThemeWrapper {
    public static final int LIGHT = 0;
    public static final int DARK = 1;
    public static final int AMOLED = 2;

    private int themeType;

    private int getDefaultColor(String normalHex, String darkHex, String amoledDarkHex) {
        switch (themeType) {
            case DARK:
                return Color.parseColor(darkHex);
            case AMOLED:
                return Color.parseColor(amoledDarkHex);
            default:
                return Color.parseColor(normalHex);
        }
    }

    public int getThemeType() {
        return themeType;
    }

    public void setThemeType(int themeType) {
        this.themeType = themeType;
    }

    public int getColorPrimary() {
        return getDefaultColor("#0336FF", "#242424", "#000000");
    }

    public int getColorPrimaryDark() {
        return getDefaultColor("#002BF0", "#121212", "#000000");
    }

    public int getColorAccent() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getColorPrimaryLightTheme() {
        return getDefaultColor("#0336FF", "#0336FF", "#0336FF");
    }

    public int getPrimaryTextColor() {
        return getDefaultColor("#000000", "#FFFFFF", "#FFFFFF");
    }

    public int getSecondaryTextColor() {
        return getDefaultColor("#8A000000", "#B3FFFFFF", "#B3FFFFFF");
    }

    public int getPostTitleColor() {
        return getDefaultColor("#000000", "#FFFFFF", "#FFFFFF");
    }

    public int getPostContentColor() {
        return getDefaultColor("#8A000000", "#B3FFFFFF", "#B3FFFFFF");
    }

    public int getReadPostTitleColor() {
        return getDefaultColor("#9D9D9D", "#979797", "#979797");
    }

    public int getReadPostContentColor() {
        return getDefaultColor("#9D9D9D", "#979797", "#979797");
    }

    public int getCommentColor() {
        return getDefaultColor("#000000", "#FFFFFF", "#FFFFFF");
    }

    public int getButtonTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getBackgroundColor() {
        return getDefaultColor("#FFFFFF", "#121212", "#000000");
    }

    public int getCardViewBackgroundColor() {
        return getDefaultColor("#FFFFFF", "#242424", "#000000");
    }

    public int getReadPostCardViewBackgroundColor() {
        return getDefaultColor("#F5F5F5", "#101010", "#000000");
    }

    public int getFilledCardViewBackgroundColor() {
        return getDefaultColor("#EDF6FD", "#242424", "#000000");
    }

    public int getReadPostFilledCardViewBackgroundColor() {
        return getDefaultColor("#F5F5F5", "#101010", "#000000");
    }

    public int getCommentBackgroundColor() {
        return getDefaultColor("#FFFFFF", "#242424", "#000000");
    }

    public int getPrimaryIconColor() {
        return getDefaultColor("#000000", "#FFFFFF", "#FFFFFF");
    }

    public int getPostIconAndInfoColor() {
        return getDefaultColor("#8A000000", "#B3FFFFFF", "#B3FFFFFF");
    }

    public int getCommentIconAndInfoColor() {
        return getDefaultColor("#8A000000", "#B3FFFFFF", "#B3FFFFFF");
    }

    public int getToolbarPrimaryTextAndIconColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getToolbarSecondaryTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getCircularProgressBarBackground() {
        return getDefaultColor("#FFFFFF", "#242424", "#000000");
    }

    public int getMediaIndicatorIconColor() {
        return getDefaultColor("#FFFFFF", "#000000", "#000000");
    }

    public int getMediaIndicatorBackgroundColor() {
        return getDefaultColor("#000000", "#FFFFFF", "#FFFFFF");
    }

    public int getTabLayoutWithExpandedCollapsingToolbarTabBackground() {
        return getDefaultColor("#FFFFFF", "#242424", "#000000");
    }

    public int getTabLayoutWithExpandedCollapsingToolbarTextColor() {
        return getDefaultColor("#0336FF", "#FFFFFF", "#FFFFFF");
    }

    public int getTabLayoutWithExpandedCollapsingToolbarTabIndicator() {
        return getDefaultColor("#0336FF", "#FFFFFF", "#FFFFFF");
    }

    public int getTabLayoutWithCollapsedCollapsingToolbarTabBackground() {
        return getDefaultColor("#0336FF", "#242424", "#000000");
    }

    public int getTabLayoutWithCollapsedCollapsingToolbarTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getTabLayoutWithCollapsedCollapsingToolbarTabIndicator() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getUpvoted() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getDownvoted() {
        return getDefaultColor("#007DDE", "#007DDE", "#007DDE");
    }

    public int getPostTypeBackgroundColor() {
        return getDefaultColor("#002BF0", "#0336FF", "#0336FF");
    }

    public int getPostTypeTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getTextTypeBackgroundColor() {
        return getDefaultColor("#6A737D", "#6A737D", "#6A737D");
    }

    public int getImageTypeBackgroundColor() {
        return getDefaultColor("#2EA44F", "#2EA44F", "#2EA44F");
    }

    public int getLinkTypeBackgroundColor() {
        return getDefaultColor("#0969DA", "#0969DA", "#0969DA");
    }

    public int getVideoTypeBackgroundColor() {
        return getDefaultColor("#CF222E", "#CF222E", "#CF222E");
    }

    public int getGifTypeBackgroundColor() {
        return getDefaultColor("#BF3989", "#BF3989", "#BF3989");
    }

    public int getGalleryTypeBackgroundColor() {
        return getDefaultColor("#8250DF", "#8250DF", "#8250DF");
    }

    public int getSpoilerBackgroundColor() {
        return getDefaultColor("#EE02EB", "#EE02EB", "#EE02EB");
    }

    public int getSpoilerTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getNsfwBackgroundColor() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getNsfwTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getFlairBackgroundColor() {
        return getDefaultColor("#00AA8C", "#00AA8C", "#00AA8C");
    }

    public int getFlairTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getArchivedIconTint() {
        return getDefaultColor("#B4009F", "#B4009F", "#B4009F");
    }

    public int getLockedIconTint() {
        return getDefaultColor("#EE7302", "#EE7302", "#EE7302");
    }

    public int getCrosspostIconTint() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getUpvoteRatioIconTint() {
        return getDefaultColor("#0256EE", "#0256EE", "#0256EE");
    }

    public int getStickiedPostIconTint() {
        return getDefaultColor("#002BF0", "#0336FF", "#0336FF");
    }

    public int getNoPreviewPostTypeIconTint() {
        return getDefaultColor("#808080", "#808080", "#808080");
    }

    public int getSubscribed() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getUnsubscribed() {
        return getDefaultColor("#002BF0", "#0336FF", "#0336FF");
    }

    public int getUsername() {
        return getDefaultColor("#002BF0", "#1E88E5", "#1E88E5");
    }

    public int getSubreddit() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getAuthorFlairTextColor() {
        return getDefaultColor("#EE02C4", "#EE02C4", "#EE02C4");
    }

    public int getSubmitter() {
        return getDefaultColor("#EE8A02", "#EE8A02", "#EE8A02");
    }

    public int getModerator() {
        return getDefaultColor("#00BA81", "#00BA81", "#00BA81");
    }

    public int getCurrentUser() {
        return getDefaultColor("#00D5EA", "#00D5EA", "#00D5EA");
    }

    public int getSingleCommentThreadBackgroundColor() {
        return getDefaultColor("#B3E5F9", "#123E77", "#123E77");
    }

    public int getUnreadMessageBackgroundColor() {
        return getDefaultColor("#B3E5F9", "#123E77", "#123E77");
    }

    public int getDividerColor() {
        return getDefaultColor("#E0E0E0", "#69666C", "#69666C");
    }

    public int getNoPreviewPostTypeBackgroundColor() {
        return getDefaultColor("#E0E0E0", "#424242", "#424242");
    }

    public int getVoteAndReplyUnavailableButtonColor() {
        return getDefaultColor("#F0F0F0", "#3C3C3C", "#3C3C3C");
    }

    public int getCommentVerticalBarColor1() {
        return getDefaultColor("#0336FF", "#0336FF", "#0336FF");
    }

    public int getCommentVerticalBarColor2() {
        return getDefaultColor("#EE02BE", "#C300B3", "#C300B3");
    }

    public int getCommentVerticalBarColor3() {
        return getDefaultColor("#02DFEE", "#00B8DA", "#00B8DA");
    }

    public int getCommentVerticalBarColor4() {
        return getDefaultColor("#EED502", "#EDCA00", "#EDCA00");
    }

    public int getCommentVerticalBarColor5() {
        return getDefaultColor("#EE0220", "#EE0219", "#EE0219");
    }

    public int getCommentVerticalBarColor6() {
        return getDefaultColor("#02EE6E", "#00B925", "#00B925");
    }

    public int getCommentVerticalBarColor7() {
        return getDefaultColor("#EE4602", "#EE4602", "#EE4602");
    }

    public int getFABIconColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getChipTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getLinkColor() {
        return getDefaultColor("#FF1868", "#FF1868", "#FF1868");
    }

    public int getReceivedMessageTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getSentMessageTextColor() {
        return getDefaultColor("#FFFFFF", "#FFFFFF", "#FFFFFF");
    }

    public int getReceivedMessageBackgroundColor() {
        return getDefaultColor("#4185F4", "#4185F4", "#4185F4");
    }

    public int getSentMessageBackgroundColor() {
        return getDefaultColor("#31BF7D", "#31BF7D", "#31BF7D");
    }

    public int getSendMessageIconColor() {
        return getDefaultColor("#4185F4", "#4185F4", "#4185F4");
    }

    public int getFullyCollapsedCommentBackgroundColor() {
        return Color.TRANSPARENT;
    }

    public int getNavBarColor() {
        return getDefaultColor("#FFFFFF", "#121212", "#000000");
    }

    public boolean isLightStatusBar() {
        return false;
    }

    public boolean isLightNavBar() {
        return themeType == LIGHT;
    }

    public boolean isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface() {
        return themeType == LIGHT;
    }
}
