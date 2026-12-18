package ml.docilealligator.infinityforreddit.fragments;

import static ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo.INDEX_UNSET;
import static ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo.TIME_UNSET;

import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.paging.LoadState;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Provider;
import ml.docilealligator.infinityforreddit.FetchPostFilterAndConcatenatedSubredditNames;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.adapters.Paging3LoadingStateAdapter;
import ml.docilealligator.infinityforreddit.adapters.PostRecyclerViewAdapter;
import ml.docilealligator.infinityforreddit.apis.StreamableAPI;
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed;
import ml.docilealligator.infinityforreddit.databinding.FragmentHistoryPostBinding;
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutEvent;
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutUnfoldedEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNColumnsEvent;
import ml.docilealligator.infinityforreddit.events.NeedForPostListFromPostFragmentEvent;
import ml.docilealligator.infinityforreddit.events.ProvidePostListToViewPostDetailActivityEvent;
import ml.docilealligator.infinityforreddit.post.FeedCache;
import ml.docilealligator.infinityforreddit.post.HistoryPostViewModel;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.post.PostPagingSource;
import ml.docilealligator.infinityforreddit.post.PostType;
import ml.docilealligator.infinityforreddit.postfilter.PostFilter;
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage;
import ml.docilealligator.infinityforreddit.readpost.ReadPostType;
import ml.docilealligator.infinityforreddit.resume.FeedResumeState;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesLiveDataKt;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator;
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo;
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo;
import okhttp3.OkHttpClient;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import retrofit2.Retrofit;

public class HistoryPostFragment extends PostFragmentBase implements FragmentCommunicator {

    public static final String EXTRA_READ_POST_TYPE = "EHT";
    public static final String EXTRA_FILTER = "EF";

    private static final String IS_IN_LAZY_MODE_STATE = "IILMS";
    private static final String RECYCLER_VIEW_POSITION_STATE = "RVPS";
    private static final String POST_FILTER_STATE = "PFS";
    private static final String POST_FRAGMENT_ID_STATE = "PFIS";

    /** How long the list may stay hidden waiting for the Room query behind a resume. */
    private static final long RESUME_REVEAL_TIMEOUT_MS = 4000L;
    /** Shortest gap between two snapshot writes driven by scrolling. */
    private static final long RESUME_STORE_THROTTLE_MS = 5000L;

    @SuppressWarnings("NullAway.Init")
    HistoryPostViewModel mHistoryPostViewModel;
    // Resume where I left off. These lists come out of Room, so there is nothing to cache and no
    // cursor to keep -- only where in them the user was. resumeFeedKey is non-null only while the
    // setting is on, and naming the list kind is enough to tell the four of them apart.
    private final FeedResumeState resumeState = new FeedResumeState();
    private boolean resumePending;
    @Nullable
    private String resumeFeedKey;
    private long lastResumeStoreAt;
    @Nullable
    private Runnable resumeStoreRunnable;
    @Inject
    @Named("redgifs")
    Retrofit mRedgifsRetrofit;
    @Inject
    Provider<StreamableAPI> mStreamableApiProvider;
    @Inject
    @Named("short_clip")
    OkHttpClient mShortClipOkHttpClient;
    @Inject
    @Named("image_host")
    OkHttpClient mImageHostOkHttpClient;
    @Inject
    @Named("current_account")
    SharedPreferences mCurrentAccountSharedPreferences;
    @Inject
    @Named("post_layout")
    SharedPreferences mPostLayoutSharedPreferences;
    @Inject
    @Named("nsfw_and_spoiler")
    SharedPreferences mNsfwAndSpoilerSharedPreferences;
    @Inject
    @Named("post_history")
    SharedPreferences mPostHistorySharedPreferences;
    @Inject
    @Named("post_feed_scrolled_position_cache")
    SharedPreferences mPostFeedScrolledPositionSharedPreferences;
    @Inject
    ExoCreator mExoCreator;
    @Inject
    Executor mExecutor;
    @Inject
    UserProfileImagesBatchLoader loader;
    private PostRecyclerViewAdapter mAdapter;
    private int maxPosition = -1;
    @Nullable
    private PostFilter postFilter;
    @ReadPostType
    private int readPostType;
    private FragmentHistoryPostBinding binding;

    public HistoryPostFragment() {
        // Required empty public constructor
    }

    public static HistoryPostFragment newInstance() {
        HistoryPostFragment fragment = new HistoryPostFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentHistoryPostBinding.inflate(inflater, container, false);

        ((Infinity) mActivity.getApplication()).getAppComponent().inject(this);

        super.onCreateView(inflater, container, savedInstanceState);

        setHasOptionsMenu(true);

        applyTheme();

        if (mActivity.isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), new OnApplyWindowInsetsListener() {
                @NonNull
                @Override
                public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                    Insets allInsets = Utils.getInsets(insets, false, mActivity.isForcedImmersiveInterface());
                    getPostRecyclerView().setPadding(
                            0, 0, 0, allInsets.bottom
                    );
                    return WindowInsetsCompat.CONSUMED;
                }
            });
        }

        binding.recyclerViewHistoryPostFragment.addOnWindowFocusChangedListener(this::onWindowFocusChanged);

        Resources resources = getResources();

        /*if (activity.isImmersiveInterface()) {
            binding.recyclerViewHistoryPostFragment.setPadding(0, 0, 0, activity.getNavBarHeight());
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && mSharedPreferences.getBoolean(SharedPreferencesUtils.IMMERSIVE_INTERFACE_KEY, true)) {
            int navBarResourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android");
            if (navBarResourceId > 0) {
                binding.recyclerViewHistoryPostFragment.setPadding(0, 0, 0, resources.getDimensionPixelSize(navBarResourceId));
            }
        }*/

        binding.swipeRefreshLayoutHistoryPostFragment.setEnabled(mSharedPreferences.getBoolean(SharedPreferencesUtils.PULL_TO_REFRESH, true));
        binding.swipeRefreshLayoutHistoryPostFragment.setOnRefreshListener(this::refresh);

        int recyclerViewPosition = 0;
        if (savedInstanceState != null) {
            recyclerViewPosition = savedInstanceState.getInt(RECYCLER_VIEW_POSITION_STATE);

            isInLazyMode = savedInstanceState.getBoolean(IS_IN_LAZY_MODE_STATE);
            postFilter = savedInstanceState.getParcelable(POST_FILTER_STATE);
            postFragmentId = savedInstanceState.getLong(POST_FRAGMENT_ID_STATE);
        } else {
            postFilter = getArguments().getParcelable(EXTRA_FILTER);
            postFragmentId = System.currentTimeMillis() + new Random().nextInt(1000);
        }

        if (savedInstanceState == null
                && mSharedPreferences.getBoolean(SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false)) {
            // The record, unlike the key, is only right on a fresh creation: across a rotation the
            // fragment's own saved state holds a newer position than the arguments do.
            resumeState.read(getArguments());
            resumePending = resumeState.isPending();
            FeedResumeState.clearFrom(getArguments());
        }

        if (mActivity instanceof RecyclerViewContentScrollingInterface) {
            binding.recyclerViewHistoryPostFragment.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    if (dy > 0) {
                        ((RecyclerViewContentScrollingInterface) mActivity).contentScrollDown();
                    } else if (dy < 0) {
                        ((RecyclerViewContentScrollingInterface) mActivity).contentScrollUp();
                    }
                }
            });
        }

        int defaultPostLayout;
        boolean foldEnabled = mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_FOLD_SUPPORT, false);
        boolean isTablet = getResources().getBoolean(R.bool.isTablet);
        if (foldEnabled && isTablet) {
            defaultPostLayout = SharedPreferencesUtils.getInt(mSharedPreferences,
                    SharedPreferencesUtils.DEFAULT_POST_LAYOUT_UNFOLDED_KEY, "0");
        } else {
            defaultPostLayout = SharedPreferencesUtils.getInt(mSharedPreferences,
                    SharedPreferencesUtils.DEFAULT_POST_LAYOUT_KEY, "0");
        }
        readPostType = getArguments().getInt(EXTRA_READ_POST_TYPE, ReadPostType.READ_POSTS);

        // Observed rather than read once: this screen can outlive a trip to Settings, and reading
        // the value at creation left it stale for the rest of the fragment's life -- so turning the
        // setting on recorded nothing here until the app was next launched. The key is what makes
        // this list record itself, so it follows the setting both ways.
        SharedPreferencesLiveDataKt.booleanLiveData(mSharedPreferences,
                        SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false)
                .observe(getViewLifecycleOwner(), enabled -> resumeFeedKey =
                        enabled ? FeedCache.key(mActivity.accountName, "history|" + readPostType)
                                : null);
        Locale locale = getResources().getConfiguration().locale;

        postLayout = mPostLayoutSharedPreferences.getInt(SharedPreferencesUtils.HISTORY_POST_LAYOUT_READ_POST, defaultPostLayout);

        mAdapter = new PostRecyclerViewAdapter(mActivity, this, mRedditDataRoomDatabase, mExecutor,
                mOauthRetrofit, mRedgifsRetrofit, mStreamableApiProvider, mShortClipOkHttpClient,
                    mImageHostOkHttpClient,
                mCustomThemeWrapper, locale,
                mActivity.accessToken, mActivity.accountName, PostType.READ_POSTS, postLayout, true,
                mSharedPreferences, mCurrentAccountSharedPreferences, mNsfwAndSpoilerSharedPreferences,
                null, mExoCreator, new PostRecyclerViewAdapter.Callback() {
            @Override
            public void typeChipClicked(int filter) {
                    /*Intent intent = new Intent(activity, FilteredPostsActivity.class);
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, username);
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, postType);
                    intent.putExtra(FilteredPostsActivity.EXTRA_USER_WHERE, where);
                    intent.putExtra(FilteredPostsActivity.EXTRA_FILTER, filter);
                    startActivity(intent);*/
            }

            @Override
            public void flairChipClicked(String flair) {
                    /*Intent intent = new Intent(activity, FilteredPostsActivity.class);
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, username);
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, postType);
                    intent.putExtra(FilteredPostsActivity.EXTRA_USER_WHERE, where);
                    intent.putExtra(FilteredPostsActivity.EXTRA_CONTAIN_FLAIR, flair);
                    startActivity(intent);*/
            }

            @Override
            public void nsfwChipClicked() {
                    /*Intent intent = new Intent(activity, FilteredPostsActivity.class);
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, username);
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, postType);
                    intent.putExtra(FilteredPostsActivity.EXTRA_USER_WHERE, where);
                    intent.putExtra(FilteredPostsActivity.EXTRA_FILTER, Post.NSFW_TYPE);
                    startActivity(intent);*/
            }

            @Override
            public void currentlyBindItem(int position) {
                if (maxPosition < position) {
                    maxPosition = position;
                }
            }

            @Override
            public void delayTransition() {
                TransitionManager.beginDelayedTransition(binding.recyclerViewHistoryPostFragment, new AutoTransition());
            }
        });

        int nColumns = getNColumns(resources);
        if (nColumns == 1) {
            mLinearLayoutManager = new LinearLayoutManagerBugFixed(mActivity);
            binding.recyclerViewHistoryPostFragment.setLayoutManager(mLinearLayoutManager);
            applyPostFeedTopBuffer(binding.recyclerViewHistoryPostFragment);
        } else {
            mStaggeredGridLayoutManager = new StaggeredGridLayoutManager(nColumns, StaggeredGridLayoutManager.VERTICAL);
            binding.recyclerViewHistoryPostFragment.setLayoutManager(mStaggeredGridLayoutManager);
            StaggeredGridLayoutManagerItemOffsetDecoration itemDecoration =
                    new StaggeredGridLayoutManagerItemOffsetDecoration(mActivity, R.dimen.staggeredLayoutManagerItemOffset, nColumns);
            binding.recyclerViewHistoryPostFragment.addItemDecoration(itemDecoration);
        }

        if (resumePending) {
            restoreAnchorWhenLoaded(resumeState.anchorFullname, resumeState.anchorPosition,
                    resumeState.anchorOffset, RESUME_REVEAL_TIMEOUT_MS,
                    resumeState.galleryPages);
            resumePending = false;
        } else if (recyclerViewPosition > 0) {
            binding.recyclerViewHistoryPostFragment.scrollToPosition(recyclerViewPosition);
        }

        // The snapshot has to be current before the process dies, and dismissing the app from
        // recents delivers pause, stop and destroy in one burst with no time to do work. Writing on
        // the trailing edge of a scroll keeps it current; the throttle keeps a long scroll from
        // writing on every rest. No-op while the setting is off, since resumeFeedKey stays null.
        binding.recyclerViewHistoryPostFragment.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE || resumeFeedKey == null) {
                    return;
                }
                recyclerView.removeCallbacks(resumeStoreRunnable);
                long since = SystemClock.uptimeMillis() - lastResumeStoreAt;
                if (since >= RESUME_STORE_THROTTLE_MS) {
                    storeResumeSnapshot();
                } else {
                    if (resumeStoreRunnable == null) {
                        resumeStoreRunnable = HistoryPostFragment.this::storeResumeSnapshot;
                    }
                    recyclerView.postDelayed(resumeStoreRunnable, RESUME_STORE_THROTTLE_MS - since);
                }
            }
        });

        if (postFilter == null) {
            FetchPostFilterAndConcatenatedSubredditNames.fetchPostFilter(mRedditDataRoomDatabase, mExecutor,
                    new Handler(), PostFilterUsage.HISTORY_TYPE, PostFilterUsage.HISTORY_TYPE_USAGE_READ_POSTS, (postFilter) -> {
                        if (mActivity != null && !mActivity.isFinishing() && !mActivity.isDestroyed() && !isDetached()) {
                            this.postFilter = postFilter;
                            String nsfwKey = AccountScope.key(mActivity.accountName, SharedPreferencesUtils.NSFW_BASE);
                            postFilter.allowNSFW = mNsfwAndSpoilerSharedPreferences.getBoolean(nsfwKey, false);
                            initializeAndBindPostViewModel();
                        }
                    });
        } else {
            initializeAndBindPostViewModel();
        }

        if (nColumns == 1 && mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_SWIPE_ACTION, false)) {
            swipeActionEnabled = true;
            touchHelper.attachToRecyclerView(binding.recyclerViewHistoryPostFragment, 1);
        }
        binding.recyclerViewHistoryPostFragment.setAdapter(mAdapter);
        binding.recyclerViewHistoryPostFragment.setCacheManager(mAdapter);
        binding.recyclerViewHistoryPostFragment.setPlayerInitializer(order -> {
            VolumeInfo volumeInfo = new VolumeInfo(true, 0f);
            return new PlaybackInfo(INDEX_UNSET, TIME_UNSET, volumeInfo);
        });

        SharedPreferencesLiveDataKt.stringLiveData(mSharedPreferences, SharedPreferencesUtils.SIMULTANEOUS_AUTOPLAY_LIMIT, "1").observe(getViewLifecycleOwner(), limit -> {
            if (getPostAdapter() != null) {
                getPostAdapter().setSimultaneousAutoplayLimit(Integer.parseInt(limit));
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mAdapter != null) {
            mAdapter.setCanStartActivity(true);
            mAdapter.setCanPlayVideo(binding.recyclerViewHistoryPostFragment.hasWindowFocus());
        }
        if (isInLazyMode) {
            resumeLazyMode(false);
        }
        if (mAdapter != null && binding.recyclerViewHistoryPostFragment != null) {
            binding.recyclerViewHistoryPostFragment.onWindowVisibilityChanged(View.VISIBLE);
        }
    }

    @Override
    protected boolean scrollPostsByCount(int count) {
        if (mLinearLayoutManager != null) {
            int pos = mLinearLayoutManager.findFirstVisibleItemPosition();
            int targetPosition = pos + count;
            mLinearLayoutManager.scrollToPositionWithOffset(targetPosition, 0);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void onDestroyView() {
        if (mHistoryPostViewModel != null) {
            // The view model outlives this view, and must not hold on to its preloader.
            mHistoryPostViewModel.setRefreshPrewarmer(null);
        }
        super.onDestroyView();
    }

    private void initializeAndBindPostViewModel() {
        mHistoryPostViewModel = new ViewModelProvider(HistoryPostFragment.this, new HistoryPostViewModel.Factory(mExecutor,
                mActivity.accountName.equals(Account.ANONYMOUS_ACCOUNT) ? mRetrofit : mOauthRetrofit, mRedditDataRoomDatabase, mActivity.accessToken,
                mActivity.accountName, mSharedPreferences, readPostType, Objects.requireNonNull(postFilter), loader)).get(HistoryPostViewModel.class);

        bindPostViewModel();
    }

    private void bindPostViewModel() {
        // Before the first observe, so the initial value costs no pipeline rebuild.
        applyMediaOnlyPosts();

        // Before the first observe, which is what starts the first load.
        mHistoryPostViewModel.setRefreshPrewarmer(compactThumbnailPreloader);

        mHistoryPostViewModel.getPosts().observe(getViewLifecycleOwner(), posts -> mAdapter.submitData(getViewLifecycleOwner().getLifecycle(), posts));

        mAdapter.addLoadStateListener(combinedLoadStates -> {
            LoadState refreshLoadState = combinedLoadStates.getRefresh();
            LoadState appendLoadState = combinedLoadStates.getAppend();

            binding.swipeRefreshLayoutHistoryPostFragment.setRefreshing(refreshLoadState instanceof LoadState.Loading);
            if (refreshLoadState instanceof LoadState.NotLoading) {
                if (refreshLoadState.getEndOfPaginationReached() && mAdapter.getItemCount() < 1) {
                    noPostFound();
                } else {
                    hasPost = true;
                }
            } else if (refreshLoadState instanceof LoadState.Error) {
                binding.fetchPostInfoLinearLayoutHistoryPostFragment.setOnClickListener(view -> refresh());
                Throwable e = ((LoadState.Error) refreshLoadState).getError();
                if (e instanceof PostPagingSource.PostPagingSourceError) {
                    if (((PostPagingSource.PostPagingSourceError) e).code == 403 && Account.ANONYMOUS_ACCOUNT.equals(mActivity.accountName)) {
                        showErrorView(R.string.load_posts_error_anonymous_403);
                    }  else if (((PostPagingSource.PostPagingSourceError) e).message != null) {
                        showErrorView(getString(R.string.load_posts_error_with_reason, ((PostPagingSource.PostPagingSourceError) e).message));
                    } else {
                        showErrorView(R.string.load_posts_error);
                    }
                } else {
                    showErrorView(R.string.load_posts_error);
                }
            }
            if (!(refreshLoadState instanceof LoadState.Loading) && appendLoadState instanceof LoadState.NotLoading) {
                if (appendLoadState.getEndOfPaginationReached() && mAdapter.getItemCount() < 1) {
                    noPostFound();
                }
            }
            return null;
        });

        binding.recyclerViewHistoryPostFragment.setAdapter(mAdapter.withLoadStateFooter(new Paging3LoadingStateAdapter(mActivity, mCustomThemeWrapper, R.string.load_more_posts_error,
                view -> mAdapter.retry())));
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.history_post_fragment, menu);
        for (int i = 0; i < menu.size(); i++) {
            Utils.setTitleWithCustomFontToMenuItem(mActivity.typeface, menu.getItem(i), null);
        }
        lazyModeItem = menu.findItem(R.id.action_lazy_mode_history_post_fragment);

        if (isInLazyMode) {
            Utils.setTitleWithCustomFontToMenuItem(mActivity.typeface, lazyModeItem, getString(R.string.action_stop_lazy_mode));
        } else {
            Utils.setTitleWithCustomFontToMenuItem(mActivity.typeface, lazyModeItem, getString(R.string.action_start_lazy_mode));
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_lazy_mode_history_post_fragment) {
            if (isInLazyMode) {
                stopLazyMode();
            } else {
                startLazyMode();
            }
            return true;
        }
        return false;
    }

    private void noPostFound() {
        hasPost = false;
        if (isInLazyMode) {
            stopLazyMode();
        }

        binding.fetchPostInfoLinearLayoutHistoryPostFragment.setOnClickListener(null);
        showErrorView(R.string.no_posts);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(IS_IN_LAZY_MODE_STATE, isInLazyMode);
        if (mLinearLayoutManager != null) {
            outState.putInt(RECYCLER_VIEW_POSITION_STATE, mLinearLayoutManager.findFirstVisibleItemPosition());
        } else if (mStaggeredGridLayoutManager != null) {
            int[] into = new int[mStaggeredGridLayoutManager.getSpanCount()];
            outState.putInt(RECYCLER_VIEW_POSITION_STATE,
                    mStaggeredGridLayoutManager.findFirstVisibleItemPositions(into)[0]);
        }
        outState.putParcelable(POST_FILTER_STATE, postFilter);
        outState.putLong(POST_FRAGMENT_ID_STATE, postFragmentId);
    }

    @Override
    public void refresh() {
        binding.fetchPostInfoLinearLayoutHistoryPostFragment.setVisibility(View.GONE);
        hasPost = false;
        // A refresh asks for the top of the list, which a pending resume must not override.
        resumePending = false;
        cancelAnchorRestore();
        if (isInLazyMode) {
            stopLazyMode();
        }
        // Drop any cached Saved-search listing so a refresh while a search is active refetches.
        if (mHistoryPostViewModel != null) {
            mHistoryPostViewModel.invalidateSavedSearchCache();
        }
        mAdapter.refresh();
        goBackToTop();
    }

    @Override
    public void loadUserIcon(List<Post> posts, UserProfileImagesBatchLoader.LoadIconListener loadIconListener) {
        /*if (subredditOrUserIcons.containsKey(subredditOrUserFullname)) {
            loadIconListener.loadIconSuccess(subredditOrUserFullname, subredditOrUserIcons.get(subredditOrUserFullname));
        }*/

        mHistoryPostViewModel.loadAuthorIcons(posts, loadIconListener);
    }

    @Override
    protected void showErrorView(int stringResId) {
        if (mActivity != null && isAdded()) {
            binding.swipeRefreshLayoutHistoryPostFragment.setRefreshing(false);
            binding.fetchPostInfoLinearLayoutHistoryPostFragment.setVisibility(View.VISIBLE);
            binding.fetchPostInfoTextViewHistoryPostFragment.setText(stringResId);
        }
    }

    @Override
    protected void showErrorView(String errorMessage) {
        if (mActivity != null && isAdded()) {
            binding.swipeRefreshLayoutHistoryPostFragment.setRefreshing(false);
            binding.fetchPostInfoLinearLayoutHistoryPostFragment.setVisibility(View.VISIBLE);
            binding.fetchPostInfoTextViewHistoryPostFragment.setText(errorMessage);
            mGlide.load(R.drawable.error_image).into(binding.fetchPostInfoImageViewHistoryPostFragment);
        }
    }

    @NonNull
    @Override
    protected SwipeRefreshLayout getSwipeRefreshLayout() {
        return binding.swipeRefreshLayoutHistoryPostFragment;
    }

    @NonNull
    @Override
    protected RecyclerView getPostRecyclerView() {
        return binding.recyclerViewHistoryPostFragment;
    }

    @Nullable
    @Override
    protected PostRecyclerViewAdapter getPostAdapter() {
        return mAdapter;
    }

    @Override
    public void changePostLayout(int postLayout, boolean temporary) {
        this.postLayout = postLayout;
        if (!temporary) {
            mPostLayoutSharedPreferences.edit().putInt(SharedPreferencesUtils.HISTORY_POST_LAYOUT_READ_POST, postLayout).apply();
        }

        int previousPosition = -1;
        if (mLinearLayoutManager != null) {
            previousPosition = mLinearLayoutManager.findFirstVisibleItemPosition();
        } else if (mStaggeredGridLayoutManager != null) {
            int[] into = new int[mStaggeredGridLayoutManager.getSpanCount()];
            previousPosition = mStaggeredGridLayoutManager.findFirstVisibleItemPositions(into)[0];
        }
        int nColumns = getNColumns(getResources());
        if (nColumns == 1) {
            mLinearLayoutManager = new LinearLayoutManagerBugFixed(mActivity);
            // Every decoration, not just the first: a one-column feed can carry the top buffer as
            // well as the grid offset it is leaving behind.
            while (binding.recyclerViewHistoryPostFragment.getItemDecorationCount() > 0) {
                binding.recyclerViewHistoryPostFragment.removeItemDecorationAt(0);
            }
            binding.recyclerViewHistoryPostFragment.setLayoutManager(mLinearLayoutManager);
            applyPostFeedTopBuffer(binding.recyclerViewHistoryPostFragment);
            mStaggeredGridLayoutManager = null;
        } else {
            mStaggeredGridLayoutManager = new StaggeredGridLayoutManager(nColumns, StaggeredGridLayoutManager.VERTICAL);
            while (binding.recyclerViewHistoryPostFragment.getItemDecorationCount() > 0) {
                binding.recyclerViewHistoryPostFragment.removeItemDecorationAt(0);
            }
            binding.recyclerViewHistoryPostFragment.setLayoutManager(mStaggeredGridLayoutManager);
            StaggeredGridLayoutManagerItemOffsetDecoration itemDecoration =
                    new StaggeredGridLayoutManagerItemOffsetDecoration(mActivity, R.dimen.staggeredLayoutManagerItemOffset, nColumns);
            binding.recyclerViewHistoryPostFragment.addItemDecoration(itemDecoration);
            mLinearLayoutManager = null;
        }

        if (previousPosition > 0) {
            binding.recyclerViewHistoryPostFragment.scrollToPosition(previousPosition);
        }

        if (mAdapter != null) {
            mAdapter.setPostLayout(postLayout);
            // The columns may have changed with the layout, and the list's width has not, so its
            // layout listener will not be the one to say so.
            provideItemWidth(mAdapter);
            refreshAdapter();
        }

        applyMediaOnlyPosts();
    }

    @Override
    protected void applyMediaOnlyPosts() {
        if (mHistoryPostViewModel != null) {
            mHistoryPostViewModel.setMediaOnly(shouldShowMediaOnlyPosts());
        }
    }

    @Override
    public void applyTheme() {
        binding.swipeRefreshLayoutHistoryPostFragment.setProgressBackgroundColorSchemeColor(mCustomThemeWrapper.getCircularProgressBarBackground());
        binding.swipeRefreshLayoutHistoryPostFragment.setColorSchemeColors(mCustomThemeWrapper.getColorAccent());
        binding.fetchPostInfoTextViewHistoryPostFragment.setTextColor(mCustomThemeWrapper.getSecondaryTextColor());
        if (mActivity.typeface != null) {
            binding.fetchPostInfoTextViewHistoryPostFragment.setTypeface(mActivity.typeface);
        }
    }

    @Override
    protected void refreshAdapter() {
        int previousPosition = -1;
        if (mLinearLayoutManager != null) {
            previousPosition = mLinearLayoutManager.findFirstVisibleItemPosition();
        } else if (mStaggeredGridLayoutManager != null) {
            int[] into = new int[mStaggeredGridLayoutManager.getSpanCount()];
            previousPosition = mStaggeredGridLayoutManager.findFirstVisibleItemPositions(into)[0];
        }

        RecyclerView.LayoutManager layoutManager = binding.recyclerViewHistoryPostFragment.getLayoutManager();
        binding.recyclerViewHistoryPostFragment.setAdapter(null);
        binding.recyclerViewHistoryPostFragment.setLayoutManager(null);
        binding.recyclerViewHistoryPostFragment.setAdapter(mAdapter);
        binding.recyclerViewHistoryPostFragment.setLayoutManager(layoutManager);
        if (compactThumbnailPreloader != null) {
            // The rows are rebuilt under whatever setting changed, which may change their requests.
            compactThumbnailPreloader.reset();
        }
        if (previousPosition > 0) {
            binding.recyclerViewHistoryPostFragment.scrollToPosition(previousPosition);
        }
    }

    // Client-side search used by the Saved screen's Local Posts tab.
    public void filterSaved(String query) {
        if (mHistoryPostViewModel != null) {
            mHistoryPostViewModel.searchSaved(query);
        }
    }

    // A post was saved/unsaved in-app: drop the in-memory Saved search cache so a search in progress
    // on the Local Posts tab refetches rather than re-surfacing the just-changed post.
    public void onSavedThingChanged() {
        if (mHistoryPostViewModel != null) {
            mHistoryPostViewModel.invalidateSavedSearchCache();
        }
    }

    public void goBackToTop() {
        if (mLinearLayoutManager != null) {
            mLinearLayoutManager.scrollToPositionWithOffset(0, 0);
            if (isInLazyMode) {
                lazyModeRunnable.resetOldPosition();
            }
        } else if (mStaggeredGridLayoutManager != null) {
            mStaggeredGridLayoutManager.scrollToPositionWithOffset(0, 0);
            if (isInLazyMode) {
                lazyModeRunnable.resetOldPosition();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (isInLazyMode) {
            pauseLazyMode(false);
        }
        if (mAdapter != null) {
            mAdapter.setCanPlayVideo(false);
            binding.recyclerViewHistoryPostFragment.onWindowVisibilityChanged(View.GONE);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        storeResumeSnapshot();
    }

    @Override
    public void onDestroy() {
        binding.recyclerViewHistoryPostFragment.removeCallbacks(resumeStoreRunnable);
        binding.recyclerViewHistoryPostFragment.addOnWindowFocusChangedListener(null);
        super.onDestroy();
    }

    /**
     * Record where this list is into {@code out}, for a host building a resume snapshot. Returns
     * false, writing nothing, when there is no anchor worth recording.
     */
    public boolean captureResumeState(@NonNull Bundle out) {
        return captureAnchorInto(out, resumeFeedKey);
    }

    /**
     * Write the resume snapshot that points at this list.
     *
     * <p>There is no feed cache to go with it: these posts come out of Room and are still there on
     * the next launch whatever happens to this process. Only the position needs saving, and it needs
     * saving before the process dies rather than as it does.
     */
    private void storeResumeSnapshot() {
        if (resumeFeedKey == null || mActivity == null) {
            return;
        }
        binding.recyclerViewHistoryPostFragment.removeCallbacks(resumeStoreRunnable);
        lastResumeStoreAt = SystemClock.uptimeMillis();
        ResumeState.capture(mActivity);
    }

    private void onWindowFocusChanged(boolean hasWindowsFocus) {
        if (mAdapter != null) {
            mAdapter.setCanPlayVideo(hasWindowsFocus && isResumed());
        }
    }

    @Subscribe
    public void onChangeNColumnsEvent(ChangeNColumnsEvent changeNColumnsEvent) {
        // Re-apply the current layout so getNColumns() is re-read and the layout manager rebuilt.
        changePostLayout(postLayout, true);
    }

    @Subscribe
    public void onChangeDefaultPostLayoutEvent(ChangeDefaultPostLayoutEvent changeDefaultPostLayoutEvent) {
        Bundle bundle = getArguments();
        if (bundle != null) {
            if (mPostLayoutSharedPreferences.contains(SharedPreferencesUtils.HISTORY_POST_LAYOUT_READ_POST)) {
                changePostLayout(changeDefaultPostLayoutEvent.defaultPostLayout, true);
            }
        }
    }

    @Subscribe
    public void onChangeDefaultPostLayoutUnfoldedEvent(ChangeDefaultPostLayoutUnfoldedEvent event) {
        boolean foldEnabled = mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_FOLD_SUPPORT, false);
        boolean isTablet = getResources().getBoolean(R.bool.isTablet);
        if (foldEnabled && isTablet) {
            Bundle bundle = getArguments();
            if (bundle != null) {
                if (mPostLayoutSharedPreferences.contains(SharedPreferencesUtils.HISTORY_POST_LAYOUT_READ_POST)) {
                    changePostLayout(event.defaultPostLayoutUnfolded, true);
                }
            }
        }
    }

    @Subscribe
    public void onNeedForPostListFromPostRecyclerViewAdapterEvent(NeedForPostListFromPostFragmentEvent event) {
        EventBus.getDefault().post(new ProvidePostListToViewPostDetailActivityEvent(postFragmentId,
                new ArrayList<>(mAdapter.snapshot()), PostType.READ_POSTS,
                null, null, null, null,
                null, null, null, readPostType, postFilter, null, null,
                shouldShowMediaOnlyPosts()));
    }
}
