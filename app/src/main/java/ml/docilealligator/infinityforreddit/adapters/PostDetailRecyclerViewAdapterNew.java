package ml.docilealligator.infinityforreddit.adapters;

import static ml.docilealligator.infinityforreddit.activities.CommentActivity.WRITE_COMMENT_REQUEST_CODE;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.Spanned;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.media3.common.C;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.util.Util;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.DefaultTimeBar;
import androidx.media3.ui.PlayerView;
import androidx.media3.ui.TimeBar;
import androidx.media3.ui.TrackSelectionDialogBuilder;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.button.MaterialButton;
import com.google.common.collect.ImmutableList;
import com.libRG.CustomTextView;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.MarkwonPlugin;
import io.noties.markwon.core.MarkwonTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import javax.inject.Provider;
import jp.wasabeef.glide.transformations.BlurTransformation;
import jp.wasabeef.glide.transformations.RoundedCornersTransformation;
import ml.docilealligator.infinityforreddit.FetchVideoLinkListener;
import ml.docilealligator.infinityforreddit.PostGalleryGridLayoutItemDecoration;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.RedditDataRoomDatabase;
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.activities.BaseActivity;
import ml.docilealligator.infinityforreddit.activities.CommentActivity;
import ml.docilealligator.infinityforreddit.activities.FilteredPostsActivity;
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity;
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity;
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity;
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity;
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity;
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity;
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity;
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity;
import ml.docilealligator.infinityforreddit.apis.StreamableAPI;
import ml.docilealligator.infinityforreddit.asynctasks.LoadSubredditIcon;
import ml.docilealligator.infinityforreddit.asynctasks.LoadUserData;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.ShareBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment;
import ml.docilealligator.infinityforreddit.comment.Comment;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.customviews.AspectRatioGifImageView;
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed;
import ml.docilealligator.infinityforreddit.customviews.MaxHeightSquareFrameLayout;
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector;
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator;
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface;
import ml.docilealligator.infinityforreddit.customviews.SwipeLockLinearLayoutManager;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailGalleryBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailImageAndGifAutoplayBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailLinkBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailNoPreviewBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailTextBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAndGifPreviewBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAutoplayBinding;
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAutoplayLegacyControllerBinding;
import ml.docilealligator.infinityforreddit.fragments.ViewPostDetailFragmentNew;
import ml.docilealligator.infinityforreddit.localsaved.LocalSaved;
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager;
import ml.docilealligator.infinityforreddit.markdown.CustomMarkwonAdapter;
import ml.docilealligator.infinityforreddit.markdown.EvenBetterLinkMovementMethod;
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils;
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext;
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces;
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor;
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin;
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry;
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin;
import ml.docilealligator.infinityforreddit.markdown.video.VideoEntry;
import ml.docilealligator.infinityforreddit.markdown.video.VideoPlugin;
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia;
import ml.docilealligator.infinityforreddit.post.FetchShortClipVideo;
import ml.docilealligator.infinityforreddit.post.FetchStreamableVideo;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.post.PostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification;
import ml.docilealligator.infinityforreddit.readpost.ReadPostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils;
import ml.docilealligator.infinityforreddit.thing.MediaMetadata;
import ml.docilealligator.infinityforreddit.thing.SaveThing;
import ml.docilealligator.infinityforreddit.thing.StreamableVideo;
import ml.docilealligator.infinityforreddit.thing.VoteThing;
import ml.docilealligator.infinityforreddit.user.UserMarkChanges;
import ml.docilealligator.infinityforreddit.user.UserMarks;
import ml.docilealligator.infinityforreddit.user.UserTags;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils;
import ml.docilealligator.infinityforreddit.utils.PostComments;
import ml.docilealligator.infinityforreddit.utils.SavedPostCacheNotifier;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils;
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon;
import ml.docilealligator.infinityforreddit.utils.UserTagChip;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.videoautoplay.CacheManager;
import ml.docilealligator.infinityforreddit.videoautoplay.ExoCreator;
import ml.docilealligator.infinityforreddit.videoautoplay.ExoPlayerViewHelper;
import ml.docilealligator.infinityforreddit.videoautoplay.Playable;
import ml.docilealligator.infinityforreddit.videoautoplay.ToroPlayer;
import ml.docilealligator.infinityforreddit.videoautoplay.ToroUtil;
import ml.docilealligator.infinityforreddit.videoautoplay.media.PlaybackInfo;
import ml.docilealligator.infinityforreddit.videoautoplay.media.VolumeInfo;
import ml.docilealligator.infinityforreddit.videoautoplay.widget.Container;
import okhttp3.OkHttpClient;
import pl.droidsonroids.gif.GifImageView;
import retrofit2.Call;
import retrofit2.Retrofit;

@SuppressWarnings("NullAway.Init")
public class PostDetailRecyclerViewAdapterNew extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements CacheManager {
    private static final int VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY = 1;
    private static final int VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW = 2;
    private static final int VIEW_TYPE_POST_DETAIL_IMAGE = 3;
    private static final int VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY = 4;
    private static final int VIEW_TYPE_POST_DETAIL_LINK = 5;
    private static final int VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK = 6;
    private static final int VIEW_TYPE_POST_DETAIL_GALLERY = 7;
    private static final int VIEW_TYPE_POST_DETAIL_TEXT_TYPE = 8;
    private final BaseActivity mActivity;
    private final ViewPostDetailFragmentNew mFragment;
    private final Executor mExecutor;
    private final Retrofit mRetrofit;
    private final Retrofit mOauthRetrofit;
    private final Provider<StreamableAPI> mStreamableApiProvider;
    private final OkHttpClient mShortClipOkHttpClient;
    private final OkHttpClient mImageHostOkHttpClient;
    private final RedditDataRoomDatabase mRedditDataRoomDatabase;
    private final SharedPreferences mPostHistorySharedPreferences;
    private final VideoMuteManager mVideoMuteManager;
    private final RequestManager mGlide;
    private final SaveMemoryCenterInisdeDownsampleStrategy mSaveMemoryCenterInsideDownsampleStrategy;
    private final EmoteCloseBracketInlineProcessor mEmoteCloseBracketInlineProcessor;
    private final EmotePlugin mEmotePlugin;
    private final CommentFaces mCommentFaces;
    private final ImageAndGifPlugin mImageAndGifPlugin;
    private final VideoPlugin mVideoPlugin;
    private final Markwon mPostDetailMarkwon;
    private final ImageAndGifEntry mImageAndGifEntry;
    private final VideoEntry mVideoEntry;
    private final CustomMarkwonAdapter mMarkwonAdapter;
    @Nullable
    private final String mAccessToken;
    private final String mAccountName;
    @Nullable
    private Post mPost;
    private final Locale mLocale;
    private boolean mNeedBlurNsfw;
    private boolean mDoNotBlurNsfwInNsfwSubreddits;
    private boolean mNeedBlurSpoiler;
    private final boolean mVoteButtonsOnTheRight;
    private final boolean mDecodeNatoBinary;
    private final boolean mShowElapsedTime;
    private final String mTimeFormatPattern;
    private final boolean mShowAbsoluteNumberOfVotes;
    private boolean mAutoplay = false;
    private final boolean mAutoplayNsfwVideos;
    private final double mStartAutoplayVisibleAreaOffset;
    private boolean mDataSavingMode;
    private final boolean mDisableImagePreview;
    private final boolean mOnlyDisablePreviewInVideoAndGifPosts;
    private final boolean mHidePostType;
    private final boolean mHideNsfwBadge;
    private final boolean mHidePostFlair;
    private final boolean mHideUpvoteRatio;
    private final boolean mHideSubredditAndUserPrefix;
    private final boolean mHideTheNumberOfVotes;
    private final boolean mHideVoteButtons;
    private final boolean mHideTheNumberOfComments;
    private final boolean mShowGalleryMediaAsGrid;
    private final boolean mSeparatePostAndComments;
    private final boolean mLegacyAutoplayVideoControllerUI;
    private final boolean mEasierToWatchInFullScreen;
    private final boolean mDisableProfileAvatarAnimation;
    private final boolean mShowToolbarItemsBasedOnSpace;
    private final int mDataSavingModeDefaultResolution;
    private final int mNonDataSavingModeDefaultResolution;
    private final int mMaxResolution;
    private final PostDetailRecyclerViewAdapterCallback mPostDetailRecyclerViewAdapterCallback;
    private Supplier<ArrayList<Comment>> mCommentsSupplier;
    private int itemWidth;

    private final int mColorAccent;
    private final int mCardViewColor;
    private final int mSecondaryTextColor;
    private final int mPostTitleColor;
    private final int mPrimaryTextColor;
    private final int mTextTypeBackgroundColor;
    private final int mImageTypeBackgroundColor;
    private final int mLinkTypeBackgroundColor;
    private final int mVideoTypeBackgroundColor;
    private final int mGifTypeBackgroundColor;
    private final int mGalleryTypeBackgroundColor;
    private final int mPostTypeTextColor;
    private final int mSubredditColor;
    private final int mUsernameColor;
    private final int mModeratorColor;
    /** The account's followed, saved and favourited users; see {@link UserMarkIcon}. */
    private UserMarks mUserMarks = UserMarks.EMPTY;
    private final int mAuthorFlairTextColor;
    private final int mSpoilerBackgroundColor;
    private final int mSpoilerTextColor;
    private final int mFlairBackgroundColor;
    private final int mFlairTextColor;
    private final int mNSFWBackgroundColor;
    private final int mNSFWTextColor;
    private final int mRecoveredBackgroundColor;
    private final int mRecoveredTextColor;
    private final int mArchivedTintColor;
    private final int mLockedTintColor;
    private final int mCrosspostTintColor;
    private final int mMediaIndicatorIconTint;
    private final int mMediaIndicatorBackgroundColor;
    private final int mUpvoteRatioTintColor;
    private final int mNoPreviewPostTypeBackgroundColor;
    private final int mNoPreviewPostTypeIconTint;
    private final int mUpvotedColor;
    private final int mDownvotedColor;
    private final int mVoteAndReplyUnavailableVoteButtonColor;
    private final int mPostIconAndInfoColor;
    private final int mCommentColor;

    private final float mScale;
    private final ExoCreator mExoCreator;
    private boolean canStartActivity = true;
    private boolean canPlayVideo = true;

    @OptIn(markerClass = UnstableApi.class)
    public PostDetailRecyclerViewAdapterNew(@NonNull BaseActivity activity, ViewPostDetailFragmentNew fragment,
                                         Executor executor, CustomThemeWrapper customThemeWrapper,
                                         Retrofit oauthRetrofit, Retrofit retrofit,
                                         Retrofit redgifsRetrofit, Provider<StreamableAPI> streamableApiProvider,
                                         OkHttpClient shortClipOkHttpClient,
                                         OkHttpClient imageHostOkHttpClient,
                                         RedditDataRoomDatabase redditDataRoomDatabase, RequestManager glide,
                                         VideoMuteManager videoMuteManager,
                                         boolean separatePostAndComments, @Nullable String accessToken,
                                         @NonNull String accountName, @Nullable Post post, Locale locale,
                                         SharedPreferences sharedPreferences,
                                         SharedPreferences currentAccountSharedPreferences,
                                         SharedPreferences nsfwAndSpoilerSharedPreferences,
                                         SharedPreferences postDetailsSharedPreferences,
                                         SharedPreferences postHistorySharedPreferences,
                                         ExoCreator exoCreator,
                                         PostDetailRecyclerViewAdapterCallback postDetailRecyclerViewAdapterCallback) {
        mActivity = activity;
        mFragment = fragment;
        mExecutor = executor;
        mRetrofit = retrofit;
        mOauthRetrofit = oauthRetrofit;
        mStreamableApiProvider = streamableApiProvider;
        mShortClipOkHttpClient = shortClipOkHttpClient;
        mImageHostOkHttpClient = imageHostOkHttpClient;
        mRedditDataRoomDatabase = redditDataRoomDatabase;
        mVideoMuteManager = videoMuteManager;
        mGlide = glide;
        mMaxResolution = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION, "5000000");
        mSaveMemoryCenterInsideDownsampleStrategy = new SaveMemoryCenterInisdeDownsampleStrategy(mMaxResolution);
        mSecondaryTextColor = customThemeWrapper.getSecondaryTextColor();
        int markdownColor = customThemeWrapper.getPostContentColor();
        int postSpoilerBackgroundColor = markdownColor | 0xFF000000;
        int linkColor = customThemeWrapper.getLinkColor();

        mSeparatePostAndComments = separatePostAndComments;
        mLegacyAutoplayVideoControllerUI = sharedPreferences.getBoolean(SharedPreferencesUtils.LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI, false);
        mEasierToWatchInFullScreen = sharedPreferences.getBoolean(SharedPreferencesUtils.EASIER_TO_WATCH_IN_FULL_SCREEN, false);
        mShowToolbarItemsBasedOnSpace = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE, false);
        mDataSavingModeDefaultResolution = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION, "360");
        mNonDataSavingModeDefaultResolution = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING, "0");

        mAccessToken = accessToken;
        mAccountName = accountName;
        mPost = post;
        mLocale = locale;

        mNeedBlurNsfw = nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_NSFW_BASE), true);
        mDoNotBlurNsfwInNsfwSubreddits = nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS), false);
        mNeedBlurSpoiler = nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_SPOILER_BASE), false);
        mVoteButtonsOnTheRight = sharedPreferences.getBoolean(SharedPreferencesUtils.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false);
        mDecodeNatoBinary = sharedPreferences.getBoolean(SharedPreferencesUtils.DECODE_NATO_BINARY, true);
        mShowElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false);
        mTimeFormatPattern = java.util.Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE));
        mShowAbsoluteNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ABSOLUTE_NUMBER_OF_VOTES, true);

        String autoplayString = java.util.Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.VIDEO_AUTOPLAY, SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_NEVER));
        int networkType = Utils.getConnectedNetwork(activity);
        if (autoplayString.equals(SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_ALWAYS_ON)) {
            mAutoplay = true;
        } else if (autoplayString.equals(SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_ON_WIFI)) {
            mAutoplay = networkType == Utils.NETWORK_TYPE_WIFI;
        }
        mAutoplayNsfwVideos = sharedPreferences.getBoolean(SharedPreferencesUtils.AUTOPLAY_NSFW_VIDEOS, true);

        Resources resources = activity.getResources();
        mStartAutoplayVisibleAreaOffset = resources.getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT ?
                sharedPreferences.getInt(SharedPreferencesUtils.START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT, 75) / 100.0 :
                sharedPreferences.getInt(SharedPreferencesUtils.START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE, 50) / 100.0;

        String dataSavingModeString = java.util.Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.DATA_SAVING_MODE, SharedPreferencesUtils.DATA_SAVING_MODE_OFF));
        if (dataSavingModeString.equals(SharedPreferencesUtils.DATA_SAVING_MODE_ALWAYS)) {
            mDataSavingMode = true;
        } else if (dataSavingModeString.equals(SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA)) {
            mDataSavingMode = networkType == Utils.NETWORK_TYPE_CELLULAR;
        }
        mDisableImagePreview = sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_IMAGE_PREVIEW, false);
        mOnlyDisablePreviewInVideoAndGifPosts = sharedPreferences.getBoolean(SharedPreferencesUtils.ONLY_DISABLE_PREVIEW_IN_VIDEO_AND_GIF_POSTS, false);
        mDisableProfileAvatarAnimation = sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_PROFILE_AVATAR_ANIMATION, false);

        mHidePostType = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_TYPE, false);
        mHideNsfwBadge = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_NSFW_BADGE, false);
        mHidePostFlair = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_FLAIR, false);
        mHideUpvoteRatio = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_UPVOTE_RATIO, false);
        mHideSubredditAndUserPrefix = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_SUBREDDIT_AND_USER_PREFIX, false);
        mHideTheNumberOfVotes = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_VOTES, false);
        mHideVoteButtons = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_VOTE_BUTTONS, false);
        mHideTheNumberOfComments = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_COMMENTS, false);
        mShowGalleryMediaAsGrid = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_GALLERY_MEDIA_AS_GRID, true);

        mPostHistorySharedPreferences = postHistorySharedPreferences;

        mPostDetailRecyclerViewAdapterCallback = postDetailRecyclerViewAdapterCallback;
        mScale = resources.getDisplayMetrics().density;

        mColorAccent = customThemeWrapper.getColorAccent();
        mCardViewColor = customThemeWrapper.getCardViewBackgroundColor();
        mPostTitleColor = customThemeWrapper.getPostTitleColor();
        mPrimaryTextColor = customThemeWrapper.getPrimaryTextColor();
        mTextTypeBackgroundColor = customThemeWrapper.getTextTypeBackgroundColor();
        mImageTypeBackgroundColor = customThemeWrapper.getImageTypeBackgroundColor();
        mLinkTypeBackgroundColor = customThemeWrapper.getLinkTypeBackgroundColor();
        mVideoTypeBackgroundColor = customThemeWrapper.getVideoTypeBackgroundColor();
        mGifTypeBackgroundColor = customThemeWrapper.getGifTypeBackgroundColor();
        mGalleryTypeBackgroundColor = customThemeWrapper.getGalleryTypeBackgroundColor();
        mPostTypeTextColor = customThemeWrapper.getPostTypeTextColor();
        mAuthorFlairTextColor = customThemeWrapper.getAuthorFlairTextColor();
        mSpoilerBackgroundColor = customThemeWrapper.getSpoilerBackgroundColor();
        mSpoilerTextColor = customThemeWrapper.getSpoilerTextColor();
        mNSFWBackgroundColor = customThemeWrapper.getNsfwBackgroundColor();
        mNSFWTextColor = customThemeWrapper.getNsfwTextColor();
        // The archive-recovery marker has no theme entry of its own; see RecoveredFlair for why it
        // borrows the NSFW chip's.
        mRecoveredBackgroundColor = customThemeWrapper.getNsfwBackgroundColor();
        mRecoveredTextColor = customThemeWrapper.getNsfwTextColor();
        mArchivedTintColor = customThemeWrapper.getArchivedIconTint();
        mLockedTintColor = customThemeWrapper.getLockedIconTint();
        mCrosspostTintColor = customThemeWrapper.getCrosspostIconTint();
        mMediaIndicatorIconTint = customThemeWrapper.getMediaIndicatorIconColor();
        mMediaIndicatorBackgroundColor = customThemeWrapper.getMediaIndicatorBackgroundColor();
        mUpvoteRatioTintColor = customThemeWrapper.getUpvoteRatioIconTint();
        mNoPreviewPostTypeBackgroundColor = customThemeWrapper.getNoPreviewPostTypeBackgroundColor();
        mNoPreviewPostTypeIconTint = customThemeWrapper.getNoPreviewPostTypeIconTint();
        mFlairBackgroundColor = customThemeWrapper.getFlairBackgroundColor();
        mFlairTextColor = customThemeWrapper.getFlairTextColor();
        mSubredditColor = customThemeWrapper.getSubreddit();
        mUsernameColor = customThemeWrapper.getUsername();
        mModeratorColor = customThemeWrapper.getModerator();
        mUpvotedColor = customThemeWrapper.getUpvoted();
        mDownvotedColor = customThemeWrapper.getDownvoted();
        mVoteAndReplyUnavailableVoteButtonColor = customThemeWrapper.getVoteAndReplyUnavailableButtonColor();
        mPostIconAndInfoColor = customThemeWrapper.getPostIconAndInfoColor();
        mCommentColor = customThemeWrapper.getCommentColor();

        mExoCreator = exoCreator;

        MarkwonPlugin miscPlugin = new AbstractMarkwonPlugin() {
            @Override
            public void beforeSetText(@NonNull TextView textView, @NonNull Spanned markdown) {
                if (mActivity.contentTypeface != null) {
                    textView.setTypeface(mActivity.contentTypeface);
                }
                textView.setTextColor(markdownColor);
                textView.setHighlightColor(Color.TRANSPARENT);
                textView.setOnLongClickListener(view -> {
                    if (mPost == null) {
                        return false;
                    }
                    if (textView.getSelectionStart() == -1 && textView.getSelectionEnd() == -1) {
                        CopyTextBottomSheetFragment.show(
                                mFragment.getChildFragmentManager(),
                                mPost.getSelfTextPlain(), mPost.getSelfText()
                        );
                        return true;
                    }
                    return false;
                });
            }

            @Override
            public void configureConfiguration(@NonNull MarkwonConfiguration.Builder builder) {
                builder.linkResolver((view, link) -> {
                    if (mPost == null) {
                        return;
                    }
                    Intent intent = new Intent(mActivity, LinkResolverActivity.class);
                    Uri uri = Uri.parse(link);
                    intent.setData(uri);
                    intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                    // Carried through to the Imgur/media viewers, which name downloads after the
                    // post and file them under the subreddit. Without these the feed's link path
                    // supplies them and the post detail's does not, so the same media saves to a
                    // different place and under a different name depending on where it was opened.
                    intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
                    intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, mPost.getTitle());
                    mActivity.startActivity(intent);
                });
            }

            @Override
            public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
                builder.linkColor(linkColor);
            }
        };
        EvenBetterLinkMovementMethod.OnLinkLongClickListener onLinkLongClickListener = (textView, url) -> {
            if (!activity.isDestroyed() && !activity.isFinishing()) {
                UrlMenuBottomSheetFragment urlMenuBottomSheetFragment = new UrlMenuBottomSheetFragment();
                Bundle bundle = new Bundle();
                bundle.putString(UrlMenuBottomSheetFragment.EXTRA_URL, url);
                urlMenuBottomSheetFragment.setArguments(bundle);
                urlMenuBottomSheetFragment.show(fragment.getChildFragmentManager(), urlMenuBottomSheetFragment.getTag());
            }
            return true;
        };
        mEmoteCloseBracketInlineProcessor = new EmoteCloseBracketInlineProcessor();
        mEmotePlugin = EmotePlugin.create(activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode, mDisableImagePreview, mediaMetadata -> {
                    if (mPost == null) {
                        return;
                    }
                    Intent intent = new Intent(activity, ViewImageOrGifActivity.class);
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url);
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url);
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, mPost.getSubredditName());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName);
                    if (canStartActivity) {
                        canStartActivity = false;
                        activity.startActivity(intent);
                    }
                });
        // The post body's own Embedded Media Type, the one its images and GIFs follow.
        mCommentFaces = CommentFaces.create(activity,
                SharedPreferencesUtils.getInt(postDetailsSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode, mDisableImagePreview);
        if (mPost != null) {
            mCommentFaces.prefetch(mPost.getSubredditName());
        }
        mCommentFaces.observe(activity, this::onCommentFacesLoaded);
        mImageAndGifPlugin = new ImageAndGifPlugin();
        mVideoPlugin = new VideoPlugin();
        mPostDetailMarkwon = MarkdownUtils.createFullRedditMarkwon(mActivity,
                miscPlugin, mEmoteCloseBracketInlineProcessor, mEmotePlugin, mCommentFaces.getPlugin(),
                mImageAndGifPlugin, mVideoPlugin, markdownColor, postSpoilerBackgroundColor,
                onLinkLongClickListener);
        mImageAndGifEntry = new ImageAndGifEntry(activity,
                mGlide, SharedPreferencesUtils.getInt(postDetailsSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode, mDisableImagePreview,
                (mPost != null && mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit())) || (mPost != null && mPost.isSpoiler() && mNeedBlurSpoiler),
                (mediaMetadata, commentId, postId, postTitle) -> {
                    if (mPost == null) {
                        return;
                    }
                    Intent intent = new Intent(activity, ViewImageOrGifActivity.class);
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url);
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url);
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, mPost.getSubredditName());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName);
                    // Without these the name falls back to a bare "reddit_image", which collides
                    // across every post.
                    if (postTitle != null && !postTitle.isEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, postTitle);
                    }
                    if (postId != null && !postId.isEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, postId);
                    }
                    if (commentId != null && !commentId.isEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENT_ID_KEY, commentId);
                    }
                    if (canStartActivity) {
                        canStartActivity = false;
                        activity.startActivity(intent);
                    }
                });
        mVideoEntry = new VideoEntry(activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                (mediaMetadata, commentId, postId, postTitle) -> {
                    if (canStartActivity) {
                        canStartActivity = false;
                        if (mediaMetadata == null) {
                            return;
                        }

                        Intent intent = new Intent(activity, ViewVideoActivity.class);
                        intent.setData(Uri.parse(mediaMetadata.original.url));
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_MARKDOWN_PARSED);
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, MediaMetadata.getDownloadUrlForMarkdownParsedVideo(mediaMetadata.original.url));
                        // mPost, not the constructor's post: the fragment builds this adapter
                        // before the post arrives and fills it in later via updatePost, so the
                        // captured parameter stays null on a post opened from a link. getItemCount
                        // is 0 until mPost is set, so a body embed cannot be tapped before then.
                        intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, mPost == null ? "Unknown" : mPost.getSubredditName());
                        if (mPost != null) {
                            intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                            intent.putExtra(ViewVideoActivity.EXTRA_POST, mPost);
                        }
                        if (postTitle != null && !postTitle.isEmpty()) {
                            intent.putExtra(ViewVideoActivity.EXTRA_POST_TITLE, postTitle);
                        }
                        if (postId != null && !postId.isEmpty()) {
                            intent.putExtra(ViewVideoActivity.EXTRA_POST_ID, postId);
                        }
                        if (commentId != null && !commentId.isEmpty()) {
                            intent.putExtra(ViewVideoActivity.EXTRA_COMMENT_ID, commentId);
                        }
                        intent.putExtra(ViewVideoActivity.EXTRA_ID, mediaMetadata.id);
                        activity.startActivity(intent);
                    }
                });
        mMarkwonAdapter = MarkdownUtils.createCustomTablesAndImagesAdapter(mActivity, mImageAndGifEntry, mVideoEntry);
    }

    public void setCommentsSupplier(Supplier<ArrayList<Comment>> supplier) {
        mCommentsSupplier = supplier;
    }

    public void setCanStartActivity(boolean canStartActivity) {
        this.canStartActivity = canStartActivity;
    }

    @Override
    public int getItemViewType(int position) {
        if (mPost == null) {
            return VIEW_TYPE_POST_DETAIL_TEXT_TYPE;
        }

        switch (mPost.getPostType()) {
            case Post.VIDEO_TYPE:
                if (mAutoplay && !mSeparatePostAndComments) {
                    if ((!mAutoplayNsfwVideos && mPost.isNSFW()) || mPost.isSpoiler()) {
                        return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW;
                    }
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY;
                } else {
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW;
                }
            case Post.GIF_TYPE:
                if (mAutoplay) {
                    if ((!mAutoplayNsfwVideos && mPost.isNSFW()) || mPost.isSpoiler()) {
                        return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK;
                    }
                    return VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY;
                } else {
                    if ((mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit())) || (mPost.isSpoiler() && mNeedBlurSpoiler)) {
                        return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK;
                    }
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW;
                }
            case Post.IMAGE_TYPE:
                return VIEW_TYPE_POST_DETAIL_IMAGE;
            case Post.LINK_TYPE:
            case Post.NO_PREVIEW_LINK_TYPE:
                // Use the LINK view type when a preview or thumbnail fallback is available (e.g.
                // crossposts). Without one the link holder would leave an empty image slot, so fall
                // through to the no-preview holder, which renders the same LINK chip and domain.
                if (getSuitablePreview(mPost.getPreviews()) != null) {
                    return VIEW_TYPE_POST_DETAIL_LINK;
                } else {
                    return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK;
                }
            case Post.GALLERY_TYPE:
                return VIEW_TYPE_POST_DETAIL_GALLERY;
            default:
                // Self/text posts can carry a Reddit-generated preview (e.g. a link in the body
                // with an OpenGraph image). Reuse the link holder to show it; the base holder still
                // renders the selftext below, so nothing is lost. But if the body already embeds the
                // image inline, the preview just duplicates it (issue #317) — show plain text.
                if (getSuitablePreview(mPost.getPreviews()) != null && !mPost.embedsInlineBodyMedia()) {
                    return VIEW_TYPE_POST_DETAIL_LINK;
                }
                return VIEW_TYPE_POST_DETAIL_TEXT_TYPE;
        }
    }

    @OptIn(markerClass = UnstableApi.class)
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY:
                if (mDataSavingMode) {
                    if (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts) {
                        return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                    }
                    return new PostDetailVideoAndGifPreviewHolder(ItemPostDetailVideoAndGifPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }

                if (mLegacyAutoplayVideoControllerUI) {
                    return new PostDetailVideoAutoplayLegacyControllerViewHolder(ItemPostDetailVideoAutoplayLegacyControllerBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                } else {
                    return new PostDetailVideoAutoplayViewHolder(ItemPostDetailVideoAutoplayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
            case VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW:
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
                return new PostDetailVideoAndGifPreviewHolder(ItemPostDetailVideoAndGifPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            case VIEW_TYPE_POST_DETAIL_IMAGE:
                if (mDataSavingMode && mDisableImagePreview) {
                    return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
                return new PostDetailImageAndGifAutoplayViewHolder(ItemPostDetailImageAndGifAutoplayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            case VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY:
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
                return new PostDetailImageAndGifAutoplayViewHolder(ItemPostDetailImageAndGifAutoplayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            case VIEW_TYPE_POST_DETAIL_LINK:
                if (mDataSavingMode && mDisableImagePreview) {
                    return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
                return new PostDetailLinkViewHolder(ItemPostDetailLinkBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            case VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK:
                return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            case VIEW_TYPE_POST_DETAIL_GALLERY:
                if (mDataSavingMode && mDisableImagePreview) {
                    return new PostDetailNoPreviewViewHolder(ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
                }
                return new PostDetailGalleryViewHolder(ItemPostDetailGalleryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            default:
                return new PostDetailTextViewHolder(ItemPostDetailTextBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }
    }

    @Override
    @OptIn(markerClass = UnstableApi.class)
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof PostDetailBaseViewHolder) {
            if (mPost == null) {
                return;
            }
            resetRowDecoration((PostDetailBaseViewHolder) holder);
            ((PostDetailBaseViewHolder) holder).titleTextView.setText(mPost.getTitle());
            applyTypeColor(((PostDetailBaseViewHolder) holder).typeTextView, mPost.getPostType());
            if (mPost.getSubredditNamePrefixed().startsWith("u/")) {
                if (mPost.getAuthorIconUrl() == null) {
                    String authorName = mPost.isAuthorDeleted() ? mPost.getSubredditNamePrefixed().substring(2) : mPost.getAuthor();
                    LoadUserData.loadUserData(mExecutor, new Handler(), mRedditDataRoomDatabase, mAccessToken,
                            authorName, mOauthRetrofit, mRetrofit, iconImageUrl -> {
                                if (mActivity != null && getItemCount() > 0) {
                                    if (iconImageUrl == null || iconImageUrl.isEmpty()) {
                                        mGlide.load(R.drawable.subreddit_default_icon)
                                                .transform(new RoundedCornersTransformation(72, 0))
                                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                    } else if (mDisableProfileAvatarAnimation) {
                                        mGlide.asBitmap().load(iconImageUrl)
                                                .transform(new RoundedCornersTransformation(72, 0))
                                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                                        .transform(new RoundedCornersTransformation(72, 0)))
                                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                    } else {
                                        mGlide.load(iconImageUrl)
                                                .transform(new RoundedCornersTransformation(72, 0))
                                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                                        .transform(new RoundedCornersTransformation(72, 0)))
                                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                    }

                                    if (mPost != null && holder.getBindingAdapterPosition() >= 0) {
                                        mPost.setAuthorIconUrl(iconImageUrl);
                                    }
                                }
                            });
                } else if (!mPost.getAuthorIconUrl().equals("")) {
                    if (mDisableProfileAvatarAnimation) {
                        mGlide.asBitmap().load(mPost.getAuthorIconUrl())
                                .transform(new RoundedCornersTransformation(72, 0))
                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                        .transform(new RoundedCornersTransformation(72, 0)))
                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                    } else {
                        mGlide.load(mPost.getAuthorIconUrl())
                                .transform(new RoundedCornersTransformation(72, 0))
                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                        .transform(new RoundedCornersTransformation(72, 0)))
                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                    }
                } else {
                    mGlide.load(R.drawable.subreddit_default_icon)
                            .transform(new RoundedCornersTransformation(72, 0))
                            .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                }
            } else {
                if (mPost.getSubredditIconUrl() == null) {
                    LoadSubredditIcon.loadSubredditIcon(mExecutor, new Handler(),
                            mRedditDataRoomDatabase, mPost.getSubredditNamePrefixed().substring(2),
                            mAccessToken, mAccountName, mOauthRetrofit, mRetrofit,
                            iconImageUrl -> {
                                if (iconImageUrl == null || iconImageUrl.isEmpty()) {
                                    mGlide.load(R.drawable.subreddit_default_icon)
                                            .transform(new RoundedCornersTransformation(72, 0))
                                            .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                } else if (mDisableProfileAvatarAnimation) {
                                    mGlide.asBitmap().load(iconImageUrl)
                                            .transform(new RoundedCornersTransformation(72, 0))
                                            .error(mGlide.load(R.drawable.subreddit_default_icon)
                                                    .transform(new RoundedCornersTransformation(72, 0)))
                                            .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                } else {
                                    mGlide.load(iconImageUrl)
                                            .transform(new RoundedCornersTransformation(72, 0))
                                            .error(mGlide.load(R.drawable.subreddit_default_icon)
                                                    .transform(new RoundedCornersTransformation(72, 0)))
                                            .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                                }

                                if (mPost != null) {

                                    mPost.setSubredditIconUrl(iconImageUrl);

                                }
                            });
                } else if (!mPost.getSubredditIconUrl().isEmpty()) {
                    if (mDisableProfileAvatarAnimation) {
                        mGlide.asBitmap().load(mPost.getSubredditIconUrl())
                                .transform(new RoundedCornersTransformation(72, 0))
                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                        .transform(new RoundedCornersTransformation(72, 0)))
                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                    } else {
                        mGlide.load(mPost.getSubredditIconUrl())
                                .transform(new RoundedCornersTransformation(72, 0))
                                .error(mGlide.load(R.drawable.subreddit_default_icon)
                                        .transform(new RoundedCornersTransformation(72, 0)))
                                .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                    }
                } else {
                    mGlide.load(R.drawable.subreddit_default_icon)
                            .transform(new RoundedCornersTransformation(72, 0))
                            .into(((PostDetailBaseViewHolder) holder).iconGifImageView);
                }
            }

            if (mPost.getAuthorFlairHTML() != null && !mPost.getAuthorFlairHTML().isEmpty()) {
                ((PostDetailBaseViewHolder) holder).authorFlairTextView.setVisibility(View.VISIBLE);
                Utils.setHTMLWithImageToTextView(((PostDetailBaseViewHolder) holder).authorFlairTextView, mPost.getAuthorFlairHTML(), true);
            } else if (mPost.getAuthorFlair() != null && !mPost.getAuthorFlair().isEmpty()) {
                ((PostDetailBaseViewHolder) holder).authorFlairTextView.setVisibility(View.VISIBLE);
                ((PostDetailBaseViewHolder) holder).authorFlairTextView.setText(mPost.getAuthorFlair());
            } else {
                // The one holder here is rebound in place when a user tag changes, so a line that
                // held only the tag has to be put away again once the tag is gone.
                ((PostDetailBaseViewHolder) holder).authorFlairTextView.setVisibility(View.GONE);
            }

            // The tag leads the flair line, as it does under a comment; see UserTagChip.
            String userTag = UserTags.get(mPost.getAuthor());
            if (userTag != null) {
                TextView authorFlairTextView = ((PostDetailBaseViewHolder) holder).authorFlairTextView;
                CharSequence flair = authorFlairTextView.getVisibility() == View.VISIBLE ? authorFlairTextView.getText() : null;
                authorFlairTextView.setText(UserTagChip.prependTo(mActivity, userTag, flair, mFlairBackgroundColor, mFlairTextColor));
                authorFlairTextView.setVisibility(View.VISIBLE);
            }

            switch (mPost.getVoteType()) {
                case 1:
                    //Upvoted
                    ((PostDetailBaseViewHolder) holder).upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp);
                    ((PostDetailBaseViewHolder) holder).upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor));
                    ((PostDetailBaseViewHolder) holder).scoreTextView.setTextColor(mUpvotedColor);
                    break;
                case -1:
                    //Downvoted
                    ((PostDetailBaseViewHolder) holder).downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp);
                    ((PostDetailBaseViewHolder) holder).downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor));
                    ((PostDetailBaseViewHolder) holder).scoreTextView.setTextColor(mDownvotedColor);
                    break;
                case 0:
                    ((PostDetailBaseViewHolder) holder).upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
                    ((PostDetailBaseViewHolder) holder).upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                    ((PostDetailBaseViewHolder) holder).scoreTextView.setTextColor(mPostIconAndInfoColor);
                    ((PostDetailBaseViewHolder) holder).downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
                    ((PostDetailBaseViewHolder) holder).downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            }

            if (mPost.isArchived()) {
                ((PostDetailBaseViewHolder) holder).archivedImageView.setVisibility(View.VISIBLE);
                ((PostDetailBaseViewHolder) holder).upvoteButton.setIconTint(ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor));
                ((PostDetailBaseViewHolder) holder).scoreTextView.setTextColor(mVoteAndReplyUnavailableVoteButtonColor);
                ((PostDetailBaseViewHolder) holder).downvoteButton.setIconTint(ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor));
            }

            if (mPost.isCrosspost()) {
                ((PostDetailBaseViewHolder) holder).crosspostImageView.setVisibility(View.VISIBLE);
            }

            // Settled before the name is written: the followed/saved marker beside it is drawn in
            // the author's colour (issue #415).
            int userColor = mPost.isModerator() ? mModeratorColor : mUsernameColor;
            String userName = mHideSubredditAndUserPrefix ? mPost.getAuthor() : mPost.getAuthorNamePrefixed();
            if (!mHideSubredditAndUserPrefix) {
                ((PostDetailBaseViewHolder) holder).subredditTextView.setText("r/" + mPost.getSubredditName());
            } else {
                ((PostDetailBaseViewHolder) holder).subredditTextView.setText(mPost.getSubredditName());
            }
            ((PostDetailBaseViewHolder) holder).userTextView.setText(
                    UserMarkIcon.appendTo(mActivity, userName, mUserMarks.of(mPost.getAuthor()), userColor));

            if (mPost.isModerator()) {
                ((PostDetailBaseViewHolder) holder).userTextView.setTextColor(userColor);
                Drawable moderatorDrawable = Utils.getTintedDrawable(mActivity, R.drawable.ic_verified_user_14dp, userColor);
                ((PostDetailBaseViewHolder) holder).userTextView.setCompoundDrawablesWithIntrinsicBounds(
                        moderatorDrawable, null, null, null);
            }

            String postTime = Utils.getTimeText(
                    mActivity, mShowElapsedTime, mLocale, mPost.getPostTimeMillis(), mTimeFormatPattern);
            // The marker stays wordless because this text view only gets 40% of the header width;
            // the edit time itself is a tap away, as it is on a comment.
            ((PostDetailBaseViewHolder) holder).postTimeTextView.setText(mPost.isEdited()
                    ? mActivity.getString(R.string.post_time_edited, postTime)
                    : postTime);
            // The tap handler is attached once at construction, so without this every post's
            // timestamp would be announced as activatable by TalkBack while doing nothing.
            ((PostDetailBaseViewHolder) holder).postTimeTextView.setClickable(mPost.isEdited());

            if (mPost.isLocked()) {
                ((PostDetailBaseViewHolder) holder).lockedImageView.setVisibility(View.VISIBLE);
            }

            if (mPost.isSpoiler()) {
                ((PostDetailBaseViewHolder) holder).spoilerTextView.setVisibility(View.VISIBLE);
            }

            if (!mHidePostFlair && mPost.getFlair() != null && !mPost.getFlair().isEmpty()) {
                ((PostDetailBaseViewHolder) holder).flairTextView.setVisibility(View.VISIBLE);
                Utils.setHTMLWithImageToTextView(((PostDetailBaseViewHolder) holder).flairTextView, mPost.getFlair(), false);
            }

            // Explicit else, the way the NSFW chip above does it: bind must decide the chip either
            // way, because onViewRecycled only runs when a holder actually goes back to the pool.
            if (mPost.isRecovered()) {
                ((PostDetailBaseViewHolder) holder).recoveredTextView.setVisibility(View.VISIBLE);
            } else {
                ((PostDetailBaseViewHolder) holder).recoveredTextView.setVisibility(View.GONE);
            }

            if (mHideUpvoteRatio) {
                ((PostDetailBaseViewHolder) holder).upvoteRatioTextView.setVisibility(View.GONE);
            } else {
                ((PostDetailBaseViewHolder) holder).upvoteRatioTextView.setText(mPost.getUpvoteRatio() + "%");
            }

            if (mPost.isNSFW() && !mHideNsfwBadge) {
                ((PostDetailBaseViewHolder) holder).nsfwTextView.setVisibility(View.VISIBLE);
            } else {
                ((PostDetailBaseViewHolder) holder).nsfwTextView.setVisibility(View.GONE);
            }

            if (!mHideTheNumberOfVotes) {
                ((PostDetailBaseViewHolder) holder).scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, mPost.getScore() + mPost.getVoteType()));
            } else {
                ((PostDetailBaseViewHolder) holder).scoreTextView.setText(mActivity.getString(R.string.vote));
            }
            int voteVisibility = mHideVoteButtons ? View.GONE : View.VISIBLE;
            ((PostDetailBaseViewHolder) holder).upvoteButton.setVisibility(voteVisibility);
            ((PostDetailBaseViewHolder) holder).scoreTextView.setVisibility(voteVisibility);
            ((PostDetailBaseViewHolder) holder).downvoteButton.setVisibility(voteVisibility);

            ((PostDetailBaseViewHolder) holder).commentsCountButton.setText(Integer.toString(mPost.getNComments()));

            if (mPost.isSaved()) {
                ((PostDetailBaseViewHolder) holder).saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp);
            } else {
                ((PostDetailBaseViewHolder) holder).saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp);
            }

            if (mPost.getSelfText() != null && !mPost.getSelfText().isEmpty()) {
                ((PostDetailBaseViewHolder) holder).contentMarkdownView.setVisibility(View.VISIBLE);
                ((PostDetailBaseViewHolder) holder).contentMarkdownView.setAdapter(mMarkwonAdapter);
                mEmoteCloseBracketInlineProcessor.setMediaMetadataMap(mPost.getMediaMetadataMap());
                mEmoteCloseBracketInlineProcessor.setCommentFaceLookup(
                        mCommentFaces.lookup(mPost.getSubredditName(), CommentFaceContext.POST));
                mImageAndGifPlugin.setMediaMetadataMap(mPost.getMediaMetadataMap());
                mVideoPlugin.setMediaMetadataMap(mPost.getMediaMetadataMap());
                // A post body embed has no comment id; the name is title + post id.
                mImageAndGifEntry.setCurrentCommentId(null);
                mImageAndGifEntry.setCurrentPostId(mPost.getId());
                mImageAndGifEntry.setCurrentPostTitle(mPost.getTitle());
                mVideoEntry.setCurrentCommentId(null);
                mVideoEntry.setCurrentPostId(mPost.getId());
                mVideoEntry.setCurrentPostTitle(mPost.getTitle());
                mMarkwonAdapter.setMarkdown(mPostDetailMarkwon, mDecodeNatoBinary && mPost.isNSFW() ? ml.docilealligator.infinityforreddit.decoder.CommentDecoder.annotate(mPost.getSelfText()) : mPost.getSelfText());
                // noinspection NotifyDataSetChanged
                mMarkwonAdapter.notifyDataSetChanged();
            }

            if (holder instanceof PostDetailBaseVideoAutoplayViewHolder) {
                ((PostDetailBaseVideoAutoplayViewHolder) holder).bindPost(mPost.getId());
                // Only while there is nothing underneath to cover. Putting the still back over a
                // player that is already painting is the flash of the first frame in issue #423,
                // and this row is rebound for every change to the post's own state.
                if (!((PostDetailBaseVideoAutoplayViewHolder) holder).hasRenderedFirstFrame) {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView.setVisibility(View.VISIBLE);
                    Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                    if (preview != null) {
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).aspectRatioFrameLayout.setAspectRatio((float) preview.getPreviewWidth() / preview.getPreviewHeight());
                        // Restated because a rebound holder may carry the centred scale type the
                        // placeholder below sets, which would crop a real preview.
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        mGlide.load(preview.getPreviewUrl()).centerInside().downsample(mSaveMemoryCenterInsideDownsampleStrategy).into(((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView);
                    } else {
                        // No still to show. Without this the row is a black square with the player's
                        // buffering spinner on it: see showNoPreviewPlaceholder in
                        // PostRecyclerViewAdapter for why Reddit sometimes has no preview at all.
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).aspectRatioFrameLayout.setAspectRatio(1);
                        mGlide.clear(((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView);
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView.setScaleType(ImageView.ScaleType.CENTER);
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView.setImageResource(R.drawable.ic_video_day_night_24dp);
                    }
                }
                Boolean manuallyMuted = ((PostDetailBaseVideoAutoplayViewHolder) holder).manuallyMuted;
                if (manuallyMuted != null) {
                    // The reader tapped mute on this clip, and that outranks the preference for as
                    // long as the clip is on screen: re-reading the preference on a rebind is what
                    // silently re-muted a video they had just unmuted.
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).setVolume(manuallyMuted ? 0f : 1f);
                } else if (!((PostDetailBaseVideoAutoplayViewHolder) holder).isManuallyPaused) {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).setVolume(mVideoMuteManager.startsMuted() ? 0f : 1f);
                }

                /*if (mPost.isRedgifs() && !mPost.isLoadedStreamableVideoAlready()) {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall =
                            mRedgifsRetrofit.create(RedgifsAPI.class)
                                    .getRedgifsData(APIUtils.getRedgifsOAuthHeader(
                                            mCurrentAccountSharedPreferences.getString(SharedPreferencesUtils.REDGIFS_ACCESS_TOKEN, "")),
                                            mPost.getRedgifsId(), APIUtils.USER_AGENT);
                    FetchRedgifsVideoLinks.fetchRedgifsVideoLinksInRecyclerViewAdapter(mExecutor, new Handler(),
                            ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall,
                            new FetchVideoLinkListener() {
                                @Override
                                public void onFetchRedgifsVideoLinkSuccess(String webm, String mp4) {
                                    mPost.setVideoDownloadUrl(mp4);
                                    mPost.setVideoUrl(mp4);
                                    mPost.setLoadedStreamableVideoAlready(true);
                                    ((PostDetailBaseVideoAutoplayViewHolder) holder).bindVideoUri(Uri.parse(mPost.getVideoUrl()));
                                }

                                @Override
                                public void failed(@Nullable Integer messageRes) {
                                    ((PostDetailBaseVideoAutoplayViewHolder) holder).loadFallbackDirectVideo();
                                }
                            });
                } else */if(mPost.isStreamable() && !mPost.isLoadedStreamableVideoAlready()) {
                    String streamableShortCode = mPost.getStreamableShortCode();
                    if (streamableShortCode != null) {
                        ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall =
                                mStreamableApiProvider.get().getStreamableData(streamableShortCode);
                        FetchStreamableVideo.fetchStreamableVideoInRecyclerViewAdapter(mExecutor, new Handler(),
                                ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall,
                                new FetchVideoLinkListener() {
                                    @Override
                                    public void onFetchStreamableVideoLinkSuccess(StreamableVideo streamableVideo) {
                                        if (mPost == null) return;
                                        StreamableVideo.Media media = streamableVideo.mp4 == null ? streamableVideo.mp4Mobile : streamableVideo.mp4;
                                        if (media == null) {
                                            return;
                                        }
                                        mPost.setVideoDownloadUrl(media.url);
                                        mPost.setVideoUrl(media.url);
                                        mPost.setLoadedStreamableVideoAlready(true);
                                        notifyItemChanged(0);
                                    }

                                    @Override
                                    public void failed(@Nullable Integer messageRes) {
                                        ((PostDetailBaseVideoAutoplayViewHolder) holder).loadFallbackDirectVideo();
                                    }
                                });
                    }
                } else if (mPost.isShortClip() && !mPost.isLoadedStreamableVideoAlready()) {
                    ShortClipHostUtils.Host shortClipHost = mPost.getShortClipHost();
                    String shortClipId = mPost.getShortClipId();
                    if (shortClipHost != null && shortClipId != null) {
                        // Captured so the callbacks can tell whether updatePost swapped mPost out
                        // while the fetch was in flight. Reference equality is the point, as it is
                        // in PostRecyclerViewAdapter: Post.equals() folds in mutable state, so
                        // voting on the post mid-fetch would make equals() false for the very
                        // object the fetch belongs to.
                        Post fetchedPost = mPost;
                        // Nothing cancels this one: see onViewRecycled, where cancelling is what
                        // stopped every resolve on this screen from ever finishing. A fresh handle
                        // each time keeps the resolver's signature honest without pretending there
                        // is a cancellation point.
                        FetchShortClipVideo.fetchShortClipVideoInRecyclerViewAdapter(mExecutor, new Handler(),
                                mShortClipOkHttpClient, shortClipHost, shortClipId, fetchedPost.getUrl(),
                                new FetchShortClipVideo.Cancellable(),
                                new FetchVideoLinkListener() {
                                    @SuppressWarnings("ReferenceEquality") // See fetchedPost above.
                                    @Override
                                    public void onFetchShortClipVideoLinkSuccess(String videoUrl) {
                                        if (mPost != fetchedPost) return;
                                        mPost.setVideoDownloadUrl(videoUrl);
                                        mPost.setVideoUrl(videoUrl);
                                        mPost.setLoadedStreamableVideoAlready(true);
                                        // Rebind rather than writing the URI onto the holder that
                                        // started the fetch, which loading a post detail recycles
                                        // and rebinds two or three times in a few hundred
                                        // milliseconds. A rebind runs the same branch that serves a
                                        // post whose URL was already known, so it cannot act on a
                                        // stale holder, and Toro starts playback the way it does
                                        // for any other row.
                                        notifyItemChanged(0);
                                    }

                                    @SuppressWarnings("ReferenceEquality") // See fetchedPost above.
                                    @Override
                                    public void failed(@Nullable Integer messageRes) {
                                        // Clip hosts purge and rotate constantly, so this is the
                                        // ordinary outcome for an older post. Fall back to the link
                                        // card rather than leaving an empty player on screen.
                                        if (mPost != fetchedPost) return;
                                        mPost.demoteToLinkPost();
                                        notifyItemChanged(0);
                                    }
                                });
                    }
                } else {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).bindVideoUri(Uri.parse(mPost.getVideoUrl()));
                }
            } else if (holder instanceof PostDetailVideoAndGifPreviewHolder) {
                if (!mHidePostType) {
                    if (mPost.getPostType() == Post.GIF_TYPE) {
                        ((PostDetailVideoAndGifPreviewHolder) holder).binding.typeTextViewItemPostDetailVideoAndGifPreview.setText(mActivity.getString(R.string.gif));
                    } else {
                        ((PostDetailVideoAndGifPreviewHolder) holder).binding.typeTextViewItemPostDetailVideoAndGifPreview.setText(mActivity.getString(R.string.video));
                    }
                }
                Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                if (preview != null) {
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setVisibility(View.GONE);
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview.setVisibility(View.VISIBLE);
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview.setRatio((float) preview.getPreviewHeight() / (float) preview.getPreviewWidth());
                    loadImage((PostDetailVideoAndGifPreviewHolder) holder, preview);
                } else {
                    // Reddit generates no preview for some video hosts at all -- an r/baseball MLB
                    // highlight is one, and a subreddit that switched thumbnails off can be another.
                    // Draw the same glyph the link and compact cards use in place of a preview, so
                    // the row is a tappable placeholder rather than an empty slot.
                    mGlide.clear(((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview);
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview.setVisibility(View.GONE);
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setImageResource(
                            mPost.getPostType() == Post.GIF_TYPE ? R.drawable.ic_image_day_night_24dp : R.drawable.ic_video_day_night_24dp);
                    ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setVisibility(View.VISIBLE);
                }
            } else if (holder instanceof PostDetailImageAndGifAutoplayViewHolder) {
                if (!mHidePostType) {
                    if (mPost.getPostType() == Post.IMAGE_TYPE) {
                        ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.typeTextViewItemPostDetailImageAndGifAutoplay.setText(R.string.image);
                    } else {
                        ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.typeTextViewItemPostDetailImageAndGifAutoplay.setText(R.string.gif);
                    }
                }

                Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                if (preview != null) {
                    if (preview.getPreviewWidth() <= 0 || preview.getPreviewHeight() <= 0) {
                        int height = (int) (400 * mScale);
                        ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay.getLayoutParams().height = height;
                    } else {
                        ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay.setRatio((float) preview.getPreviewHeight() / (float) preview.getPreviewWidth());
                    }
                    loadImage((PostDetailImageAndGifAutoplayViewHolder) holder, preview);
                }
            } else if (holder instanceof PostDetailLinkViewHolder) {
                if (mPost.getPostType() == Post.TEXT_TYPE) {
                    // Self/text post showing its Reddit preview: keep the text chip and don't show a
                    // domain line (the post url is just the self permalink).
                    if (!mHidePostType) {
                        ((PostDetailLinkViewHolder) holder).binding.typeTextViewItemPostDetailLink.setText(R.string.text);
                    }
                    ((PostDetailLinkViewHolder) holder).binding.linkTextViewItemPostDetailLink.setVisibility(View.GONE);
                } else {
                    String domain = Uri.parse(mPost.getUrl()).getHost();
                    ((PostDetailLinkViewHolder) holder).binding.linkTextViewItemPostDetailLink.setText(domain);
                }
                Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                if (preview != null) {
                    ((PostDetailLinkViewHolder) holder).binding.imageViewItemPostDetailLink.setRatio((float) preview.getPreviewHeight() / (float) preview.getPreviewWidth());
                    loadImage((PostDetailLinkViewHolder) holder, preview);
                }
            } else if (holder instanceof PostDetailNoPreviewViewHolder) {
                if (mPost.getPostType() == Post.LINK_TYPE || mPost.getPostType() == Post.NO_PREVIEW_LINK_TYPE) {
                    if (!mHidePostType) {
                        ((PostDetailNoPreviewViewHolder) holder).binding.typeTextViewItemPostDetailNoPreview.setText(R.string.link);
                    }
                    String noPreviewLinkDomain = Uri.parse(mPost.getUrl()).getHost();
                    ((PostDetailNoPreviewViewHolder) holder).binding.linkTextViewItemPostDetailNoPreview.setVisibility(View.VISIBLE);
                    ((PostDetailNoPreviewViewHolder) holder).binding.linkTextViewItemPostDetailNoPreview.setText(noPreviewLinkDomain);
                    ((PostDetailNoPreviewViewHolder) holder).binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_link_day_night_24dp);
                } else {
                    ((PostDetailNoPreviewViewHolder) holder).binding.linkTextViewItemPostDetailNoPreview.setVisibility(View.GONE);
                    switch (mPost.getPostType()) {
                        case Post.VIDEO_TYPE:
                            if (!mHidePostType) {
                                ((PostDetailNoPreviewViewHolder) holder).binding.typeTextViewItemPostDetailNoPreview.setText(R.string.video);
                            }
                            ((PostDetailNoPreviewViewHolder) holder).binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_video_day_night_24dp);
                            break;
                        case Post.IMAGE_TYPE:
                            if (!mHidePostType) {
                                ((PostDetailNoPreviewViewHolder) holder).binding.typeTextViewItemPostDetailNoPreview.setText(R.string.image);
                            }
                            ((PostDetailNoPreviewViewHolder) holder).binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_image_day_night_24dp);
                            break;
                        case Post.GIF_TYPE:
                            if (!mHidePostType) {
                                ((PostDetailNoPreviewViewHolder) holder).binding.typeTextViewItemPostDetailNoPreview.setText(R.string.gif);
                            }
                            ((PostDetailNoPreviewViewHolder) holder).binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_image_day_night_24dp);
                            break;
                        case Post.GALLERY_TYPE:
                            if (!mHidePostType) {
                                ((PostDetailNoPreviewViewHolder) holder).binding.typeTextViewItemPostDetailNoPreview.setText(R.string.gallery);
                            }
                            ((PostDetailNoPreviewViewHolder) holder).binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_gallery_day_night_24dp);
                            break;
                    }
                }
            } else if (holder instanceof PostDetailGalleryViewHolder) {
                int gallerySize = mPost.getGallery().size();
                if (mDataSavingMode && mDisableImagePreview) {
                    ((PostDetailGalleryViewHolder) holder).binding.noPreviewPostTypeImageViewItemPostDetailGallery.setVisibility(View.VISIBLE);
                    ((PostDetailGalleryViewHolder) holder).binding.noPreviewPostTypeImageViewItemPostDetailGallery.setImageResource(R.drawable.ic_gallery_day_night_24dp);
                } else {
                    ((PostDetailGalleryViewHolder) holder).binding.galleryFrameLayoutItemPostDetailGallery.setVisibility(View.VISIBLE);
                    // The image the user swiped to, not image one -- the feed records it on the
                    // post and so does this screen, so opening a post from a gallery card lands on
                    // the picture that was showing, and a resume comes back to it.
                    int galleryPage = Math.max(0, Math.min(currentGalleryPage(), gallerySize - 1));
                    ((PostDetailGalleryViewHolder) holder).binding.imageIndexTextViewItemPostDetailGallery.setText(
                            mActivity.getString(R.string.image_index_in_gallery, galleryPage + 1, gallerySize));
                    Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                    if (preview != null) {
                        if (preview.getPreviewWidth() <= 0 || preview.getPreviewHeight() <= 0) {
                            ((PostDetailGalleryViewHolder) holder).adapter.setMaxPreviewHeight(
                                    mActivity.getResources().getDisplayMetrics().heightPixels / 2);
                            ((PostDetailGalleryViewHolder) holder).adapter.setRatio(1);
                        } else {
                            ((PostDetailGalleryViewHolder) holder).adapter.setMaxPreviewHeight(0);
                            ((PostDetailGalleryViewHolder) holder).adapter.setRatio((float) preview.getPreviewHeight() / preview.getPreviewWidth());
                        }
                    } else {
                        ((PostDetailGalleryViewHolder) holder).adapter.setMaxPreviewHeight(
                                mActivity.getResources().getDisplayMetrics().heightPixels / 2);
                        ((PostDetailGalleryViewHolder) holder).adapter.setRatio(1);
                    }
                    boolean blurGallery = (mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit())) || (mPost.isSpoiler() && mNeedBlurSpoiler);
                    ((PostDetailGalleryViewHolder) holder).adapter.setBlurImage(blurGallery);
                    // No tile box here: the header's tiles size themselves from their views once
                    // laid out, and pick their still from that width -- never the original upload
                    // under data saving.
                    ((PostDetailGalleryViewHolder) holder).adapter.setDataSavingMode(mDataSavingMode);
                    // Same rule the feed follows for gallery gifs (issue #382): Video Autoplay on,
                    // not an autoplay-skipped NSFW/spoiler post, not blurred, not the grid layout.
                    ((PostDetailGalleryViewHolder) holder).adapter.setAutoplayGif(
                            mAutoplay && !blurGallery && !mShowGalleryMediaAsGrid
                                    && !((!mAutoplayNsfwVideos && mPost.isNSFW()) || mPost.isSpoiler())
                                    && mPost.hasGalleryGif());
                    ArrayList<Post.Gallery> gallery = mPost.getGallery();
                    RecyclerView galleryList = ((PostDetailGalleryViewHolder) holder)
                            .binding.galleryRecyclerViewItemPostDetailGallery;
                    // Asked before the images are handed over, because afterwards the answer is
                    // always yes. See the scroll below for what it decides.
                    boolean sameImages = ((PostDetailGalleryViewHolder) holder).adapter
                            .showsImages(gallery);
                    // Images and page together, in that order and in one pass. Replacing the images
                    // lays the carousel out from item zero, so a page applied before them is
                    // discarded by the layout that follows -- which is how the split view, where
                    // the images are deferred, lost a resumed page.
                    Runnable applyImagesAndPage = () -> {
                        ((PostDetailGalleryViewHolder) holder).adapter.setGalleryImages(gallery);
                        // One rule for this and the feed card, in GalleryPagePlacement: they draw
                        // the same carousel from the same recorded page, and while the condition
                        // lived inline in both binds it drifted apart.
                        RecyclerView.LayoutManager galleryLayout = galleryList.getLayoutManager();
                        boolean atRightPage = galleryLayout instanceof LinearLayoutManagerBugFixed
                                && ((LinearLayoutManagerBugFixed) galleryLayout)
                                        .findFirstVisibleItemPosition() == galleryPage;
                        if (!mShowGalleryMediaAsGrid && GalleryPagePlacement.shouldApplyPage(
                                !sameImages, atRightPage,
                                ((PostDetailGalleryViewHolder) holder).galleryTouchedByUser,
                                galleryList.getScrollState() == RecyclerView.SCROLL_STATE_IDLE)) {
                            if (galleryLayout instanceof LinearLayoutManagerBugFixed) {
                                // With an offset of zero, so the tile lands flush at the leading
                                // edge in the layout pass that follows. Plain scrollToPosition only
                                // asks for the tile to be visible, which leaves it off-snap and
                                // lets PagerSnapHelper animate the rest -- the shift from one image
                                // to another that a restored page must not have.
                                ((LinearLayoutManagerBugFixed) galleryLayout)
                                        .scrollToPositionWithOffset(galleryPage, 0);
                            } else {
                                galleryList.scrollToPosition(galleryPage);
                            }
                        }
                    };
                    // Deferred until the gallery RecyclerView has been laid out with its final
                    // width. In the split post/comments view it may have width=0 during the initial
                    // bind, because the weighted LinearLayout has not distributed widths yet, and
                    // tiles bound at that size decode at it -- the severe pixelation this avoids.
                    if (galleryList.getWidth() > 0) {
                        applyImagesAndPage.run();
                    } else {
                        galleryList.post(applyImagesAndPage);
                    }
                    resolveImageHostGallery((PostDetailGalleryViewHolder) holder);
                }

                RecyclerView.LayoutManager layoutManager = ((PostDetailGalleryViewHolder) holder).binding.galleryRecyclerViewItemPostDetailGallery.getLayoutManager();
                if (layoutManager instanceof GridLayoutManager) {
                    applyGalleryGridSpan((PostDetailGalleryViewHolder) holder, gallerySize);

                    int padding = (int) (8 * mScale);
                    ((PostDetailGalleryViewHolder) holder).binding.galleryRecyclerViewItemPostDetailGallery.setPadding(
                            0, 0, padding, 0
                    );
                    ((PostDetailGalleryViewHolder) holder).adapter.setIsGridLayout(true);
                    ((PostDetailGalleryViewHolder) holder).binding.imageIndexTextViewItemPostDetailGallery.setVisibility(View.GONE);
                } else if (layoutManager instanceof LinearLayoutManagerBugFixed) {
                    ((PostDetailGalleryViewHolder) holder).binding.galleryRecyclerViewItemPostDetailGallery.setPadding(0, 0, 0, 0);
                    ((PostDetailGalleryViewHolder) holder).binding.imageIndexTextViewItemPostDetailGallery.setVisibility(View.VISIBLE);
                }
            }

            if (mShowToolbarItemsBasedOnSpace) {
                if (itemWidth < 250) {
                    if (((PostDetailBaseViewHolder) holder).commentsCountButton != null) {
                        ((PostDetailBaseViewHolder) holder).commentsCountButton.setVisibility(View.GONE);
                    }
                    if (((PostDetailBaseViewHolder) holder).saveButton != null) {
                        ((PostDetailBaseViewHolder) holder).saveButton.setVisibility(View.GONE);
                    }
                    if (((PostDetailBaseViewHolder) holder).shareButton != null) {
                        ((PostDetailBaseViewHolder) holder).shareButton.setVisibility(View.GONE);
                    }
                } else if (itemWidth < 316) {
                    if (((PostDetailBaseViewHolder) holder).commentsCountButton != null) {
                        ((PostDetailBaseViewHolder) holder).commentsCountButton.setVisibility(View.GONE);
                    }
                    if (((PostDetailBaseViewHolder) holder).saveButton != null) {
                        ((PostDetailBaseViewHolder) holder).saveButton.setVisibility(View.VISIBLE);
                    }
                    if (((PostDetailBaseViewHolder) holder).shareButton != null) {
                        ((PostDetailBaseViewHolder) holder).shareButton.setVisibility(View.GONE);
                    }
                } else if (itemWidth < 420) {
                    if (((PostDetailBaseViewHolder) holder).commentsCountButton != null) {
                        ((PostDetailBaseViewHolder) holder).commentsCountButton.setVisibility(View.GONE);
                    }
                    if (((PostDetailBaseViewHolder) holder).saveButton != null) {
                        ((PostDetailBaseViewHolder) holder).saveButton.setVisibility(View.VISIBLE);
                    }
                    if (((PostDetailBaseViewHolder) holder).shareButton != null) {
                        ((PostDetailBaseViewHolder) holder).shareButton.setVisibility(View.VISIBLE);
                    }
                } else {
                    if (((PostDetailBaseViewHolder) holder).commentsCountButton != null) {
                        ((PostDetailBaseViewHolder) holder).commentsCountButton.setVisibility(View.VISIBLE);
                    }
                    if (((PostDetailBaseViewHolder) holder).saveButton != null) {
                        ((PostDetailBaseViewHolder) holder).saveButton.setVisibility(View.VISIBLE);
                    }
                    if (((PostDetailBaseViewHolder) holder).shareButton != null) {
                        ((PostDetailBaseViewHolder) holder).shareButton.setVisibility(View.VISIBLE);
                    }
                }
            } else {
                if (((PostDetailBaseViewHolder) holder).commentsCountButton != null) {
                    ((PostDetailBaseViewHolder) holder).commentsCountButton.setVisibility(View.VISIBLE);
                }
                if (((PostDetailBaseViewHolder) holder).saveButton != null) {
                    ((PostDetailBaseViewHolder) holder).saveButton.setVisibility(View.VISIBLE);
                }
                if (((PostDetailBaseViewHolder) holder).shareButton != null) {
                    ((PostDetailBaseViewHolder) holder).shareButton.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    @Nullable
    private Post.Preview getSuitablePreview(List<Post.Preview> previews) {
        Post.Preview preview;
        if (!previews.isEmpty()) {
            int previewIndex;
            if (mDataSavingMode && previews.size() > 2) {
                previewIndex = previews.size() / 2;
            } else {
                previewIndex = 0;
            }
            preview = previews.get(previewIndex);
            if (preview.getPreviewWidth() * preview.getPreviewHeight() > mMaxResolution) {
                for (int i = previews.size() - 1; i >= 1; i--) {
                    preview = previews.get(i);
                    if (preview.getPreviewWidth() * preview.getPreviewHeight() <= mMaxResolution) {
                        return preview;
                    }
                }
            }

            return preview;
        }

        // Thumbnail fallback for post detail view (e.g. crossposts without previews). Reddit's
        // `thumbnail` is at most 140px wide, so a preview synthesised from it gets stretched to the
        // full card width; skip it when the body already embeds its own media, where that upscale
        // would sit above content that renders itself. Same rule as issue #317, applied once here
        // rather than one holder at a time -- it still catches shapes that reach no other guard,
        // such as a crosspost that kept its own thumbnail while inheriting a parent's inline media.
        // A gallery post is exempt: its holder draws the gallery and only reads this preview to
        // bound the tile height.
        if (mPost != null && mPost.embedsInlineBodyMedia() && mPost.getPostType() != Post.GALLERY_TYPE) {
            return null;
        }

        String thumbnailUrl = mPost != null ? mPost.getThumbnailUrl() : null;
        if (thumbnailUrl != null && !thumbnailUrl.isEmpty() && !thumbnailUrl.equals("self")
                && !thumbnailUrl.equals("default") && !thumbnailUrl.equals("nsfw")
                && !thumbnailUrl.equals("spoiler") && !thumbnailUrl.equals("image")
                && thumbnailUrl.startsWith("http")) {
            return new Post.Preview(thumbnailUrl, 0, 0, "", "");
        }

        return null;
    }

    private void loadImage(PostDetailBaseViewHolder holder, @NonNull Post.Preview preview) {
        if (mPost == null) {
            return;
        }

        // Each layout declares its indicator gone, so that a bind path which loads nothing --
        // a video post Reddit generated no preview for -- cannot leave one spinning over an empty
        // slot forever. Starting a load is what turns it on, and that happens here.
        if (holder instanceof PostDetailImageAndGifAutoplayViewHolder) {
            ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.progressBarItemPostDetailImageAndGifAutoplay.setVisibility(View.VISIBLE);
            boolean blurImage = (mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit()) && !(mPost.getPostType() == Post.GIF_TYPE && mAutoplayNsfwVideos)) || (mPost.isSpoiler() && mNeedBlurSpoiler);
            String url = mPost.getPostType() == Post.IMAGE_TYPE || blurImage ? preview.getPreviewUrl() : mPost.getUrl();
            RequestBuilder<Drawable> imageRequestBuilder = mGlide.load(url)
                    .listener(new RequestListener<>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.progressBarItemPostDetailImageAndGifAutoplay.setVisibility(View.GONE);
                            ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setVisibility(View.VISIBLE);
                            ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setOnClickListener(view -> {
                                ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.progressBarItemPostDetailImageAndGifAutoplay.setVisibility(View.VISIBLE);
                                ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setVisibility(View.GONE);
                                loadImage(holder, preview);
                            });
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.loadWrapperItemPostDetailImageAndGifAutoplay.setVisibility(View.GONE);
                            // Re-correct the reserved aspect ratio from the actual drawable: the preview
                            // metadata ratio can differ from the bitmap Reddit actually serves, which would
                            // otherwise letterbox the image with black against the card background. Skip
                            // when the preview had no dimensions, since bindView intentionally uses a
                            // fixed-height CENTER_CROP layout in that case.
                            if (preview.getPreviewWidth() > 0 && preview.getPreviewHeight() > 0
                                    && resource.getIntrinsicWidth() > 0 && resource.getIntrinsicHeight() > 0) {
                                ((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay.setRatio((float) resource.getIntrinsicHeight() / resource.getIntrinsicWidth());
                            }
                            return false;
                        }
                    });

            if (blurImage) {
                imageRequestBuilder.apply(RequestOptions.bitmapTransform(new BlurTransformation(50, 10))).into(((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay);
            } else {
                imageRequestBuilder.centerInside().downsample(mSaveMemoryCenterInsideDownsampleStrategy).into(((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay);
            }
        } else if (holder instanceof PostDetailVideoAndGifPreviewHolder) {
            ((PostDetailVideoAndGifPreviewHolder) holder).binding.progressBarItemPostDetailVideoAndGifPreview.setVisibility(View.VISIBLE);
            RequestBuilder<Drawable> imageRequestBuilder = mGlide.load(preview.getPreviewUrl())
                    .listener(new RequestListener<>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            ((PostDetailVideoAndGifPreviewHolder) holder).binding.progressBarItemPostDetailVideoAndGifPreview.setVisibility(View.GONE);
                            ((PostDetailVideoAndGifPreviewHolder) holder).binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setVisibility(View.VISIBLE);
                            ((PostDetailVideoAndGifPreviewHolder) holder).binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setOnClickListener(view -> {
                                ((PostDetailVideoAndGifPreviewHolder) holder).binding.progressBarItemPostDetailVideoAndGifPreview.setVisibility(View.VISIBLE);
                                ((PostDetailVideoAndGifPreviewHolder) holder).binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setVisibility(View.GONE);
                                loadImage(holder, preview);
                            });
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            ((PostDetailVideoAndGifPreviewHolder) holder).binding.loadWrapperItemPostDetailVideoAndGifPreview.setVisibility(View.GONE);
                            // Re-correct the reserved aspect ratio from the actual drawable: the preview
                            // metadata ratio can differ from the bitmap Reddit actually serves, which would
                            // otherwise letterbox the image with black against the card background.
                            if (resource.getIntrinsicWidth() > 0 && resource.getIntrinsicHeight() > 0) {
                                ((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview.setRatio((float) resource.getIntrinsicHeight() / resource.getIntrinsicWidth());
                            }
                            return false;
                        }
                    });

            if ((mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit())) || (mPost.isSpoiler() && mNeedBlurSpoiler)) {
                imageRequestBuilder.apply(RequestOptions.bitmapTransform(new BlurTransformation(50, 10)))
                        .into(((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview);
            } else {
                imageRequestBuilder.centerInside().downsample(mSaveMemoryCenterInsideDownsampleStrategy).into(((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview);
            }
        } else if (holder instanceof PostDetailLinkViewHolder) {
            ((PostDetailLinkViewHolder) holder).binding.progressBarItemPostDetailLink.setVisibility(View.VISIBLE);
            RequestBuilder<Drawable> imageRequestBuilder = mGlide.load(preview.getPreviewUrl())
                    .listener(new RequestListener<>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            ((PostDetailLinkViewHolder) holder).binding.progressBarItemPostDetailLink.setVisibility(View.GONE);
                            ((PostDetailLinkViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailLink.setVisibility(View.VISIBLE);
                            ((PostDetailLinkViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailLink.setOnClickListener(view -> {
                                ((PostDetailLinkViewHolder) holder).binding.progressBarItemPostDetailLink.setVisibility(View.VISIBLE);
                                ((PostDetailLinkViewHolder) holder).binding.loadImageErrorTextViewItemPostDetailLink.setVisibility(View.GONE);
                                loadImage(holder, preview);
                            });
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            ((PostDetailLinkViewHolder) holder).binding.loadWrapperItemPostDetailLink.setVisibility(View.GONE);
                            // Re-correct the reserved aspect ratio from the actual drawable: the preview
                            // metadata ratio can differ from the bitmap Reddit actually serves, which would
                            // otherwise letterbox the image with black against the card background.
                            if (resource.getIntrinsicWidth() > 0 && resource.getIntrinsicHeight() > 0) {
                                ((PostDetailLinkViewHolder) holder).binding.imageViewItemPostDetailLink.setRatio((float) resource.getIntrinsicHeight() / resource.getIntrinsicWidth());
                            }
                            return false;
                        }
                    });

            if ((mPost.isNSFW() && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit())) || (mPost.isSpoiler() && mNeedBlurSpoiler)) {
                imageRequestBuilder.apply(RequestOptions.bitmapTransform(new BlurTransformation(50, 10)))
                        .into(((PostDetailLinkViewHolder) holder).binding.imageViewItemPostDetailLink);
            } else {
                imageRequestBuilder.centerInside().downsample(mSaveMemoryCenterInsideDownsampleStrategy).into(((PostDetailLinkViewHolder) holder).binding.imageViewItemPostDetailLink);
            }
        }
    }

    @SuppressWarnings("ReferenceEquality") // Identity is the point; see below.
    public void updatePost(@NonNull Post post) {
        // The fragment calls this on every emission of the view model's data state, including the
        // ones that only moved the comment list -- collapsing a comment, a reply landing. Those
        // carry the very Post instance the row is already showing, and rebinding for one restarts
        // the video on it: issue #423. Reference equality is the test, as it is for the in-flight
        // clip fetches above, because Post.equals() folds in mutable state, so a moderation action
        // that changed the post in place would read as "no change" and never reach the row.
        if (mPost == post) {
            return;
        }
        boolean hadPost = mPost != null;
        mPost = post;
        mCommentFaces.prefetch(post.getSubredditName());
        if (hadPost) {
            // The one row changes in place, so it keeps the ExoPlayer attached to it: see
            // RebindInPlaceItemAnimator. notifyDataSetChanged() would mark the holder invalid,
            // which recycles the view and releases the player with it.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE);
        } else {
            // getItemCount() was 0 until now, so the row is appearing rather than changing.
            notifyItemInserted(0);
        }
        mImageAndGifEntry.setBlurImage(
                (post.isNSFW() && mNeedBlurNsfw
                        && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment != null && mFragment.getIsNsfwSubreddit()))
                        || (post.isSpoiler() && mNeedBlurSpoiler)
        );
    }

    public void setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(boolean needBlurNsfw, boolean doNotBlurNsfwInNsfwSubreddits) {
        mNeedBlurNsfw = needBlurNsfw;
        mDoNotBlurNsfwInNsfwSubreddits = doNotBlurNsfwInNsfwSubreddits;
    }

    public void setBlurSpoiler(boolean needBlurSpoiler) {
        mNeedBlurSpoiler = needBlurSpoiler;
    }

    public boolean setAutoplay(boolean autoplay) {
        if (mAutoplay != autoplay) {
            mAutoplay = autoplay;
            return true;
        }

        return false;
    }

    public boolean setDataSavingMode(boolean dataSavingMode) {
        if (mDataSavingMode != dataSavingMode) {
            mDataSavingMode = dataSavingMode;
            mEmotePlugin.setDataSavingMode(dataSavingMode);
            mImageAndGifEntry.setDataSavingMode(dataSavingMode);
            mCommentFaces.setDataSavingMode(dataSavingMode);

            return true;
        }

        return false;
    }

    /** Rebinds the post body if it may hold a face from {@code subreddit}, whose stylesheet just arrived. */
    private void onCommentFacesLoaded(String subreddit) {
        if (mPost != null && getItemCount() > 0 && subreddit.equalsIgnoreCase(mPost.getSubredditName())
                && CommentFaces.mayContainFace(mPost.getSelfText())) {
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE);
        }
    }

    public void setAutoplayCommentGif(boolean autoplayCommentGif) {
        mImageAndGifEntry.setAutoplayCommentGif(autoplayCommentGif);
        mEmotePlugin.setAutoplayCommentGif(autoplayCommentGif);
    }

    public void addOneComment() {
        if (mPost != null) {
            mPost.setNComments(mPost.getNComments() + 1);
            notifyItemChanged(0);
        }
    }

    private void applyTypeColor(CustomTextView typeTextView, int postType) {
        if (typeTextView == null) return;
        int color;
        switch (postType) {
            case Post.VIDEO_TYPE:
                color = mVideoTypeBackgroundColor;
                break;
            case Post.GIF_TYPE:
                color = mGifTypeBackgroundColor;
                break;
            case Post.IMAGE_TYPE:
                color = mImageTypeBackgroundColor;
                break;
            case Post.LINK_TYPE:
            case Post.NO_PREVIEW_LINK_TYPE:
                color = mLinkTypeBackgroundColor;
                break;
            case Post.GALLERY_TYPE:
                color = mGalleryTypeBackgroundColor;
                break;
            case Post.TEXT_TYPE:
                color = mTextTypeBackgroundColor;
                break;
            default:
                color = mTextTypeBackgroundColor;
                break;
        }
        typeTextView.setBackgroundColor(color);
        typeTextView.setBorderColor(color);
    }

    /**
     * Fills a seeded image-host album in with its real images, the post-detail half of what the feed
     * card does; see {@code PostRecyclerViewAdapter.resolveImageHostGallery}.
     *
     * There is one post on this screen and it lives as long as the screen does, so there is no
     * holder to recycle and no request to cancel -- the flag on the post is what stops it scraping
     * twice, and the shared cache means arriving here from the feed costs nothing at all.
     */
    /**
     * The image the carousel should be on, from the fragment that owns it.
     *
     * Not from the post: this screen's post object is replaced on every update, so reading it there
     * would put the carousel back to image one the first time the user voted.
     */
    private int currentGalleryPage() {
        return mFragment == null ? 0 : mFragment.getCurrentGalleryPage();
    }

    /**
     * Whether the carousel is drawing the single placeholder tile an image-host album is seeded
     * with, rather than the album itself.
     *
     * A one-tile carousel reports settling on tile zero as soon as it is laid out, and that is not
     * the user moving it. Taken as one it overwrites the page they were actually on -- which is
     * every time the post object is replaced, because the replacement is a fresh parse that has not
     * read the album page.
     */
    private boolean showingSeededAlbum() {
        Post post = mPost;
        return post != null && post.isImageHostAlbum() && !post.isImageHostGalleryResolved();
    }

    private void resolveImageHostGallery(PostDetailGalleryViewHolder holder) {
        Post post = mPost;
        if (post == null || post.isImageHostGalleryResolved()) {
            return;
        }
        ImageHostUtils.Host imageHost = post.getImageHost();
        String pageUrl = post.getUrl();
        if (imageHost == null || pageUrl == null) {
            return;
        }

        FetchImageHostMedia.fetchAlbumInRecyclerViewAdapter(mExecutor, new Handler(),
                mImageHostOkHttpClient, imageHost, pageUrl, new FetchImageHostMedia.Cancellable(),
                media -> {
                    post.setResolvedImageHostGallery(FetchImageHostMedia.toGallery(
                            media, post.getSubredditName(), post.getId()));
                    if (mPost == post) {
                        // The grid was given its columns for the single cover tile it was seeded with.
                        applyGalleryGridSpan(holder, post.getGallery().size());
                        holder.adapter.setGalleryImages(post.getGallery());
                        // The remembered page, not page one: the seeded card held a single tile, so
                        // resolving it would otherwise snap a resumed album back to its cover.
                        int size = post.getGallery().size();
                        int page = Math.max(0, Math.min(currentGalleryPage(), size - 1));
                        holder.binding.imageIndexTextViewItemPostDetailGallery.setText(mActivity.getString(
                                R.string.image_index_in_gallery, page + 1, size));
                        // Not under a finger: the album landing while the user is already swiping
                        // the cover must not pull the carousel back.
                        if (page > 0 && !mShowGalleryMediaAsGrid
                                && holder.binding.galleryRecyclerViewItemPostDetailGallery.getScrollState()
                                        == RecyclerView.SCROLL_STATE_IDLE) {
                            holder.binding.galleryRecyclerViewItemPostDetailGallery.scrollToPosition(page);
                        }
                    }
                });
    }

    /**
     * Gives the header's gallery grid its columns for {@code gallerySize} images (GalleryGridCell),
     * the item decoration agreeing; nothing for the pager. On every bind, and again when an
     * image-host album arrives after the header was bound with its cover.
     */
    private static void applyGalleryGridSpan(PostDetailGalleryViewHolder holder, int gallerySize) {
        RecyclerView galleryList = holder.binding.galleryRecyclerViewItemPostDetailGallery;
        if (!(galleryList.getLayoutManager() instanceof GridLayoutManager)) {
            return;
        }
        int spanCount = GalleryGridCell.spanCount(gallerySize);
        ((GridLayoutManager) galleryList.getLayoutManager()).setSpanCount(spanCount);
        if (galleryList.getItemDecorationCount() > 0) {
            RecyclerView.ItemDecoration itemDecoration = galleryList.getItemDecorationAt(0);
            if (itemDecoration instanceof PostGalleryGridLayoutItemDecoration) {
                ((PostGalleryGridLayoutItemDecoration) itemDecoration).setSpanCount(spanCount);
            }
        }
    }

    public void provideItemWidth(int width) {
        itemWidth = width;
    }

    private void openMedia(@Nullable Post post) {
        openMedia(post, 0);
    }

    private void openMedia(@Nullable Post post, int galleryItemIndex) {
        openMedia(post, galleryItemIndex, -1);
    }

    private void openMedia(@Nullable Post post, long videoProgress) {
        openMedia(post, 0, videoProgress);
    }

    @OptIn(markerClass = UnstableApi.class)
    private void openMedia(@Nullable Post post, int galleryItemIndex, long videoProgress) {
        if (post == null) {
            return;
        }
        if (canStartActivity) {
            canStartActivity = false;
            if (post.getPostType() == Post.VIDEO_TYPE) {
                Intent intent = new Intent(mActivity, ViewVideoActivity.class);
                if (post.isImgur()) {
                    intent.setData(Uri.parse(post.getVideoUrl()));
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_IMGUR);
                } else if (post.isRedgifs()) {
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_REDGIFS);
                    intent.putExtra(ViewVideoActivity.EXTRA_REDGIFS_ID, post.getRedgifsId());
                    intent.setData(Uri.parse(post.getVideoUrl()));
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getVideoDownloadUrl());
                } else if (post.isStreamable()) {
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_STREAMABLE);
                    intent.putExtra(ViewVideoActivity.EXTRA_STREAMABLE_SHORT_CODE, post.getStreamableShortCode());
                    if (post.isLoadedStreamableVideoAlready()) {
                        intent.setData(Uri.parse(post.getVideoUrl()));
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getVideoDownloadUrl());
                    }
                } else if (post.isShortClip()) {
                    ShortClipHostUtils.Host shortClipHost = post.getShortClipHost();
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_SHORT_CLIP);
                    intent.putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_HOST, shortClipHost == null ? null : shortClipHost.name());
                    intent.putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_ID, post.getShortClipId());
                    if (post.isLoadedStreamableVideoAlready()) {
                        intent.setData(Uri.parse(post.getVideoUrl()));
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getVideoDownloadUrl());
                    }
                } else if (post.isMlbClip()) {
                    // A direct single-file MP4. Without this it would fall into the branch below,
                    // which means VIDEO_TYPE_NORMAL, and the player builds an HlsMediaSource for
                    // that -- an HLS parser handed an MP4. Tumblr needed the same override.
                    intent.setData(Uri.parse(post.getVideoUrl()));
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_DIRECT);
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getVideoDownloadUrl());
                } else {
                    intent.setData(Uri.parse(post.getVideoUrl()));
                    intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, post.getSubredditName());
                    intent.putExtra(ViewVideoActivity.EXTRA_ID, post.getId());
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getVideoDownloadUrl());
                }
                intent.putExtra(ViewVideoActivity.EXTRA_POST, post);
                if (videoProgress > 0) {
                    intent.putExtra(ViewVideoActivity.EXTRA_PROGRESS_SECONDS, videoProgress);
                }
                intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, post.isNSFW());
                mActivity.startActivity(intent);
            } else if (post.getPostType() == Post.IMAGE_TYPE) {
                // An imgchest or imgbb post's url is the album's landing page rather than an image,
                // and it can address twenty of them, so it goes to the album pager. Handing that
                // url to the single-image viewer would hand Glide an HTML document.
                Intent albumIntent = ViewImgurMediaActivity.newImageHostAlbumIntent(mActivity, post);
                if (albumIntent == null) {
                    Intent intent = new Intent(mActivity, ViewImageOrGifActivity.class);
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, post.getUrl());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, post.getSubredditName()
                            + "-" + post.getId() + ".jpg");
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, post.getTitle());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, post.getId());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENTS_POST_ID_KEY, post.getId());
                    intent.putExtra(PostComments.EXTRA_OPENED_FROM_POST, true);
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, post.getSubredditName());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, post.isNSFW());
                    mActivity.startActivity(intent);
                } else {
                    mActivity.startActivity(albumIntent);
                }
            } else if (post.getPostType() == Post.GIF_TYPE) {
                if (post.getMp4Variant() != null) {
                    Intent intent = new Intent(mActivity, ViewVideoActivity.class);
                    intent.setData(Uri.parse(post.getMp4Variant()));
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_DIRECT);
                    intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, post.getSubredditName());
                    intent.putExtra(ViewVideoActivity.EXTRA_ID, post.getId());
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.getMp4Variant());
                    intent.putExtra(ViewVideoActivity.EXTRA_POST, post);
                    intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, post.isNSFW());
                    mActivity.startActivity(intent);
                } else {
                    Intent intent = new Intent(mActivity, ViewImageOrGifActivity.class);
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, post.getSubredditName()
                            + "-" + post.getId() + ".gif");
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, post.getVideoUrl());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, post.getTitle());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, post.getId());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENTS_POST_ID_KEY, post.getId());
                    intent.putExtra(PostComments.EXTRA_OPENED_FROM_POST, true);
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, post.getSubredditName());
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, post.isNSFW());
                    mActivity.startActivity(intent);
                }
            } else if (post.getPostType() == Post.LINK_TYPE || post.getPostType() == Post.NO_PREVIEW_LINK_TYPE) {
                Intent intent = new Intent(mActivity, LinkResolverActivity.class);
                Uri uri = Uri.parse(post.getUrl());
                intent.setData(uri);
                intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, post.isNSFW());
                intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, post.getSubredditName());
                intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, post.getTitle());
                mActivity.startActivity(intent);
            } else if (post.getPostType() == Post.GALLERY_TYPE) {
                // An image-host album whose page has not been read yet has only its cover tile, so the
                // gallery viewer would show one picture and call it the album. The album viewer reads
                // the page itself, which is the whole point of it.
                if (post.isImageHostAlbum() && !post.isImageHostGalleryResolved()) {
                    Intent albumIntent = ViewImgurMediaActivity.newImageHostAlbumIntent(mActivity, post);
                    if (albumIntent != null) {
                        mActivity.startActivity(albumIntent);
                        return;
                    }
                }
                Intent intent = new Intent(mActivity, ViewRedditGalleryActivity.class);
                intent.putExtra(ViewRedditGalleryActivity.EXTRA_POST, post);
                intent.putExtra(PostComments.EXTRA_OPENED_FROM_POST, true);
                intent.putExtra(ViewRedditGalleryActivity.EXTRA_GALLERY_ITEM_INDEX, galleryItemIndex);
                mActivity.startActivity(intent);
            }
        }
    }

    /**
     * Brings the header video, if one is set up, in line with the remembered mute choice, which the
     * full-screen player's button may have changed.
     */
    @OptIn(markerClass = UnstableApi.class)
    public void followRememberedMute(RecyclerView recyclerView) {
        Boolean mute = mVideoMuteManager.getMasterMutingOption();
        if (mute == null) {
            return;
        }
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
            RecyclerView.ViewHolder holder = recyclerView.getChildViewHolder(recyclerView.getChildAt(i));
            if (holder instanceof PostDetailBaseVideoAutoplayViewHolder) {
                ((PostDetailBaseVideoAutoplayViewHolder) holder).applyMute(mute);
            }
        }
    }

    /**
     * Rebinds the one row when the post's author is {@code username}, whose tag has just changed,
     * or when {@code username} is null and every tag went. A rebind reloads the header's avatar
     * and flair, so another user's tag changing is not a reason for one.
     */
    public void notifyUserTagChanged(@Nullable String username) {
        // No post yet means no row to rebind; the bind that comes with the post reads the tag.
        if (mPost == null) {
            return;
        }
        if (username == null || username.equalsIgnoreCase(mPost.getAuthor())) {
            // In place, so a tag changing does not restart the video on the row. See updatePost.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE);
        }
    }

    /**
     * Takes the new list of followed, saved and favourited users, and rebinds the header only when
     * this post's author is one of the users that moved between them.
     */
    public void setUserMarks(UserMarks userMarks) {
        UserMarkChanges changes = userMarks.changedFrom(mUserMarks);
        mUserMarks = userMarks;
        if (mPost != null && changes.affects(mPost.getAuthor())) {
            // In place, so a mark changing does not restart the video on the row. See updatePost.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE);
        }
    }

    /**
     * Puts the row's conditional decoration back to bare, so a bind only has to say what this post
     * does carry.
     *
     * <p>Runs at the top of every bind as well as on a recycle. A rebind in place -- which is how
     * the post's own state reaches the row, see {@link #updatePost} -- never passes through the
     * pool, so anything left standing from the previous state would stay on the row: the filled
     * arrow of a vote that has since been switched, a lock or spoiler chip a moderator has just
     * taken off, the body of a self post whose text was removed.
     */
    private void resetRowDecoration(@NonNull PostDetailBaseViewHolder holder) {
        holder.userTextView.setTextColor(mUsernameColor);
        holder.userTextView.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
        holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
        holder.upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
        holder.scoreTextView.setTextColor(mPostIconAndInfoColor);
        holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
        holder.downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
        holder.flairTextView.setVisibility(View.GONE);
        holder.recoveredTextView.setVisibility(View.GONE);
        holder.lockedImageView.setVisibility(View.GONE);
        holder.spoilerTextView.setVisibility(View.GONE);
        holder.nsfwTextView.setVisibility(View.GONE);
        holder.contentMarkdownView.setVisibility(View.GONE);
        holder.archivedImageView.setVisibility(View.GONE);
        holder.crosspostImageView.setVisibility(View.GONE);
    }

    @OptIn(markerClass = UnstableApi.class)
    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof PostDetailBaseViewHolder) {
            resetRowDecoration((PostDetailBaseViewHolder) holder);

            if (holder instanceof PostDetailBaseVideoAutoplayViewHolder) {
                if (((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall != null && !((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall.isCanceled()) {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall.cancel();
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).fetchRedgifsOrStreamableVideoCall = null;
                }
                // Deliberately not cancelled here. This adapter holds one row for one post, and
                // loading a post detail rebinds it two or three times in a few hundred
                // milliseconds -- each clip URL that resolves notifies the row again, which
                // recycles the holder and binds it straight back. Cancelling on recycle killed
                // each resolve a few milliseconds after it started, so no fetch ever finished and
                // the clip sat on its preview image forever. A recycle here means "rebinding the
                // same post" (updatePost is exempt: it rebinds in place and never reaches this),
                // not "the reader scrolled away", which is what the feed's cancellation is for.
                // The repeat
                // binds are cheap because FetchShortClipVideo caches by host and clip id, and a
                // result that arrives for a superseded post is dropped by the identity guard.
                ((PostDetailBaseVideoAutoplayViewHolder) holder).mErrorLoadingRedgifsImageView.setVisibility(View.GONE);
                ((PostDetailBaseVideoAutoplayViewHolder) holder).videoQualityButton.setVisibility(View.GONE);
                ((PostDetailBaseVideoAutoplayViewHolder) holder).muteButton.setVisibility(View.GONE);
                if (!((PostDetailBaseVideoAutoplayViewHolder) holder).isManuallyPaused) {
                    ((PostDetailBaseVideoAutoplayViewHolder) holder).resetVolume();
                }
                mGlide.clear(((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView);
                ((PostDetailBaseVideoAutoplayViewHolder) holder).previewImageView.setVisibility(View.GONE);
                ((PostDetailBaseVideoAutoplayViewHolder) holder).setDefaultResolutionAlready = false;
            } else if (holder instanceof PostDetailVideoAndGifPreviewHolder) {
                mGlide.clear(((PostDetailVideoAndGifPreviewHolder) holder).binding.imageViewItemPostDetailVideoAndGifPreview);
            } else if (holder instanceof PostDetailImageAndGifAutoplayViewHolder) {
                mGlide.clear(((PostDetailImageAndGifAutoplayViewHolder) holder).binding.imageViewItemPostDetailImageAndGifAutoplay);
            } else if (holder instanceof PostDetailLinkViewHolder) {
                mGlide.clear(((PostDetailLinkViewHolder) holder).binding.imageViewItemPostDetailLink);
            } else if (holder instanceof PostDetailGalleryViewHolder) {
                ((PostDetailGalleryViewHolder) holder).binding.galleryFrameLayoutItemPostDetailGallery.setVisibility(View.GONE);
                ((PostDetailGalleryViewHolder) holder).binding.noPreviewPostTypeImageViewItemPostDetailGallery.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return mPost == null ? 0 : 1;
    }

    @Nullable
    @Override
    public Object getKeyForOrder(int order) {
        return mPost;
    }

    @Nullable
    @Override
    public Integer getOrderForKey(@NonNull Object key) {
        return 0;
    }

    public void setCanPlayVideo(boolean canPlayVideo) {
        this.canPlayVideo = canPlayVideo;
    }

    public interface PostDetailRecyclerViewAdapterCallback {
        void updatePost(Post post);
    }

    public class PostDetailBaseViewHolder extends RecyclerView.ViewHolder {
        AspectRatioGifImageView iconGifImageView;
        TextView subredditTextView;
        TextView userTextView;
        TextView authorFlairTextView;
        TextView postTimeTextView;
        TextView titleTextView;
        CustomTextView typeTextView;
        ImageView crosspostImageView;
        ImageView archivedImageView;
        ImageView lockedImageView;
        CustomTextView nsfwTextView;
        CustomTextView spoilerTextView;
        CustomTextView flairTextView;
        CustomTextView recoveredTextView;
        TextView upvoteRatioTextView;
        RecyclerView contentMarkdownView;
        ConstraintLayout bottomConstraintLayout;
        MaterialButton upvoteButton;
        TextView scoreTextView;
        MaterialButton downvoteButton;
        MaterialButton commentsCountButton;
        MaterialButton saveButton;
        MaterialButton shareButton;

        PostDetailBaseViewHolder(@NonNull View itemView) {
            super(itemView);
        }

        void setBaseView(AspectRatioGifImageView iconGifImageView,
                         TextView subredditTextView,
                         TextView userTextView,
                         TextView authorFlairTextView,
                         TextView postTimeTextView,
                         TextView titleTextView,
                         CustomTextView typeTextView,
                         ImageView crosspostImageView,
                         ImageView archivedImageView,
                         ImageView lockedImageView,
                         CustomTextView nSFWTextView,
                         CustomTextView spoilerTextView,
                         CustomTextView flairTextView,
                         CustomTextView recoveredTextView,
                         TextView upvoteRatioTextView,
                         RecyclerView contentMarkdownView,
                         ConstraintLayout bottomConstraintLayout,
                         MaterialButton upvoteButton,
                         TextView scoreTextView,
                         MaterialButton downvoteButton,
                         MaterialButton commentsCountButton,
                         MaterialButton saveButton,
                         MaterialButton shareButton) {
            this.iconGifImageView = iconGifImageView;
            this.subredditTextView = subredditTextView;
            this.userTextView = userTextView;
            this.authorFlairTextView = authorFlairTextView;
            this.postTimeTextView = postTimeTextView;
            this.titleTextView = titleTextView;
            this.typeTextView = typeTextView;
            this.crosspostImageView = crosspostImageView;
            this.archivedImageView = archivedImageView;
            this.lockedImageView = lockedImageView;
            this.nsfwTextView = nSFWTextView;
            this.spoilerTextView = spoilerTextView;
            this.flairTextView = flairTextView;
            this.recoveredTextView = recoveredTextView;
            this.upvoteRatioTextView = upvoteRatioTextView;
            this.contentMarkdownView = contentMarkdownView;
            this.bottomConstraintLayout = bottomConstraintLayout;
            this.upvoteButton = upvoteButton;
            this.scoreTextView = scoreTextView;
            this.downvoteButton = downvoteButton;
            this.commentsCountButton = commentsCountButton;
            this.saveButton = saveButton;
            this.shareButton = shareButton;

            itemView.setOnLongClickListener(v -> {
                if (mPost == null) {
                    return false;
                }
                PostOptionsBottomSheetFragment postOptionsBottomSheetFragment;
                if (mPost.getPostType() == Post.GALLERY_TYPE && this instanceof PostDetailGalleryViewHolder) {
                    RecyclerView.LayoutManager layoutManager = ((PostDetailGalleryViewHolder) this).binding.galleryRecyclerViewItemPostDetailGallery.getLayoutManager();
                    if (layoutManager instanceof LinearLayoutManagerBugFixed) {
                        postOptionsBottomSheetFragment = PostOptionsBottomSheetFragment.newInstance(mPost,
                                mFragment.getPostListPosition(),
                                ((LinearLayoutManagerBugFixed) layoutManager).findFirstVisibleItemPosition(),
                                false);
                    } else {
                        postOptionsBottomSheetFragment = PostOptionsBottomSheetFragment.newInstance(mPost, mFragment.getPostListPosition(), false);
                    }
                } else {
                    postOptionsBottomSheetFragment = PostOptionsBottomSheetFragment.newInstance(mPost, mFragment.getPostListPosition(), false);
                }
                postOptionsBottomSheetFragment.show(mFragment.getChildFragmentManager(), postOptionsBottomSheetFragment.getTag());
                return true;
            });

            iconGifImageView.setOnClickListener(view -> subredditTextView.performClick());

            subredditTextView.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }
                Intent intent;
                intent = new Intent(mActivity, ViewSubredditDetailActivity.class);
                intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY,
                        mPost.getSubredditName());
                mActivity.startActivity(intent);
            });

            userTextView.setOnClickListener(view -> {
                if (mPost == null || mPost.isAuthorDeleted()) {
                    return;
                }
                Intent intent = new Intent(mActivity, ViewUserDetailActivity.class);
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, mPost.getAuthor());
                mActivity.startActivity(intent);
            });

            authorFlairTextView.setOnClickListener(view -> userTextView.performClick());

            postTimeTextView.setOnClickListener(view -> {
                if (mPost == null || !mPost.isEdited()) {
                    return;
                }
                Toast.makeText(view.getContext(), view.getContext().getString(R.string.edited_time,
                        Utils.getTimeText(mActivity, mShowElapsedTime, mLocale, mPost.getEditedTimeMillis(), mTimeFormatPattern)
                ), Toast.LENGTH_SHORT).show();
            });
            // A clickable child consumes the touch, so without this the timestamp would swallow the
            // long press that opens the post options sheet -- on every post, edited or not, since
            // the listener above is attached once at construction.
            postTimeTextView.setOnLongClickListener(view -> itemView.performLongClick());

            crosspostImageView.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }
                Intent crosspostIntent = new Intent(mActivity, ViewPostDetailActivity.class);
                crosspostIntent.putExtra(ViewPostDetailActivity.EXTRA_POST_ID, mPost.getCrosspostParentId());
                mActivity.startActivity(crosspostIntent);
            });

            if (!mHidePostType) {
                typeTextView.setOnClickListener(view -> {
                    if (mPost == null) {
                        return;
                    }
                    Intent intent = new Intent(mActivity, FilteredPostsActivity.class);
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, mPost.getSubredditNamePrefixed().substring(2));
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE_FILTER, mPost.getPostType());
                    mActivity.startActivity(intent);
                });
            } else {
                typeTextView.setVisibility(View.GONE);
            }

            if (!mHidePostFlair) {
                flairTextView.setOnClickListener(view -> {
                    if (mPost == null) {
                        return;
                    }
                    Intent intent = new Intent(mActivity, FilteredPostsActivity.class);
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, mPost.getSubredditNamePrefixed().substring(2));
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                    intent.putExtra(FilteredPostsActivity.EXTRA_CONTAIN_FLAIR, mPost.getFlair());
                    mActivity.startActivity(intent);
                });
            } else {
                flairTextView.setVisibility(View.GONE);
            }

            nSFWTextView.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }
                Intent intent = new Intent(mActivity, FilteredPostsActivity.class);
                intent.putExtra(FilteredPostsActivity.EXTRA_NAME, mPost.getSubredditNamePrefixed().substring(2));
                intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE_FILTER, Post.NSFW_TYPE);
                mActivity.startActivity(intent);
            });

            contentMarkdownView.setLayoutManager(new SwipeLockLinearLayoutManager(mActivity, new SwipeLockInterface() {
                @Override
                public void lockSwipe() {
                    mActivity.lockSwipeRightToGoBack();
                }

                @Override
                public void unlockSwipe() {
                    mActivity.unlockSwipeRightToGoBack();
                }
            }));

            mMarkwonAdapter.setOnLongClickListener(v -> {
                if (mPost == null) {
                    return false;
                }
                CopyTextBottomSheetFragment.show(
                        mFragment.getChildFragmentManager(),
                        mPost.getSelfTextPlain(), mPost.getSelfText()
                );
                return true;
            });

            upvoteButton.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }

                if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (mPost.isArchived()) {
                        Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                ColorStateList previousUpvoteButtonIconTint = upvoteButton.getIconTint();
                ColorStateList previousDownvoteButtonIconTint = downvoteButton.getIconTint();
                int previousScoreTextViewColor = scoreTextView.getCurrentTextColor();
                Drawable previousUpvoteButtonDrawable = upvoteButton.getIcon();
                Drawable previousDownvoteButtonDrawable = downvoteButton.getIcon();

                int previousVoteType = mPost.getVoteType();
                String newVoteType;

                downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
                downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));

                if (previousVoteType != 1) {
                    //Not upvoted before
                    mPost.setVoteType(1);
                    newVoteType = APIUtils.DIR_UPVOTE;
                    upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp);
                    upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor));
                    scoreTextView.setTextColor(mUpvotedColor);
                } else {
                    //Upvoted before
                    mPost.setVoteType(0);
                    newVoteType = APIUtils.DIR_UNVOTE;
                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
                    upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                    scoreTextView.setTextColor(mPostIconAndInfoColor);
                }

                if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (previousVoteType == 1) {
                        ReadPostModification.deleteReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_UPVOTED_POSTS);
                    } else {
                        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_UPVOTED_POSTS,
                                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences));
                    }
                    mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    return;
                } else {
                    if (!mHideTheNumberOfVotes) {
                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                mPost.getScore() + mPost.getVoteType()));
                    }
                }

                VoteThing.voteThing(mActivity, mOauthRetrofit, mAccessToken, new VoteThing.VoteThingWithoutPositionListener() {
                    @Override
                    public void onVoteThingSuccess() {
                        if (mPost == null) return;
                        if (newVoteType.equals(APIUtils.DIR_UPVOTE)) {
                            mPost.setVoteType(1);
                            upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp);
                            upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor));
                            scoreTextView.setTextColor(mUpvotedColor);
                        } else {
                            mPost.setVoteType(0);
                            upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
                            upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                            scoreTextView.setTextColor(mPostIconAndInfoColor);
                        }

                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
                        downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                    mPost.getScore() + mPost.getVoteType()));
                        }

                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    }

                    @Override
                    public void onVoteThingFail() {
                        if (mPost == null) return;
                        Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show();
                        mPost.setVoteType(previousVoteType);
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                    mPost.getScore() + previousVoteType));
                        }
                        upvoteButton.setIcon(previousUpvoteButtonDrawable);
                        upvoteButton.setIconTint(previousUpvoteButtonIconTint);
                        scoreTextView.setTextColor(previousScoreTextViewColor);
                        downvoteButton.setIcon(previousDownvoteButtonDrawable);
                        downvoteButton.setIconTint(previousDownvoteButtonIconTint);

                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    }
                }, mPost.getFullName(), newVoteType);
            });

            scoreTextView.setOnClickListener(view -> {
                upvoteButton.performClick();
            });

            downvoteButton.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }

                if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (mPost.isArchived()) {
                        Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                ColorStateList previousUpvoteButtonIconTint = upvoteButton.getIconTint();
                ColorStateList previousDownvoteButtonIconTint = downvoteButton.getIconTint();
                int previousScoreTextViewColor = scoreTextView.getCurrentTextColor();
                Drawable previousUpvoteButtonDrawable = upvoteButton.getIcon();
                Drawable previousDownvoteButtonDrawable = downvoteButton.getIcon();

                int previousVoteType = mPost.getVoteType();
                String newVoteType;

                upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
                upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));

                if (previousVoteType != -1) {
                    //Not downvoted before
                    mPost.setVoteType(-1);
                    newVoteType = APIUtils.DIR_DOWNVOTE;
                    downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp);
                    downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor));
                    scoreTextView.setTextColor(mDownvotedColor);
                } else {
                    //Downvoted before
                    mPost.setVoteType(0);
                    newVoteType = APIUtils.DIR_UNVOTE;
                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
                    downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                    scoreTextView.setTextColor(mPostIconAndInfoColor);
                }

                if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (previousVoteType == -1) {
                        ReadPostModification.deleteReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_DOWNVOTED_POSTS);
                    } else {
                        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
                                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences));
                    }
                    mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    return;
                } else {
                    if (!mHideTheNumberOfVotes) {
                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                mPost.getScore() + mPost.getVoteType()));
                    }
                }

                VoteThing.voteThing(mActivity, mOauthRetrofit, mAccessToken, new VoteThing.VoteThingWithoutPositionListener() {
                    @Override
                    public void onVoteThingSuccess() {
                        if (mPost == null) return;
                        if (newVoteType.equals(APIUtils.DIR_DOWNVOTE)) {
                            mPost.setVoteType(-1);
                            downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp);
                            downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor));
                            scoreTextView.setTextColor(mDownvotedColor);
                        } else {
                            mPost.setVoteType(0);
                            downvoteButton.setIconResource(R.drawable.ic_downvote_24dp);
                            downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                            scoreTextView.setTextColor(mPostIconAndInfoColor);
                        }

                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp);
                        upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                    mPost.getScore() + mPost.getVoteType()));
                        }

                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    }

                    @Override
                    public void onVoteThingFail() {
                        if (mPost == null) return;
                        Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show();
                        mPost.setVoteType(previousVoteType);
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes,
                                    mPost.getScore() + previousVoteType));
                        }
                        upvoteButton.setIcon(previousUpvoteButtonDrawable);
                        upvoteButton.setIconTint(previousUpvoteButtonIconTint);
                        scoreTextView.setTextColor(previousScoreTextViewColor);
                        downvoteButton.setIcon(previousDownvoteButtonDrawable);
                        downvoteButton.setIconTint(previousDownvoteButtonIconTint);

                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    }
                }, mPost.getFullName(), newVoteType);
            });

            if (!mHideTheNumberOfComments) {
                this.commentsCountButton.setOnClickListener(view -> {
                    if (mPost == null) {
                        return;
                    }

                    if (mPost.isArchived()) {
                        Toast.makeText(mActivity, R.string.archived_post_comment_unavailable, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (mPost.isLocked()) {
                        Toast.makeText(mActivity, R.string.locked_post_comment_unavailable, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (mAccountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                        Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Intent intent = new Intent(mActivity, CommentActivity.class);
                    intent.putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, mPost.getFullName());
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, mPost.getTitle());
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, mPost.getSelfText());
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, mPost.getSelfTextPlain());
                    intent.putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, mPost.getSubredditName());
                    intent.putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false);
                    intent.putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0);
                    mActivity.startActivityForResult(intent, WRITE_COMMENT_REQUEST_CODE);
                });
            } else {
                this.commentsCountButton.setVisibility(View.GONE);
            }

            this.saveButton.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }

                if (mPost.isSaved()) {
                    this.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp);
                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        ReadPostModification.deleteReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_SAVED_POSTS);
                        mPost.setSaved(false);
                        Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show();
                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    } else {
                        SaveThing.unsaveThing(mOauthRetrofit, mAccessToken, mPost.getFullName(),
                                new SaveThing.SaveThingListener() {
                                    @Override
                                    public void success() {
                                        if (mPost == null) return;
                                        mPost.setSaved(false);
                                        LocalSaved.onUnsaved(mRedditDataRoomDatabase, mExecutor,
                                                mAccountName, mPost.getFullName());
                                        SavedPostCacheNotifier.onSavedPostChanged();
                                        PostDetailBaseViewHolder.this.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp);
                                        Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show();
                                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                                    }

                                    @Override
                                    public void failed() {
                                        if (mPost == null) return;
                                        mPost.setSaved(true);
                                        PostDetailBaseViewHolder.this.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp);
                                        Toast.makeText(mActivity, R.string.post_unsaved_failed, Toast.LENGTH_SHORT).show();
                                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                                    }
                                });
                    }
                } else {
                    this.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp);
                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, mActivity.accountName,
                                mPost.getId(), ReadPostType.ANONYMOUS_SAVED_POSTS,
                                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences));
                        mPost.setSaved(true);
                        Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show();
                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                    } else {
                        SaveThing.saveThing(mOauthRetrofit, mAccessToken, mPost.getFullName(),
                                new SaveThing.SaveThingListener() {
                                    @Override
                                    public void success() {
                                        if (mPost == null) return;
                                        mPost.setSaved(true);
                                        LocalSaved.onSaved(mRedditDataRoomDatabase, mExecutor,
                                                mOauthRetrofit, mAccessToken, mAccountName, mPost.getFullName());
                                        SavedPostCacheNotifier.onSavedPostChanged();
                                        PostDetailBaseViewHolder.this.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp);
                                        Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show();
                                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                                    }

                                    @Override
                                    public void failed() {
                                        if (mPost == null) return;
                                        mPost.setSaved(false);
                                        PostDetailBaseViewHolder.this.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp);
                                        Toast.makeText(mActivity, R.string.post_saved_failed, Toast.LENGTH_SHORT).show();
                                        mPostDetailRecyclerViewAdapterCallback.updatePost(mPost);
                                    }
                                });
                    }
                }
            });

            this.shareButton.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }

                Bundle bundle = new Bundle();
                bundle.putString(ShareBottomSheetFragment.EXTRA_POST_LINK, mPost.getPermalink());
                if (mPost.getPostType() != Post.TEXT_TYPE) {
                    bundle.putInt(ShareBottomSheetFragment.EXTRA_MEDIA_TYPE, mPost.getPostType());
                    switch (mPost.getPostType()) {
                        case Post.IMAGE_TYPE:
                        case Post.GIF_TYPE:
                        case Post.LINK_TYPE:
                        case Post.NO_PREVIEW_LINK_TYPE:
                            bundle.putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, mPost.getUrl());
                            break;
                        case Post.VIDEO_TYPE:
                            bundle.putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, mPost.getVideoDownloadUrl());
                            break;
                    }
                }
                bundle.putParcelable(ShareBottomSheetFragment.EXTRA_POST, mPost);
                if (mCommentsSupplier != null) {
                    ArrayList<Comment> comments = mCommentsSupplier.get();
                    if (comments != null && !comments.isEmpty()) {
                        ArrayList<Comment> topComments = new ArrayList<>(comments.subList(0, Math.min(10, comments.size())));
                        bundle.putParcelableArrayList(ShareBottomSheetFragment.EXTRA_COMMENTS, topComments);
                    }
                }
                ShareBottomSheetFragment shareBottomSheetFragment = new ShareBottomSheetFragment();
                shareBottomSheetFragment.setArguments(bundle);
                shareBottomSheetFragment.show(mFragment.getChildFragmentManager(), shareBottomSheetFragment.getTag());
            });

            this.shareButton.setOnLongClickListener(view -> {
                if (mPost == null) {
                    return false;
                }

                mActivity.copyLink(mPost.getPermalink());
                return true;
            });

            if (mVoteButtonsOnTheRight) {
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(bottomConstraintLayout);
                constraintSet.clear(upvoteButton.getId(), ConstraintSet.START);
                constraintSet.clear(scoreTextView.getId(), ConstraintSet.START);
                constraintSet.clear(downvoteButton.getId(), ConstraintSet.START);
                constraintSet.clear(saveButton.getId(), ConstraintSet.END);
                constraintSet.clear(shareButton.getId(), ConstraintSet.END);
                constraintSet.connect(upvoteButton.getId(), ConstraintSet.END, scoreTextView.getId(), ConstraintSet.START);
                constraintSet.connect(scoreTextView.getId(), ConstraintSet.END, downvoteButton.getId(), ConstraintSet.START);
                constraintSet.connect(downvoteButton.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
                constraintSet.connect(commentsCountButton.getId(), ConstraintSet.START, saveButton.getId(), ConstraintSet.END);
                constraintSet.connect(commentsCountButton.getId(), ConstraintSet.END, upvoteButton.getId(), ConstraintSet.START);
                constraintSet.connect(saveButton.getId(), ConstraintSet.START, shareButton.getId(), ConstraintSet.END);
                constraintSet.connect(shareButton.getId(), ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START);
                constraintSet.setHorizontalBias(commentsCountButton.getId(), 0);
                constraintSet.applyTo(bottomConstraintLayout);
            }

            if (mActivity.typeface != null) {
                subredditTextView.setTypeface(mActivity.typeface);
                userTextView.setTypeface(mActivity.typeface);
                authorFlairTextView.setTypeface(mActivity.typeface);
                postTimeTextView.setTypeface(mActivity.typeface);
                typeTextView.setTypeface(mActivity.typeface);
                spoilerTextView.setTypeface(mActivity.typeface);
                nSFWTextView.setTypeface(mActivity.typeface);
                flairTextView.setTypeface(mActivity.typeface);
                upvoteRatioTextView.setTypeface(mActivity.typeface);
                upvoteButton.setTypeface(mActivity.typeface);
                commentsCountButton.setTypeface(mActivity.typeface);
            }
            if (mActivity.titleTypeface != null) {
                titleTextView.setTypeface(mActivity.typeface);
            }
            itemView.setBackgroundColor(mCardViewColor);
            subredditTextView.setTextColor(mSubredditColor);
            userTextView.setTextColor(mUsernameColor);
            authorFlairTextView.setTextColor(mAuthorFlairTextColor);
            postTimeTextView.setTextColor(mSecondaryTextColor);
            titleTextView.setTextColor(mPostTitleColor);
            typeTextView.setTextColor(mPostTypeTextColor);
            spoilerTextView.setBackgroundColor(mSpoilerBackgroundColor);
            spoilerTextView.setBorderColor(mSpoilerBackgroundColor);
            spoilerTextView.setTextColor(mSpoilerTextColor);
            nSFWTextView.setBackgroundColor(mNSFWBackgroundColor);
            nSFWTextView.setBorderColor(mNSFWBackgroundColor);
            nSFWTextView.setTextColor(mNSFWTextColor);
            flairTextView.setBackgroundColor(mFlairBackgroundColor);
            flairTextView.setBorderColor(mFlairBackgroundColor);
            flairTextView.setTextColor(mFlairTextColor);
            recoveredTextView.setBackgroundColor(mRecoveredBackgroundColor);
            recoveredTextView.setBorderColor(mRecoveredBackgroundColor);
            recoveredTextView.setTextColor(mRecoveredTextColor);
            archivedImageView.setColorFilter(mArchivedTintColor, PorterDuff.Mode.SRC_IN);
            lockedImageView.setColorFilter(mLockedTintColor, PorterDuff.Mode.SRC_IN);
            crosspostImageView.setColorFilter(mCrosspostTintColor, PorterDuff.Mode.SRC_IN);
            Drawable upvoteRatioDrawable = Utils.getTintedDrawable(mActivity, R.drawable.ic_upvote_ratio_18dp, mUpvoteRatioTintColor);
            upvoteRatioTextView.setCompoundDrawablesWithIntrinsicBounds(
                    upvoteRatioDrawable, null, null, null);
            upvoteRatioTextView.setTextColor(mSecondaryTextColor);
            upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            scoreTextView.setTextColor(mPostIconAndInfoColor);
            downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            commentsCountButton.setTextColor(mPostIconAndInfoColor);
            commentsCountButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            saveButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            shareButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            addCommentMediaButton();
        }

        /**
         * A button beside Save that opens every image in the comments as the vertical list. Built
         * here rather than in each of the layouts, since every post type shares this row.
         */
        private void addCommentMediaButton() {
            MaterialButton button = new MaterialButton(itemView.getContext(), null,
                    com.google.android.material.R.attr.materialIconButtonOutlinedStyle);
            button.setId(View.generateViewId());
            button.setIconResource(R.drawable.ic_image_day_night_24dp);
            button.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor));
            button.setIconSize(Math.round(Utils.convertDpToPixel(24, itemView.getContext())));
            button.setStrokeWidth(0);
            button.setContentDescription(itemView.getContext().getString(R.string.comment_media_button_description));
            button.setOnClickListener(view -> openCommentMedia());

            ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            if (mVoteButtonsOnTheRight) {
                // Share, Save, then this, then Comments: Comments moves along to make room.
                params.startToEnd = saveButton.getId();
                params.horizontalBias = 0f;
                ConstraintLayout.LayoutParams commentsParams =
                        (ConstraintLayout.LayoutParams) commentsCountButton.getLayoutParams();
                commentsParams.startToEnd = button.getId();
                commentsCountButton.setLayoutParams(commentsParams);
            } else {
                // Comments, this, Save, Share: right up against Save.
                params.startToEnd = commentsCountButton.getId();
                params.endToStart = saveButton.getId();
                params.horizontalBias = 1f;
            }
            bottomConstraintLayout.addView(button, params);
        }
    }

    /**
     * Opens the images and GIFs in the comments that are on screen as the vertical list, the way
     * a gallery post opens. The list is a copy of this post carrying them as its gallery.
     */
    private void openCommentMedia() {
        if (mPost == null || mCommentsSupplier == null) {
            return;
        }
        ArrayList<Post.Gallery> media = ml.docilealligator.infinityforreddit.comment.CommentMedia
                .collect(mCommentsSupplier.get());
        if (media.isEmpty()) {
            Toast.makeText(mActivity, R.string.no_media_in_comments, Toast.LENGTH_SHORT).show();
            return;
        }
        Post commentMedia = new Post(mPost);
        commentMedia.setGallery(media);
        commentMedia.setPostType(Post.GALLERY_TYPE);
        Intent intent = new Intent(mActivity, ViewRedditGalleryActivity.class);
        intent.putExtra(ViewRedditGalleryActivity.EXTRA_POST, commentMedia);
        intent.putExtra(PostComments.EXTRA_OPENED_FROM_POST, true);
        mActivity.startActivity(intent);
    }

    @UnstableApi
    class PostDetailBaseVideoAutoplayViewHolder extends PostDetailBaseViewHolder implements ToroPlayer {
        @Nullable
        public Call<String> fetchRedgifsOrStreamableVideoCall;
        AspectRatioFrameLayout aspectRatioFrameLayout;
        PlayerView playerView;
        GifImageView previewImageView;
        ImageView mErrorLoadingRedgifsImageView;
        ImageView videoQualityButton;
        ImageView muteButton;
        ImageView fullscreenButton;
        ImageView playPauseButton;
        DefaultTimeBar progressBar;
        @Nullable
        Container container;
        @Nullable
        ExoPlayerViewHelper helper;
        private Uri mediaUri;
        private float volume;
        private boolean isManuallyPaused;
        private Drawable playDrawable;
        private Drawable pauseDrawable;
        private boolean setDefaultResolutionAlready;
        /** The post this holder is showing, so a rebind can tell a new clip from the same one. */
        @Nullable
        private String boundPostId;
        /**
         * What the reader chose with the mute button, null until they touch it. Kept for as long as
         * the holder shows this post, so a rebind -- which happens whenever the post's score, save
         * state or author tag moves -- does not put the "Mute autoplaying videos" preference back
         * over their choice. Whether the choice outlives the post is a different question, and the
         * one Settings > Video > "Remember muting option" answers; that is VideoMuteManager's job.
         */
        @Nullable
        private Boolean manuallyMuted;
        /** Whether the player has painted, i.e. whether the preview still is covering anything. */
        private boolean hasRenderedFirstFrame;

        public PostDetailBaseVideoAutoplayViewHolder(@NonNull View itemView,
                                                     AspectRatioGifImageView iconGifImageView,
                                                     TextView subredditTextView,
                                                     TextView userTextView,
                                                     TextView authorFlairTextView,
                                                     TextView postTimeTextView,
                                                     TextView titleTextView,
                                                     CustomTextView typeTextView,
                                                     ImageView crosspostImageView,
                                                     ImageView archivedImageView,
                                                     ImageView lockedImageView,
                                                     CustomTextView nsfwTextView,
                                                     CustomTextView spoilerTextView,
                                                     CustomTextView flairTextView,
                                                     CustomTextView recoveredTextView,
                                                     TextView upvoteRatioTextView,
                                                     AspectRatioFrameLayout aspectRatioFrameLayout,
                                                     PlayerView playerView,
                                                     GifImageView previewImageView,
                                                     ImageView errorLoadingRedgifsImageView,
                                                     ImageView videoQualityButton,
                                                     ImageView muteButton,
                                                     ImageView fullscreenButton,
                                                     ImageView playPauseButton,
                                                     DefaultTimeBar progressBar,
                                                     RecyclerView contentMarkdownView,
                                                     ConstraintLayout bottomConstraintLayout,
                                                     MaterialButton upvoteButton,
                                                     TextView scoreTextView,
                                                     MaterialButton downvoteButton,
                                                     MaterialButton commentsCountButton,
                                                     MaterialButton saveButton,
                                                     MaterialButton shareButton) {
            super(itemView);
            setBaseView(iconGifImageView,
                    subredditTextView,
                    userTextView,
                    authorFlairTextView,
                    postTimeTextView,
                    titleTextView,
                    typeTextView,
                    crosspostImageView,
                    archivedImageView,
                    lockedImageView,
                    nsfwTextView,
                    spoilerTextView,
                    flairTextView,
                    recoveredTextView,
                    upvoteRatioTextView,
                    contentMarkdownView,
                    bottomConstraintLayout,
                    upvoteButton,
                    scoreTextView,
                    downvoteButton,
                    commentsCountButton,
                    saveButton,
                    shareButton);

            this.aspectRatioFrameLayout = aspectRatioFrameLayout;
            this.previewImageView = previewImageView;
            this.mErrorLoadingRedgifsImageView = errorLoadingRedgifsImageView;
            this.playerView = playerView;
            this.videoQualityButton = videoQualityButton;
            this.muteButton = muteButton;
            this.fullscreenButton = fullscreenButton;
            this.playPauseButton = playPauseButton;
            this.progressBar = progressBar;
            playDrawable = AppCompatResources.getDrawable(mActivity, R.drawable.ic_play_arrow_24dp);
            pauseDrawable = AppCompatResources.getDrawable(mActivity, R.drawable.ic_pause_24dp);

            aspectRatioFrameLayout.setOnClickListener(null);

            muteButton.setOnClickListener(view -> {
                if (helper != null) {
                    if (helper.getVolume() != 0) {
                        muteButton.setImageDrawable(AppCompatResources.getDrawable(mActivity, R.drawable.ic_mute_24dp));
                        helper.setVolume(0f);
                        volume = 0f;
                        manuallyMuted = true;
                        mVideoMuteManager.setMuted(true);
                    } else {
                        muteButton.setImageDrawable(AppCompatResources.getDrawable(mActivity, R.drawable.ic_unmute_24dp));
                        helper.setVolume(1f);
                        volume = 1f;
                        manuallyMuted = false;
                        mVideoMuteManager.setMuted(false);
                    }
                }
            });

            fullscreenButton.setOnClickListener(view -> {
                if (helper != null) {
                    openMedia(mPost, helper.getLatestPlaybackInfo().getResumePosition());
                } else {
                    openMedia(mPost);
                }
            });

            playPauseButton.setOnClickListener(view -> {
                if (isPlaying()) {
                    pause();
                    isManuallyPaused = true;
                    savePlaybackInfo(getPlayerOrder(), getCurrentPlaybackInfo());
                } else {
                    isManuallyPaused = false;
                    play();
                }
            });

            progressBar.addListener(new TimeBar.OnScrubListener() {
                @Override
                public void onScrubStart(TimeBar timeBar, long position) {

                }

                @Override
                public void onScrubMove(TimeBar timeBar, long position) {

                }

                @Override
                public void onScrubStop(TimeBar timeBar, long position, boolean canceled) {
                    if (!canceled) {
                        savePlaybackInfo(getPlayerOrder(), getCurrentPlaybackInfo());
                    }
                }
            });

            previewImageView.setOnClickListener(view -> fullscreenButton.performClick());
            ((MaxHeightSquareFrameLayout) aspectRatioFrameLayout.getParent())
                    .setOnDoubleTap(fullscreenButton::performClick);
            playerView.setOnClickListener(view -> {
                if (mEasierToWatchInFullScreen && playerView.isControllerFullyVisible()) {
                    fullscreenButton.performClick();
                }
            });
        }

        void bindVideoUri(Uri videoUri) {
            mediaUri = videoUri;
        }

        /**
         * Points the holder at {@code postId}, dropping what belonged to the clip it was showing
         * before. A rebind for the same post keeps all of it, which is what lets a playing video
         * survive one.
         */
        void bindPost(@NonNull String postId) {
            if (postId.equals(boundPostId)) {
                return;
            }
            boundPostId = postId;
            manuallyMuted = null;
            hasRenderedFirstFrame = false;
        }

        void setVolume(float volume) {
            this.volume = volume;
            // Straight through to the clip as well. A bind used to be preceded by the player being
            // released and re-created, so onTracksChanged applied this field for us; a rebind in
            // place leaves the player alone, and nothing else would carry the new value to it.
            // Marking the post NSFW with "Mute NSFW videos" on is the case that reaches here with a
            // value the clip does not already have.
            //
            // setVolumeInfo, not setVolume: the helper prepares lazily, so between initialize() and
            // the first play() there is no player yet and Playable#setVolume throws on one. This
            // records the volume on the playback info either way and applies it when there is a
            // player, which is also what makes it stick for a clip that has not started.
            if (helper != null) {
                helper.setVolumeInfo(new VolumeInfo(volume == 0f, volume));
            }
        }

        void resetVolume() {
            volume = 0f;
        }

        void applyMute(boolean mute) {
            manuallyMuted = mute;
            setVolume(mute ? 0f : 1f);
            if (muteButton.getVisibility() == View.VISIBLE) {
                muteButton.setImageDrawable(AppCompatResources.getDrawable(mActivity,
                        mute ? R.drawable.ic_mute_24dp : R.drawable.ic_unmute_24dp));
            }
        }

        private void savePlaybackInfo(int order, @Nullable PlaybackInfo playbackInfo) {
            if (container != null) container.savePlaybackInfo(order, playbackInfo);
        }

        void loadFallbackDirectVideo() {

            if (mPost == null) return;
            if (mPost.getVideoFallBackDirectUrl() != null) {
                mediaUri = Uri.parse(mPost.getVideoFallBackDirectUrl());
                mPost.setVideoDownloadUrl(mPost.getVideoFallBackDirectUrl());
                mPost.setVideoUrl(mPost.getVideoFallBackDirectUrl());
                mPost.setLoadedStreamableVideoAlready(true);
                if (container != null) {
                    container.onScrollStateChanged(RecyclerView.SCROLL_STATE_IDLE);
                }
            }
        }

        @NonNull
        @Override
        public View getPlayerView() {
            return playerView;
        }

        @NonNull
        @Override
        public PlaybackInfo getCurrentPlaybackInfo() {
            return helper != null && mediaUri != null ? helper.getLatestPlaybackInfo() : new PlaybackInfo();
        }

        @Override
        public void initialize(@NonNull Container container, @NonNull PlaybackInfo playbackInfo) {
            if (mediaUri == null) {
                return;
            }
            if (this.container == null) {
                this.container = container;
            }
            // A finished clip is already set up and resting on its last frame, and re-initializing it
            // does harm: onCompleted() leaves SCRAP in the playback cache, so the PlaybackInfo passed
            // here is the fragment initializer's, which is muted. Since a finished clip no longer
            // counts as playing, the Container re-initializes it on every selection pass, so a clip
            // the reader had unmuted would come back silent when they pressed play.
            if (helper != null && helper.isEnded()) {
                return;
            }
            if (helper == null) {
                helper = new ExoPlayerViewHelper(this, mediaUri, null, mExoCreator);
                helper.addEventListener(new Playable.DefaultEventListener() {
                    @Override
                    public void onEvents(@NonNull Player player, @NonNull Player.Events events) {
                        if (events.containsAny(
                                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                                Player.EVENT_PLAYBACK_STATE_CHANGED,
                                Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED)) {
                            playPauseButton.setImageDrawable(Util.shouldShowPlayButton(player) ? playDrawable : pauseDrawable);
                            // The screen stays on for as long as the clip is running.
                            playerView.setKeepScreenOn(player.getPlayWhenReady()
                                    && (player.getPlaybackState() == Player.STATE_READY
                                    || player.getPlaybackState() == Player.STATE_BUFFERING));
                        }
                    }

                    @Override
                    public void onTracksChanged(@NonNull Tracks tracks) {
                        if (mPost == null) {
                            return;
                        }
                        if (helper == null) {
                            return;
                        }

                        ImmutableList<Tracks.Group> trackGroups = tracks.getGroups();
                        if (!trackGroups.isEmpty()) {
                            if (mPost.isNormalVideo()) {
                                videoQualityButton.setVisibility(View.VISIBLE);
                                videoQualityButton.setOnClickListener(view -> {
                                    if (helper == null) {
                                        return;
                                    }
                                    TrackSelectionDialogBuilder builder = new TrackSelectionDialogBuilder(mActivity, mActivity.getString(R.string.select_video_quality), helper.getPlayer(), C.TRACK_TYPE_VIDEO);
                                    builder.setShowDisableOption(true);
                                    builder.setAllowAdaptiveSelections(false);
                                    Dialog dialog = builder.setTheme(R.style.MaterialAlertDialogTheme).build();
                                    dialog.show();
                                    if (dialog instanceof AlertDialog) {
                                        ((AlertDialog) dialog).getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(mPrimaryTextColor);
                                        ((AlertDialog) dialog).getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(mPrimaryTextColor);
                                    }
                                });

                                if (!setDefaultResolutionAlready) {
                                    int desiredResolution = 0;
                                    if (mDataSavingMode) {
                                        if (mDataSavingModeDefaultResolution > 0) {
                                            desiredResolution = mDataSavingModeDefaultResolution;
                                        }
                                    } else if (mNonDataSavingModeDefaultResolution > 0) {
                                        desiredResolution = mNonDataSavingModeDefaultResolution;
                                    }

                                    if (desiredResolution > 0) {
                                        TrackSelectionOverride trackSelectionOverride = null;
                                        int bestTrackIndex = -1;
                                        int bestResolution = -1;
                                        int worstResolution = Integer.MAX_VALUE;
                                        int worstTrackIndex = -1;
                                        Tracks.Group bestTrackGroup = null;
                                        Tracks.Group worstTrackGroup = null;
                                        for (Tracks.Group trackGroup : tracks.getGroups()) {
                                            if (trackGroup.getType() == C.TRACK_TYPE_VIDEO) {
                                                for (int trackIndex = 0; trackIndex < trackGroup.length; trackIndex++) {
                                                    int trackResolution = Math.min(trackGroup.getTrackFormat(trackIndex).height, trackGroup.getTrackFormat(trackIndex).width);
                                                    if (trackResolution <= desiredResolution && trackResolution > bestResolution) {
                                                        bestTrackIndex = trackIndex;
                                                        bestResolution = trackResolution;
                                                        bestTrackGroup = trackGroup;
                                                    }
                                                    if (trackResolution < worstResolution) {
                                                        worstTrackIndex = trackIndex;
                                                        worstResolution = trackResolution;
                                                        worstTrackGroup = trackGroup;
                                                    }
                                                }
                                            }
                                        }

                                        if (bestTrackIndex != -1 && bestTrackGroup != null) {
                                            trackSelectionOverride = new TrackSelectionOverride(
                                                    bestTrackGroup.getMediaTrackGroup(),
                                                    ImmutableList.of(bestTrackIndex)
                                            );
                                        } else if (worstTrackIndex != -1 && worstTrackGroup != null) {
                                            trackSelectionOverride = new TrackSelectionOverride(
                                                    worstTrackGroup.getMediaTrackGroup(),
                                                    ImmutableList.of(worstTrackIndex)
                                            );
                                        }

                                        if (trackSelectionOverride != null) {
                                            helper.getPlayer().setTrackSelectionParameters(
                                                    helper.getPlayer().getTrackSelectionParameters()
                                                            .buildUpon()
                                                            .addOverride(trackSelectionOverride)
                                                            .build()
                                            );
                                        }
                                    }
                                    setDefaultResolutionAlready = true;
                                }
                            }

                            for (int i = 0; i < trackGroups.size(); i++) {
                                String mimeType = trackGroups.get(i).getTrackFormat(0).sampleMimeType;
                                if (mimeType != null && mimeType.contains("audio")) {
                                    if (mVideoMuteManager.getMasterMutingOption() != null) {
                                        volume = mVideoMuteManager.getMasterMutingOption() ? 0f : 1f;
                                    }
                                    helper.setVolume(volume);
                                    muteButton.setVisibility(View.VISIBLE);
                                    if (volume != 0f) {
                                        muteButton.setImageDrawable(mActivity.getDrawable(R.drawable.ic_unmute_24dp));
                                    } else {
                                        muteButton.setImageDrawable(mActivity.getDrawable(R.drawable.ic_mute_24dp));
                                    }
                                    break;
                                }
                            }
                        } else {
                            muteButton.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onRenderedFirstFrame() {
                        hasRenderedFirstFrame = true;
                        mGlide.clear(previewImageView);
                        previewImageView.setVisibility(View.GONE);
                    }

                    @Override
                    public void onPlayerError(@NonNull PlaybackException error) {
                        if (mPost == null) {
                            return;
                        }

                        if (mPost.getVideoFallBackDirectUrl() == null || mPost.getVideoFallBackDirectUrl().equals(mediaUri.toString())) {
                            mErrorLoadingRedgifsImageView.setVisibility(View.VISIBLE);
                        } else {
                            loadFallbackDirectVideo();
                        }
                    }
                });
            }
            helper.initialize(container, playbackInfo);
        }

        @Override
        public void play() {
            if (helper != null && mediaUri != null) {
                if (!isPlaying() && isManuallyPaused) {
                    helper.play();
                    pause();
                    helper.setVolume(volume);
                } else {
                    helper.play();
                }
            }
        }

        @Override
        public void pause() {
            if (helper != null) helper.pause();
        }

        @Override
        public boolean isPlaying() {
            return helper != null && helper.isPlaying();
        }

        @Override
        public void release() {
            if (helper != null) {
                helper.release();
                helper = null;
            }
            playerView.setKeepScreenOn(false);
            container = null;
            // Nothing is painting the row any more, so the next bind has to put the still back up.
            hasRenderedFirstFrame = false;
        }

        @Override
        public boolean wantsToPlay() {
            // A clip that has run out stops asking for the slot. The detail page shows one post, so
            // there is rarely another Container player to hand it to; this is here so that a finished
            // clip is treated the same way as in the feed -- it keeps its last frame, is not
            // re-initialized behind the reader's back, and the play button restarts it.
            if (helper != null && helper.isEnded()) {
                return false;
            }
            return canPlayVideo && mediaUri != null && ToroUtil.visibleAreaOffset(this, itemView.getParent()) >= mStartAutoplayVisibleAreaOffset;
        }

        @Override
        public int getPlayerOrder() {
            return 0;
        }
    }

    @UnstableApi
    class PostDetailVideoAutoplayViewHolder extends PostDetailBaseVideoAutoplayViewHolder {
        PostDetailVideoAutoplayViewHolder(@NonNull ItemPostDetailVideoAutoplayBinding binding) {
            super(binding.getRoot(),
                    binding.iconGifImageViewItemPostDetailVideoAutoplay,
                    binding.subredditTextViewItemPostDetailVideoAutoplay,
                    binding.userTextViewItemPostDetailVideoAutoplay,
                    binding.authorFlairTextViewItemPostDetailVideoAutoplay,
                    binding.postTimeTextViewItemPostDetailVideoAutoplay,
                    binding.titleTextViewItemPostDetailVideoAutoplay,
                    binding.typeTextViewItemPostDetailVideoAutoplay,
                    binding.crosspostImageViewItemPostDetailVideoAutoplay,
                    binding.archivedImageViewItemPostDetailVideoAutoplay,
                    binding.lockedImageViewItemPostDetailVideoAutoplay,
                    binding.nsfwTextViewItemPostDetailVideoAutoplay,
                    binding.spoilerCustomTextViewItemPostDetailVideoAutoplay,
                    binding.flairCustomTextViewItemPostDetailVideoAutoplay,
                    binding.recoveredCustomTextViewItemPostDetailVideoAutoplay,
                    binding.upvoteRatioTextViewItemPostDetailVideoAutoplay,
                    binding.aspectRatioFrameLayoutItemPostDetailVideoAutoplay,
                    binding.playerViewItemPostDetailVideoAutoplay,
                    binding.previewImageViewItemPostDetailVideoAutoplay,
                    binding.errorLoadingVideoImageViewItemPostDetailVideoAutoplay,
                    binding.getRoot().findViewById(R.id.video_quality_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.mute_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.fullscreen_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.exo_play),
                    binding.getRoot().findViewById(R.id.exo_progress),
                    binding.contentMarkdownViewItemPostDetailVideoAutoplay,
                    binding.bottomConstraintLayoutItemPostDetailVideoAutoplay,
                    binding.upvoteButtonItemPostDetailVideoAutoplay,
                    binding.scoreTextViewItemPostDetailVideoAutoplay,
                    binding.downvoteButtonItemPostDetailVideoAutoplay,
                    binding.commentsCountButtonItemPostDetailVideoAutoplay,
                    binding.saveButtonItemPostDetailVideoAutoplay,
                    binding.shareButtonItemPostDetailVideoAutoplay);
        }
    }

    @UnstableApi
    class PostDetailVideoAutoplayLegacyControllerViewHolder extends PostDetailBaseVideoAutoplayViewHolder {
        PostDetailVideoAutoplayLegacyControllerViewHolder(ItemPostDetailVideoAutoplayLegacyControllerBinding binding) {
            super(binding.getRoot(),
                    binding.iconGifImageViewItemPostDetailVideoAutoplay,
                    binding.subredditTextViewItemPostDetailVideoAutoplay,
                    binding.userTextViewItemPostDetailVideoAutoplay,
                    binding.authorFlairTextViewItemPostDetailVideoAutoplay,
                    binding.postTimeTextViewItemPostDetailVideoAutoplay,
                    binding.titleTextViewItemPostDetailVideoAutoplay,
                    binding.typeTextViewItemPostDetailVideoAutoplay,
                    binding.crosspostImageViewItemPostDetailVideoAutoplay,
                    binding.archivedImageViewItemPostDetailVideoAutoplay,
                    binding.lockedImageViewItemPostDetailVideoAutoplay,
                    binding.nsfwTextViewItemPostDetailVideoAutoplay,
                    binding.spoilerCustomTextViewItemPostDetailVideoAutoplay,
                    binding.flairCustomTextViewItemPostDetailVideoAutoplay,
                    binding.recoveredCustomTextViewItemPostDetailVideoAutoplay,
                    binding.upvoteRatioTextViewItemPostDetailVideoAutoplay,
                    binding.aspectRatioFrameLayoutItemPostDetailVideoAutoplay,
                    binding.playerViewItemPostDetailVideoAutoplay,
                    binding.previewImageViewItemPostDetailVideoAutoplay,
                    binding.errorLoadingVideoImageViewItemPostDetailVideoAutoplay,
                    binding.getRoot().findViewById(R.id.video_quality_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.mute_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.fullscreen_exo_playback_control_view),
                    binding.getRoot().findViewById(R.id.exo_play),
                    binding.getRoot().findViewById(R.id.exo_progress),
                    binding.contentMarkdownViewItemPostDetailVideoAutoplay,
                    binding.bottomConstraintLayoutItemPostDetailVideoAutoplay,
                    binding.upvoteButtonItemPostDetailVideoAutoplay,
                    binding.scoreTextViewItemPostDetailVideoAutoplay,
                    binding.downvoteButtonItemPostDetailVideoAutoplay,
                    binding.commentsCountButtonItemPostDetailVideoAutoplay,
                    binding.saveButtonItemPostDetailVideoAutoplay,
                    binding.shareButtonItemPostDetailVideoAutoplay);
        }
    }

    class PostDetailVideoAndGifPreviewHolder extends PostDetailBaseViewHolder {
        ItemPostDetailVideoAndGifPreviewBinding binding;

        PostDetailVideoAndGifPreviewHolder(@NonNull ItemPostDetailVideoAndGifPreviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailVideoAndGifPreview,
                    binding.subredditTextViewItemPostDetailVideoAndGifPreview,
                    binding.userTextViewItemPostDetailVideoAndGifPreview,
                    binding.authorFlairTextViewItemPostDetailVideoAndGifPreview,
                    binding.postTimeTextViewItemPostDetailVideoAndGifPreview,
                    binding.titleTextViewItemPostDetailVideoAndGifPreview,
                    binding.typeTextViewItemPostDetailVideoAndGifPreview,
                    binding.crosspostImageViewItemPostDetailVideoAndGifPreview,
                    binding.archivedImageViewItemPostDetailVideoAndGifPreview,
                    binding.lockedImageViewItemPostDetailVideoAndGifPreview,
                    binding.nsfwTextViewItemPostDetailVideoAndGifPreview,
                    binding.spoilerCustomTextViewItemPostDetailVideoAndGifPreview,
                    binding.flairCustomTextViewItemPostDetailVideoAndGifPreview,
                    binding.recoveredCustomTextViewItemPostDetailVideoAndGifPreview,
                    binding.upvoteRatioTextViewItemPostDetailVideoAndGifPreview,
                    binding.contentMarkdownViewItemPostDetailVideoAndGifPreview,
                    binding.bottomConstraintLayoutItemPostDetailVideoAndGifPreview,
                    binding.upvoteButtonItemPostDetailVideoAndGifPreview,
                    binding.scoreTextViewItemPostDetailVideoAndGifPreview,
                    binding.downvoteButtonItemPostDetailVideoAndGifPreview,
                    binding.commentsCountButtonItemPostDetailVideoAndGifPreview,
                    binding.saveButtonItemPostDetailVideoAndGifPreview,
                    binding.shareButtonItemPostDetailVideoAndGifPreview);

            binding.videoOrGifIndicatorImageViewItemPostDetail.setColorFilter(mMediaIndicatorIconTint, PorterDuff.Mode.SRC_IN);
            binding.videoOrGifIndicatorImageViewItemPostDetail.setBackgroundTintList(ColorStateList.valueOf(mMediaIndicatorBackgroundColor));
            binding.progressBarItemPostDetailVideoAndGifPreview.setIndicatorColor(mColorAccent);
            binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setTextColor(mPrimaryTextColor);
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setBackgroundColor(mNoPreviewPostTypeBackgroundColor);
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN);

            binding.imageViewItemPostDetailVideoAndGifPreview.setOnClickListener(view -> {
                openMedia(mPost);
            });

            binding.imageViewItemPostDetailVideoAndGifPreview.setOnLongClickListener(v -> {
                itemView.performLongClick();
                return true;
            });

            // The placeholder stands in for the preview, so it has to answer the same gestures --
            // otherwise a post with no preview is one that cannot be opened by tapping it.
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setOnClickListener(view -> {
                openMedia(mPost);
            });

            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setOnLongClickListener(v -> {
                itemView.performLongClick();
                return true;
            });
        }
    }

    class PostDetailImageAndGifAutoplayViewHolder extends PostDetailBaseViewHolder {
        ItemPostDetailImageAndGifAutoplayBinding binding;

        PostDetailImageAndGifAutoplayViewHolder(@NonNull ItemPostDetailImageAndGifAutoplayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailImageAndGifAutoplay,
                    binding.subredditTextViewItemPostDetailImageAndGifAutoplay,
                    binding.userTextViewItemPostDetailImageAndGifAutoplay,
                    binding.authorFlairTextViewItemPostDetailImageAndGifAutoplay,
                    binding.postTimeTextViewItemPostDetailImageAndGifAutoplay,
                    binding.titleTextViewItemPostDetailImageAndGifAutoplay,
                    binding.typeTextViewItemPostDetailImageAndGifAutoplay,
                    binding.crosspostImageViewItemPostDetailImageAndGifAutoplay,
                    binding.archivedImageViewItemPostDetailImageAndGifAutoplay,
                    binding.lockedImageViewItemPostDetailImageAndGifAutoplay,
                    binding.nsfwTextViewItemPostDetailImageAndGifAutoplay,
                    binding.spoilerCustomTextViewItemPostDetailImageAndGifAutoplay,
                    binding.flairCustomTextViewItemPostDetailImageAndGifAutoplay,
                    binding.recoveredCustomTextViewItemPostDetailImageAndGifAutoplay,
                    binding.upvoteRatioTextViewItemPostDetailImageAndGifAutoplay,
                    binding.contentMarkdownViewItemPostDetailImageAndGifAutoplay,
                    binding.bottomConstraintLayoutItemPostDetailImageAndGifAutoplay,
                    binding.upvoteButtonItemPostDetailImageAndGifAutoplay,
                    binding.scoreTextViewItemPostDetailImageAndGifAutoplay,
                    binding.downvoteButtonItemPostDetailImageAndGifAutoplay,
                    binding.commentsCountButtonItemPostDetailImageAndGifAutoplay,
                    binding.saveButtonItemPostDetailImageAndGifAutoplay,
                    binding.shareButtonItemPostDetailImageAndGifAutoplay);

            binding.progressBarItemPostDetailImageAndGifAutoplay.setIndicatorColor(mColorAccent);
            binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setTextColor(mPrimaryTextColor);

            binding.imageViewItemPostDetailImageAndGifAutoplay.setOnClickListener(view -> {
                openMedia(mPost);
            });

            binding.imageViewItemPostDetailImageAndGifAutoplay.setOnLongClickListener(view -> {
                itemView.performLongClick();
                return true;
            });
        }
    }

    class PostDetailLinkViewHolder extends PostDetailBaseViewHolder {
        ItemPostDetailLinkBinding binding;

        PostDetailLinkViewHolder(@NonNull ItemPostDetailLinkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailLink,
                    binding.subredditTextViewItemPostDetailLink,
                    binding.userTextViewItemPostDetailLink,
                    binding.authorFlairTextViewItemPostDetailLink,
                    binding.postTimeTextViewItemPostDetailLink,
                    binding.titleTextViewItemPostDetailLink,
                    binding.typeTextViewItemPostDetailLink,
                    binding.crosspostImageViewItemPostDetailLink,
                    binding.archivedImageViewItemPostDetailLink,
                    binding.lockedImageViewItemPostDetailLink,
                    binding.nsfwTextViewItemPostDetailLink,
                    binding.spoilerCustomTextViewItemPostDetailLink,
                    binding.flairCustomTextViewItemPostDetailLink,
                    binding.recoveredCustomTextViewItemPostDetailLink,
                    binding.upvoteRatioTextViewItemPostDetailLink,
                    binding.contentMarkdownViewItemPostDetailLink,
                    binding.bottomConstraintLayoutItemPostDetailLink,
                    binding.upvoteButtonItemPostDetailLink,
                    binding.scoreTextViewItemPostDetailLink,
                    binding.downvoteButtonItemPostDetailLink,
                    binding.commentsCountButtonItemPostDetailLink,
                    binding.saveButtonItemPostDetailLink,
                    binding.shareButtonItemPostDetailLink);

            if (mActivity.typeface != null) {
                binding.linkTextViewItemPostDetailLink.setTypeface(mActivity.typeface);
            }
            binding.linkTextViewItemPostDetailLink.setTextColor(mSecondaryTextColor);
            binding.progressBarItemPostDetailLink.setIndicatorColor(mColorAccent);
            binding.loadImageErrorTextViewItemPostDetailLink.setTextColor(mPrimaryTextColor);

            binding.imageViewItemPostDetailLink.setOnClickListener(view -> {
                if (mPost == null) {
                    return;
                }

                if (mPost.getPostType() == Post.TEXT_TYPE) {
                    // Self/text post: the url is the self permalink, so open the preview image itself
                    // rather than resolving a link.
                    Post.Preview preview = getSuitablePreview(mPost.getPreviews());
                    if (preview != null) {
                        Intent imageIntent = new Intent(mActivity, ViewImageOrGifActivity.class);
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, preview.getPreviewUrl());
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mPost.getSubredditName() + "-" + mPost.getId() + ".jpg");
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, mPost.getSubredditName());
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                        mActivity.startActivity(imageIntent);
                    }
                    return;
                }

                Intent intent = new Intent(mActivity, LinkResolverActivity.class);
                Uri uri = Uri.parse(mPost.getUrl());
                intent.setData(uri);
                intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, mPost.isNSFW());
                intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
                intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, mPost.getTitle());
                mActivity.startActivity(intent);
            });

            binding.imageViewItemPostDetailLink.setOnLongClickListener(view -> {
                itemView.performLongClick();
                return true;
            });
        }
    }

    class PostDetailNoPreviewViewHolder extends PostDetailBaseViewHolder {
        ItemPostDetailNoPreviewBinding binding;

        PostDetailNoPreviewViewHolder(@NonNull ItemPostDetailNoPreviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailNoPreview,
                    binding.subredditTextViewItemPostDetailNoPreview,
                    binding.userTextViewItemPostDetailNoPreview,
                    binding.authorFlairTextViewItemPostDetailNoPreview,
                    binding.postTimeTextViewItemPostDetailNoPreview,
                    binding.titleTextViewItemPostDetailNoPreview,
                    binding.typeTextViewItemPostDetailNoPreview,
                    binding.crosspostImageViewItemPostDetailNoPreview,
                    binding.archivedImageViewItemPostDetailNoPreview,
                    binding.lockedImageViewItemPostDetailNoPreview,
                    binding.nsfwTextViewItemPostDetailNoPreview,
                    binding.spoilerCustomTextViewItemPostDetailNoPreview,
                    binding.flairCustomTextViewItemPostDetailNoPreview,
                    binding.recoveredCustomTextViewItemPostDetailNoPreview,
                    binding.upvoteRatioTextViewItemPostDetailNoPreview,
                    binding.contentMarkdownViewItemPostDetailNoPreview,
                    binding.bottomConstraintLayoutItemPostDetailNoPreview,
                    binding.upvoteButtonItemPostDetailNoPreview,
                    binding.scoreTextViewItemPostDetailNoPreview,
                    binding.downvoteButtonItemPostDetailNoPreview,
                    binding.commentsCountButtonItemPostDetailNoPreview,
                    binding.saveButtonItemPostDetailNoPreview,
                    binding.shareButtonItemPostDetailNoPreview);

            if (mActivity.typeface != null) {
                binding.linkTextViewItemPostDetailNoPreview.setTypeface(mActivity.typeface);
            }
            binding.linkTextViewItemPostDetailNoPreview.setTextColor(mSecondaryTextColor);
            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setBackgroundColor(mNoPreviewPostTypeBackgroundColor);
            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN);

            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setOnClickListener(view -> {
                openMedia(mPost);
            });

            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setOnLongClickListener(view -> {
                itemView.performLongClick();
                return true;
            });
        }
    }

    class PostDetailGalleryViewHolder extends PostDetailBaseViewHolder implements ToroPlayer {

        /**
         * Whether the user has moved this carousel themselves.
         *
         * A rebind must not drag a carousel out from under a finger, but "under a finger" is not the
         * same as "not at rest": a carousel settles after a programmatic scroll and after a layout
         * too, and one that has never been touched is simply not where it has been told to be. That
         * distinction is the difference between a resumed gallery landing on its image and sitting
         * on image one.
         */
        boolean galleryTouchedByUser;
        ItemPostDetailGalleryBinding binding;
        PostGalleryTypeImageRecyclerViewAdapter adapter;
        GalleryGifAutoplay toroPlayer;

        PostDetailGalleryViewHolder(@NonNull ItemPostDetailGalleryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailGallery,
                    binding.subredditTextViewItemPostDetailGallery,
                    binding.userTextViewItemPostDetailGallery,
                    binding.authorFlairTextViewItemPostDetailGallery,
                    binding.postTimeTextViewItemPostDetailGallery,
                    binding.titleTextViewItemPostDetailGallery,
                    binding.typeTextViewItemPostDetailGallery,
                    binding.crosspostImageViewItemPostDetailGallery,
                    binding.archivedImageViewItemPostDetailGallery,
                    binding.lockedImageViewItemPostDetailGallery,
                    binding.nsfwTextViewItemPostDetailGallery,
                    binding.spoilerCustomTextViewItemPostDetailGallery,
                    binding.flairCustomTextViewItemPostDetailGallery,
                    binding.recoveredCustomTextViewItemPostDetailGallery,
                    binding.upvoteRatioTextViewItemPostDetailGallery,
                    binding.contentMarkdownViewItemPostDetailGallery,
                    binding.bottomConstraintLayoutItemPostDetailGallery,
                    binding.upvoteButtonItemPostDetailGallery,
                    binding.scoreTextViewItemPostDetailGallery,
                    binding.downvoteButtonItemPostDetailGallery,
                    binding.commentsCountButtonItemPostDetailGallery,
                    binding.saveButtonItemPostDetailGallery,
                    binding.shareButtonItemPostDetailGallery);

            if (mActivity.typeface != null) {
                binding.imageIndexTextViewItemPostDetailGallery.setTypeface(mActivity.typeface);
            }

            binding.imageIndexTextViewItemPostDetailGallery.setTextColor(mMediaIndicatorIconTint);
            binding.imageIndexTextViewItemPostDetailGallery.setBackgroundColor(mMediaIndicatorBackgroundColor);
            binding.imageIndexTextViewItemPostDetailGallery.setBorderColor(mMediaIndicatorBackgroundColor);
            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setBackgroundColor(mNoPreviewPostTypeBackgroundColor);
            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN);

            adapter = new PostGalleryTypeImageRecyclerViewAdapter(mGlide, mActivity.typeface, mPostDetailMarkwon,
                    mSaveMemoryCenterInsideDownsampleStrategy, mColorAccent, mPrimaryTextColor,
                    mCardViewColor, mCommentColor);
            toroPlayer = new GalleryGifAutoplay(binding.getRoot(),
                    binding.galleryRecyclerViewItemPostDetailGallery, adapter) {
                @Override
                protected boolean canPlay() {
                    return canPlayVideo;
                }

                @Override
                protected double visibleAreaThreshold() {
                    return mStartAutoplayVisibleAreaOffset;
                }

                @Override
                public int getPlayerOrder() {
                    return getBindingAdapterPosition();
                }
            };
            binding.galleryRecyclerViewItemPostDetailGallery.setAdapter(adapter);
            new PagerSnapHelper().attachToRecyclerView(binding.galleryRecyclerViewItemPostDetailGallery);
            RecyclerView.LayoutManager layoutManager;
            if (mShowGalleryMediaAsGrid) {
                adapter.setIsGridLayout(true);
                layoutManager = new GridLayoutManager(mActivity, 3);
                PostGalleryGridLayoutItemDecoration itemDecoration =
                        new PostGalleryGridLayoutItemDecoration(mActivity, R.dimen.galleryGridItemOffset, 2);
                binding.galleryRecyclerViewItemPostDetailGallery.addItemDecoration(itemDecoration);
            } else {
                layoutManager = new LinearLayoutManagerBugFixed(mActivity, RecyclerView.HORIZONTAL, false);
            }
            binding.galleryRecyclerViewItemPostDetailGallery.setLayoutManager(layoutManager);
            binding.galleryRecyclerViewItemPostDetailGallery.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                    super.onScrollStateChanged(recyclerView, newState);
                    if (newState == RecyclerView.SCROLL_STATE_IDLE
                            && layoutManager instanceof LinearLayoutManagerBugFixed) {
                        int settled = ((LinearLayoutManagerBugFixed) layoutManager)
                                .findFirstVisibleItemPosition();
                        toroPlayer.onGalleryPageSettled(settled);
                        // Reported to the fragment, which owns it: the post this adapter holds is
                        // replaced on every update, so a value written only there is lost the next
                        // time the user votes, saves, or the thread refreshes.
                        if (settled != RecyclerView.NO_POSITION && mFragment != null
                                && !showingSeededAlbum()) {
                            mFragment.onGalleryPageSettled(settled);
                        }
                    }
                }

                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    super.onScrolled(recyclerView, dx, dy);
                    if (mPost == null) {
                        return;
                    }
                    if (layoutManager instanceof LinearLayoutManagerBugFixed) {
                        binding.imageIndexTextViewItemPostDetailGallery.setText(mActivity.getString(R.string.image_index_in_gallery, ((LinearLayoutManagerBugFixed) layoutManager).findFirstVisibleItemPosition() + 1, mPost.getGallery().size()));
                    }
                }
            });
            binding.galleryRecyclerViewItemPostDetailGallery.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                private float downX;
                private float downY;
                private boolean dragged;
                private long downTime;
                private final int minTouchSlop = ViewConfiguration.get(mActivity).getScaledTouchSlop();
                private final int longClickThreshold = ViewConfiguration.getLongPressTimeout();
                private boolean longPressed;
                private boolean downAtStart;
                private boolean downAtEnd;

                @Override
                public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
                    int action = e.getAction();
                    switch (action) {
                        case MotionEvent.ACTION_DOWN:
                            downX = e.getRawX();
                            downY = e.getRawY();
                            downTime = System.currentTimeMillis();
                            galleryTouchedByUser = true;
                            downAtStart = !rv.canScrollHorizontally(-1);
                            downAtEnd = !rv.canScrollHorizontally(1);

                            if (mActivity.mSliderPanel != null) {
                                mActivity.mSliderPanel.requestDisallowInterceptTouchEvent(true);
                            }
                            if (mActivity.mViewPager2 != null) {
                                mActivity.mViewPager2.setUserInputEnabled(false);
                            }
                            mActivity.lockSwipeRightToGoBack();
                            break;
                        case MotionEvent.ACTION_MOVE:
                            if (Math.abs(e.getRawX() - downX) > minTouchSlop || Math.abs(e.getRawY() - downY) > minTouchSlop) {
                                dragged = true;
                            }
                            if (!dragged && !longPressed) {
                                if (System.currentTimeMillis() - downTime >= longClickThreshold) {
                                    itemView.performLongClick();
                                    longPressed = true;
                                }
                            }

                            if (mActivity.mSliderPanel != null) {
                                mActivity.mSliderPanel.requestDisallowInterceptTouchEvent(true);
                            }
                            if (mActivity.mViewPager2 != null) {
                                mActivity.mViewPager2.setUserInputEnabled(false);
                            }
                            mActivity.lockSwipeRightToGoBack();
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            if (e.getActionMasked() == MotionEvent.ACTION_UP && !dragged) {
                                if (System.currentTimeMillis() - downTime < longClickThreshold) {
                                    int position = getBindingAdapterPosition();
                                    if (position >= 0) {
                                        if (mPost != null) {
                                            View itemView = binding.galleryRecyclerViewItemPostDetailGallery.findChildViewUnder(e.getX(), e.getY());
                                            int currentItemPosition = -1;
                                            if (itemView != null) {
                                                currentItemPosition = binding.galleryRecyclerViewItemPostDetailGallery.getChildAdapterPosition(itemView);
                                            }
                                            openMedia(mPost, Math.max(0, currentItemPosition));
                                        }
                                    }
                                }
                            }

                            float travelX = e.getRawX() - downX;
                            float travelY = e.getRawY() - downY;
                            downX = 0;
                            downY = 0;
                            dragged = false;
                            longPressed = false;

                            if (mActivity.mSliderPanel != null) {
                                mActivity.mSliderPanel.requestDisallowInterceptTouchEvent(false);
                            }

                            if (mActivity.mViewPager2 != null) {
                                mActivity.mViewPager2.setUserInputEnabled(true);
                                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                                    swipePastGalleryEnd(mActivity.mViewPager2, travelX, travelY);
                                }
                            }
                            mActivity.unlockSwipeRightToGoBack();
                            break;
                    }
                    return false;
                }

                private void swipePastGalleryEnd(ViewPager2 pager, float dx, float dy) {
                    MediaSwipeDetector.Direction direction = MediaSwipeDetector.directionOf(
                            dx, dy, Utils.convertDpToPixel(80, mActivity));
                    if (direction == MediaSwipeDetector.Direction.RIGHT && downAtStart) {
                        pager.setCurrentItem(pager.getCurrentItem() - 1, true);
                    } else if (direction == MediaSwipeDetector.Direction.LEFT && downAtEnd) {
                        pager.setCurrentItem(pager.getCurrentItem() + 1, true);
                    }
                }

                @Override
                public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {

                }

                @Override
                public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {

                }
            });

            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setOnClickListener(view -> {
                openMedia(mPost);
            });
        }

        @NonNull
        @Override
        public View getPlayerView() {
            return toroPlayer.getPlayerView();
        }

        @NonNull
        @Override
        public PlaybackInfo getCurrentPlaybackInfo() {
            return toroPlayer.getCurrentPlaybackInfo();
        }

        @Override
        public void initialize(@NonNull Container container, @NonNull PlaybackInfo playbackInfo) {
            toroPlayer.initialize(container, playbackInfo);
        }

        @Override
        public void play() {
            toroPlayer.play();
        }

        @Override
        public void pause() {
            toroPlayer.pause();
        }

        @Override
        public boolean isPlaying() {
            return toroPlayer.isPlaying();
        }

        @Override
        public void release() {
            toroPlayer.release();
        }

        @Override
        public boolean wantsToPlay() {
            return toroPlayer.wantsToPlay();
        }

        @Override
        public int getPlayerOrder() {
            return toroPlayer.getPlayerOrder();
        }
    }

    class PostDetailTextViewHolder extends PostDetailBaseViewHolder {
        ItemPostDetailTextBinding binding;

        PostDetailTextViewHolder(@NonNull ItemPostDetailTextBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            setBaseView(binding.iconGifImageViewItemPostDetailText,
                    binding.subredditTextViewItemPostDetailText,
                    binding.userTextViewItemPostDetailText,
                    binding.authorFlairTextViewItemPostDetailText,
                    binding.postTimeTextViewItemPostDetailText,
                    binding.titleTextViewItemPostDetailText,
                    binding.typeTextViewItemPostDetailText,
                    binding.crosspostImageViewItemPostDetailText,
                    binding.archivedImageViewItemPostDetailText,
                    binding.lockedImageViewItemPostDetailText,
                    binding.nsfwTextViewItemPostDetailText,
                    binding.spoilerCustomTextViewItemPostDetailText,
                    binding.flairCustomTextViewItemPostDetailText,
                    binding.recoveredCustomTextViewItemPostDetailText,
                    binding.upvoteRatioTextViewItemPostDetailText,
                    binding.contentMarkdownViewItemPostDetailText,
                    binding.bottomConstraintLayoutItemPostDetailText,
                    binding.upvoteButtonItemPostDetailText,
                    binding.scoreTextViewItemPostDetailText,
                    binding.downvoteButtonItemPostDetailText,
                    binding.commentsCountButtonItemPostDetailText,
                    binding.saveButtonItemPostDetailText,
                    binding.shareButtonItemPostDetailText);
        }
    }
}
