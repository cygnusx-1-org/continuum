package ml.docilealligator.infinityforreddit.fragments;

import static ml.docilealligator.infinityforreddit.activities.CommentActivity.RETURN_EXTRA_COMMENT_DATA_KEY;
import static ml.docilealligator.infinityforreddit.activities.CommentActivity.WRITE_COMMENT_REQUEST_CODE;
import static ml.docilealligator.infinityforreddit.videoautoplay.media.PlaybackInfo.INDEX_UNSET;
import static ml.docilealligator.infinityforreddit.videoautoplay.media.PlaybackInfo.TIME_UNSET;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.view.menu.MenuItemImpl;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuItemCompat;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.evernote.android.state.State;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.livefront.bridge.Bridge;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import kotlin.Unit;
import ml.docilealligator.infinityforreddit.CommentModerationActionHandler;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.PostDetailCommentsCache;
import ml.docilealligator.infinityforreddit.PostDetailCommentsCacheManager;
import ml.docilealligator.infinityforreddit.PostModerationActionHandler;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.RedditDataRoomDatabase;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.activities.CommentActivity;
import ml.docilealligator.infinityforreddit.activities.EditPostActivity;
import ml.docilealligator.infinityforreddit.activities.PostFilterPreferenceActivity;
import ml.docilealligator.infinityforreddit.activities.ReportActivity;
import ml.docilealligator.infinityforreddit.activities.SubmitCrosspostActivity;
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity;
import ml.docilealligator.infinityforreddit.adapters.CommentsFooterRecyclerViewAdapter;
import ml.docilealligator.infinityforreddit.adapters.CommentsRecyclerViewAdapterNew;
import ml.docilealligator.infinityforreddit.adapters.CommentsStatusRecyclerViewAdapter;
import ml.docilealligator.infinityforreddit.adapters.PostDetailRecyclerViewAdapterNew;
import ml.docilealligator.infinityforreddit.apis.StreamableAPI;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostCommentSortTypeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment;
import ml.docilealligator.infinityforreddit.comment.Comment;
import ml.docilealligator.infinityforreddit.comment.FetchRemovedComment;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.customviews.AdjustableTouchSlopItemTouchHelper;
import ml.docilealligator.infinityforreddit.customviews.CommentsItemAnimator;
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed;
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator;
import ml.docilealligator.infinityforreddit.customviews.SwipeActionPainter;
import ml.docilealligator.infinityforreddit.databinding.FragmentViewPostDetailBinding;
import ml.docilealligator.infinityforreddit.events.ChangeAutoplayCommentGifEvent;
import ml.docilealligator.infinityforreddit.events.ChangeEnableCommentSwipeActionSwitchEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNSFWBlurEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent;
import ml.docilealligator.infinityforreddit.events.ChangeSpoilerBlurEvent;
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionLevelsEvent;
import ml.docilealligator.infinityforreddit.events.ChangeSwipeActionThresholdEvent;
import ml.docilealligator.infinityforreddit.events.ChangeVibrateWhenActionTriggeredEvent;
import ml.docilealligator.infinityforreddit.events.FlairSelectedEvent;
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostDetailFragment;
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList;
import ml.docilealligator.infinityforreddit.events.ScrollToCommentsEvent;
import ml.docilealligator.infinityforreddit.events.UserTagChangedEvent;
import ml.docilealligator.infinityforreddit.extensions.ConcatAdapterKt;
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager;
import ml.docilealligator.infinityforreddit.message.InboxCount;
import ml.docilealligator.infinityforreddit.message.ReadMessage;
import ml.docilealligator.infinityforreddit.moderation.PostModerationEvent;
import ml.docilealligator.infinityforreddit.post.FetchRemovedPost;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.resume.PostDetailResumeAnchor;
import ml.docilealligator.infinityforreddit.resume.ResumeGalleryPage;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
import ml.docilealligator.infinityforreddit.resume.ScrollAnchor;
import ml.docilealligator.infinityforreddit.thing.SortType;
import ml.docilealligator.infinityforreddit.user.UserMarks;
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.SwipeActionLevels;
import ml.docilealligator.infinityforreddit.utils.SwipeActionPreferences;
import ml.docilealligator.infinityforreddit.utils.TextToSpeechHelper;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.videoautoplay.ExoCreator;
import ml.docilealligator.infinityforreddit.videoautoplay.media.PlaybackInfo;
import ml.docilealligator.infinityforreddit.videoautoplay.media.VolumeInfo;
import ml.docilealligator.infinityforreddit.viewmodels.ViewPostDetailActivityViewModel;
import ml.docilealligator.infinityforreddit.viewmodels.ViewPostDetailFragmentViewModelNew;
import okhttp3.OkHttpClient;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.jetbrains.annotations.NotNull;
import retrofit2.Retrofit;

public class ViewPostDetailFragmentNew extends Fragment implements FragmentCommunicator, PostModerationActionHandler, CommentModerationActionHandler {

    public static final String EXTRA_POST_ID = "EPI";
    public static final String EXTRA_SINGLE_COMMENT_ID = "ESCI";
    public static final String EXTRA_CONTEXT_NUMBER = "ECN";
    public static final String EXTRA_SCROLL_TO_COMMENTS = "ESTC";
    public static final String EXTRA_MESSAGE_FULLNAME = "EMF";
    public static final String EXTRA_POST_LIST_POSITION = "EPLP";
    // Resume where I left off: where in the thread the user was, and which threads they had
    // collapsed. The comment tree is not cached anywhere, so unlike a feed this refetches and
    // restores only the place.
    public static final String EXTRA_RESUME_COMMENT_FULLNAME = "ERCF";
    public static final String EXTRA_RESUME_COMMENT_POSITION = "ERCP";
    public static final String EXTRA_RESUME_COMMENT_OFFSET = "ERCO";
    public static final String EXTRA_RESUME_COLLAPSED = "ERCC";
    /**
     * Which image of a gallery post was showing when the app was last put down.
     *
     * Part of this screen's resume state and nothing more. The page is deliberately not remembered
     * against the post itself: coming back to the screen the user left is the feature, and a post
     * that reopened on image four every time it was seen again, on any screen, for the rest of the
     * day, is a different and unwanted one.
     *
     * It travels here rather than on the post because this screen does not come back with the post
     * it was given: {@code ViewPostDetailActivity.resumeLaunchExtras} strips the Parcelable and
     * relaunches by id -- a marshalled Parcel must never be written to disk -- so the post is
     * refetched, and a refetched one is on image zero like any other.
     */
    public static final String EXTRA_RESUME_GALLERY_PAGE = ResumeGalleryPage.KEY_POST_DETAIL;
    /**
     * Set when the user left this screen above the comments -- reading the post itself.
     *
     * The rest of the snapshot says where they were as a comment plus an offset, which cannot
     * express the top of the thread at all: the row up there is the post, not a comment. Forging
     * the first comment for it reopened the screen with the post scrolled off above, which is the
     * one place a reader is most likely to leave a thread from. When this is set,
     * {@link #EXTRA_RESUME_COMMENT_POSITION} is an absolute row in the concatenated list rather
     * than an index into the comments.
     */
    public static final String EXTRA_RESUME_ABOVE_COMMENTS = "ERAC";
    private static final int EDIT_POST_REQUEST_CODE = 2;
    private static final String SCROLL_POSITION_STATE = "SPS";

    @Inject
    @Named("no_oauth")
    Retrofit mRetrofit;
    @Inject
    @Named("oauth")
    Retrofit mOauthRetrofit;
    @Inject
    @Named("redgifs")
    Retrofit mRedgifsRetrofit;
    @Inject
    @Named("arctic_shift")
    Retrofit mArcticShiftRetrofit;
    @Inject
    Provider<StreamableAPI> mStreamableApiProvider;
    @Inject
    @Named("short_clip")
    OkHttpClient mShortClipOkHttpClient;
    @Inject
    @Named("image_host")
    OkHttpClient mImageHostOkHttpClient;
    @Inject
    RedditDataRoomDatabase mRedditDataRoomDatabase;
    @Inject
    @Named("default")
    SharedPreferences mSharedPreferences;
    @Inject
    @Named("sort_type")
    SharedPreferences mSortTypeSharedPreferences;
    @Inject
    @Named("nsfw_and_spoiler")
    SharedPreferences mNsfwAndSpoilerSharedPreferences;
    @Inject
    @Named("current_account")
    SharedPreferences mCurrentAccountSharedPreferences;
    @Inject
    @Named("post_details")
    SharedPreferences mPostDetailsSharedPreferences;
    @Inject
    @Named("post_history")
    SharedPreferences mPostHistorySharedPreferences;
    @Inject
    CustomThemeWrapper mCustomThemeWrapper;
    @Inject
    ExoCreator mExoCreator;
    @Inject
    Executor mExecutor;
    @Inject
    PostDetailCommentsCacheManager postDetailCommentsCacheManager;
    @Inject
    VideoMuteManager mVideoMuteManager;
    @State
    @Nullable
    ArrayList<Comment> comments;
    @State
    @Nullable
    ArrayList<String> children;
    @State
    @Nullable
    String mMessageFullname;
    @State
    @SuppressWarnings("NullAway.Init")
    SortType.Type sortType;
    @State
    long viewPostDetailFragmentId;
    private ViewPostDetailActivity mActivity;
    private RequestManager mGlide;
    @SuppressWarnings("NullAway.Init")
    private Menu mMenu;
    private Post mPost;
    @Nullable
    private String postId;
    private int postListPosition = -1;
    private boolean showToast = false;
    private boolean mLockFab;
    private boolean mSwipeUpToHideFab;
    private boolean mSeparatePostAndComments = false;
    /**
     * Between asking the archive about a post handed over by the feed and its answer, or the wait
     * running out. Nothing is rendered in that window: see renderContent.
     */
    private boolean mAwaitingPostRecovery = false;
    private ConcatAdapter mConcatAdapter;
    private PostDetailRecyclerViewAdapterNew mPostAdapter;
    private CommentsStatusRecyclerViewAdapter mCommentsStatusAdapter;
    private CommentsRecyclerViewAdapterNew mCommentsAdapter;
    private CommentsFooterRecyclerViewAdapter mCommentsFooterAdapter;
    @SuppressWarnings("NullAway.Init")
    private SwipeActionPainter swipeActionPainter;
    /**
     * A field, not a local: the enable switch has to be able to attach and detach it, which is
     * exactly what it could not do while it went out of scope with onCreateView.
     */
    @SuppressWarnings("NullAway.Init")
    private AdjustableTouchSlopItemTouchHelper touchHelper;
    private boolean shouldSwipeBack;
    private int commentScrollPosition = -1;
    // Resume where I left off. resumeScrollPending is spent by the first tree that can honour it.
    @Nullable
    private String resumeCommentFullname;
    private int resumeCommentPosition = -1;
    private int resumeCommentOffset;
    /** See {@link #EXTRA_RESUME_ABOVE_COMMENTS}. */
    private boolean resumeAboveComments;
    /** See {@link #EXTRA_RESUME_GALLERY_PAGE}. Negative when the snapshot recorded none. */
    private int resumeGalleryPage = -1;
    /**
     * Which image of the gallery is showing.
     *
     * Held here rather than read off the post at capture time, because the post is not stable: the
     * data-state observer replaces it outright on any update -- a vote, a save, a refresh -- with a
     * freshly parsed one whose page index is zero. The swipe's value lived on the object that was
     * thrown away, so the snapshot recorded zero however recently the user had swiped.
     */
    private int currentGalleryPage;
    /**
     * Whether {@link #currentGalleryPage} has taken its starting value from the post yet.
     *
     * Only the first post to arrive is adopted from. Every later one is a replacement carrying a
     * zero, and adopting that would undo a swipe the user had just made.
     */
    private boolean galleryPageAdopted;
    /**
     * Whether the resumed thread has been shown yet.
     *
     * The reveal waits on the jump landing and on nothing else. It used to wait on the header
     * picture as well, through a Glide callback on the gallery tile -- and that callback only ever
     * fires when a tile is (re)bound, so once the carousel stopped rebinding itself on every update
     * there was nothing left to fire it. The screen then stayed blank until a backstop, which is far
     * worse than the one-frame pop-in the wait existed to remove.
     */
    private boolean resumeRevealed;
    @Nullable
    private ArrayList<String> resumeCollapsed;
    private boolean resumeScrollPending;
    // Asked to show the first comment, and still waiting for there to be one.
    private boolean scrollToCommentsPending;
    private int resumeCollapsePasses;
    /**
     * A ceiling on the collapse-and-re-read cycle below, so a tree that never settles -- a fullname
     * that stays in the set because collapsing it does not take -- cannot spin forever.
     */
    private static final int MAX_RESUME_COLLAPSE_PASSES = 200;
    /**
     * How long the comment list may stay hidden waiting for a thread it has to refetch first.
     *
     * Short, because this is time the user spends looking at a toolbar and nothing else: the post
     * itself is in this list, so hiding it to spare them a scroll flash hides the thing they opened.
     * A thread slower than this shows the post at the top and jumps when it lands, which is a blink
     * rather than a wait.
     */
    private static final long RESUME_COMMENT_REVEAL_TIMEOUT_MS = 1500L;
    /** Least time between two snapshot writes while the user is reading. */
    private static final long RESUME_CAPTURE_THROTTLE_MS = 5000L;
    private long lastResumeCaptureAt;
    private final Runnable resumeCaptureRunnable = this::captureResumeSnapshot;
    private FragmentViewPostDetailBinding binding;
    @Nullable
    private RecyclerView mCommentsRecyclerView;
    /**
     * Adapter position of the comment the search panel last jumped to, or
     * {@link RecyclerView#NO_POSITION} when nothing is highlighted. Kept so the anchor can be
     * re-applied after the keyboard pans the window; see {@link #scrollToSearchResult()}.
     */
    private int mSearchResultAbsolutePosition = RecyclerView.NO_POSITION;
    /** Window pan {@link #scrollToSearchResult()} last anchored under; see {@link #windowPanMarker()}. */
    private int mSearchResultAnchorPanMarker;
    /** Scratch for the getLocationOnScreen calls the pre-draw check makes every frame. */
    private final int[] searchResultLocationBuffer = new int[2];
    /**
     * Re-anchors the highlighted search result when the keyboard pans the window out from under it.
     *
     * A pan lays nothing out again — no inset, layout or scroll callback arrives once it has
     * settled — so this polls instead, and self-corrects as the pan animates rather than guessing
     * when it has finished. While no search is running it costs one field comparison per frame.
     */
    private final ViewTreeObserver.OnPreDrawListener searchResultAnchorPreDrawListener = () -> {
        if (mSearchResultAbsolutePosition != RecyclerView.NO_POSITION && binding != null
                && windowPanMarker() != mSearchResultAnchorPanMarker) {
            scrollToSearchResult();
        }
        return true;
    };
    @Nullable
    private View.OnLayoutChangeListener onLayoutChangeListener;
    private int recyclerViewWidth;
    public ViewPostDetailFragmentViewModelNew viewPostDetailFragmentViewModel;
    public ViewPostDetailActivityViewModel viewPostDetailActivityViewModel;

    public ViewPostDetailFragmentNew() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentViewPostDetailBinding.inflate(inflater, container, false);

        ((Infinity) mActivity.getApplication()).getAppComponent().inject(this);

        setHasOptionsMenu(true);

        Bridge.restoreInstanceState(this, savedInstanceState);

        EventBus.getDefault().register(this);
        scrollToCommentsPending = savedInstanceState == null && getArguments() != null
                && getArguments().getBoolean(EXTRA_SCROLL_TO_COMMENTS, false);

        applyTheme();

        binding.postDetailRecyclerViewViewPostDetailFragment.addOnWindowFocusChangedListener(this::onWindowFocusChanged);

        mCommentsRecyclerView = binding.commentsRecyclerViewViewPostDetailFragment;
        if (!((mPostDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.SEPARATE_POST_AND_COMMENTS_IN_LANDSCAPE_MODE, true)
                && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE)
                || (mPostDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.SEPARATE_POST_AND_COMMENTS_IN_PORTRAIT_MODE, false)
                && getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT))) {
            if (mCommentsRecyclerView != null) {
                mCommentsRecyclerView.setVisibility(View.GONE);
                mCommentsRecyclerView = null;
            }
        } else {
            mSeparatePostAndComments = true;

            boolean swapSides = mPostDetailsSharedPreferences.getBoolean(
                    SharedPreferencesUtils.SWAP_POST_AND_COMMENTS_IN_SPLIT_MODE, false);
            if (swapSides && mCommentsRecyclerView != null) {
                ViewGroup parent = (ViewGroup) mCommentsRecyclerView.getParent();
                if (parent instanceof LinearLayout) {
                    View postView = binding.postDetailRecyclerViewViewPostDetailFragment;
                    parent.removeView(postView);
                    parent.addView(postView);
                }
            }
        }

        if (mActivity.isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), new OnApplyWindowInsetsListener() {
                @NonNull
                @Override
                public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                    Insets allInsets = Utils.getInsets(insets, false, mActivity.isForcedImmersiveInterface());
                    binding.postDetailRecyclerViewViewPostDetailFragment.setPadding(
                            0, 0, 0, (int) Utils.convertDpToPixel(144, mActivity) + allInsets.bottom
                    );
                    if (mCommentsRecyclerView != null) {
                        mCommentsRecyclerView.setPadding(0, 0, 0, (int) Utils.convertDpToPixel(144, mActivity) + allInsets.bottom);
                    }
                    return WindowInsetsCompat.CONSUMED;
                }
            });
            showToast = true;
        }

        mLockFab = mSharedPreferences.getBoolean(SharedPreferencesUtils.LOCK_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON, false);
        mSwipeUpToHideFab = mSharedPreferences.getBoolean(SharedPreferencesUtils.SWIPE_UP_TO_HIDE_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON, false);
        if (savedInstanceState == null) {
            viewPostDetailFragmentId = System.currentTimeMillis();
            // Only on a fresh creation: across a rotation the fragment's own saved state holds a
            // newer position than the arguments do.
            // Either shape of anchor: a comment, or the flag that says the user was above them.
            if (getArguments() != null
                    && (getArguments().containsKey(EXTRA_RESUME_COMMENT_FULLNAME)
                    || getArguments().containsKey(EXTRA_RESUME_ABOVE_COMMENTS)
                    || getArguments().containsKey(EXTRA_RESUME_GALLERY_PAGE))) {
                resumeCommentFullname = getArguments().getString(EXTRA_RESUME_COMMENT_FULLNAME);
                resumeCommentPosition = getArguments().getInt(EXTRA_RESUME_COMMENT_POSITION, -1);
                resumeCommentOffset = getArguments().getInt(EXTRA_RESUME_COMMENT_OFFSET, 0);
                resumeAboveComments = getArguments().getBoolean(EXTRA_RESUME_ABOVE_COMMENTS, false);
                resumeGalleryPage = getArguments().getInt(EXTRA_RESUME_GALLERY_PAGE, -1);
                if (resumeGalleryPage >= 0) {
                    // Taken now rather than when the post arrives. The header is bound from the
                    // uiState observer, which fires before the dataState one that adopts the page
                    // off the post -- so a page adopted only there binds image one, and the user
                    // watches it shift to the right image a frame later.
                    currentGalleryPage = resumeGalleryPage;
                    galleryPageAdopted = true;
                }
                resumeCollapsed = getArguments().getStringArrayList(EXTRA_RESUME_COLLAPSED);
                resumeScrollPending = true;
                // Hidden until the thread has been fetched and put back: it arrives scrolled to the
                // top, and showing that before jumping away from it is the flash this removes.
                //
                // Only when there is a thread position to jump to. A snapshot that recorded nothing
                // but the gallery page has nothing to hide for -- the page is applied when the
                // header binds -- and hiding anyway costs the user a blank screen for no gain.
                if (resumeCommentFullname != null || resumeAboveComments) {
                    ScrollAnchor.hideUntilRestored(commentsRecyclerView(),
                            RESUME_COMMENT_REVEAL_TIMEOUT_MS, this::revealResumedThread);
                } else {
                    resumeRevealed = true;
                }
            }
        } else {
            commentScrollPosition = savedInstanceState.getInt(SCROLL_POSITION_STATE);
        }

        mGlide = Glide.with(this);
        Locale locale = getResources().getConfiguration().locale;

        (mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView).addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (!mLockFab) {
                    if (!recyclerView.canScrollVertically(1)) {
                        mActivity.hideFab();
                    } else {
                        if (dy > 0) {
                            if (mSwipeUpToHideFab) {
                                mActivity.showFab();
                            } else {
                                mActivity.hideFab();
                            }
                        } else {
                            if (mSwipeUpToHideFab) {
                                mActivity.hideFab();
                            } else {
                                mActivity.showFab();
                            }
                        }
                    }
                }

                ViewPostDetailFragmentViewModelNew.UiState uiState = viewPostDetailFragmentViewModel.getUiState().getValue();
                ViewPostDetailFragmentViewModelNew.DataState dataState = viewPostDetailFragmentViewModel.getDataState().getValue();
                if (dataState != null && dataState.getComments() != null && !dataState.getComments().isEmpty()
                        && uiState != null && !uiState.isLoadingMoreChildren() && uiState.getLoadMoreChildrenSuccess()) {
                    RecyclerView.LayoutManager layoutManager = Objects.requireNonNull(
                            (mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView).getLayoutManager());
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = ((LinearLayoutManagerBugFixed) layoutManager).findFirstVisibleItemPosition();

                    if ((visibleItemCount + firstVisibleItemPosition >= totalItemCount) && firstVisibleItemPosition >= 0) {
                        viewPostDetailFragmentViewModel.fetchMoreComments();
                    }
                }
            }
        });

        boolean enableSwipeAction = SwipeActionPreferences.commentSwipeEnabled(mSharedPreferences);
        swipeActionPainter = new SwipeActionPainter(mActivity, mCustomThemeWrapper, true);
        swipeActionPainter.setVibrateWhenActionTriggered(
                mSharedPreferences.getBoolean(SharedPreferencesUtils.VIBRATE_WHEN_ACTION_TRIGGERED, true));
        configureSwipeActionLevels();
        touchHelper = new AdjustableTouchSlopItemTouchHelper(new AdjustableTouchSlopItemTouchHelper.Callback() {
            @Override
            public int getMovementFlags(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                if (!(viewHolder instanceof CommentsRecyclerViewAdapterNew.CommentBaseViewHolder)) {
                    return makeMovementFlags(0, 0);
                }
                int swipeFlags = ItemTouchHelper.START | ItemTouchHelper.END;
                return makeMovementFlags(0, swipeFlags);
            }

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public boolean isItemViewSwipeEnabled() {
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {}

            @Override
            public int convertToAbsoluteDirection(int flags, int layoutDirection) {
                if (shouldSwipeBack) {
                    shouldSwipeBack = false;
                    return 0;
                }
                return super.convertToAbsoluteDirection(flags, layoutDirection);
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                View itemView = viewHolder.itemView;
                if (isCurrentlyActive) {
                    swipeActionPainter.onDrag(itemView, dX);
                }

                float travel = swipeActionPainter.draw(c, itemView, dX);

                if (!isCurrentlyActive) {
                    int action = swipeActionPainter.consumeAction();
                    if (action != SwipeActionLevels.NONE && mCommentsAdapter != null) {
                        mCommentsAdapter.onItemSwipe(viewHolder, action);
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, travel, dY, actionState, isCurrentlyActive);
            }

            @Override
            public float getSwipeThreshold(@NonNull RecyclerView.ViewHolder viewHolder) {
                return 1;
            }
        });

        (mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView).setOnTouchListener((view, motionEvent) -> {
            shouldSwipeBack = motionEvent.getAction() == MotionEvent.ACTION_CANCEL || motionEvent.getAction() == MotionEvent.ACTION_UP;
            return false;
        });

        if (enableSwipeAction) {
            touchHelper.attachToRecyclerView(
                    (mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView),
                    SharedPreferencesUtils.getFloat(mSharedPreferences, SharedPreferencesUtils.SWIPE_ACTION_SENSITIVITY_IN_COMMENTS, "5")
            );
        }

        binding.swipeRefreshLayoutViewPostDetailFragment.setOnRefreshListener(() -> viewPostDetailFragmentViewModel.refresh(true, true));

        String singleCommentId = getArguments().getString(EXTRA_SINGLE_COMMENT_ID);

        if (savedInstanceState == null) {
            mMessageFullname = getArguments().getString(EXTRA_MESSAGE_FULLNAME);
        }

        if (getArguments().containsKey(EXTRA_POST_LIST_POSITION)) {
            postListPosition = getArguments().getInt(EXTRA_POST_LIST_POSITION, -1);
        }

        postId = getArguments().getString(EXTRA_POST_ID);

        viewPostDetailActivityViewModel = new ViewModelProvider(requireActivity())
                .get(ViewPostDetailActivityViewModel.class);

        if (mPost == null) {
            Post post = viewPostDetailActivityViewModel.getPost(postListPosition);
            if (post == null) {
                post = viewPostDetailActivityViewModel.getPost();
            }
            if (post != null) {
                mPost = post;
            }
        }

        String commentDefaultSortTypeName = mSharedPreferences.getString(
                SharedPreferencesUtils.COMMENT_DEFAULT_SORT_TYPE, SortType.Type.CONFIDENCE.name());
        SortType.Type commentDefaultSortType;
        try {
            commentDefaultSortType = SortType.Type.valueOf(
                    commentDefaultSortTypeName != null ? commentDefaultSortTypeName : SortType.Type.CONFIDENCE.name());
        } catch (IllegalArgumentException e) {
            commentDefaultSortType = SortType.Type.CONFIDENCE;
        }

        ml.docilealligator.infinityforreddit.comment.ParseComment.setCollapseAutoModAndStickied(
                mSharedPreferences.getBoolean(SharedPreferencesUtils.COLLAPSE_AUTOMOD_AND_STICKIED_COMMENTS, true));
        viewPostDetailFragmentViewModel = new ViewModelProvider(
                this,
                ViewPostDetailFragmentViewModelNew.Companion.provideFactory(
                        mRetrofit, mOauthRetrofit, mArcticShiftRetrofit, mRedditDataRoomDatabase, mActivity.accessToken,
                        mActivity.accountName, mPost, postId, singleCommentId, comments, children,
                        sortType, mSortTypeSharedPreferences, mPostHistorySharedPreferences,
                        mSharedPreferences.getBoolean(SharedPreferencesUtils.RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE, false),
                        mSharedPreferences.getBoolean(SharedPreferencesUtils.SAVE_COMMENT_SORT, true),
                        commentDefaultSortType,
                        mPostHistorySharedPreferences.getBoolean(AccountScope.key(mActivity.accountName, SharedPreferencesUtils.MARK_POSTS_AS_READ_BASE), false),
                        !mSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_TOP_LEVEL_COMMENTS_FIRST, false),
                        getArguments().getString(EXTRA_CONTEXT_NUMBER, "8"),
                        false
                )
        ).get(ViewPostDetailFragmentViewModelNew.class);

        mPostAdapter = new PostDetailRecyclerViewAdapterNew(mActivity,
                this, mExecutor, mCustomThemeWrapper, mOauthRetrofit, mRetrofit,
                mRedgifsRetrofit, mStreamableApiProvider, mShortClipOkHttpClient,
                mImageHostOkHttpClient,
                mRedditDataRoomDatabase, mGlide,
                mVideoMuteManager, mSeparatePostAndComments, mActivity.accessToken,
                mActivity.accountName, mPost, locale, mSharedPreferences, mCurrentAccountSharedPreferences,
                mNsfwAndSpoilerSharedPreferences, mPostDetailsSharedPreferences,
                mPostHistorySharedPreferences, mExoCreator,
                post -> {
                    EventBus.getDefault().post(new PostUpdateEventToPostList(mPost, postListPosition));
                    setupMenu();
                });

        mCommentsStatusAdapter = new CommentsStatusRecyclerViewAdapter(
                mActivity, () -> {
            changeToNormalThreadMode();
            return Unit.INSTANCE;
        }, () -> {
            viewPostDetailFragmentViewModel.fetchCommentsRespectRecommendedSort(false);
            return Unit.INSTANCE;
        });

        mCommentsAdapter = new CommentsRecyclerViewAdapterNew(mActivity,
                this, mCustomThemeWrapper, mOauthRetrofit,
                mActivity.accessToken, mActivity.accountName, mPost, locale, singleCommentId,
                mSharedPreferences, mNsfwAndSpoilerSharedPreferences,
                new CommentsRecyclerViewAdapterNew.CommentRecyclerViewAdapterCallback() {
                    @Override
                    public boolean toggleExpandComment(int position) {
                        return viewPostDetailFragmentViewModel.toggleExpandComment(position);
                    }

                    @Override
                    public void collapseComment(int position) {
                        viewPostDetailFragmentViewModel.collapseComment(position);
                    }

                    @Override
                    public void fetchMoreChildComments(int position) {
                        viewPostDetailFragmentViewModel.fetchMoreChildComments(position);
                    }

                    @Override
                    public void beforeBind(Comment comment) {
                        viewPostDetailFragmentViewModel.applyLateRecovery(comment);
                    }
                });

        mPostAdapter.setCommentsSupplier(() -> mCommentsAdapter != null ? mCommentsAdapter.getVisibleComments() : null);

        mCommentsFooterAdapter = new CommentsFooterRecyclerViewAdapter(
                mActivity, () -> {
            viewPostDetailFragmentViewModel.fetchMoreComments();
            return Unit.INSTANCE;
        }
        );

        if (mCommentsRecyclerView != null) {
            mConcatAdapter = new ConcatAdapter(mCommentsStatusAdapter, mCommentsAdapter, mCommentsFooterAdapter);
        } else {
            mConcatAdapter = new ConcatAdapter(mPostAdapter, mCommentsStatusAdapter, mCommentsAdapter, mCommentsFooterAdapter);
        }

        // The marker beside an author's name (issue #415). The post's author and every commenter
        // can carry one, and both adapters read it on bind.
        mRedditDataRoomDatabase.subscribedUserDao().getSubscribedUsersLiveData(mActivity.accountName)
                .observe(getViewLifecycleOwner(), rows -> {
                    UserMarks userMarks = UserMarks.from(rows);
                    if (mPostAdapter != null) {
                        mPostAdapter.setUserMarks(userMarks);
                    }
                    if (mCommentsAdapter != null) {
                        mCommentsAdapter.setUserMarks(userMarks);
                    }
                });

        // Collapsing a comment emits a change plus a range removal at once, which the stock
        // DefaultItemAnimator plays as four staged phases. See CommentsItemAnimator.
        (mCommentsRecyclerView != null ? mCommentsRecyclerView : binding.postDetailRecyclerViewViewPostDetailFragment)
                .setItemAnimator(new CommentsItemAnimator());
        if (mCommentsRecyclerView != null) {
            // With the post on a list of its own, the animator above is on the other one, so the
            // post row needs its own: a rebind for a vote or a user tag must not replace the row,
            // or the video playing on it is released and restarts. See RebindInPlaceItemAnimator.
            binding.postDetailRecyclerViewViewPostDetailFragment.setItemAnimator(new RebindInPlaceItemAnimator());
        }

        viewPostDetailFragmentViewModel.getUiState().observe(getViewLifecycleOwner(), uiState -> {
            RecyclerView recyclerView = mCommentsRecyclerView != null ? mCommentsRecyclerView : binding.postDetailRecyclerViewViewPostDetailFragment;
            mCommentsStatusAdapter.setSingleCommentThreadMode(uiState.getSingleCommentId() != null && !uiState.getSingleCommentId().isEmpty());
            mCommentsStatusAdapter.setInitiallyLoading(uiState.isInitialLoading());
            mCommentsStatusAdapter.setInitiallyLoadingFailed(uiState.isInitialLoadingFailed());
            recyclerView.post(() -> mCommentsStatusAdapter.notifyIfStateChanged());

            mCommentsFooterAdapter.setLoadingMoreChildren(uiState.isLoadingMoreChildren());
            mCommentsFooterAdapter.setLoadMoreChildrenSuccess(uiState.getLoadMoreChildrenSuccess());
            recyclerView.post(() -> mCommentsFooterAdapter.notifyIfStateChanged());

            binding.swipeRefreshLayoutViewPostDetailFragment.setRefreshing((mPost == null && uiState.isInitialLoading()) || uiState.isRefreshing());

            if (uiState.isInitialLoading()) {
                binding.fetchPostInfoLinearLayoutViewPostDetailFragment.setVisibility(View.GONE);
                mGlide.clear(binding.fetchPostInfoImageViewViewPostDetailFragment);

                mCommentsAdapter.initiallyLoading();
            } else {
                if (uiState.getErrorViewError() != null) {
                    ViewPostDetailFragmentViewModelNew.ViewPostDetailFragmentViewModelError error = uiState.getErrorViewError();
                    showErrorView(error);
                } else if (!uiState.isInitialLoadingFailed()) {
                    if (!renderContent()) {
                        return;
                    }

                    tryMarkingPostAsRead();
                }
            }

            if (uiState.getFetchPostFailed()) {
                showMessage(R.string.refresh_post_failed);
            }

            if (uiState.getSortType() != null) {
                sortType = uiState.getSortType();
                mActivity.displayToolbarSortAndTitle(this);
                binding.fetchPostInfoLinearLayoutViewPostDetailFragment.setVisibility(View.GONE);
                mGlide.clear(binding.fetchPostInfoImageViewViewPostDetailFragment);
                // Persisting the comment sort is handled in the view model on an explicit user
                // pick (per subreddit), so the auto-resolved sort here is never written back.
            }
        });

        viewPostDetailFragmentViewModel.getDataState().observe(getViewLifecycleOwner(), dataState -> {
            if (dataState.getPost() != null) {
                mPost = dataState.getPost();
                // Before the adapter is handed it. A resumed screen is relaunched by post id and
                // refetched, so the post reaches this screen here rather than through the render
                // path below -- and a post that arrives here is the only one a resume ever sees.
                adoptGalleryPage(dataState.getPost());
                mActivity.displayToolbarSortAndTitle(this);
                if (mPostAdapter != null) {
                    mPostAdapter.updatePost(dataState.getPost());
                }
                if (mCommentsAdapter != null) {
                    mCommentsAdapter.updatePost(dataState.getPost());
                }
                EventBus.getDefault().post(new PostUpdateEventToPostList(dataState.getPost(), postListPosition));
                setupMenu();
            }

            comments = dataState.getComments();
            children = dataState.getChildren();
            mCommentsAdapter.submitList(comments, this::scrollToFirstCommentIfPending);
            mCommentsStatusAdapter.setEmptyComments(comments == null || comments.isEmpty());
            mCommentsStatusAdapter.notifyIfStateChanged();

            mCommentsFooterAdapter.setHasMoreChildren(dataState.getHasMoreChildren());
            mCommentsFooterAdapter.notifyIfStateChanged();

            applyResume();
            // A fresh view has nothing on screen yet, so a restored or rotated thread draws every
            // late-recovered body in from the start; a collapse may have hidden a held one.
            releaseOffScreenRecoveries();
        });

        viewPostDetailFragmentViewModel.getLateRecoveryLiveData().observe(getViewLifecycleOwner(), ignored -> {
            releaseOffScreenRecoveries();
            // A held body, or a pass that ended short, is what the recover action is offered for.
            setupMenu();
        });

        // Keep the snapshot current as the user reads, so a process killed without lifecycle
        // callbacks -- dismissal from recents -- still leaves an accurate place on disk. Throttled,
        // and trailing so the last time the list comes to rest is the one that counts.
        commentsRecyclerView().addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE || mActivity == null) {
                    return;
                }
                // Rows the scroll carried off screen can take the bodies held back from them.
                releaseOffScreenRecoveries();
                recyclerView.removeCallbacks(resumeCaptureRunnable);
                long since = SystemClock.uptimeMillis() - lastResumeCaptureAt;
                if (since >= RESUME_CAPTURE_THROTTLE_MS) {
                    captureResumeSnapshot();
                } else {
                    recyclerView.postDelayed(resumeCaptureRunnable, RESUME_CAPTURE_THROTTLE_MS - since);
                }
            }
        });
        if (mCommentsRecyclerView != null) {
            // With the post on a list of its own, scrolling that list is what takes it off screen.
            binding.postDetailRecyclerViewViewPostDetailFragment.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        releaseOffScreenPostRecovery();
                    }
                }
            });
        }

        bindView(savedInstanceState);

        return binding.getRoot();
    }

    private void bindView(@Nullable Bundle savedInstanceState) {
        if (!mActivity.accountName.equals(Account.ANONYMOUS_ACCOUNT) && mMessageFullname != null) {
            ReadMessage.readMessage(mOauthRetrofit, mActivity.accessToken, mMessageFullname, new ReadMessage.ReadMessageListener() {
                @Override
                public void readSuccess() {
                    mMessageFullname = null;
                    InboxCount.decrement(mActivity.getCurrentAccountSharedPreferences());
                }

                @Override
                public void readFailed() {

                }
            });
        }

        if (mPost == null) {
            PostDetailCommentsCache cache = savedInstanceState == null && viewPostDetailFragmentViewModel.getSingleCommentId() == null
                    ? postDetailCommentsCacheManager.getCache(postId) : null;
            if (restoreCache(cache)) {
                postDetailCommentsCacheManager.removeCache(postId);

                if (!renderContent()) {
                    return;
                }

                restoreCommentScrollPosition();
            } else {
                viewPostDetailFragmentViewModel.fetchPostAndCommentsById(postId);
            }
        } else {
            // A removed post is recovered before this first draw rather than after it, so it never
            // renders as "[ Removed by moderator ]" and swaps to its real content a moment later.
            // The callback runs inline for a post Reddit has not scrubbed, which is every ordinary
            // one, leaving the path below unchanged for them.
            boolean[] renderRefused = {false};
            boolean[] commentsFetchedAlongside = {false};
            PostDetailCommentsCache cache = savedInstanceState == null && viewPostDetailFragmentViewModel.getSingleCommentId() == null
                    ? postDetailCommentsCacheManager.getCache(mPost) : null;
            mAwaitingPostRecovery = true;
            viewPostDetailFragmentViewModel.recoverPostBeforeFirstRender(mPost, postToRender -> {
                mAwaitingPostRecovery = false;
                // The archive request outlives this fragment; ignore a late reply once it is torn
                // down so we don't touch a null activity/binding.
                if (mActivity == null || !isAdded()) {
                    return Unit.INSTANCE;
                }

                mPost = postToRender;
                // Onto the post the fetch produced, before the adapter is handed it: the page came
                // from the resume bundle because the post itself could not carry it here.
                adoptGalleryPage(postToRender);
                // Handed to the adapter directly rather than left to the dataState observer: that
                // observer is bound to the *view* lifecycle, which is not STARTED yet while bindView
                // runs, so a recovery landing in this window would be held back until onStart and the
                // post would draw un-recovered in the meantime. Unconditional: for an unrecovered
                // post this is the same object the adapter already holds, so it re-applies identical
                // state, and the dataState observer makes the same call at onStart regardless.
                mPostAdapter.updatePost(postToRender);
                if (!renderContent()) {
                    renderRefused[0] = true;
                    return Unit.INSTANCE;
                }

                if (restoreCache(cache)) {
                    postDetailCommentsCacheManager.removeCache(mPost);

                    restoreCommentScrollPosition();
                } else {
                    if (comments == null) {
                        if (!commentsFetchedAlongside[0]) {
                            viewPostDetailFragmentViewModel.fetchCommentsRespectRecommendedSort(false);
                        }
                    } else {
                        restoreCommentScrollPosition();
                    }
                }
                return Unit.INSTANCE;
            });

            // Still waiting on the archive: fetch the comments now rather than once it has answered.
            // Their own recovery waits on the same archive, and queued behind the post's the two
            // waits added up; the view model holds the comments back until the post has been drawn.
            // Never behind the sensitive warning, whose only way out is leaving.
            if (mAwaitingPostRecovery && cache == null && comments == null && !needsSensitiveWarning()) {
                commentsFetchedAlongside[0] = true;
                viewPostDetailFragmentViewModel.fetchCommentsRespectRecommendedSort(false);
            }

            if (renderRefused[0]) {
                return;
            }
        }

        binding.postDetailRecyclerViewViewPostDetailFragment.setCacheManager(mPostAdapter);
        binding.postDetailRecyclerViewViewPostDetailFragment.setPlayerInitializer(order -> {
            VolumeInfo volumeInfo = new VolumeInfo(true, 0f);
            return new PlaybackInfo(INDEX_UNSET, TIME_UNSET, volumeInfo);
        });

        binding.fetchPostInfoLinearLayoutViewPostDetailFragment.setOnClickListener(view -> viewPostDetailFragmentViewModel.fetchPostAndCommentsById(postId));

        viewPostDetailFragmentViewModel.getPostModerationEventLiveData().observe(getViewLifecycleOwner(), moderationEvent -> {
            showMessage(moderationEvent.getToastMessageResId());

            if (moderationEvent instanceof PostModerationEvent.Saved
                    || moderationEvent instanceof PostModerationEvent.Unsaved
                    || moderationEvent instanceof PostModerationEvent.Hid
                    || moderationEvent instanceof PostModerationEvent.Unhid
            ) {
                setupMenu();
            } else if (moderationEvent instanceof PostModerationEvent.Deleted) {
                mActivity.finish();
            }
        });

        viewPostDetailFragmentViewModel.getCommentModerationEventLiveData().observe(getViewLifecycleOwner(), moderationEvent -> {
            showMessage(moderationEvent.getToastMessageResId());
        });

        viewPostDetailFragmentViewModel.getCommentRecoveryEventLiveData().observe(getViewLifecycleOwner(), result -> {
            if (result.getRecovered() > 0) {
                Toast.makeText(mActivity, getString(R.string.recovered_deleted_comments,
                        result.getRecovered(), result.getAttempted()), Toast.LENGTH_SHORT).show();
            } else if (!result.getCompleted()) {
                // Distinguish "the archive cut us off" from "the archive has nothing" — the first
                // is worth retrying in a moment, the second never is.
                Toast.makeText(mActivity, R.string.recover_deleted_comments_interrupted, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(mActivity, R.string.no_deleted_comments_to_recover, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean renderContent() {
        if (mAwaitingPostRecovery) {
            // The uiState observer gets here too, the moment it starts -- with a cached thread, or a
            // fetch still resolving its sort, that is before the archive has answered, and the post
            // would draw as Reddit served it and then change. The recovery callback renders instead.
            return false;
        }
        if (showSensitiveWarning()) {
            return false;
        }
        setupMenu();
        if (onLayoutChangeListener != null) {
            if (mCommentsRecyclerView != null) {
                mCommentsRecyclerView.removeOnLayoutChangeListener(onLayoutChangeListener);
            } else {
                binding.postDetailRecyclerViewViewPostDetailFragment.removeOnLayoutChangeListener(onLayoutChangeListener);
            }
        }

        onLayoutChangeListener = (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            if (recyclerViewWidth == width) {
                return;
            }
            recyclerViewWidth = width;
            v.post(() -> {
                int widthInDp = Utils.convertPxToDp(width, mActivity);
                if (mPostAdapter != null) {
                    mPostAdapter.provideItemWidth(widthInDp);
                }
                refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
                if (mCommentsRecyclerView != null) {
                    refreshAdapter(mCommentsRecyclerView);
                }
            });
        };

        if (mCommentsRecyclerView != null) {
            if (binding.postDetailRecyclerViewViewPostDetailFragment.getAdapter() == null) {
                binding.postDetailRecyclerViewViewPostDetailFragment.setAdapter(mPostAdapter);
            }
            if (mCommentsRecyclerView.getAdapter() == null) {
                mCommentsRecyclerView.setAdapter(mConcatAdapter);
            }
            mCommentsRecyclerView.addOnLayoutChangeListener(onLayoutChangeListener);
        } else {
            if (binding.postDetailRecyclerViewViewPostDetailFragment.getAdapter() == null) {
                binding.postDetailRecyclerViewViewPostDetailFragment.setAdapter(mConcatAdapter);
            }
            binding.postDetailRecyclerViewViewPostDetailFragment.addOnLayoutChangeListener(onLayoutChangeListener);
        }

        return true;
    }

    private boolean restoreCache(@Nullable PostDetailCommentsCache cache) {
        if (cache != null) {
            viewPostDetailFragmentViewModel.restoreCache(cache);
            if (viewPostDetailFragmentViewModel.getPost() == null) {
                viewPostDetailFragmentViewModel.setPost(cache.getPost());
                viewPostDetailActivityViewModel.setPost(cache.getPost());
            }
            commentScrollPosition = cache.getScrollPosition();

            return true;
        }

        return false;
    }

    private void captureResumeSnapshot() {
        if (mActivity == null || binding == null) {
            return;
        }
        commentsRecyclerView().removeCallbacks(resumeCaptureRunnable);
        lastResumeCaptureAt = SystemClock.uptimeMillis();
        ResumeState.capture(mActivity);
    }

    /** Whichever list the comments are actually in: their own pane on a wide screen, else the post's. */
    private RecyclerView commentsRecyclerView() {
        return mCommentsRecyclerView != null
                ? mCommentsRecyclerView
                : binding.postDetailRecyclerViewViewPostDetailFragment;
    }

    /**
     * Lets the archive's late answers through to the post and the comments whose rows are not on
     * screen; see {@link #releaseOffScreenPostRecovery} and {@link #releaseOffScreenCommentRecoveries}.
     */
    private void releaseOffScreenRecoveries() {
        releaseOffScreenPostRecovery();
        releaseOffScreenCommentRecoveries();
    }

    /**
     * Applies the archive's late answer for the post once the post's row is off screen, handing the
     * result to the adapter at once rather than leaving it to the data observer, so the row is marked
     * for rebinding before anything can scroll it back into view.
     */
    private void releaseOffScreenPostRecovery() {
        if (binding == null || mPostAdapter == null || !viewPostDetailFragmentViewModel.hasLatePostRecovery()) {
            return;
        }
        RecyclerView recyclerView = binding.postDetailRecyclerViewViewPostDetailFragment;
        if (recyclerView.isComputingLayout()) {
            recyclerView.post(this::releaseOffScreenPostRecovery);
            return;
        }
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
            if (recyclerView.getChildViewHolder(recyclerView.getChildAt(i)).getBindingAdapter() == mPostAdapter) {
                return;
            }
        }

        Post recovered = viewPostDetailFragmentViewModel.applyLatePostRecovery();
        if (recovered != null) {
            mPost = recovered;
            mPostAdapter.updatePost(recovered);
        }
    }

    /**
     * Lets the archived bodies that arrived after the thread was drawn through to every comment whose
     * row is not on screen, and has those rows rebound, which writes the body in before the row is
     * next seen. A row on screen keeps what it shows until it has left: a comment never changes
     * under the reader's eyes (issue #446).
     *
     * The rebinds are notified synchronously rather than by submitting a patched list, whose diff
     * lands a frame or more later — long enough for a scroll to bring the row into view first.
     */
    private void releaseOffScreenCommentRecoveries() {
        if (binding == null || mCommentsAdapter == null) {
            return;
        }
        Set<String> released = viewPostDetailFragmentViewModel.getHeldLateRecoveryIds();
        if (released.isEmpty()) {
            return;
        }
        RecyclerView recyclerView = commentsRecyclerView();
        if (recyclerView.isComputingLayout()) {
            recyclerView.post(this::releaseOffScreenCommentRecoveries);
            return;
        }

        List<Comment> current = mCommentsAdapter.getCurrentList();
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
            RecyclerView.ViewHolder holder = recyclerView.getChildViewHolder(recyclerView.getChildAt(i));
            if (holder.getBindingAdapter() != mCommentsAdapter) {
                continue;
            }
            int position = holder.getBindingAdapterPosition();
            if (position < 0 || position >= current.size()) {
                // A row whose comment cannot be told right now -- a full rebind pending, or one
                // animating away. Holding everything back is the safe answer; the next pass decides.
                return;
            }
            String id = current.get(position).getId();
            if (id != null) {
                released.remove(id);
            }
        }
        if (released.isEmpty()) {
            return;
        }

        viewPostDetailFragmentViewModel.releaseLateRecoveries(released);
        for (int i = 0; i < current.size(); i++) {
            String id = current.get(i).getId();
            if (id != null && released.contains(id)) {
                // Off screen, so this only marks the row: a holder parked in RecyclerView's cache is
                // rebound before it is shown again instead of coming back with the old body.
                mCommentsAdapter.notifyItemChanged(i);
            }
        }
    }

    /**
     * Put the thread back where the user left it, once it has been fetched.
     *
     * <p>Collapsing first and scrolling afterwards is the order that matters: a collapsed thread
     * removes its descendants from the list, so a position recorded against the collapsed tree only
     * means what it meant once the same threads are collapsed again.
     */
    private void applyResume() {
        final ArrayList<Comment> current = comments;
        if (current == null || current.isEmpty()) {
            return;
        }
        if (applyResumeCollapsed()) {
            // Collapsing re-emits the data state, which brings us straight back here for the next
            // one. The scroll waits until the tree has stopped changing shape underneath it.
            return;
        }
        applyResumeScroll();
    }

    /**
     * Collapse one recorded thread, if any is still expanded. Returns whether it did, because
     * collapsing hides that comment's descendants: every index below it shifts, so the list has to
     * be re-read before the next one can be found.
     */
    private boolean applyResumeCollapsed() {
        final ArrayList<Comment> current = comments;
        if (resumeCollapsed == null || resumeCollapsed.isEmpty() || current == null) {
            return false;
        }
        if (++resumeCollapsePasses > MAX_RESUME_COLLAPSE_PASSES) {
            resumeCollapsed = null;
            return false;
        }
        for (int i = 0; i < current.size(); i++) {
            Comment comment = current.get(i);
            if (comment != null && comment.hasReply() && comment.isExpanded()
                    && resumeCollapsed.contains(comment.getFullName())) {
                viewPostDetailFragmentViewModel.collapseComment(i);
                return true;
            }
        }
        // Nothing left to collapse: the rest of the set was deleted, or is inside a thread that is
        // already collapsed above it, which comes to the same thing on screen.
        resumeCollapsed = null;
        return false;
    }

    private void applyResumeScroll() {
        final ArrayList<Comment> current = comments;
        if (!resumeScrollPending || current == null) {
            return;
        }
        resumeScrollPending = false;
        if (resumeAboveComments) {
            // An absolute row, so it is applied without mapping through the comment adapter -- the
            // row it names is the post, which that adapter does not hold.
            applyResumeScroll(commentsRecyclerView(), resumeCommentPosition, resumeCommentOffset);
            return;
        }
        int target = -1;
        if (resumeCommentFullname != null && !resumeCommentFullname.isEmpty()) {
            for (int i = 0; i < current.size(); i++) {
                Comment comment = current.get(i);
                if (comment != null && resumeCommentFullname.equals(comment.getFullName())) {
                    target = i;
                    break;
                }
            }
        }
        if (target < 0) {
            // The comment is gone -- deleted, or collapsed out of the tree by a different sort.
            // The recorded row is the best remaining guess.
            target = resumeCommentPosition;
        }
        RecyclerView recyclerView = commentsRecyclerView();
        if (target < 0 || target >= current.size() || mConcatAdapter == null) {
            revealResumedThread();
            return;
        }
        applyResumeScroll(recyclerView,
                ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, target),
                resumeCommentOffset);
    }

    /**
     * Puts the recorded gallery page onto a freshly fetched post, once, so the card binds on the
     * image the user was looking at rather than on image one.
     */
    private void adoptGalleryPage(@Nullable Post post) {
        if (post == null) {
            return;
        }
        if (resumeGalleryPage >= 0) {
            // A resume outranks whatever the post arrived carrying: the snapshot is the record of
            // where the user actually was, and a refetched post is always on image zero.
            post.setGalleryPageIndex(resumeGalleryPage);
            currentGalleryPage = resumeGalleryPage;
            galleryPageAdopted = true;
            resumeGalleryPage = -1;
            return;
        }
        if (!galleryPageAdopted) {
            // Opened from a feed card that was on image five: the post carries that, and this
            // screen should open there too.
            currentGalleryPage = Math.max(0, post.getGalleryPageIndex());
            galleryPageAdopted = true;
        }
    }

    /**
     * The gallery settled on [page], reported by the adapter that owns the carousel.
     *
     * Kept on the fragment as well as on the post: the post is replaced on every update, and this
     * is what the resume snapshot reads.
     */
    /** The image the carousel should be on. See {@link #currentGalleryPage}. */
    public int getCurrentGalleryPage() {
        return currentGalleryPage;
    }

    public void onGalleryPageSettled(int page) {
        if (page < 0) {
            return;
        }
        currentGalleryPage = page;
        if (mPost != null) {
            mPost.setGalleryPageIndex(page);
        }
    }

    /**
     * Show the thread. Safe to call repeatedly, and it really does show it every time.
     *
     * It used to return early once it had revealed, which made it useless as a way back from the
     * second hide: the restore hides the list again to jump it into place, and if the reveal had
     * already happened by then this was the only thing that would have undone it. The list stayed
     * invisible with nothing left to show it, which reads as a screen that will not respond until
     * something unrelated redraws it.
     */
    private void revealResumedThread() {
        resumeRevealed = true;
        commentsRecyclerView().setVisibility(View.VISIBLE);
    }

    /**
     * Jump the thread to its recorded place, hiding it for the jump only while it has never been
     * shown -- once the user is looking at it, taking it away to move it is worse than the move.
     */
    private void applyResumeScroll(@NonNull RecyclerView rv, int position, int offset) {
        if (position == ScrollAnchor.NO_POSITION) {
            revealResumedThread();
            return;
        }
        if (resumeRevealed) {
            ScrollAnchor.scrollTo(rv, position, offset);
            return;
        }
        ScrollAnchor.applyHiddenAwaitingCaller(rv, position, offset, this::revealResumedThread);
    }

    /**
     * Record where in the thread the user is and which threads they have collapsed, for a host
     * building a resume snapshot. Returns false, writing nothing, when there is no thread on screen
     * to describe.
     */
    public boolean captureResumeState(@NonNull Bundle out) {
        if (binding == null) {
            return false;
        }
        // Recorded first, and independently of the thread anchor below: which image the user was on
        // is known whether or not the thread can say where they were in it, and every early return
        // below used to take the page with it.
        putGalleryPage(out);
        final ArrayList<Comment> current = comments;
        if (current == null || current.isEmpty() || mConcatAdapter == null) {
            return !out.isEmpty();
        }
        ScrollAnchor.Anchor anchor = ScrollAnchor.captureTopmost(commentsRecyclerView());
        if (!anchor.isValid()) {
            return !out.isEmpty();
        }
        int local = ConcatAdapterKt.getLocalPosition(mConcatAdapter, mCommentsAdapter, anchor.position);
        PostDetailResumeAnchor.Anchor recorded = PostDetailResumeAnchor.forTopRow(
                local, current.size(), anchor.position, anchor.offset);
        if (recorded.aboveComments) {
            // The top of the screen is the post itself, so there is no comment to anchor to. See
            // PostDetailResumeAnchor for why this is not written as the first comment.
            out.putBoolean(EXTRA_RESUME_ABOVE_COMMENTS, true);
            out.putInt(EXTRA_RESUME_COMMENT_POSITION, recorded.position);
            out.putInt(EXTRA_RESUME_COMMENT_OFFSET, recorded.offset);
            putCollapsedThreads(out, current);
            return true;
        }
        Comment anchorComment = current.get(recorded.commentIndex);
        if (anchorComment == null) {
            return !out.isEmpty();
        }
        out.putString(EXTRA_RESUME_COMMENT_FULLNAME, anchorComment.getFullName());
        out.putInt(EXTRA_RESUME_COMMENT_POSITION, recorded.commentIndex);
        out.putInt(EXTRA_RESUME_COMMENT_OFFSET, recorded.offset);
        putCollapsedThreads(out, current);
        return true;
    }

    /** The gallery page, when this post has a gallery and is not on its first image. */
    private void putGalleryPage(@NonNull Bundle out) {
        if (currentGalleryPage > 0) {
            out.putInt(EXTRA_RESUME_GALLERY_PAGE, currentGalleryPage);
        }
    }

    /**
     * Records which threads the user has collapsed, which is worth keeping wherever in the thread
     * they were -- including above it, where there is no comment anchor to hang it off.
     *
     * <p>hasReply as well as !isExpanded: a comment with no children is never expanded, so the flag
     * on its own would call every leaf in the thread collapsed.
     */
    private void putCollapsedThreads(@NonNull Bundle out, @NonNull ArrayList<Comment> current) {
        ArrayList<String> collapsed = new ArrayList<>();
        for (Comment comment : current) {
            if (comment != null && comment.hasReply() && !comment.isExpanded()) {
                collapsed.add(comment.getFullName());
            }
        }
        if (!collapsed.isEmpty()) {
            out.putStringArrayList(EXTRA_RESUME_COLLAPSED, collapsed);
        }
    }

    private void restoreCommentScrollPosition() {
        // if the scrollPosition < 0 do nothing
        if (commentScrollPosition >= 0) {
            if (mCommentsRecyclerView != null) {
                mCommentsRecyclerView.scrollToPosition(
                        ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, commentScrollPosition));
            } else {
                binding.postDetailRecyclerViewViewPostDetailFragment.scrollToPosition(
                        ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, commentScrollPosition));
            }

            commentScrollPosition = -1;
        }
    }

    private void setupMenu() {
        if (mMenu != null && mPost != null) {
            MenuItem saveItem = mMenu.findItem(R.id.action_save_view_post_detail_fragment);
            MenuItem hideItem = mMenu.findItem(R.id.action_hide_view_post_detail_fragment);

            saveItem.setVisible(true);
            hideItem.setVisible(true);
            mMenu.findItem(R.id.action_comment_view_post_detail_fragment).setVisible(true);
            mMenu.findItem(R.id.action_sort_view_post_detail_fragment).setVisible(true);
            mMenu.findItem(R.id.action_report_view_post_detail_fragment).setVisible(true);
            mMenu.findItem(R.id.action_crosspost_view_post_detail_fragment).setVisible(true);
            mMenu.findItem(R.id.action_add_to_post_filter_view_post_detail_fragment).setVisible(true);
            mMenu.findItem(R.id.action_more_post_options_view_post_detail_fragment).setVisible(true);

            if (mPost.isHidden()) {
                hideItem.setTitle(mActivity.getString(R.string.action_unhide_post));
            } else {
                hideItem.setTitle(mActivity.getString(R.string.action_hide_post));
            }

            if (mPost.isSaved()) {
                saveItem.setTitle(mActivity.getString(R.string.action_unsave_post));
            } else {
                saveItem.setTitle(mActivity.getString(R.string.action_save_post));
            }

            if (Account.ANONYMOUS_ACCOUNT.equals(mActivity.accountName)) {
                mMenu.findItem(R.id.action_crosspost_view_post_detail_fragment).setVisible(false);
            }

            if (mPost.getAuthor().equals(mActivity.accountName)) {
                if (mPost.getPostType() == Post.TEXT_TYPE) {
                    mMenu.findItem(R.id.action_edit_view_post_detail_fragment).setVisible(true);
                }
                mMenu.findItem(R.id.action_delete_view_post_detail_fragment).setVisible(true);

                MenuItem nsfwItem = mMenu.findItem(R.id.action_nsfw_view_post_detail_fragment);
                nsfwItem.setVisible(true);
                if (mPost.isNSFW()) {
                    nsfwItem.setTitle(mActivity.getString(R.string.action_unmark_nsfw));
                } else {
                    nsfwItem.setTitle(mActivity.getString(R.string.action_mark_nsfw));
                }

                MenuItem spoilerItem = mMenu.findItem(R.id.action_spoiler_view_post_detail_fragment);
                spoilerItem.setVisible(true);
                if (mPost.isSpoiler()) {
                    spoilerItem.setTitle(mActivity.getString(R.string.action_unmark_spoiler));
                } else {
                    spoilerItem.setTitle(mActivity.getString(R.string.action_mark_spoiler));
                }

                mMenu.findItem(R.id.action_edit_flair_view_post_detail_fragment).setVisible(true);
            }

            mMenu.findItem(R.id.action_view_crosspost_parent_view_post_detail_fragment).setVisible(mPost.getCrosspostParentId() != null);

            MenuItem readAloudItem = mMenu.findItem(R.id.action_read_aloud_view_post_detail_fragment);
            readAloudItem.setVisible(true);
            if (mActivity.getTextToSpeechHelper().isSpeaking()) {
                readAloudItem.setTitle(mActivity.getString(R.string.stop_reading));
            } else {
                readAloudItem.setTitle(mActivity.getString(R.string.read_aloud));
            }

            MenuItem translateItem = mMenu.findItem(R.id.action_translate_view_post_detail_fragment);
            translateItem.setVisible(true);
            translateItem.setTitle(mActivity.getString(R.string.translate));

            // Reddit rewrites both the title and the body to a "[ Removed by Reddit ... ]" sentence
            // on a legal / content-policy takedown (removed_by_category is "content_takedown", not
            // "moderator", so isRemoved() stays false), so gate on the placeholder text of either.
            boolean canRecoverPost = mPost.isRemoved() || mPost.isAuthorDeleted()
                    || FetchRemovedPost.isRemovalPlaceholder(mPost.getSelfText())
                    || FetchRemovedPost.isRemovalPlaceholder(mPost.getTitle());
            MenuItem recoverPostItem = mMenu.findItem(R.id.action_recover_post_view_post_detail_fragment);
            recoverPostItem.setVisible(canRecoverPost);
            recoverPostItem.setTitle(mActivity.getString(R.string.recover_post));

            // Offered whenever something is actually left to recover, rather than by thread size:
            // that covers the threads held back for being over the cap and the ones whose automatic
            // pass ran out of time, and keeps the item away from every thread that already recovered
            // everything the archive has. setupMenu runs on each data-state emission, so it follows
            // the comments as they load.
            MenuItem recoverCommentsItem = mMenu.findItem(R.id.action_recover_comments_view_post_detail_fragment);
            recoverCommentsItem.setVisible(viewPostDetailFragmentViewModel.hasUnrecoveredComments());
            recoverCommentsItem.setTitle(mActivity.getString(R.string.recover_deleted_comments));
        }
    }

    @Override
    public void onPrepareOptionsMenu(@NonNull Menu menu) {
        super.onPrepareOptionsMenu(menu);
        MenuItem readAloudItem = menu.findItem(R.id.action_read_aloud_view_post_detail_fragment);
        if (readAloudItem != null && readAloudItem.isVisible()) {
            if (mActivity.getTextToSpeechHelper().isSpeaking()) {
                readAloudItem.setTitle(mActivity.getString(R.string.stop_reading));
            } else {
                readAloudItem.setTitle(mActivity.getString(R.string.read_aloud));
            }
        }
    }

    /** Reads both directions' ladders, and the distance each of their bands arms at. */
    private void configureSwipeActionLevels() {
        configureSwipeActionLevels(SwipeActionPreferences.threshold(mSharedPreferences));
    }

    /**
     * @param threshold taken from the event rather than read back from settings: a preference's
     *                  change listener runs before its new value is stored, so re-reading it
     *                  there would reconfigure the ladder with the value the user just replaced.
     */
    private void configureSwipeActionLevels(float threshold) {
        swipeActionPainter.getLevels().configure(
                SwipeActionPreferences.commentLeftLevels(mSharedPreferences),
                SwipeActionPreferences.commentRightLevels(mSharedPreferences),
                threshold);
    }

    @Subscribe
    public void onChangeSwipeActionLevelsEvent(ChangeSwipeActionLevelsEvent changeSwipeActionLevelsEvent) {
        configureSwipeActionLevels();
    }

    @Subscribe
    public void onChangeSwipeActionThresholdEvent(ChangeSwipeActionThresholdEvent changeSwipeActionThresholdEvent) {
        configureSwipeActionLevels(changeSwipeActionThresholdEvent.swipeActionThreshold);
    }

    @Subscribe
    public void onChangeVibrateWhenActionTriggeredEvent(ChangeVibrateWhenActionTriggeredEvent event) {
        swipeActionPainter.setVibrateWhenActionTriggered(event.vibrateWhenActionTriggered);
    }

    @Subscribe
    public void onChangeEnableCommentSwipeActionSwitchEvent(ChangeEnableCommentSwipeActionSwitchEvent event) {
        RecyclerView recyclerView = mCommentsRecyclerView == null
                ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView;
        touchHelper.attachToRecyclerView(event.enableSwipeAction ? recyclerView : null,
                SharedPreferencesUtils.getFloat(mSharedPreferences,
                        SharedPreferencesUtils.SWIPE_ACTION_SENSITIVITY_IN_COMMENTS, "5"));
    }

    public void addComment(Comment comment) {
        viewPostDetailFragmentViewModel.addComment(comment);
    }

    public void addChildComment(Comment comment, String parentFullname, int parentPosition) {
        viewPostDetailFragmentViewModel.addChildComment(comment, parentFullname, parentPosition);
    }

    public void editComment(Comment comment, int position) {
        viewPostDetailFragmentViewModel.editComment(comment, position);
    }

    public void editComment(String commentContentMarkdown, int position) {
        viewPostDetailFragmentViewModel.editComment(commentContentMarkdown, position);
    }

    public void recoverComment(Comment comment, int position) {
        Toast.makeText(mActivity, R.string.fetching_removed_comment, Toast.LENGTH_SHORT).show();
        FetchRemovedComment.fetchRemovedComment(mArcticShiftRetrofit, comment, new FetchRemovedComment.FetchRemovedCommentListener() {
            @Override
            public void fetchSuccess(String recoveredMarkdown, @Nullable String recoveredAuthor,
                                     @Nullable String recoveredAuthorFlair, @Nullable String recoveredAuthorFlairHTML) {
                // The archive request outlives this fragment; ignore a late reply once it is torn
                // down so we don't touch a null activity/ViewModel.
                if (mActivity == null || !isAdded()) {
                    return;
                }
                viewPostDetailFragmentViewModel.recoverComment(comment, recoveredMarkdown, recoveredAuthor,
                        recoveredAuthorFlair, recoveredAuthorFlairHTML, position);
            }

            @Override
            public void fetchFailed() {
                if (mActivity == null || !isAdded()) {
                    return;
                }
                Toast.makeText(mActivity, R.string.show_removed_comment_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void changeSortType(SortType sortType) {
        viewPostDetailFragmentViewModel.fetchCommentsWithSortType(sortType.getType(), false);
    }

    private void scrollToFirstCommentIfPending() {
        if (!scrollToCommentsPending || getView() == null) {
            return;
        }
        // Posted so that the rows just submitted have been laid out.
        binding.postDetailRecyclerViewViewPostDetailFragment.post(() -> {
            if (!scrollToCommentsPending || getView() == null || mCommentsAdapter == null
                    || mConcatAdapter == null || mCommentsAdapter.getCurrentList().isEmpty()) {
                return;
            }
            scrollToCommentsPending = false;
            // Side by side, the comments have a list of their own that starts at the first one.
            RecyclerView recyclerView = mCommentsRecyclerView == null
                    ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView;
            LinearLayoutManagerBugFixed layoutManager = (LinearLayoutManagerBugFixed) recyclerView.getLayoutManager();
            int position = ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, 0);
            if (layoutManager != null && position >= 0) {
                jumpToPosition(recyclerView, layoutManager, position, 0);
            }
        });
    }

    @Subscribe
    public void onScrollToCommentsEvent(ScrollToCommentsEvent event) {
        if (mPost != null && mPost.getId().equals(event.postId)) {
            scrollToCommentsPending = true;
            scrollToFirstCommentIfPending();
        }
    }

    public void goToTop() {
        ((LinearLayoutManagerBugFixed) Objects.requireNonNull(binding.postDetailRecyclerViewViewPostDetailFragment.getLayoutManager())).scrollToPositionWithOffset(0, 0);
        if (mCommentsRecyclerView != null) {
            ((LinearLayoutManagerBugFixed) Objects.requireNonNull(mCommentsRecyclerView.getLayoutManager())).scrollToPositionWithOffset(0, 0);
        }
    }

    public void toggleSaveComment(@NonNull Comment comment, int position) {
        viewPostDetailFragmentViewModel.toggleSaveComment(comment, position);
    }

    public void searchComment(String query, boolean searchNextComment) {
        if (mCommentsAdapter != null) {
            int currentSearchIndex = mCommentsAdapter.getSearchedPosition();
            int searchedPosition = viewPostDetailFragmentViewModel.getNextSearchedPosition(
                    query, currentSearchIndex, searchNextComment
            );
            if (searchedPosition < 0) {
                return;
            }

            int absoluteSearchedPosition = ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, searchedPosition);
            if (absoluteSearchedPosition < 0) {
                return;
            }

            if (mCommentsAdapter != null) {
                if (currentSearchIndex >= 0) {
                    mCommentsAdapter.notifyItemChanged(currentSearchIndex);
                }

                mCommentsAdapter.highlightSearchResult(searchedPosition);

                mSearchResultAbsolutePosition = absoluteSearchedPosition;
                scrollToSearchResult();
            }
        }
    }

    /**
     * Brings the highlighted search result to the top of the area the user can actually see.
     *
     * A plain scrollToPosition anchors a backwards target at the recycler's own top edge, and
     * that edge is not always on screen: the keyboard the search panel keeps up pans the whole
     * window upward, taking the toolbar and the top band of the recycler with it, so stepping to
     * the previous match used to land it out of sight.
     */
    private void scrollToSearchResult() {
        if (mSearchResultAbsolutePosition == RecyclerView.NO_POSITION || binding == null) {
            return;
        }
        RecyclerView recyclerView = commentsRecyclerView();
        RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
        if (!(layoutManager instanceof LinearLayoutManagerBugFixed)) {
            return;
        }
        mSearchResultAnchorPanMarker = windowPanMarker();
        jumpToPosition(recyclerView, (LinearLayoutManagerBugFixed) layoutManager,
                mSearchResultAbsolutePosition, searchResultTopOffset(recyclerView));
    }

    /**
     * Screen Y of the decor view, which moves only when the window manager pans the window to keep
     * the focused field clear of the keyboard.
     *
     * The recycler's own screen Y would be the obvious thing to watch, but the collapsing app bar
     * shifts that too, so watching it would re-anchor — and so undo — an ordinary scroll the user
     * made with a match still highlighted. The decor view is immune to the app bar.
     */
    private int windowPanMarker() {
        mActivity.getWindow().getDecorView().getLocationOnScreen(searchResultLocationBuffer);
        return searchResultLocationBuffer[1];
    }

    /**
     * Pixels from the recycler's top edge down to the first row the user can actually see.
     *
     * getLocationOnScreen subtracts the keyboard pan, so a Y above the status bar is exactly how
     * much of the recycler is hidden; when the recycler starts on screen the offset is 0.
     */
    private int searchResultTopOffset(RecyclerView recyclerView) {
        recyclerView.getLocationOnScreen(searchResultLocationBuffer);
        int visibleTop = 0;
        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(recyclerView);
        if (rootInsets != null) {
            visibleTop = rootInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()).top;
        }
        return Math.max(0, visibleTop - searchResultLocationBuffer[1]);
    }

    public void resetSearchedPosition() {
        mSearchResultAbsolutePosition = RecyclerView.NO_POSITION;
        mSearchResultAnchorPanMarker = 0;
        if (mCommentsAdapter != null) {
            mCommentsAdapter.resetSearchedPosition(
                    viewPostDetailFragmentViewModel.checkIfNotifyOldSearchedPositionNeeded(
                            mCommentsAdapter.getSearchedPosition()
                    )
            );
        }
    }

    public void loadIcon(List<Comment> comments, UserProfileImagesBatchLoader.LoadIconListener loadIconListener) {
        mActivity.loadAuthorIcons(comments, loadIconListener);
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.view_post_detail_fragment, menu);
        applyMenuItemTheme(menu);
        mMenu = menu;
        if (mPost != null) {
            setupMenu();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_search_view_post_detail_fragment) {
            if (mActivity.toggleSearchPanelVisibility()) {
                resetSearchedPosition();
            }
        } else if (itemId == R.id.action_refresh_view_post_detail_fragment) {
            viewPostDetailFragmentViewModel.refresh(true, true);
            return true;
        } else if (itemId == R.id.action_comment_view_post_detail_fragment) {
            if (mPost != null) {
                if (mPost.isArchived()) {
                    showMessage(R.string.archived_post_reply_unavailable);
                    return true;
                }

                if (mPost.isLocked()) {
                    showMessage(R.string.locked_post_comment_unavailable);
                    return true;
                }

                if (mActivity.accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    showMessage(R.string.login_first);
                    return true;
                }

                Intent intent = new Intent(mActivity, CommentActivity.class);
                intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, mPost.getTitle());
                intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, mPost.getSelfText());
                intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, mPost.getSelfTextPlain());
                intent.putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, mPost.getFullName());
                intent.putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0);
                intent.putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, mPost.getSubredditName());
                intent.putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false);
                startActivityForResult(intent, WRITE_COMMENT_REQUEST_CODE);
            }
            return true;
        } else if (itemId == R.id.action_save_view_post_detail_fragment) {
            viewPostDetailFragmentViewModel.toggleSavePost(postListPosition);
            return true;
        } else if (itemId == R.id.action_sort_view_post_detail_fragment) {
            if (mPost != null) {
                ViewPostDetailFragmentViewModelNew.UiState uiState = viewPostDetailFragmentViewModel.getUiState().getValue();
                PostCommentSortTypeBottomSheetFragment postCommentSortTypeBottomSheetFragment = PostCommentSortTypeBottomSheetFragment.getNewInstance(uiState == null ? null : uiState.getSortType());
                postCommentSortTypeBottomSheetFragment.show(mActivity.getSupportFragmentManager(), postCommentSortTypeBottomSheetFragment.getTag());
            }
            return true;
        } else if (itemId == R.id.action_view_crosspost_parent_view_post_detail_fragment) {
            Intent crosspostIntent = new Intent(mActivity, ViewPostDetailActivity.class);
            crosspostIntent.putExtra(ViewPostDetailActivity.EXTRA_POST_ID, mPost.getCrosspostParentId());
            startActivity(crosspostIntent);
            return true;
        } else if (itemId == R.id.action_hide_view_post_detail_fragment) {
            viewPostDetailFragmentViewModel.toggleHidePost(postListPosition);
            return true;
        } else if (itemId == R.id.action_edit_view_post_detail_fragment) {
            if (mPost.getMediaMetadataMap() == null) {
                Intent editPostIntent = new Intent(mActivity, EditPostActivity.class);
                editPostIntent.putExtra(EditPostActivity.EXTRA_FULLNAME, mPost.getFullName());
                editPostIntent.putExtra(EditPostActivity.EXTRA_TITLE, mPost.getTitle());
                editPostIntent.putExtra(EditPostActivity.EXTRA_CONTENT, mPost.getSelfText());
                editPostIntent.putExtra(EditPostActivity.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
                startActivityForResult(editPostIntent, EDIT_POST_REQUEST_CODE);
            } else {
                Toast.makeText(mActivity, R.string.cannot_edit_post_with_images, Toast.LENGTH_LONG).show();
            }
            return true;
        } else if (itemId == R.id.action_delete_view_post_detail_fragment) {
            new MaterialAlertDialogBuilder(mActivity, R.style.MaterialAlertDialogTheme)
                    .setTitle(R.string.delete_this_post)
                    .setMessage(R.string.are_you_sure)
                    .setPositiveButton(R.string.delete, (dialogInterface, i)
                            -> viewPostDetailFragmentViewModel.deletePost(postListPosition))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        } else if (itemId == R.id.action_nsfw_view_post_detail_fragment) {
            viewPostDetailFragmentViewModel.toggleNSFW(postListPosition);
            return true;
        } else if (itemId == R.id.action_spoiler_view_post_detail_fragment) {
            viewPostDetailFragmentViewModel.toggleSpoiler(postListPosition);
            return true;
        } else if (itemId == R.id.action_edit_flair_view_post_detail_fragment) {
            FlairBottomSheetFragment flairBottomSheetFragment = new FlairBottomSheetFragment();
            Bundle bundle = new Bundle();
            bundle.putString(FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
            bundle.putLong(FlairBottomSheetFragment.EXTRA_CALLING_FRAGMENT_ID, viewPostDetailFragmentId);
            flairBottomSheetFragment.setArguments(bundle);
            flairBottomSheetFragment.show(mActivity.getSupportFragmentManager(), flairBottomSheetFragment.getTag());
            return true;
        } else if (itemId == R.id.action_report_view_post_detail_fragment) {
            if (mActivity.accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show();
                return true;
            }
            Intent intent = new Intent(mActivity, ReportActivity.class);
            intent.putExtra(ReportActivity.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
            intent.putExtra(ReportActivity.EXTRA_THING_FULLNAME, mPost.getFullName());
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_crosspost_view_post_detail_fragment) {
            Intent submitCrosspostIntent = new Intent(mActivity, SubmitCrosspostActivity.class);
            submitCrosspostIntent.putExtra(SubmitCrosspostActivity.EXTRA_POST, mPost);
            startActivity(submitCrosspostIntent);
            return true;
        } else if (itemId == R.id.action_add_to_post_filter_view_post_detail_fragment) {
            Intent intent = new Intent(mActivity, PostFilterPreferenceActivity.class);
            intent.putExtra(PostFilterPreferenceActivity.EXTRA_POST, mPost);
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_read_aloud_view_post_detail_fragment) {
            if (mPost != null) {
                TextToSpeechHelper helper = mActivity.getTextToSpeechHelper();
                if (helper.isSpeaking()) {
                    helper.stop();
                } else {
                    StringBuilder textToSpeak = new StringBuilder();
                    if (mPost.getTitle() != null) {
                        textToSpeak.append(mPost.getTitle());
                    }
                    String selfText = mPost.getSelfTextPlain();
                    if (selfText != null && !selfText.isEmpty()) {
                        if (textToSpeak.length() > 0) {
                            textToSpeak.append("\n\n");
                        }
                        textToSpeak.append(selfText);
                    }
                    helper.speak(textToSpeak.toString());
                }
            }
            return true;
        } else if (itemId == R.id.action_translate_view_post_detail_fragment) {
            if (mPost != null) {
                StringBuilder textToTranslate = new StringBuilder();
                if (mPost.getTitle() != null) {
                    textToTranslate.append(mPost.getTitle());
                }
                String selfText = mPost.getSelfTextPlain();
                if (selfText != null && !selfText.isEmpty()) {
                    if (textToTranslate.length() > 0) {
                        textToTranslate.append("\n\n");
                    }
                    textToTranslate.append(selfText);
                }
                Utils.translateText(mActivity, textToTranslate.toString());
            }
            return true;
        } else if (itemId == R.id.action_recover_comments_view_post_detail_fragment) {
            Toast.makeText(mActivity, R.string.recovering_deleted_comments, Toast.LENGTH_SHORT).show();
            viewPostDetailFragmentViewModel.recoverRemovedComments();
            return true;
        } else if (itemId == R.id.action_recover_post_view_post_detail_fragment) {
            Toast.makeText(mActivity, R.string.fetching_removed_post, Toast.LENGTH_SHORT).show();
            FetchRemovedPost.fetchRemovedPost(mArcticShiftRetrofit, mPost, new FetchRemovedPost.FetchRemovedPostListener() {
                @Override
                public void fetchSuccess(Post post) {
                    // The archive request outlives this fragment; ignore a late reply once it is torn
                    // down so we don't touch a null adapter/activity.
                    if (mActivity == null || !isAdded()) {
                        return;
                    }
                    mPost = post;
                    mPostAdapter.updatePost(post);
                    setupMenu();
                    EventBus.getDefault().post(new PostUpdateEventToPostList(post, postListPosition));
                }

                @Override
                public void fetchFailed() {
                    if (mActivity == null || !isAdded()) {
                        return;
                    }
                    Toast.makeText(mActivity, R.string.show_removed_post_failed, Toast.LENGTH_SHORT).show();
                }
            });
            return true;
        } else if (itemId == R.id.action_more_post_options_view_post_detail_fragment) {
            if (mPost != null) {
                PostOptionsBottomSheetFragment postOptionsBottomSheetFragment =
                        PostOptionsBottomSheetFragment.newInstance(mPost, postListPosition, false);
                postOptionsBottomSheetFragment.show(getChildFragmentManager(), postOptionsBottomSheetFragment.getTag());
            }
            return true;
        }
        return false;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == WRITE_COMMENT_REQUEST_CODE) {
            if (data != null && resultCode == Activity.RESULT_OK) {
                if (data.hasExtra(RETURN_EXTRA_COMMENT_DATA_KEY)) {
                    Comment comment = data.getParcelableExtra(RETURN_EXTRA_COMMENT_DATA_KEY);
                    if (comment != null && comment.getDepth() == 0) {
                        addComment(comment);
                    } else {
                        String parentFullname = data.getStringExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY);
                        int parentPosition = data.getIntExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, -1);
                        if (comment != null && parentFullname != null && parentPosition >= 0) {
                            addChildComment(comment, parentFullname, parentPosition);
                        }
                    }
                } else {
                    Toast.makeText(mActivity, R.string.send_comment_failed, Toast.LENGTH_SHORT).show();
                }
            }
        } else if (requestCode == EDIT_POST_REQUEST_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                viewPostDetailFragmentViewModel.refresh(true, false);
            }
        }
    }

    private void tryMarkingPostAsRead() {
        viewPostDetailFragmentViewModel.tryMarkingPostAsRead();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mPostAdapter != null) {
            mPostAdapter.setCanStartActivity(true);
            mPostAdapter.followRememberedMute(binding.postDetailRecyclerViewViewPostDetailFragment);
        }
        if (mCommentsAdapter != null) {
            mCommentsAdapter.setCanStartActivity(true);
        }
        binding.postDetailRecyclerViewViewPostDetailFragment.onWindowVisibilityChanged(View.VISIBLE);
        // Registered here rather than in onCreateView: a detached view hands out a throwaway
        // ViewTreeObserver that is merged into the real one on attach, so a later remove() would
        // miss and leave this listener — and the fragment it holds — alive for good.
        binding.getRoot().getViewTreeObserver().addOnPreDrawListener(searchResultAnchorPreDrawListener);
        tryMarkingPostAsRead();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.postDetailRecyclerViewViewPostDetailFragment.onWindowVisibilityChanged(View.GONE);
        binding.getRoot().getViewTreeObserver().removeOnPreDrawListener(searchResultAnchorPreDrawListener);
        // Stop Read Aloud (post or comment) when this post leaves the foreground,
        // including swiping to another post within the same activity. Skip on a
        // configuration change (e.g. rotation) so playback continues across it.
        if (mActivity != null && !mActivity.isChangingConfigurations()) {
            mActivity.stopTextToSpeech();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (mPost == null) {
            return;
        }

        if (viewPostDetailFragmentViewModel.getSingleCommentId() != null) {
            return;
        }

        if (mCommentsAdapter == null) {
            return;
        }

        comments = mCommentsAdapter.getVisibleComments();
        if (comments == null) {
            return;
        }

        updateCommentScrollPosition();

        postDetailCommentsCacheManager.saveCache(
                mPost,
                comments,
                children,
                viewPostDetailFragmentViewModel.getSortType(),
                commentScrollPosition,
                viewPostDetailFragmentViewModel.getRecoveryAttemptedIds(),
                viewPostDetailFragmentViewModel.getLateRecoveries()
        );
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        sortType = viewPostDetailFragmentViewModel.getSortType();
        outState.putInt(SCROLL_POSITION_STATE, commentScrollPosition);
        Bridge.saveInstanceState(this, outState);
    }

    private void updateCommentScrollPosition() {
        LinearLayoutManager layoutManager;
        if (mCommentsRecyclerView != null) {
            layoutManager = (LinearLayoutManager) mCommentsRecyclerView.getLayoutManager();
        } else {
            layoutManager = (LinearLayoutManager) binding.postDetailRecyclerViewViewPostDetailFragment.getLayoutManager();
        }
        commentScrollPosition = layoutManager != null ? ConcatAdapterKt.getLocalPosition(mConcatAdapter, mCommentsAdapter, layoutManager.findFirstVisibleItemPosition()) : 0;
    }

    @Override
    public void onDestroyView() {
        // A trailing snapshot capture still pending would fire against a torn-down view.
        if (binding != null) {
            commentsRecyclerView().removeCallbacks(resumeCaptureRunnable);
        }
        Bridge.clear(this);
        EventBus.getDefault().unregister(this);
        binding.postDetailRecyclerViewViewPostDetailFragment.addOnWindowFocusChangedListener(null);
        if (onLayoutChangeListener != null) {
            if (mCommentsRecyclerView != null) {
                mCommentsRecyclerView.removeOnLayoutChangeListener(onLayoutChangeListener);
            } else {
                binding.postDetailRecyclerViewViewPostDetailFragment.removeOnLayoutChangeListener(onLayoutChangeListener);
            }
            onLayoutChangeListener = null;
        }
        super.onDestroyView();
    }

    @SuppressLint("RestrictedApi")
    protected boolean applyMenuItemTheme(Menu menu) {
        if (mCustomThemeWrapper != null) {
            for (int i = 0; i < menu.size(); i++) {
                MenuItem item = menu.getItem(i);
                if (((MenuItemImpl) item).requestsActionButton()) {
                    MenuItemCompat.setIconTintList(item, ColorStateList
                            .valueOf(mCustomThemeWrapper.getToolbarPrimaryTextAndIconColor()));
                }
            }
        }
        return true;
    }

    private void showErrorView(ViewPostDetailFragmentViewModelNew.ViewPostDetailFragmentViewModelError error) {
        String errorReason = error.getErrorReason(mActivity);
        binding.swipeRefreshLayoutViewPostDetailFragment.setRefreshing(false);
        binding.fetchPostInfoLinearLayoutViewPostDetailFragment.setVisibility(View.VISIBLE);
        if (!errorReason.isBlank()) {
            binding.fetchPostInfoTextViewViewPostDetailFragment.setText(getString(R.string.load_post_error_with_reason, errorReason));
        } else {
            binding.fetchPostInfoTextViewViewPostDetailFragment.setText(R.string.load_post_error);
        }
        mGlide.load(R.drawable.error_image).into(binding.fetchPostInfoImageViewViewPostDetailFragment);
    }

    private void showMessage(int resId) {
        if (showToast) {
            Toast.makeText(mActivity, resId, Toast.LENGTH_SHORT).show();
        } else {
            mActivity.showSnackBar(resId);
        }
    }

    private boolean needsSensitiveWarning() {
        return mPost != null && mPost.isNSFW()
                && !mNsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mActivity.accountName, SharedPreferencesUtils.NSFW_BASE), false);
    }

    private boolean showSensitiveWarning() {
        if (needsSensitiveWarning()) {
            MaterialAlertDialogBuilder sensitiveWarningBuilder = new MaterialAlertDialogBuilder(mActivity, R.style.MaterialAlertDialogTheme)
                    .setTitle(R.string.warning)
                    .setMessage(R.string.this_post_contains_sensitive_content)
                    .setPositiveButton(R.string.leave, (dialogInterface, i)
                            -> {
                        mActivity.finish();
                    })
                    .setCancelable(false);
            sensitiveWarningBuilder.show();
            return true;
        }

        return false;
    }

    public void deleteComment(String fullName, int position) {
        new MaterialAlertDialogBuilder(mActivity, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.delete_this_comment)
                .setMessage(R.string.are_you_sure)
                .setPositiveButton(R.string.delete, (dialogInterface, i)
                        -> viewPostDetailFragmentViewModel.deleteComment(fullName, position))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public void toggleReplyNotifications(Comment comment, int position) {
        viewPostDetailFragmentViewModel.toggleNotification(comment, position);
    }

    public void changeToNormalThreadMode() {
        viewPostDetailFragmentViewModel.clearSingleCommentId(mSharedPreferences.getBoolean(SharedPreferencesUtils.RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE, false));
    }

    public void scrollToNextParentComment() {
        RecyclerView recyclerView = mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView;
        LinearLayoutManagerBugFixed layoutManager = ((LinearLayoutManagerBugFixed) recyclerView.getLayoutManager());
        if (mCommentsAdapter == null || layoutManager == null) {
            return;
        }

        int nextParentPosition = findTopLevelComment(topCommentPosition(layoutManager), true);
        if (nextParentPosition < 0) {
            return;
        }

        int absoluteParentPosition = ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, nextParentPosition);
        if (absoluteParentPosition < 0) {
            return;
        }

        jumpToPosition(recyclerView, layoutManager, absoluteParentPosition, 0);
    }

    public void scrollToPreviousParentComment() {
        RecyclerView recyclerView = mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView;
        LinearLayoutManagerBugFixed layoutManager = ((LinearLayoutManagerBugFixed) recyclerView.getLayoutManager());
        if (mCommentsAdapter == null || layoutManager == null) {
            return;
        }

        int previousParentPosition = findTopLevelComment(topCommentPosition(layoutManager), false);
        if (previousParentPosition < 0) {
            return;
        }

        int absoluteParentPosition = ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, previousParentPosition);
        if (absoluteParentPosition < 0) {
            return;
        }

        jumpToPosition(recyclerView, layoutManager, absoluteParentPosition, 0);
    }

    /**
     * The nearest top-level comment after (or before) {@code from}, as an index into the adapter's
     * list, or -1. Searches the list the adapter is showing, not the view model's: the two differ
     * for a moment after a collapse or expand, while the diff is still being applied, and indices
     * taken from one and searched in the other skip or repeat comments. "Load more" and "continue
     * thread" rows are not comments, so they are never a landing spot.
     */
    private int findTopLevelComment(int from, boolean forward) {
        List<Comment> shown = mCommentsAdapter.getCurrentList();
        if (forward) {
            for (int i = Math.max(from + 1, 0); i < shown.size(); i++) {
                if (isTopLevelComment(shown.get(i))) {
                    return i;
                }
            }
        } else {
            for (int i = Math.min(from, shown.size()) - 1; i >= 0; i--) {
                if (isTopLevelComment(shown.get(i))) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static boolean isTopLevelComment(@Nullable Comment comment) {
        return comment != null && comment.getDepth() == 0
                && comment.getPlaceholderType() == Comment.NOT_PLACEHOLDER;
    }

    /**
     * The comment at the top of the list, as an index into the comments, for the next and previous
     * top-level comment buttons to step from.
     *
     * Rows outside the comments map to the matching end rather than to the first comment: -1 while
     * the post, or the status row above the comments, is still the top row, so "next" lands on the
     * first comment instead of skipping it; and the comment count once only the footer is left.
     */
    private int topCommentPosition(LinearLayoutManagerBugFixed layoutManager) {
        int firstVisiblePosition = layoutManager.findFirstVisibleItemPosition();
        if (firstVisiblePosition < ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, 0)) {
            return -1;
        }
        int localPosition = ConcatAdapterKt.getLocalPosition(mConcatAdapter, mCommentsAdapter, firstVisiblePosition);
        return localPosition >= 0 ? localPosition : mCommentsAdapter.getItemCount();
    }

    /**
     * Puts {@code absolutePosition} {@code offset} pixels below the top of {@code recyclerView}.
     *
     * RecyclerView.scrollToPosition stops a running fling itself; the layout manager's offset
     * variant does not, and a fling still under way would carry the list on past the target.
     */
    private static void jumpToPosition(RecyclerView recyclerView, LinearLayoutManagerBugFixed layoutManager,
                                       int absolutePosition, int offset) {
        recyclerView.stopScroll();
        layoutManager.scrollToPositionWithOffset(absolutePosition, offset);
    }

    public void scrollToParentComment(int position, int currentDepth) {
        RecyclerView recyclerView = mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView;
        RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
        if (mCommentsAdapter == null || layoutManager == null) {
            return;
        }

        int parentPosition = viewPostDetailFragmentViewModel.getParentCommentPosition(position, currentDepth);
        if (parentPosition < 0) {
            return;
        }

        int absoluteParentPosition = ConcatAdapterKt.getAbsolutePosition(mConcatAdapter, mCommentsAdapter, parentPosition);
        if (absoluteParentPosition < 0) {
            return;
        }

        jumpToPosition(recyclerView, (LinearLayoutManagerBugFixed) layoutManager, absoluteParentPosition, 0);
    }

    public void delayTransition() {
        TransitionManager.beginDelayedTransition((mCommentsRecyclerView == null ? binding.postDetailRecyclerViewViewPostDetailFragment : mCommentsRecyclerView), new AutoTransition());
    }

    public boolean getIsNsfwSubreddit() {
        if (mActivity != null) {
            return mActivity.isNsfwSubreddit();
        }
        return false;
    }

    public int getPostListPosition() {
        return postListPosition;
    }

    @Nullable
    public Post getPost() {
        return mPost;
    }

    @Nullable
    public SortType.Type getCommentSortType() {
        return sortType;
    }

    @Subscribe
    public void onPostUpdateEvent(PostUpdateEventToPostDetailFragment event) {
        if (mPost.getId().equals(event.post.getId())) {
            Post updatedPost = new Post(event.post);

            viewPostDetailFragmentViewModel.setPost(updatedPost);
        }
    }

    /**
     * The post's author and every comment's author may carry the tag, and both adapters read it on
     * bind, so both are rebound where they stand rather than reattached.
     */
    @Subscribe
    public void onUserTagChangedEvent(UserTagChangedEvent event) {
        if (mPostAdapter != null) {
            mPostAdapter.notifyUserTagChanged(event.getUsername());
        }
        if (mCommentsAdapter != null) {
            mCommentsAdapter.notifyUserTagChanged(event.getUsername());
        }
    }

    @Subscribe
    public void onChangeNSFWBlurEvent(ChangeNSFWBlurEvent event) {
        if (mPostAdapter != null) {
            mPostAdapter.setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(event.needBlurNSFW, event.doNotBlurNsfwInNsfwSubreddits);
        }
        if (mCommentsAdapter != null) {
            mCommentsAdapter.setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(event.needBlurNSFW, event.doNotBlurNsfwInNsfwSubreddits);
        }
        if (mCommentsRecyclerView == null) {
            refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
        } else {
            if (mPostAdapter != null) {
                refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
            }
            refreshAdapter(mCommentsRecyclerView);
        }
    }

    @Subscribe
    public void onChangeSpoilerBlurEvent(ChangeSpoilerBlurEvent event) {
        if (mPostAdapter != null) {
            mPostAdapter.setBlurSpoiler(event.needBlurSpoiler);
        }
        if (mCommentsAdapter != null) {
            mCommentsAdapter.setBlurSpoiler(event.needBlurSpoiler);
        }
        if (mCommentsRecyclerView == null) {
            refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
        } else {
            if (mPostAdapter != null) {
                refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
            }
            refreshAdapter(mCommentsRecyclerView);
        }
    }

    @Subscribe
    public void onChangeAutoplayCommentGifEvent(ChangeAutoplayCommentGifEvent event) {
        if (mPostAdapter != null) {
            mPostAdapter.setAutoplayCommentGif(event.autoplayCommentGif);
        }
        if (mCommentsAdapter != null) {
            mCommentsAdapter.setAutoplayCommentGif(event.autoplayCommentGif);
        }
        if (mCommentsRecyclerView == null) {
            refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
        } else {
            if (mPostAdapter != null) {
                refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
            }
            refreshAdapter(mCommentsRecyclerView);
        }
    }

    private void refreshAdapter(RecyclerView recyclerView) {
        int previousPosition = -1;
        if (recyclerView.getLayoutManager() != null) {
            previousPosition = ((LinearLayoutManagerBugFixed) recyclerView.getLayoutManager()).findFirstVisibleItemPosition();
        }

        RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
        RecyclerView.Adapter<?> adapter = recyclerView.getAdapter();
        recyclerView.setAdapter(null);
        recyclerView.setLayoutManager(null);
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(layoutManager);

        if (previousPosition > 0) {
            recyclerView.scrollToPosition(previousPosition);
        }
    }

    @Subscribe
    public void onChangeNetworkStatusEvent(ChangeNetworkStatusEvent changeNetworkStatusEvent) {
        String autoplay = Objects.requireNonNull(mSharedPreferences.getString(SharedPreferencesUtils.VIDEO_AUTOPLAY, SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_NEVER));
        String dataSavingMode = Objects.requireNonNull(mSharedPreferences.getString(SharedPreferencesUtils.DATA_SAVING_MODE, SharedPreferencesUtils.DATA_SAVING_MODE_OFF));
        boolean stateChanged = false;
        if (autoplay.equals(SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_ON_WIFI)) {
            if (mPostAdapter != null && mPostAdapter.setAutoplay(changeNetworkStatusEvent.connectedNetwork == Utils.NETWORK_TYPE_WIFI)) {
                stateChanged = true;
            }
        }
        if (dataSavingMode.equals(SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA)) {
            if (mPostAdapter != null && mPostAdapter.setDataSavingMode(changeNetworkStatusEvent.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR)) {
                stateChanged = true;
            }
            if (mCommentsAdapter != null && mCommentsAdapter.setDataSavingMode(changeNetworkStatusEvent.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR)) {
                stateChanged = true;
            }
        }

        if (stateChanged) {
            if (mCommentsRecyclerView == null) {
                refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
            } else {
                if (mPostAdapter != null) {
                    refreshAdapter(binding.postDetailRecyclerViewViewPostDetailFragment);
                }
                refreshAdapter(mCommentsRecyclerView);
            }
        }
    }

    @Subscribe
    public void onFlairSelectedEvent(FlairSelectedEvent event) {
        if (event.viewPostDetailFragmentId == viewPostDetailFragmentId) {
            viewPostDetailFragmentViewModel.changeFlair(event.flair, postListPosition);
        }
    }

    @Subscribe
    public void onPostUpdateEvent(PostUpdateEventToPostList event) {
        if (viewPostDetailFragmentViewModel.updatePostFromEvent(event.post)) {
            mActivity.updatePostFromEvent(event.post, postListPosition);
        }
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mActivity = (ViewPostDetailActivity) context;
    }

    @Override
    public void applyTheme() {
        binding.swipeRefreshLayoutViewPostDetailFragment.setProgressBackgroundColorSchemeColor(mCustomThemeWrapper.getCircularProgressBarBackground());
        binding.swipeRefreshLayoutViewPostDetailFragment.setColorSchemeColors(mCustomThemeWrapper.getColorAccent());
        binding.fetchPostInfoTextViewViewPostDetailFragment.setTextColor(mCustomThemeWrapper.getSecondaryTextColor());
    }

    private void onWindowFocusChanged(boolean hasWindowsFocus) {
        if (mPostAdapter != null) {
            mPostAdapter.setCanPlayVideo(hasWindowsFocus);
        }
    }

    @Override
    public void approvePost(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.approvePost(post, position);
    }

    @Override
    public void removePost(@NonNull Post post, int position, boolean isSpam) {
        viewPostDetailFragmentViewModel.removePost(post, position, isSpam);
    }

    @Override
    public void toggleSticky(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleSticky(post, position);
    }

    @Override
    public void toggleLock(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleLock(post, position);
    }

    @Override
    public void toggleNSFW(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleNSFW(position);
    }

    @Override
    public void toggleSpoiler(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleSpoiler(position);
    }

    @Override
    public void changeFlair(@NonNull Post post, int position) {
        FlairBottomSheetFragment flairBottomSheetFragment = new FlairBottomSheetFragment();
        Bundle bundle = new Bundle();
        bundle.putString(FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME, mPost.getSubredditName());
        bundle.putLong(FlairBottomSheetFragment.EXTRA_CALLING_FRAGMENT_ID, viewPostDetailFragmentId);
        bundle.putBoolean(FlairBottomSheetFragment.EXTRA_SHOW_REMOVE_FLAIR_OPTION, true);
        flairBottomSheetFragment.setArguments(bundle);
        flairBottomSheetFragment.show(mActivity.getSupportFragmentManager(), flairBottomSheetFragment.getTag());
    }

    @Override
    public void toggleMod(@NonNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleMod(post, position);
    }

    @Override
    public void toggleNotification(@NotNull Post post, int position) {
        viewPostDetailFragmentViewModel.toggleNotification(post, position);
    }

    @Override
    public void approveComment(@NonNull Comment comment, int position) {
        viewPostDetailFragmentViewModel.approveComment(comment, position);
    }

    @Override
    public void removeComment(@NonNull Comment comment, int position, boolean isSpam) {
        viewPostDetailFragmentViewModel.removeComment(comment, position, isSpam);
    }

    @Override
    public void toggleLock(@NonNull Comment comment, int position) {
        viewPostDetailFragmentViewModel.toggleLock(comment, position);
    }

    @Override
    public void toggleMod(@NonNull Comment comment, int position) {
        viewPostDetailFragmentViewModel.toggleMod(comment, position);
    }
}
