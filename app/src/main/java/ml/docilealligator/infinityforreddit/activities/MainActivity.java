package ml.docilealligator.infinityforreddit.activities;

import static androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO;
import static androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_ENTER_ALWAYS;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.ViewGroupCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.badge.ExperimentalBadgeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.textfield.TextInputEditText;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Named;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountManagement;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.account.AccountViewModel;
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter;
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.NavigationDrawerRecyclerViewMergedAdapter;
import ml.docilealligator.infinityforreddit.apis.RedditAPI;
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit;
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubscribedThings;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed;
import ml.docilealligator.infinityforreddit.customviews.NavigationWrapper;
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase;
import ml.docilealligator.infinityforreddit.databinding.ActivityMainBinding;
import ml.docilealligator.infinityforreddit.events.ChangeBottomAppBarEvent;
import ml.docilealligator.infinityforreddit.events.ChangeDisableSwipingBetweenTabsEvent;
import ml.docilealligator.infinityforreddit.events.ChangeHideFabInPostFeedEvent;
import ml.docilealligator.infinityforreddit.events.ChangeHideKarmaEvent;
import ml.docilealligator.infinityforreddit.events.ChangeLockBottomAppBarEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNavigationDrawerSectionsEvent;
import ml.docilealligator.infinityforreddit.events.ChangeRequireAuthToAccountSectionEvent;
import ml.docilealligator.infinityforreddit.events.ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent;
import ml.docilealligator.infinityforreddit.events.NewUserLoggedInEvent;
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent;
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent;
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent;
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment;
import ml.docilealligator.infinityforreddit.fragments.PostFragment;
import ml.docilealligator.infinityforreddit.message.FetchMessage;
import ml.docilealligator.infinityforreddit.message.InboxCount;
import ml.docilealligator.infinityforreddit.message.ReadMessage;
import ml.docilealligator.infinityforreddit.moderation.modmail.Conversation;
import ml.docilealligator.infinityforreddit.moderation.modmail.ModMailNotificationSenderKt;
import ml.docilealligator.infinityforreddit.moderation.modmail.UnreadModMailFetcherKt;
import ml.docilealligator.infinityforreddit.multireddit.FetchMyMultiReddits;
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit;
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditViewModel;
import ml.docilealligator.infinityforreddit.network.RedditWebTokens;
import ml.docilealligator.infinityforreddit.network.WebLogin;
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.post.PostPagingSource;
import ml.docilealligator.infinityforreddit.post.PostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification;
import ml.docilealligator.infinityforreddit.readpost.ReadPostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils;
import ml.docilealligator.infinityforreddit.recentlyvisited.RecordRecentlyVisited;
import ml.docilealligator.infinityforreddit.result.APIResult;
import ml.docilealligator.infinityforreddit.resume.FeedResumeState;
import ml.docilealligator.infinityforreddit.resume.Restorable;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
import ml.docilealligator.infinityforreddit.settings.MainPageTabInput;
import ml.docilealligator.infinityforreddit.settings.MainPageTabsUtils;
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData;
import ml.docilealligator.infinityforreddit.subreddit.SubredditData;
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData;
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditViewModel;
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData;
import ml.docilealligator.infinityforreddit.thing.FetchSubscribedThing;
import ml.docilealligator.infinityforreddit.thing.SortType;
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback;
import ml.docilealligator.infinityforreddit.user.FetchUserData;
import ml.docilealligator.infinityforreddit.user.UserData;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.NotificationUtils;
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesLiveDataKt;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.worker.PullNotificationWorker;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class MainActivity extends BaseActivity implements SortTypeSelectionCallback,
        PostTypeBottomSheetFragment.PostTypeSelectionCallback, PostLayoutBottomSheetFragment.PostLayoutSelectionCallback,
        ActivityToolbarInterface, FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
        MarkPostAsReadInterface, RecyclerViewContentScrollingInterface, Restorable {

    static final String EXTRA_MESSAGE_FULLNAME = "ENF";
    static final String EXTRA_NEW_ACCOUNT_NAME = "ENAN";
    public static final String EXTRA_GO_HOME = "EGH";

    private static final String FETCH_USER_INFO_STATE = "FUIS";
    private static final String FETCH_SUBSCRIPTIONS_STATE = "FSS";
    private static final String FETCH_MULTIREDDITS_STATE = "FMS";
    private static final String DRAWER_ON_ACCOUNT_SWITCH_STATE = "DOASS";
    private static final String MESSAGE_FULLNAME_STATE = "MFS";
    private static final String NEW_ACCOUNT_NAME_STATE = "NANS";
    private static final String APP_BAR_COLLAPSED_STATE = "ABCS";
    private static final String BOTTOM_APP_BAR_HIDDEN_STATE = "BABH";
    // Resume where I left off: the tab the user was on, as a MainPageTabsUtils user key rather than
    // an index. The tab list is rebuilt from the subscription and multireddit data on every launch
    // and its order is not stable, so an index can name a different subreddit next time.
    private static final String STATE_RESUME_TAB_KEY = "RTK";
    /** Whether the bottom app bar was scrolled away. See {@link #saveResumeState}. */
    private static final String STATE_RESUME_BOTTOM_BAR_HIDDEN = "RBBH";

    @SuppressWarnings("NullAway.Init")
    MultiRedditViewModel multiRedditViewModel;
    @SuppressWarnings("NullAway.Init")
    MultiRedditViewModel followedMultiRedditViewModel;
    @SuppressWarnings("NullAway.Init")
    SubscribedSubredditViewModel subscribedSubredditViewModel;
    @SuppressWarnings("NullAway.Init")
    AccountViewModel accountViewModel;
    @Inject
    @Named("oauth")
    Retrofit mOauthRetrofit;
    @Inject
    @Named("no_oauth")
    Retrofit mRetrofit;
    @Inject
    @Named("oauth_without_authenticator")
    Retrofit mOauthWithoutAuthenticatorRetrofit;
    @Inject
    RedditDataRoomDatabase mRedditDataRoomDatabase;
    @Inject
    RedditWebTokens mRedditWebTokens;
    @Inject
    @Named("default")
    SharedPreferences mSharedPreferences;
    @Inject
    @Named("sort_type")
    SharedPreferences mSortTypeSharedPreferences;
    @Inject
    @Named("post_history")
    SharedPreferences mPostHistorySharedPreferences;
    @Inject
    @Named("recently_visited")
    SharedPreferences mRecentlyVisitedSharedPreferences;
    @Inject
    @Named("post_layout")
    SharedPreferences mPostLayoutSharedPreferences;
    @Inject
    @Named("main_activity_tabs")
    SharedPreferences mMainActivityTabsSharedPreferences;
    @Inject
    @Named("nsfw_and_spoiler")
    SharedPreferences mNsfwAndSpoilerSharedPreferences;
    @Inject
    @Named("bottom_app_bar")
    SharedPreferences mBottomAppBarSharedPreference;
    @Inject
    @Named("current_account")
    SharedPreferences mCurrentAccountSharedPreferences;
    @Inject
    @Named("navigation_drawer")
    SharedPreferences mNavigationDrawerSharedPreferences;
    @Inject
    @Named("security")
    SharedPreferences mSecuritySharedPreferences;
    @Inject
    @Named("internal")
    SharedPreferences mInternalSharedPreferences;
    @Inject
    CustomThemeWrapper mCustomThemeWrapper;
    @Inject
    Executor mExecutor;
    private FragmentManager fragmentManager;
    @SuppressWarnings("NullAway.Init")
    private SectionsPagerAdapter sectionsPagerAdapter;
    // Non-null exactly while the main page shows tab names; null when the strip is hidden.
    @Nullable
    private TabLayoutMediator tabLayoutMediator;
    @SuppressWarnings("NullAway.Init")
    private NavigationDrawerRecyclerViewMergedAdapter adapter;
    private NavigationWrapper navigationWrapper;
    // Tracks the AppBar collapsed/expanded state so it can be persisted across rotation;
    // without this the AppBar resets to expanded on recreate, pushing the post feed down.
    private boolean mAppBarCollapsed = false;
    // Suppression window: set when restoring a rotation where the bottom bar was hidden.
    // While set, all "show" paths (ViewPager onPageSelected, content-scroll-up callbacks
    // triggered by the programmatic scroll restore) are blocked so the bar/FAB stay hidden
    // to match the pre-rotation state. Cleared shortly after the restore settles.
    private boolean mKeepBottomBarHiddenOnRestore = false;
    // Sticky record of whether the bottom app bar is hidden. Landscape uses a navigation
    // rail (no bottom app bar), so we can't read translationY there; this field carries the
    // portrait hidden-state across the landscape intermediate so a P→L→P round trip keeps it.
    private boolean mBottomBarHidden = false;
    @SuppressWarnings("NullAway.Init")
    private Runnable autoCompleteRunnable;
    @Nullable
    private Call<String> subredditAutocompleteCall;
    private boolean mFetchUserInfoSuccess = false;
    private boolean mFetchSubscriptionsSuccess = false;
    private boolean mFetchMultiredditsSuccess = false;
    private boolean mDrawerOnAccountSwitch = false;
    @Nullable
    private String mMessageFullname;
    @Nullable
    private String mNewAccountName;
    private final FeedResumeState resumeFeed = new FeedResumeState();
    @Nullable
    private String resumeTabKey;
    /**
     * The tab named by the last record that also carried a position, so a later capture with
     * nothing to say about the same tab can leave that record alone. See
     * {@link #saveResumeState}.
     */
    @Nullable
    private String lastCapturedTabKey;
    private boolean resumeTabApplied;
    private boolean hideFab;
    private boolean showBottomAppBar;
    private int mBackButtonAction;
    private boolean mLockBottomAppBar;
    private boolean mDisableSwipingBetweenTabs;
    /**
     * "Enable Tabs". Off, the pager holds a single page -- {@link MainPageTabsUtils#singlePage} --
     * and the "Show ..." toggles below are all false whatever was saved for them.
     */
    private boolean mTabsEnabled;
    private boolean mShowFavoriteMultiReddits;
    private boolean mShowMultiReddits;
    private boolean mShowFavoriteUsersMultiReddits;
    private boolean mShowUsersMultiReddits;
    private boolean mShowFavoriteSubscribedSubreddits;
    private boolean mShowSubscribedSubreddits;
    private int fabOption;
    private ActivityMainBinding binding;
    @Nullable
    private AlertDialog subredditOrUserDialog;

    @ExperimentalBadgeUtils
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        ((Infinity) getApplication()).getAppComponent().inject(this);

        setTheme(R.style.AppTheme_NoActionBarWithTransparentStatusBar);

        setHasDrawerLayout();

        super.onCreate(savedInstanceState);

        // The skip flag describes one launch, not every rebuild of it: Android hands the task's
        // original intent back each time this screen is recreated, so a restart's flag left in
        // place would go on suppressing the resume for the life of the task.
        Intent launchIntent = getIntent();
        if (savedInstanceState != null && launchIntent != null) {
            launchIntent.removeExtra(ResumeState.EXTRA_SKIP_RESUME);
        }

        // Before anything builds the pager: the tab to open on has to be known by the time the
        // adapter is created, and the screens that were above this one have to be launched before
        // the user sees this one settle.
        boolean replayingResumedStack = false;
        if (savedInstanceState == null && isPlainLaunch(getIntent())
                && !ResumeState.isSkipped(getIntent())) {
            // Before claiming, so the snapshot is still whole when it is read.
            replayingResumedStack = replayResumedStack();
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // The screens of the replay are on their way up, and this one is what the launcher started
        // -- so without this the feed draws first and the user reads it for about a quarter of a
        // second before the screen they actually left replaces it. Holding this frame back leaves
        // the launcher's splash where it is until a replayed screen has drawn one of its own.
        //
        // After setContentView, because the condition is installed on android.R.id.content and
        // resolving that installs the decor; by here it is installed anyway and the theme is
        // settled. Still well before anything can draw.
        if (replayingResumedStack) {
            ResumeState.holdLaunchFrame();
            splashScreen.setKeepOnScreenCondition(ResumeState::isHoldingLaunchFrame);
        }

        // Before the claim below, which reads the recorded offset back through the same field.
        trackAppBarOffsetForResume(binding.includedAppBar.appbarLayoutMainActivity);

        // After the binding exists, because restoring the app bar touches it, and before anything
        // builds the pager, because the tab to open on has to be known by then.
        claimResumeState();

        hideFab = mSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_FAB_IN_POST_FEED, false);
        showBottomAppBar = mSharedPreferences.getBoolean(SharedPreferencesUtils.BOTTOM_APP_BAR_KEY, false);

        navigationWrapper = new NavigationWrapper(findViewById(R.id.bottom_app_bar_bottom_app_bar), findViewById(R.id.linear_layout_bottom_app_bar),
                findViewById(R.id.option_1_bottom_app_bar), findViewById(R.id.option_2_bottom_app_bar),
                findViewById(R.id.option_3_bottom_app_bar), findViewById(R.id.option_4_bottom_app_bar),
                findViewById(R.id.fab_main_activity),
                findViewById(R.id.navigation_rail), customThemeWrapper, showBottomAppBar);

        // Track AppBar collapsed/expanded state so we can restore it across rotation.
        binding.includedAppBar.appbarLayoutMainActivity.addOnOffsetChangedListener(
                new AppBarStateChangeListener() {
                    @Override
                    public void onStateChanged(AppBarLayout appBarLayout, State state) {
                        if (state == State.COLLAPSED) {
                            mAppBarCollapsed = true;
                        } else if (state == State.EXPANDED) {
                            mAppBarCollapsed = false;
                        }
                    }
                });

        EventBus.getDefault().register(this);

        applyCustomTheme();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Window window = getWindow();

            if (isChangeStatusBarIconColor()) {
                addOnOffsetChangedListener(binding.includedAppBar.appbarLayoutMainActivity);
            }

            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                binding.drawerLayout.setStatusBarBackgroundColor(Color.TRANSPARENT);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    binding.drawerLayout.setFitsSystemWindows(false);
                    window.setDecorFitsSystemWindows(false);
                } else {
                    window.setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
                }

                ViewGroupCompat.installCompatInsetsDispatch(binding.getRoot());
                ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), new OnApplyWindowInsetsListener() {
                    @NonNull
                    @Override
                    public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                        Insets allInsets = Utils.getInsets(insets, false, isForcedImmersiveInterface());

                        binding.navigationViewMainActivity.setPadding(allInsets.left, 0, 0, 0);

                        if (navigationWrapper.navigationRailView == null) {
                            if (navigationWrapper.bottomAppBar.getVisibility() != View.VISIBLE) {
                                setMargins(navigationWrapper.floatingActionButton,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN,
                                        (int) Utils.convertDpToPixel(16, MainActivity.this) + allInsets.right,
                                        (int) Utils.convertDpToPixel(16, MainActivity.this) + allInsets.bottom);
                            } else {
                                setMargins(navigationWrapper.floatingActionButton,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN,
                                        allInsets.bottom);
                            }
                        } else {
                            if (navigationWrapper.navigationRailView.getVisibility() != View.VISIBLE) {
                                setMargins(navigationWrapper.floatingActionButton,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN,
                                        (int) Utils.convertDpToPixel(16, MainActivity.this) + allInsets.right,
                                        (int) Utils.convertDpToPixel(16, MainActivity.this) + allInsets.bottom);

                                binding.includedAppBar.viewPagerMainActivity.setPadding(allInsets.left, 0, allInsets.right, 0);
                            } else {
                                navigationWrapper.navigationRailView.setFitsSystemWindows(false);
                                navigationWrapper.navigationRailView.setPadding(0, 0, 0, allInsets.bottom);

                                setMargins(navigationWrapper.navigationRailView,
                                        allInsets.left,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN,
                                        BaseActivity.IGNORE_MARGIN
                                );

                                binding.includedAppBar.viewPagerMainActivity.setPadding(0, 0, allInsets.right, 0);
                            }
                        }

                        if (navigationWrapper.bottomAppBar != null) {
                            navigationWrapper.linearLayoutBottomAppBar.setPadding(
                                    navigationWrapper.linearLayoutBottomAppBar.getPaddingLeft(),
                                    navigationWrapper.linearLayoutBottomAppBar.getPaddingTop(),
                                    navigationWrapper.linearLayoutBottomAppBar.getPaddingRight(),
                                    allInsets.bottom
                            );
                        }

                        setMargins(binding.includedAppBar.toolbar,
                                allInsets.left,
                                allInsets.top,
                                allInsets.right,
                                BaseActivity.IGNORE_MARGIN);

                        setMargins(binding.includedAppBar.tabLayoutMainActivity,
                                allInsets.left,
                                BaseActivity.IGNORE_MARGIN,
                                allInsets.right,
                                BaseActivity.IGNORE_MARGIN);

                        binding.navDrawerRecyclerViewMainActivity.setPadding(0, 0, 0, allInsets.bottom);
                        return insets;
                    }
                });

                /*adjustToolbar(binding.includedAppBar.toolbar);

                int navBarHeight = getNavBarHeight();
                if (navBarHeight > 0) {
                    if (navigationWrapper.navigationRailView == null) {
                        CoordinatorLayout.LayoutParams params = (CoordinatorLayout.LayoutParams) navigationWrapper.floatingActionButton.getLayoutParams();
                        params.bottomMargin += navBarHeight;
                        navigationWrapper.floatingActionButton.setLayoutParams(params);
                    }
                    if (navigationWrapper.bottomAppBar != null) {
                        navigationWrapper.linearLayoutBottomAppBar.setPadding(navigationWrapper.linearLayoutBottomAppBar.getPaddingLeft(),
                                navigationWrapper.linearLayoutBottomAppBar.getPaddingTop(), navigationWrapper.linearLayoutBottomAppBar.getPaddingRight(), navBarHeight);
                    }
                    binding.navDrawerRecyclerViewMainActivity.setPadding(0, 0, 0, navBarHeight);
                }*/
            } else {
                /*ViewGroupCompat.installCompatInsetsDispatch(binding.getRoot());
                ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), new OnApplyWindowInsetsListener() {
                            @NonNull
                            @Override
                            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                                Insets inset = Utils.getInsets(insets, false);

                                setMargins(binding.drawerLayout, inset.left, inset.top, inset.right, inset.bottom);
                                return insets;
                            }
                });*/
                binding.drawerLayout.setStatusBarBackgroundColor(mCustomThemeWrapper.getColorPrimaryDark());
            }
        }

        setSupportActionBar(binding.includedAppBar.toolbar);
        setToolbarGoToTop(binding.includedAppBar.toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.includedAppBar.toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        toggle.getDrawerArrowDrawable().setColor(mCustomThemeWrapper.getToolbarPrimaryTextAndIconColor());
        binding.drawerLayout.addDrawerListener(toggle);
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerClosed(View drawerView) {
                if (adapter != null) {
                    adapter.closeAccountManagement(true);
                }
            }
        });
        SharedPreferencesLiveDataKt.stringLiveData(mSharedPreferences, SharedPreferencesUtils.NAVIGATION_DRAWER_SWIPE_AREA, "0").observe(this, swipeArea -> {
            binding.drawerLayout.setSwipeEdgeSize(Integer.parseInt(swipeArea));
        });

        toggle.syncState();

        mViewPager2 = binding.includedAppBar.viewPagerMainActivity;

        // MainActivity is the only activity that survives a trip to Settings, so this has to
        // track the preference rather than being read once.
        SharedPreferencesLiveDataKt.stringLiveData(mSharedPreferences, SharedPreferencesUtils.MAIN_PAGE_BACK_BUTTON_ACTION, "0")
                .observe(this, action -> mBackButtonAction = Integer.parseInt(action));
        mLockBottomAppBar = mSharedPreferences.getBoolean(SharedPreferencesUtils.LOCK_BOTTOM_APP_BAR, false);
        mDisableSwipingBetweenTabs = mSharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false);

        fragmentManager = getSupportFragmentManager();

        if (savedInstanceState != null) {
            mFetchUserInfoSuccess = savedInstanceState.getBoolean(FETCH_USER_INFO_STATE);
            mFetchSubscriptionsSuccess = savedInstanceState.getBoolean(FETCH_SUBSCRIPTIONS_STATE);
            mFetchMultiredditsSuccess = savedInstanceState.getBoolean(FETCH_MULTIREDDITS_STATE);
            mDrawerOnAccountSwitch = savedInstanceState.getBoolean(DRAWER_ON_ACCOUNT_SWITCH_STATE);
            mMessageFullname = savedInstanceState.getString(MESSAGE_FULLNAME_STATE);
            mNewAccountName = savedInstanceState.getString(NEW_ACCOUNT_NAME_STATE);
            mAppBarCollapsed = savedInstanceState.getBoolean(APP_BAR_COLLAPSED_STATE, false);
            mBottomBarHidden = savedInstanceState.getBoolean(BOTTOM_APP_BAR_HIDDEN_STATE, false);
            if (mAppBarCollapsed) {
                // Restore the collapsed AppBar without animation so the post feed isn't pushed
                // down by the re-expanded toolbar on rotation.
                binding.includedAppBar.appbarLayoutMainActivity.setExpanded(false, false);
            }
            if (mBottomBarHidden) {
                // The bottom app bar and its FAB auto-hide on scroll but reset to shown on
                // recreate. Open a suppression window so the ViewPager's onPageSelected and
                // the scroll-restore's contentScrollUp don't re-show them, and re-hide once
                // the views are laid out. In landscape (navigation rail) bottomAppBar is null
                // and there's nothing to hide, but the flag/state still carry to portrait.
                reHideBottomBarAfterLayout();
            }
        } else {
            mMessageFullname = getIntent().getStringExtra(EXTRA_MESSAGE_FULLNAME);
            mNewAccountName = getIntent().getStringExtra(EXTRA_NEW_ACCOUNT_NAME);
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isOpen()) {
                    binding.drawerLayout.close();
                } else {
                    if (mBackButtonAction == SharedPreferencesUtils.MAIN_PAGE_BACK_BUTTON_ACTION_CONFIRM_EXIT) {
                        new MaterialAlertDialogBuilder(MainActivity.this, R.style.MaterialAlertDialogTheme)
                                .setTitle(R.string.exit_app)
                                .setPositiveButton(R.string.yes, (dialogInterface, i)
                                        -> finish())
                                .setNegativeButton(R.string.no, null)
                                .show();
                    } else if (mBackButtonAction == SharedPreferencesUtils.MAIN_PAGE_BACK_BUTTON_ACTION_OPEN_NAVIGATION_DRAWER) {
                        binding.drawerLayout.open();
                    } else {
                        setEnabled(false);
                        triggerBackPress();
                        setEnabled(true);
                    }
                }
            }
        });

        SharedPreferencesLiveDataKt.booleanLiveData(mSharedPreferences, SharedPreferencesUtils.LOCK_TOOLBAR, false).observe(this, lock -> {
            AppBarLayout.LayoutParams p = (AppBarLayout.LayoutParams) binding.includedAppBar.collapsingToolbarLayoutMainActivity.getLayoutParams();
            p.setScrollFlags(lock ? SCROLL_FLAG_NO_SCROLL : SCROLL_FLAG_SCROLL | SCROLL_FLAG_ENTER_ALWAYS);
            binding.includedAppBar.collapsingToolbarLayoutMainActivity.setLayoutParams(p);
        });

        initializeNotificationAndBindView();

        //test();
    }

    private void test() {
        mExecutor.execute(() -> {
            NotificationManagerCompat notificationManager = NotificationUtils.getNotificationManager(this);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationManager.areNotificationsEnabled()) {
                return;
            }

            try {
                List<Account> accounts = mRedditDataRoomDatabase.accountDao().getAllAccounts();
                int color = mCustomThemeWrapper.getColorPrimaryLightTheme();
                long lastNotificationTime = mSharedPreferences.getLong(SharedPreferencesUtils.PULL_NOTIFICATION_TIME, -1L);
                for (int accountIndex = 0; accountIndex < accounts.size(); accountIndex++) {
                    Account account = accounts.get(accountIndex);

                    String accountName = account.getAccountName();

                    if (account.isMod()) {
                        List<Conversation> conversations = fetchModMailConversations(account, 1);
                        if (conversations == null) {
                            return;
                        }

                        if (!conversations.isEmpty()) {
                            ModMailNotificationSenderKt.sendModMailNotifications(
                                    this, conversations, accountName, notificationManager,
                                    color, accountIndex, 0
                            );
                        }
                    }
                }

                long currentTime = Calendar.getInstance().getTimeInMillis();
                mSharedPreferences.edit().putLong(SharedPreferencesUtils.PULL_NOTIFICATION_TIME, currentTime).apply();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    @Nullable
    private List<Conversation> fetchModMailConversations(Account account, int retryCount) throws IOException {
        if (retryCount < 0) {
            return null;
        }

        APIResult<List<Conversation>> result = UnreadModMailFetcherKt.fetchUnreadModMailForNotification(
                mOauthWithoutAuthenticatorRetrofit, account.getAccessToken()
        );
        if (result instanceof APIResult.Success) {
            return ((APIResult.Success<List<Conversation>>) result).getData();
        }

        return null;
    }

    @Override
    public SharedPreferences getDefaultSharedPreferences() {
        return mSharedPreferences;
    }

    @Override
    public SharedPreferences getCurrentAccountSharedPreferences() {
        return mCurrentAccountSharedPreferences;
    }

    @Override
    public CustomThemeWrapper getCustomThemeWrapper() {
        return mCustomThemeWrapper;
    }

    public boolean isDisableSwipingBetweenTabs() {
        return mDisableSwipingBetweenTabs;
    }

    @Override
    protected void applyCustomTheme() {
        int backgroundColor = mCustomThemeWrapper.getBackgroundColor();
        binding.drawerLayout.setBackgroundColor(backgroundColor);
        navigationWrapper.applyCustomTheme(mCustomThemeWrapper.getBottomAppBarIconColor(), mCustomThemeWrapper.getBottomAppBarBackgroundColor());
        binding.navigationViewMainActivity.setBackgroundColor(backgroundColor);
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(binding.includedAppBar.appbarLayoutMainActivity, binding.includedAppBar.collapsingToolbarLayoutMainActivity, binding.includedAppBar.toolbar);
        applyTabLayoutTheme(binding.includedAppBar.tabLayoutMainActivity);
        applyFABTheme(navigationWrapper.floatingActionButton);
    }

    @ExperimentalBadgeUtils
    private void initializeNotificationAndBindView() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityResultLauncher<String> requestNotificationPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), result -> mInternalSharedPreferences.edit().putBoolean(SharedPreferencesUtils.HAS_REQUESTED_NOTIFICATION_PERMISSION, true).apply());

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                if (!mInternalSharedPreferences.getBoolean(SharedPreferencesUtils.HAS_REQUESTED_NOTIFICATION_PERMISSION, false)) {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            }
        }

        boolean enableNotification = mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_NOTIFICATION_KEY, true);
        long notificationInterval = SharedPreferencesUtils.getLong(mSharedPreferences, SharedPreferencesUtils.NOTIFICATION_INTERVAL_KEY, "1");
        TimeUnit timeUnit = (notificationInterval == 15 || notificationInterval == 30) ? TimeUnit.MINUTES : TimeUnit.HOURS;

        WorkManager workManager = WorkManager.getInstance(this);

        if (mNewAccountName != null) {
            if (accountName.equals(Account.ANONYMOUS_ACCOUNT) || !accountName.equals(mNewAccountName)) {
                AccountManagement.switchAccount(mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                        mExecutor, mHandler, mNewAccountName, newAccount -> {
                            EventBus.getDefault().post(new SwitchAccountEvent(getClass().getName()));
                            Toast.makeText(this, R.string.account_switched, Toast.LENGTH_SHORT).show();

                            mNewAccountName = null;
                            if (newAccount != null) {
                                accessToken = newAccount.getAccessToken();
                                accountName = newAccount.getAccountName();
                            }

                            // Force a fresh sync of the newly selected account's subreddits and multireddits.
                            mFetchSubscriptionsSuccess = false;
                            mFetchMultiredditsSuccess = false;

                            setNotification(workManager, notificationInterval, timeUnit, enableNotification);

                            bindView();
                        });
            } else {
                setNotification(workManager, notificationInterval, timeUnit, enableNotification);

                bindView();
            }
        } else {
            setNotification(workManager, notificationInterval, timeUnit, enableNotification);

            bindView();
        }
    }

    private void setNotification(WorkManager workManager, long notificationInterval, TimeUnit timeUnit, boolean enableNotification) {
        if (enableNotification) {
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build();

            PeriodicWorkRequest pullNotificationRequest =
                    new PeriodicWorkRequest.Builder(PullNotificationWorker.class,
                            notificationInterval, timeUnit)
                            .setConstraints(constraints)
                            .build();

            workManager.enqueueUniquePeriodicWork(PullNotificationWorker.UNIQUE_WORKER_NAME,
                    ExistingPeriodicWorkPolicy.KEEP, pullNotificationRequest);
        } else {
            workManager.cancelUniqueWork(PullNotificationWorker.UNIQUE_WORKER_NAME);
        }
    }

    private void bottomAppBarOptionAction(int option) {
        switch (option) {
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS: {
                Intent intent = new Intent(this, SubscribedThingListingActivity.class);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS: {
                Intent intent = new Intent(this, SubscribedThingListingActivity.class);
                intent.putExtra(SubscribedThingListingActivity.EXTRA_SHOW_MULTIREDDITS, true);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX: {
                Intent intent = new Intent(this, InboxActivity.class);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE: {
                Intent intent = new Intent(this, ViewUserDetailActivity.class);
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, accountName);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS: {
                PostTypeBottomSheetFragment postTypeBottomSheetFragment = new PostTypeBottomSheetFragment();
                postTypeBottomSheetFragment.show(getSupportFragmentManager(), postTypeBottomSheetFragment.getTag());
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH: {
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.refresh();
                }
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE: {
                changeSortType();
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT: {
                PostLayoutBottomSheetFragment postLayoutBottomSheetFragment = new PostLayoutBottomSheetFragment();
                postLayoutBottomSheetFragment.show(getSupportFragmentManager(), postLayoutBottomSheetFragment.getTag());
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH: {
                Intent intent = new Intent(this, SearchActivity.class);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT:
                goToSubreddit();
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER:
                goToUser();
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS:
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.hideReadPosts();
                }
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS:
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.filterPosts();
                }
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED: {
                Intent intent = new Intent(this, AccountPostsActivity.class);
                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_UPVOTED);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED: {
                Intent intent = new Intent(this, AccountPostsActivity.class);
                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_DOWNVOTED);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN: {
                Intent intent = new Intent(this, AccountPostsActivity.class);
                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_HIDDEN);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED: {
                Intent intent = new Intent(MainActivity.this, AccountSavedThingActivity.class);
                startActivity(intent);
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT: {
                boolean newValue = !mSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, false);
                mSharedPreferences.edit().putBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, newValue).apply();
                EventBus.getDefault().post(new ShowThumbnailOnTheLeftInCompactLayoutEvent(newValue));
                break;
            }
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP:
            default: {
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.goBackToTop();
                }
                break;
            }
        }
    }

    private int getBottomAppBarOptionDrawableResource(int option) {
        switch (option) {
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS:
                return R.drawable.ic_subscriptions_bottom_app_bar_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS:
                return R.drawable.ic_multi_reddit_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX:
                return R.drawable.ic_inbox_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE:
                return R.drawable.ic_account_circle_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS:
                return R.drawable.ic_add_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH:
                return R.drawable.ic_refresh_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE:
                return R.drawable.ic_sort_toolbar_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT:
                return R.drawable.ic_post_layout_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH:
                return R.drawable.ic_search_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT:
                return R.drawable.ic_subreddit_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER:
                return R.drawable.ic_user_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS:
                return R.drawable.ic_hide_read_posts_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS:
                return R.drawable.ic_filter_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED:
                return R.drawable.ic_arrow_upward_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED:
                return R.drawable.ic_arrow_downward_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN:
                return R.drawable.ic_lock_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED:
                return R.drawable.ic_bookmarks_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT:
                return R.drawable.ic_thumbnail_left_day_night_24dp;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP:
            default:
                return R.drawable.ic_keyboard_double_arrow_up_day_night_24dp;
        }
    }

    @ExperimentalBadgeUtils
    private void bindView() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        bindBottomAppBar();
        bindNavigationDrawerAndTabs();
    }

    // Builds the bottom app bar options and FAB. Split out of bindView() so it can be re-run
    // live (e.g. from the Customize Bottom App Bar settings) without rebuilding the whole screen.
    @ExperimentalBadgeUtils
    private void bindBottomAppBar() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        if (showBottomAppBar) {
            int optionCount = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_COUNT, 4);
            int option1 = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_1, SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS);
            int option2 = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_2, SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS);

            if (optionCount == 2) {
                navigationWrapper.bindOptionDrawableResource(getBottomAppBarOptionDrawableResource(option1), getBottomAppBarOptionDrawableResource(option2));
                navigationWrapper.bindOptions(option1, option2);

                if (navigationWrapper.navigationRailView == null) {
                    navigationWrapper.option2BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option1);
                    });

                    navigationWrapper.option4BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option2);
                    });

                    setProfileLongClickListener(navigationWrapper.option2BottomAppBar, option1);
                    setProfileLongClickListener(navigationWrapper.option4BottomAppBar, option2);

                    setBottomAppBarContentDescription(navigationWrapper.option2BottomAppBar, option1);
                    setBottomAppBarContentDescription(navigationWrapper.option4BottomAppBar, option2);
                } else {
                    navigationWrapper.navigationRailView.setOnItemSelectedListener(item -> {
                        int itemId = item.getItemId();
                        if (itemId == R.id.navigation_rail_option_1) {
                            bottomAppBarOptionAction(option1);
                            return true;
                        } else if (itemId == R.id.navigation_rail_option_2) {
                            bottomAppBarOptionAction(option2);
                            return true;
                        }
                        return false;
                    });
                }
            } else {
                int option3 = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_3, accountName.equals(Account.ANONYMOUS_ACCOUNT) ? SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH : SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX);
                int option4 = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_4, accountName.equals(Account.ANONYMOUS_ACCOUNT) ? SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE : SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE);

                navigationWrapper.bindOptionDrawableResource(getBottomAppBarOptionDrawableResource(option1),
                        getBottomAppBarOptionDrawableResource(option2), getBottomAppBarOptionDrawableResource(option3),
                        getBottomAppBarOptionDrawableResource(option4));
                navigationWrapper.bindOptions(option1, option2, option3, option4);

                if (navigationWrapper.navigationRailView == null) {
                    navigationWrapper.option1BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option1);
                    });

                    navigationWrapper.option2BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option2);
                    });

                    navigationWrapper.option3BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option3);
                    });

                    navigationWrapper.option4BottomAppBar.setOnClickListener(view -> {
                        bottomAppBarOptionAction(option4);
                    });

                    setProfileLongClickListener(navigationWrapper.option1BottomAppBar, option1);
                    setProfileLongClickListener(navigationWrapper.option2BottomAppBar, option2);
                    setProfileLongClickListener(navigationWrapper.option3BottomAppBar, option3);
                    setProfileLongClickListener(navigationWrapper.option4BottomAppBar, option4);

                    setBottomAppBarContentDescription(navigationWrapper.option1BottomAppBar, option1);
                    setBottomAppBarContentDescription(navigationWrapper.option2BottomAppBar, option2);
                    setBottomAppBarContentDescription(navigationWrapper.option3BottomAppBar, option3);
                    setBottomAppBarContentDescription(navigationWrapper.option4BottomAppBar, option4);
                } else {
                    navigationWrapper.navigationRailView.setOnItemSelectedListener(item -> {
                        int itemId = item.getItemId();
                        if (itemId == R.id.navigation_rail_option_1) {
                            bottomAppBarOptionAction(option1);
                            return true;
                        } else if (itemId == R.id.navigation_rail_option_2) {
                            bottomAppBarOptionAction(option2);
                            return true;
                        } else if (itemId == R.id.navigation_rail_option_3) {
                            bottomAppBarOptionAction(option3);
                            return true;
                        } else if (itemId == R.id.navigation_rail_option_4) {
                            bottomAppBarOptionAction(option4);
                            return true;
                        }
                        return false;
                    });
                }
            }
        } else {
            CoordinatorLayout.LayoutParams lp = (CoordinatorLayout.LayoutParams) navigationWrapper.floatingActionButton.getLayoutParams();
            lp.setAnchorId(View.NO_ID);
            lp.gravity = Gravity.END | Gravity.BOTTOM;
            navigationWrapper.floatingActionButton.setLayoutParams(lp);
        }

        fabOption = mBottomAppBarSharedPreference.getInt(SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB,
                SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS);
        switch (fabOption) {
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_REFRESH:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_refresh_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_refresh));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_sort_toolbar_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_change_sort_type));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_post_layout_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_change_post_layout));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SEARCH:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_search_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_search));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_subreddit_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_go_to_subreddit));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_USER:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_user_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_go_to_user));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS:
                if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_filter_day_night_24dp);
                    fabOption = SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS;
                    navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_filter_posts));
                } else {
                    navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_hide_read_posts_day_night_24dp);
                    navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_hide_read_posts));
                }
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_filter_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_filter_posts));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_TOP:
                navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_keyboard_double_arrow_up_day_night_24dp);
                navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_go_to_top));
                break;
            default:
                if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_filter_day_night_24dp);
                    fabOption = SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS;
                    navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_filter_posts));
                } else {
                    navigationWrapper.floatingActionButton.setImageResource(R.drawable.ic_add_day_night_24dp);
                    navigationWrapper.floatingActionButton.setContentDescription(getString(R.string.content_description_submit_post));
                }
                break;
        }
        navigationWrapper.floatingActionButton.setOnClickListener(view -> {
            switch (fabOption) {
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_REFRESH: {
                    if (sectionsPagerAdapter != null) {
                        sectionsPagerAdapter.refresh();
                    }
                    break;
                }
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE: {
                    changeSortType();
                    break;
                }
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT: {
                    PostLayoutBottomSheetFragment postLayoutBottomSheetFragment = new PostLayoutBottomSheetFragment();
                    postLayoutBottomSheetFragment.show(getSupportFragmentManager(), postLayoutBottomSheetFragment.getTag());
                    break;
                }
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SEARCH: {
                    Intent intent = new Intent(this, SearchActivity.class);
                    startActivity(intent);
                    break;
                }
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT:
                    goToSubreddit();
                    break;
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_USER:
                    goToUser();
                    break;
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS:
                    if (sectionsPagerAdapter != null) {
                        sectionsPagerAdapter.hideReadPosts();
                    }
                    break;
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS:
                    if (sectionsPagerAdapter != null) {
                        sectionsPagerAdapter.filterPosts();
                    }
                    break;
                case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_TOP:
                    if (sectionsPagerAdapter != null) {
                        sectionsPagerAdapter.goBackToTop();
                    }
                    break;
                default:
                    PostTypeBottomSheetFragment postTypeBottomSheetFragment = new PostTypeBottomSheetFragment();
                    postTypeBottomSheetFragment.show(getSupportFragmentManager(), postTypeBottomSheetFragment.getTag());
                    break;
            }
        });
        navigationWrapper.floatingActionButton.setOnLongClickListener(view -> {
            FABMoreOptionsBottomSheetFragment fabMoreOptionsBottomSheetFragment= new FABMoreOptionsBottomSheetFragment();
            Bundle bundle = new Bundle();
            bundle.putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, accountName.equals(Account.ANONYMOUS_ACCOUNT));
            fabMoreOptionsBottomSheetFragment.setArguments(bundle);
            fabMoreOptionsBottomSheetFragment.show(getSupportFragmentManager(), fabMoreOptionsBottomSheetFragment.getTag());
            return true;
        });
        navigationWrapper.floatingActionButton.setVisibility(hideFab ? View.GONE : View.VISIBLE);

        // Rebinding the options moves which icon the inbox badge belongs to, so re-apply it.
        navigationWrapper.setInboxCount(this, InboxCount.get(mCurrentAccountSharedPreferences));
    }

    @ExperimentalBadgeUtils
    private void bindNavigationDrawerAndTabs() {
        adapter = new NavigationDrawerRecyclerViewMergedAdapter(this, mSharedPreferences,
                mNsfwAndSpoilerSharedPreferences, mNavigationDrawerSharedPreferences, mSecuritySharedPreferences,
                mCustomThemeWrapper, accountName,
                RecordRecentlyVisited.isEnabled(accountName, mRecentlyVisitedSharedPreferences),
                new NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener() {
                    @Override
                    public void onMenuClick(int stringId) {
                        Intent intent = null;
                        if (stringId == R.string.profile) {
                            intent = new Intent(MainActivity.this, ViewUserDetailActivity.class);
                            intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, accountName);
                        } else if (stringId == R.string.subscriptions) {
                            intent = new Intent(MainActivity.this, SubscribedThingListingActivity.class);
                        } else if (stringId == R.string.multi_reddit) {
                            intent = new Intent(MainActivity.this, SubscribedThingListingActivity.class);
                            intent.putExtra(SubscribedThingListingActivity.EXTRA_SHOW_MULTIREDDITS, true);
                        } else if (stringId == R.string.history) {
                            intent = new Intent(MainActivity.this, HistoryActivity.class);
                        } else if (stringId == R.string.recently_visited) {
                            intent = new Intent(MainActivity.this, RecentlyVisitedActivity.class);
                        } else if (stringId == R.string.upvoted) {
                            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                                intent = new Intent(MainActivity.this, HistoryActivity.class);
                                intent.putExtra(HistoryActivity.EXTRA_READ_POST_TYPE, ReadPostType.ANONYMOUS_UPVOTED_POSTS);
                            } else {
                                intent = new Intent(MainActivity.this, AccountPostsActivity.class);
                                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_UPVOTED);
                            }
                        } else if (stringId == R.string.downvoted) {
                            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                                intent = new Intent(MainActivity.this, HistoryActivity.class);
                                intent.putExtra(HistoryActivity.EXTRA_READ_POST_TYPE, ReadPostType.ANONYMOUS_DOWNVOTED_POSTS);
                            } else {
                                intent = new Intent(MainActivity.this, AccountPostsActivity.class);
                                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_DOWNVOTED);
                            }
                        } else if (stringId == R.string.hidden) {
                            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                                intent = new Intent(MainActivity.this, HistoryActivity.class);
                                intent.putExtra(HistoryActivity.EXTRA_READ_POST_TYPE, ReadPostType.ANONYMOUS_HIDDEN_POSTS);
                            } else {
                                intent = new Intent(MainActivity.this, AccountPostsActivity.class);
                                intent.putExtra(AccountPostsActivity.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_HIDDEN);
                            }
                        } else if (stringId == R.string.account_saved_thing_activity_label) {
                            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                                intent = new Intent(MainActivity.this, HistoryActivity.class);
                                intent.putExtra(HistoryActivity.EXTRA_READ_POST_TYPE, ReadPostType.ANONYMOUS_SAVED_POSTS);
                            } else {
                                intent = new Intent(MainActivity.this, AccountSavedThingActivity.class);
                            }
                        } else if (stringId == R.string.reminders) {
                            intent = new Intent(MainActivity.this, ReminderListingActivity.class);
                        } else if (stringId == R.string.mod_mail) {
                            intent = new Intent(MainActivity.this, ModMailActivity.class);
                        } else if (stringId == R.string.light_theme) {
                            mSharedPreferences.edit().putString(SharedPreferencesUtils.THEME_KEY, SharedPreferencesUtils.THEME_LIGHT).apply();
                            AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_NO);
                            mCustomThemeWrapper.setThemeType(CustomThemeSharedPreferencesUtils.LIGHT);
                        } else if (stringId == R.string.dark_theme) {
                            mSharedPreferences.edit().putString(SharedPreferencesUtils.THEME_KEY, SharedPreferencesUtils.THEME_DARK).apply();
                            AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_YES);
                            if (mSharedPreferences.getBoolean(SharedPreferencesUtils.AMOLED_DARK_KEY, false)) {
                                mCustomThemeWrapper.setThemeType(CustomThemeSharedPreferencesUtils.AMOLED);
                            } else {
                                mCustomThemeWrapper.setThemeType(CustomThemeSharedPreferencesUtils.DARK);
                            }
                        } else if (stringId == R.string.enable_nsfw) {
                            String nsfwKey = AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE);
                            mNsfwAndSpoilerSharedPreferences.edit().putBoolean(nsfwKey, true).apply();
                            EventBus.getDefault().post(new ChangeNSFWEvent(true));
                        } else if (stringId == R.string.disable_nsfw) {
                            String nsfwKey = AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE);
                            mNsfwAndSpoilerSharedPreferences.edit().putBoolean(nsfwKey, false).apply();
                            EventBus.getDefault().post(new ChangeNSFWEvent(false));
                        } else if (stringId == R.string.settings_show_thumbnail_on_the_left_in_compact_layout) {
                            boolean newValue = !mSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, false);
                            mSharedPreferences.edit().putBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, newValue).apply();
                            EventBus.getDefault().post(new ShowThumbnailOnTheLeftInCompactLayoutEvent(newValue));
                        } else if (stringId == R.string.enable_resume_where_i_left_off) {
                            // The drawer row sends this one string id whichever way it is about to
                            // flip; the stored value is what decides. Everything that cares about
                            // the setting -- the feeds, and the drawer row's own label -- observes
                            // it, so writing it is the whole of the toggle.
                            boolean newValue = !mSharedPreferences.getBoolean(SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false);
                            mSharedPreferences.edit().putBoolean(SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, newValue).apply();
                            if (!newValue) {
                                // Turning it off forgets the recorded stack and the posts it points
                                // at, exactly as the Settings switch does -- otherwise the two ways
                                // of turning the same setting off would leave different amounts of
                                // it behind. Off the main thread because it reads and unlinks the
                                // snapshot file, and on the application context because this
                                // activity may be gone before it finishes.
                                Context appContext = getApplicationContext();
                                mExecutor.execute(() -> ResumeState.clear(appContext));
                            }
                        } else if (stringId == R.string.settings) {
                            intent = new Intent(MainActivity.this, SettingsActivity.class);
                        } else if (stringId == R.string.add_account) {
                            // Explicitly get default SharedPreferences with MODE_PRIVATE as requested
                            SharedPreferences defaultPrefs = getSharedPreferences(SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE, Context.MODE_PRIVATE);
                            boolean overridesEnabled = defaultPrefs.getBoolean(SharedPreferencesUtils.ENABLE_API_KEY_OVERRIDES_PREF_KEY, false);
                            String currentClientId = defaultPrefs.getString(SharedPreferencesUtils.CLIENT_ID_PREF_KEY, getString(R.string.default_client_id));
                            // Only block login when overrides are on but no custom Client ID has been set.
                            // With overrides off, the valid built-in default Client ID is used.
                            if (overridesEnabled && getString(R.string.default_client_id).equals(currentClientId)) {
                                new MaterialAlertDialogBuilder(MainActivity.this, R.style.MaterialAlertDialogTheme)
                                        .setMessage(R.string.set_client_id_dialog_message)
                                        .setPositiveButton(R.string.ok, null)
                                        .show();
                            } else {
                                intent = new Intent(MainActivity.this, LoginActivity.class);
                            }
                        } else if (stringId == R.string.anonymous_account) {
                            AccountManagement.switchToAnonymousMode(MainActivity.this, mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                                    mExecutor, mHandler, false, () -> {
                                        Intent anonymousIntent = new Intent(MainActivity.this, MainActivity.class);
                                        startActivity(anonymousIntent);
                                        finish();
                                    });
                        } else if (stringId == R.string.web_login) {
                            intent = RedditWebSignInActivity.intent(MainActivity.this, accountName);
                        } else if (stringId == R.string.web_log_out) {
                            WebLogin.logOut(MainActivity.this, mRedditWebTokens, accountName);
                        } else if (stringId == R.string.log_out) {
                            AccountManagement.switchToAnonymousMode(MainActivity.this, mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                                    mExecutor, mHandler, true,
                                    () -> {
                                        Intent logOutIntent = new Intent(MainActivity.this, MainActivity.class);
                                        startActivity(logOutIntent);
                                        finish();
                                    });
                        }
                        if (intent != null) {
                            startActivity(intent);
                        }
                        binding.drawerLayout.closeDrawers();
                    }

                    @Override
                    public void onSubscribedSubredditClick(String subredditName) {
                        Intent intent = new Intent(MainActivity.this, ViewSubredditDetailActivity.class);
                        intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subredditName);
                        startActivity(intent);
                    }

                    @Override
                    public void onAccountClick(@NonNull String accountName) {
                        AccountManagement.switchAccount(mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                                mExecutor, mHandler, accountName, newAccount -> {
                            Intent intent = new Intent(MainActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish();
                        });
                    }

            @Override
            public void onAccountLongClick(@NonNull String accountName) {
                new MaterialAlertDialogBuilder(MainActivity.this, R.style.MaterialAlertDialogTheme)
                        .setTitle(R.string.log_out)
                        .setMessage(accountName)
                        .setPositiveButton(R.string.yes,
                                (dialogInterface, i) -> AccountManagement.removeAccount(MainActivity.this, mRedditDataRoomDatabase, mExecutor, accountName))
                        .setNegativeButton(R.string.no, null)
                        .show();
            }

            @Override
            public void onMenuLongClick(int stringId) {
                if (stringId == R.string.add_account) {
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    startActivity(intent);
                    binding.drawerLayout.closeDrawers();
                }
            }
        });
        InboxCount.liveData(mCurrentAccountSharedPreferences).observe(this, this::setInboxCount);
        // Web login turns into Web log out once the account has one, and back when it goes.
        SharedPreferencesLiveDataKt.booleanLiveData(WebLogin.preferences(this), WebLogin.key(accountName), false)
                .observe(this, adapter::setWebLoggedIn);
        // MainActivity outlives a trip through Settings, so the drawer row has to follow the
        // setting live rather than waiting for a restart.
        SharedPreferencesLiveDataKt.booleanLiveData(mRecentlyVisitedSharedPreferences,
                        AccountScope.key(accountName, SharedPreferencesUtils.RECENTLY_VISITED_ENABLED_BASE), false)
                .observe(this, enabled -> adapter.setShowRecentlyVisited(enabled));
        SharedPreferencesLiveDataKt.booleanLiveData(mSharedPreferences,
                        SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false)
                .observe(this, enabled -> adapter.setResumeWhereILeftOff(enabled));
        binding.navDrawerRecyclerViewMainActivity.setLayoutManager(new LinearLayoutManagerBugFixed(this));
        binding.navDrawerRecyclerViewMainActivity.setAdapter(adapter.getConcatAdapter());

        // Read before the "Show ..." toggles, which it overrides.
        mTabsEnabled = mMainActivityTabsSharedPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.MAIN_PAGE_SHOW_TAB_NAMES), true);
        mShowFavoriteMultiReddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_FAVORITE_MULTIREDDITS);
        mShowMultiReddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_MULTIREDDITS);
        mShowFavoriteUsersMultiReddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_FAVORITE_USERS_MULTIREDDITS);
        mShowUsersMultiReddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_USERS_MULTIREDDITS);
        mShowFavoriteSubscribedSubreddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_FAVORITE_SUBSCRIBED_SUBREDDITS);
        mShowSubscribedSubreddits = showsTabGroup(SharedPreferencesUtils.MAIN_PAGE_SHOW_SUBSCRIBED_SUBREDDITS);
        sectionsPagerAdapter = new SectionsPagerAdapter(this,
                MainPageTabsUtils.load(mMainActivityTabsSharedPreferences, accountName));
        binding.includedAppBar.viewPagerMainActivity.setAdapter(sectionsPagerAdapter);
        applyResumeTab();
        binding.includedAppBar.viewPagerMainActivity.setUserInputEnabled(!mDisableSwipingBetweenTabs);
        if (mTabsEnabled) {
            // Always scrollable so tabs render at their natural width and never wrap.
            binding.includedAppBar.tabLayoutMainActivity.setTabMode(TabLayout.MODE_SCROLLABLE);
            // autoRefresh off. The mediator's answer to a data set change is to drop every tab and
            // build the strip again, which is what threw the scroll position away; the adapter
            // edits the strip in place instead. See SectionsPagerAdapter#syncTabStrip.
            tabLayoutMediator = new TabLayoutMediator(binding.includedAppBar.tabLayoutMainActivity,
                    binding.includedAppBar.viewPagerMainActivity, /* autoRefresh= */ false,
                    (tab, position) -> {
                        if (sectionsPagerAdapter != null) {
                            // The key is what syncTabStrip diffs against, so each tab carries its own.
                            String tabKey = sectionsPagerAdapter.userKeyAtPosition(position);
                            tab.setTag(tabKey == null ? "" : tabKey);
                            Utils.setTitleWithCustomFontToTab(typeface, tab,
                                    sectionsPagerAdapter.getPageTitle(position));
                        }
                    });
            tabLayoutMediator.attach();
            // attach() ends by scrolling the strip to the current tab, but it does that before the
            // tab views it has just made have been laid out, so every width it measures is zero and
            // it settles at the start of the strip. Resuming onto a tab far along the strip would
            // come back with the first tabs showing and the indicator off screen.
            anchorTabStripToSelectedTab();

            // Add double-tap to scroll to top functionality for all tabs
            binding.includedAppBar.tabLayoutMainActivity.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
                private long lastTabClickTime = 0;
                private int lastClickedTabPosition = -1;
                private static final long DOUBLE_TAP_TIME_DELTA = 300; // milliseconds

                @Override
                public void onTabSelected(TabLayout.Tab tab) {
                    handleTabClick(tab);
                }

                @Override
                public void onTabUnselected(TabLayout.Tab tab) {}

                @Override
                public void onTabReselected(TabLayout.Tab tab) {
                    handleTabClick(tab);
                }

                private void handleTabClick(TabLayout.Tab tab) {
                    int position = tab.getPosition();
                    long currentTime = System.currentTimeMillis();

                    if (position == lastClickedTabPosition &&
                        currentTime - lastTabClickTime < DOUBLE_TAP_TIME_DELTA) {
                        // Double tap detected on same tab
                        scrollTabToTop(position);
                        lastTabClickTime = 0; // Reset to prevent triple-tap
                        lastClickedTabPosition = -1;
                    } else {
                        lastTabClickTime = currentTime;
                        lastClickedTabPosition = position;
                    }
                }
            });
        } else {
            binding.includedAppBar.tabLayoutMainActivity.setVisibility(View.GONE);
        }

        binding.includedAppBar.viewPagerMainActivity.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                // While restoring a rotation where the bar was hidden, don't re-show it.
                if (!mKeepBottomBarHiddenOnRestore) {
                    if (showBottomAppBar) {
                        navigationWrapper.showNavigation();
                    }
                    if (!hideFab) {
                        navigationWrapper.showFab();
                    }
                }
                sectionsPagerAdapter.displaySortTypeInToolbar();
                // The tab is half of what this screen records, and changing it moves no activity,
                // so nothing would otherwise write it down until the next transition.
                ResumeState.noteStateChanged(MainActivity.this);
            }
        });

        fixViewPager2Sensitivity(binding.includedAppBar.viewPagerMainActivity);
        handleGoHomeIntent(getIntent());

        loadSubscriptions();
        loadMultiReddits();

        multiRedditViewModel = new ViewModelProvider(this, new MultiRedditViewModel.Factory(
                mRedditDataRoomDatabase, accountName))
                .get(MultiRedditViewModel.class);

        multiRedditViewModel.getAllFavoriteMultiReddits().observe(this, multiReddits -> {
            if (mShowFavoriteMultiReddits && sectionsPagerAdapter != null) {
                sectionsPagerAdapter.setFavoriteMultiReddits(multiReddits);
            }
        });

        multiRedditViewModel.getAllMultiReddits().observe(this, multiReddits -> {
            if (mShowMultiReddits && sectionsPagerAdapter != null) {
                sectionsPagerAdapter.setMultiReddits(excludeFavoriteMultiReddits(multiReddits));
            }
        });

        followedMultiRedditViewModel = new ViewModelProvider(this, new MultiRedditViewModel.Factory(
                mRedditDataRoomDatabase, accountName, true))
                .get("followed_multireddits", MultiRedditViewModel.class);

        followedMultiRedditViewModel.getAllFavoriteMultiReddits().observe(this, multiReddits -> {
            if (mShowFavoriteUsersMultiReddits && sectionsPagerAdapter != null) {
                sectionsPagerAdapter.setFavoriteUsersMultiReddits(multiReddits);
            }
        });

        followedMultiRedditViewModel.getAllMultiReddits().observe(this, multiReddits -> {
            if (mShowUsersMultiReddits && sectionsPagerAdapter != null) {
                sectionsPagerAdapter.setUsersMultiReddits(excludeFavoriteMultiReddits(multiReddits));
            }
        });

        subscribedSubredditViewModel = new ViewModelProvider(this,
                new SubscribedSubredditViewModel.Factory(mRedditDataRoomDatabase, accountName))
                .get(SubscribedSubredditViewModel.class);
        subscribedSubredditViewModel.getAllSubscribedSubreddits().observe(this,
                subscribedSubredditData -> {
                    adapter.setSubscribedSubreddits(subscribedSubredditData);
                    if (mShowSubscribedSubreddits && sectionsPagerAdapter != null) {
                        sectionsPagerAdapter.setSubscribedSubreddits(excludeFavoriteSubscribedSubreddits(subscribedSubredditData));
                    }
                });
        subscribedSubredditViewModel.getAllFavoriteSubscribedSubreddits().observe(this, subscribedSubredditData -> {
            adapter.setFavoriteSubscribedSubreddits(subscribedSubredditData);
            if (mShowFavoriteSubscribedSubreddits && sectionsPagerAdapter != null) {
                sectionsPagerAdapter.setFavoriteSubscribedSubreddits(subscribedSubredditData);
            }
        });

        accountViewModel = new ViewModelProvider(this,
                new AccountViewModel.Factory(mExecutor, mRedditDataRoomDatabase)).get(AccountViewModel.class);
        accountViewModel.getAccountsExceptCurrentAccountLiveData().observe(this, adapter::changeAccountsDataset);
        accountViewModel.getCurrentAccountLiveData().observe(this, account -> {
            if (account != null) {
                adapter.updateAccountInfo(account.getProfileImageUrl(), account.getBannerImageUrl(),
                        account.getKarma());
            }
        });

        loadUserData();

        if (!accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            if (mMessageFullname != null) {
                // Consumed before the request goes out: it is kept in the instance state, so a
                // configuration change while the request is in flight would otherwise read the same
                // message a second time and take the badge down twice.
                String messageFullname = mMessageFullname;
                mMessageFullname = null;
                ReadMessage.readMessage(mOauthRetrofit, Objects.requireNonNull(accessToken), messageFullname, new ReadMessage.ReadMessageListener() {
                    @Override
                    public void readSuccess() {
                        InboxCount.decrement(mCurrentAccountSharedPreferences);
                    }

                    @Override
                    public void readFailed() {

                    }
                });
            }
        }
    }

    public void setBottomAppBarContentDescription(View view, int option) {
        switch (option) {
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS:
                view.setContentDescription(getString(R.string.content_description_subscriptions));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX:
                view.setContentDescription(getString(R.string.content_description_inbox));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE:
                view.setContentDescription(getString(R.string.content_description_profile));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS:
                view.setContentDescription(getString(R.string.content_description_multireddits));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS:
                view.setContentDescription(getString(R.string.content_description_submit_post));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH:
                view.setContentDescription(getString(R.string.content_description_refresh));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE:
                view.setContentDescription(getString(R.string.content_description_change_sort_type));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT:
                view.setContentDescription(getString(R.string.content_description_change_post_layout));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH:
                view.setContentDescription(getString(R.string.content_description_search));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT :
                view.setContentDescription(getString(R.string.content_description_go_to_subreddit));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER :
                view.setContentDescription(getString(R.string.content_description_go_to_user));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS :
                view.setContentDescription(getString(R.string.content_description_hide_read_posts));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS :
                view.setContentDescription(getString(R.string.content_description_filter_posts));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED :
                view.setContentDescription(getString(R.string.content_description_upvoted));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED :
                view.setContentDescription(getString(R.string.content_description_downvoted));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN :
                view.setContentDescription(getString(R.string.content_description_hidden));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED :
                view.setContentDescription(getString(R.string.content_description_saved));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT :
                view.setContentDescription(getString(R.string.bottom_app_bar_option_toggle_thumbnail_side));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP :
            default:
                view.setContentDescription(getString(R.string.content_description_go_to_top));
                break;
        }
    }

    private void setProfileLongClickListener(View view, int option) {
        if (option == SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE) {
            view.setOnLongClickListener(v -> {
                openAccountManagementInDrawer();
                return true;
            });
        } else {
            view.setOnLongClickListener(null);
            view.setLongClickable(false);
        }
    }

    private void openAccountManagementInDrawer() {
        binding.drawerLayout.open();
        if (adapter != null && !mSecuritySharedPreferences.getBoolean(
                SharedPreferencesUtils.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER, false)) {
            adapter.openAccountManagementPage();
        }
    }

    private void loadSubscriptions() {
        if (!accountName.equals(Account.ANONYMOUS_ACCOUNT) && !mFetchSubscriptionsSuccess) {
            FetchSubscribedThing.fetchSubscribedThing(mExecutor, mHandler, mOauthRetrofit, accessToken, accountName, null,
                    new ArrayList<>(), new ArrayList<>(),
                    new ArrayList<>(),
                    new FetchSubscribedThing.FetchSubscribedThingListener() {
                        @Override
                        public void onFetchSubscribedThingSuccess(ArrayList<SubscribedSubredditData> subscribedSubredditData,
                                                                  ArrayList<SubscribedUserData> subscribedUserData,
                                                                  ArrayList<SubredditData> subredditData) {
                            mCurrentAccountSharedPreferences.edit().putLong(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME, System.currentTimeMillis()).apply();
                            InsertSubscribedThings.insertSubscribedThings(
                                    mExecutor,
                                    mHandler,
                                    mRedditDataRoomDatabase,
                                    accountName,
                                    subscribedSubredditData,
                                    subscribedUserData,
                                    subredditData,
                                    () -> mFetchSubscriptionsSuccess = true);
                        }

                        @Override
                        public void onFetchSubscribedThingFail() {
                            mFetchSubscriptionsSuccess = false;
                        }
                    });
        }
    }

    private void loadMultiReddits() {
        if (!accountName.equals(Account.ANONYMOUS_ACCOUNT) && !mFetchMultiredditsSuccess) {
            FetchMyMultiReddits.fetchMyMultiReddits(mExecutor, mHandler, mOauthRetrofit, Objects.requireNonNull(accessToken),
                    new FetchMyMultiReddits.FetchMyMultiRedditsListener() {
                        @Override
                        public void success(ArrayList<MultiReddit> multiReddits) {
                            InsertMultireddit.insertMultireddits(mExecutor, mHandler, mRedditDataRoomDatabase,
                                    multiReddits, accountName, () -> mFetchMultiredditsSuccess = true);
                        }

                        @Override
                        public void failed() {
                            mFetchMultiredditsSuccess = false;
                        }
                    });
        }
    }

    private void loadUserData() {
        if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
            return;
        }

        if (!mFetchUserInfoSuccess) {
            FetchUserData.fetchUserData(mExecutor, mHandler, mRedditDataRoomDatabase, mOauthRetrofit, null,
                    accessToken, accountName, new FetchUserData.FetchUserDataListener() {
                        @Override
                        public void onFetchUserDataSuccess(UserData userData) {
                            accountName = userData.getName();
                            mFetchUserInfoSuccess = true;
                            if (adapter != null) {
                                adapter.setIsMod(userData.isMod());
                            }
                            // The badge counts the unread listing itself. Reddit's inbox_count is not
                            // usable: it reports 0 for genuinely unread messages, and gets stuck on
                            // items that can't be cleared in-app. See issues #334 and #361.
                            FetchMessage.fetchUnreadMessagesCount(mExecutor, mHandler, mOauthRetrofit, Objects.requireNonNull(accessToken),
                                    new FetchMessage.FetchUnreadMessagesCountListener() {
                                        @Override
                                        public void fetchSuccess(int unreadCount) {
                                            InboxCount.set(mCurrentAccountSharedPreferences, unreadCount);
                                        }

                                        @Override
                                        public void fetchFailed() {
                                            // Keep the stored count rather than guessing at zero.
                                        }
                                    });
                        }

                        @Override
                        public void onFetchUserDataFailed() {
                            mFetchUserInfoSuccess = false;
                        }
                    });
            /*FetchMyInfo.fetchAccountInfo(mOauthRetrofit, mRedditDataRoomDatabase, mAccessToken,
                    new FetchMyInfo.FetchMyInfoListener() {
                        @Override
                        public void onFetchMyInfoSuccess(String name, String profileImageUrl, String bannerImageUrl, int karma) {
                            mAccountName = name;
                            mFetchUserInfoSuccess = true;
                        }

                        @Override
                        public void onFetchMyInfoFailed(boolean parseFailed) {
                            mFetchUserInfoSuccess = false;
                        }
                    });*/
        }
    }

    @ExperimentalBadgeUtils
    private void setInboxCount(int inboxCount) {
        if (adapter != null) {
            adapter.setInboxCount(inboxCount);
        }
        navigationWrapper.setInboxCount(this, inboxCount);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_activity, menu);
        applyMenuItemTheme(menu);
        return true;
    }

    private void changeSortType() {
        PostFragment postFragment = sectionsPagerAdapter.getCurrentFragment();
        if (postFragment != null) {
            SortTypeBottomSheetFragment sortTypeBottomSheetFragment = SortTypeBottomSheetFragment.getNewInstance(
                    sectionsPagerAdapter.getCurrentPostType() != PostType.FRONT_PAGE, postFragment.getSortType()
            );
            sortTypeBottomSheetFragment.show(getSupportFragmentManager(), sortTypeBottomSheetFragment.getTag());
        }
    }

    private void scrollTabToTop(int position) {
        // Get the fragment at the specified position and scroll to top
        if (sectionsPagerAdapter != null) {
            PostFragment fragment = sectionsPagerAdapter.getFragmentAtPosition(position);
            if (fragment != null) {
                fragment.goBackToTop();
                return;
            }
            Fragment rawFragment = sectionsPagerAdapter.getRawFragmentAtPosition(position);
            if (rawFragment instanceof CommentsListingFragment) {
                ((CommentsListingFragment) rawFragment).goBackToTop();
            }
        }
    }

    /**
     * Favorites are surfaced by the "Show Favorite ..." toggles, so keep them out of the
     * non-favorite sections to avoid duplicate tabs.
     */
    private List<MultiReddit> excludeFavoriteMultiReddits(List<MultiReddit> multiReddits) {
        List<MultiReddit> result = new ArrayList<>();
        if (multiReddits != null) {
            for (MultiReddit multiReddit : multiReddits) {
                if (!multiReddit.isFavorite()) {
                    result.add(multiReddit);
                }
            }
        }
        return result;
    }

    private List<SubscribedSubredditData> excludeFavoriteSubscribedSubreddits(List<SubscribedSubredditData> subscribedSubreddits) {
        List<SubscribedSubredditData> result = new ArrayList<>();
        if (subscribedSubreddits != null) {
            for (SubscribedSubredditData subscribedSubreddit : subscribedSubreddits) {
                if (!subscribedSubreddit.isFavorite()) {
                    result.add(subscribedSubreddit);
                }
            }
        }
        return result;
    }

    /**
     * Opens the Reddit link on the clipboard, or says there is not one. The clipboard is read only
     * when the menu item is tapped, never on the way in.
     */
    private void openClipboardRedditLink() {
        ClipboardManager clipboard = ContextCompat.getSystemService(this, ClipboardManager.class);

        String clip = null;
        if (clipboard != null && clipboard.hasPrimaryClip()) {
            ClipData data = clipboard.getPrimaryClip();
            if (data != null && data.getItemCount() > 0) {
                // Read the clip directly rather than through coerceToText: for a content:// clip
                // (an image copied out of a file manager) that opens the other app's provider and
                // reads a stream on the main thread. Text and URI are the only forms a copied
                // link arrives in, and neither needs the resolver.
                ClipData.Item item = data.getItemAt(0);
                CharSequence text = item.getText();
                if (text == null && item.getUri() != null) {
                    text = item.getUri().toString();
                }
                if (text != null) {
                    clip = text.toString();
                }
            }
        }

        String url = RedditLinkUtils.redditLinkOrNull(clip);
        if (url == null) {
            Toast.makeText(this, R.string.clipboard_no_reddit_link, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, LinkResolverActivity.class);
        intent.setData(Uri.parse(url));
        startActivity(intent);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_search_main_activity) {
            Intent intent = new Intent(this, SearchActivity.class);
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_sort_main_activity) {
            changeSortType();
            return true;
        } else if (itemId == R.id.action_refresh_main_activity) {
            sectionsPagerAdapter.refresh();
            mFetchUserInfoSuccess = false;
            loadUserData();
            return true;
        } else if (itemId == R.id.action_change_post_layout_main_activity) {
            PostLayoutBottomSheetFragment postLayoutBottomSheetFragment = new PostLayoutBottomSheetFragment();
            postLayoutBottomSheetFragment.show(getSupportFragmentManager(), postLayoutBottomSheetFragment.getTag());
            return true;
        } else if (itemId == R.id.action_open_clipboard_reddit_link_main_activity) {
            openClipboardRedditLink();
            return true;
        }
        return false;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (sectionsPagerAdapter != null) {
            return sectionsPagerAdapter.handleKeyDown(keyCode) || super.onKeyDown(keyCode, event);
        }

        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(FETCH_USER_INFO_STATE, mFetchUserInfoSuccess);
        outState.putBoolean(FETCH_SUBSCRIPTIONS_STATE, mFetchSubscriptionsSuccess);
        outState.putBoolean(FETCH_MULTIREDDITS_STATE, mFetchMultiredditsSuccess);
        outState.putBoolean(DRAWER_ON_ACCOUNT_SWITCH_STATE, mDrawerOnAccountSwitch);
        outState.putString(MESSAGE_FULLNAME_STATE, mMessageFullname);
        outState.putString(NEW_ACCOUNT_NAME_STATE, mNewAccountName);
        outState.putBoolean(APP_BAR_COLLAPSED_STATE, mAppBarCollapsed);
        // When the bottom app bar exists (portrait), read its real state. When it's null
        // (landscape navigation-rail mode) keep the sticky value so the portrait hidden-state
        // survives the landscape intermediate of a P→L→P round trip.
        if (navigationWrapper != null && navigationWrapper.bottomAppBar != null) {
            mBottomBarHidden = navigationWrapper.bottomAppBar.getTranslationY() > 0;
        }
        outState.putBoolean(BOTTOM_APP_BAR_HIDDEN_STATE, mBottomBarHidden);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

    @Override
    public void sortTypeSelected(SortType sortType) {
        sectionsPagerAdapter.changeSortType(sortType);
    }

    @Override
    public void sortTypeSelected(String sortType) {
        SortTimeBottomSheetFragment sortTimeBottomSheetFragment = new SortTimeBottomSheetFragment();
        Bundle bundle = new Bundle();
        bundle.putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType);
        sortTimeBottomSheetFragment.setArguments(bundle);
        sortTimeBottomSheetFragment.show(getSupportFragmentManager(), sortTimeBottomSheetFragment.getTag());
    }

    @Override
    public void postTypeSelected(int postType) {
        Intent intent;
        switch (postType) {
            case PostTypeBottomSheetFragment.TYPE_TEXT:
                intent = new Intent(MainActivity.this, PostTextActivity.class);
                startActivity(intent);
                break;
            case PostTypeBottomSheetFragment.TYPE_LINK:
                intent = new Intent(MainActivity.this, PostLinkActivity.class);
                startActivity(intent);
                break;
            case PostTypeBottomSheetFragment.TYPE_IMAGE:
                intent = new Intent(MainActivity.this, PostImageActivity.class);
                startActivity(intent);
                break;
            case PostTypeBottomSheetFragment.TYPE_VIDEO:
                intent = new Intent(MainActivity.this, PostVideoActivity.class);
                startActivity(intent);
                break;
            case PostTypeBottomSheetFragment.TYPE_GALLERY:
                intent = new Intent(MainActivity.this, PostGalleryActivity.class);
                startActivity(intent);
                break;
            case PostTypeBottomSheetFragment.TYPE_POLL:
                intent = new Intent(MainActivity.this, PostPollActivity.class);
                startActivity(intent);
        }
    }

    @Override
    public void postLayoutSelected(int postLayout) {
        sectionsPagerAdapter.changePostLayout(postLayout);
    }

    @Override
    public void contentScrollUp() {
        // Suppress the show while restoring a rotation where the bar was hidden — the
        // programmatic scroll restore can fire this and would otherwise re-show the bar/FAB.
        if (mKeepBottomBarHiddenOnRestore) {
            return;
        }
        if (showBottomAppBar && !mLockBottomAppBar) {
            navigationWrapper.showNavigation();
            // Only track state when the bottom app bar actually exists (portrait); leave it
            // sticky in landscape rail mode.
            if (navigationWrapper.bottomAppBar != null) {
                mBottomBarHidden = false;
            }
        }
        if (!(showBottomAppBar && mLockBottomAppBar) && !hideFab) {
            navigationWrapper.showFab();
        }
    }

    @Override
    public void contentScrollDown() {
        if (!(showBottomAppBar && mLockBottomAppBar) && !hideFab) {
            navigationWrapper.hideFab();
        }
        if (showBottomAppBar && !mLockBottomAppBar) {
            navigationWrapper.hideNavigation();
            if (navigationWrapper.bottomAppBar != null) {
                mBottomBarHidden = true;
            }
        }
    }

    @Subscribe
    public void onAccountSwitchEvent(SwitchAccountEvent event) {
        if (!getClass().getName().equals(event.excludeActivityClassName)) {
            finish();
        }
    }

    @Subscribe
    public void onChangeNSFWEvent(ChangeNSFWEvent changeNSFWEvent) {
        sectionsPagerAdapter.changeNSFW(changeNSFWEvent.nsfw);
        if (adapter != null) {
            adapter.setNSFWEnabled(changeNSFWEvent.nsfw);
        }
    }

    @Subscribe
    public void onShowThumbnailOnTheLeftInCompactLayoutEvent(ShowThumbnailOnTheLeftInCompactLayoutEvent event) {
        if (adapter != null) {
            adapter.setShowThumbnailOnTheLeft(event.showThumbnailOnTheLeftInCompactLayout);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onRecreateActivityEvent(RecreateActivityEvent recreateActivityEvent) {
        ActivityCompat.recreate(this);
    }

    @Subscribe
    public void onChangeLockBottomAppBar(ChangeLockBottomAppBarEvent changeLockBottomAppBarEvent) {
        mLockBottomAppBar = changeLockBottomAppBarEvent.lockBottomAppBar;
    }

    @Subscribe
    public void onChangeDisableSwipingBetweenTabsEvent(ChangeDisableSwipingBetweenTabsEvent changeDisableSwipingBetweenTabsEvent) {
        mDisableSwipingBetweenTabs = changeDisableSwipingBetweenTabsEvent.disableSwipingBetweenTabs;
        binding.includedAppBar.viewPagerMainActivity.setUserInputEnabled(!mDisableSwipingBetweenTabs);
    }

    @Subscribe
    public void onChangeRequireAuthToAccountSectionEvent(ChangeRequireAuthToAccountSectionEvent changeRequireAuthToAccountSectionEvent) {
        if (adapter != null) {
            adapter.setRequireAuthToAccountSection(changeRequireAuthToAccountSectionEvent.requireAuthToAccountSection);
        }
    }

    @Subscribe
    public void onChangeShowAvatarOnTheRightInTheNavigationDrawerEvent(ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent event) {
        if (adapter != null) {
            adapter.setShowAvatarOnTheRightInTheNavigationDrawer(event.showAvatarOnTheRightInTheNavigationDrawer);
            int previousPosition = -1;
            if (binding.navDrawerRecyclerViewMainActivity.getLayoutManager() != null) {
                previousPosition = ((LinearLayoutManagerBugFixed) binding.navDrawerRecyclerViewMainActivity.getLayoutManager()).findFirstVisibleItemPosition();
            }

            RecyclerView.LayoutManager layoutManager = binding.navDrawerRecyclerViewMainActivity.getLayoutManager();
            binding.navDrawerRecyclerViewMainActivity.setAdapter(null);
            binding.navDrawerRecyclerViewMainActivity.setLayoutManager(null);
            binding.navDrawerRecyclerViewMainActivity.setAdapter(adapter.getConcatAdapter());
            binding.navDrawerRecyclerViewMainActivity.setLayoutManager(layoutManager);

            if (previousPosition > 0) {
                binding.navDrawerRecyclerViewMainActivity.scrollToPosition(previousPosition);
            }
        }
    }

    @Subscribe
    public void onChangeHideKarmaEvent(ChangeHideKarmaEvent event) {
        if (adapter != null) {
            adapter.setHideKarma(event.hideKarma);
        }
    }

    @Subscribe
    public void onChangeNavigationDrawerSectionsEvent(ChangeNavigationDrawerSectionsEvent event) {
        if (adapter != null) {
            adapter.refreshNavigationDrawerSections(mNavigationDrawerSharedPreferences);
        }
    }

    @ExperimentalBadgeUtils
    @Subscribe
    public void onChangeBottomAppBarEvent(ChangeBottomAppBarEvent event) {
        // Re-read and re-apply the bottom app bar options/FAB without rebuilding the whole screen.
        bindBottomAppBar();
    }

    @Subscribe
    public void onChangeHideFabInPostFeed(ChangeHideFabInPostFeedEvent event) {
        hideFab = event.hideFabInPostFeed;
        navigationWrapper.floatingActionButton.setVisibility(hideFab ? View.GONE : View.VISIBLE);
    }

    @Subscribe
    public void onNewUserLoggedInEvent(NewUserLoggedInEvent event) {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleGoHomeIntent(intent);
    }

    /**
     * Whether this launch is just "open the app", as opposed to a deep link, a notification tap or
     * a shortcut. Only a plain launch replays the recorded stack: anything else is the user asking
     * for something specific, and burying it under their browsing history would be wrong.
     */
    private boolean isPlainLaunch(@Nullable Intent intent) {
        if (intent == null) {
            return true;
        }
        String action = intent.getAction();
        if (action != null && !Intent.ACTION_MAIN.equals(action)) {
            return false;
        }
        Bundle extras = intent.getExtras();
        return extras == null || extras.isEmpty();
    }

    /**
     * Put back the screens that were above this one when the app was last closed.
     *
     * @return whether any were launched, which is what decides whether this screen holds its first
     *         frame back for them. See {@link ResumeState#holdLaunchFrame()}.
     */
    private boolean replayResumedStack() {
        Intent[] above = ResumeState.buildRestoreIntents(this);
        if (above == null || above.length == 0) {
            return false;
        }
        try {
            startActivities(above);
            return true;
        } catch (RuntimeException e) {
            // A screen that can no longer be launched is not worth failing the launch over: the
            // user still gets their feed, just not what was on top of it. The screens it was
            // waiting for are never coming, so let it start recording this stack instead. Nothing
            // to release here: the hold is raised on what this returns, so a false leaves it down.
            ResumeState.endReplay();
            Log.e("MainActivity", "could not replay the resumed stack", e);
            return false;
        }
    }

    /**
     * Put the bottom app bar and its FAB back out of sight, once the views exist.
     *
     * <p>Shared by the rotation restore and the resume: both rebuild a screen whose bar the user
     * had already scrolled away, and both find it reset to shown. The suppression window is the
     * reason this is not a plain {@code performHide} -- the ViewPager's {@code onPageSelected} and
     * the scroll restore both call {@code contentScrollUp}, which would show it straight back.
     *
     * <p>In landscape the bar is a navigation rail and there is nothing to hide, but the flag still
     * carries across to portrait.
     */
    private void reHideBottomBarAfterLayout() {
        mKeepBottomBarHiddenOnRestore = true;
        binding.getRoot().post(() -> {
            if (navigationWrapper != null && navigationWrapper.bottomAppBar != null) {
                navigationWrapper.bottomAppBar.performHide(false);
            }
            if (navigationWrapper != null) {
                navigationWrapper.hideFab();
            }
        });
        binding.getRoot().postDelayed(() -> mKeepBottomBarHiddenOnRestore = false, 800);
    }

    /**
     * Record which tab the user was on, where in it they were, and whether the bottom bar was
     * scrolled away.
     *
     * <p>The tab and the position are not the same kind of fact. The tab is one this screen always
     * knows; the position depends on a feed that may still be loading. Requiring both used to lose
     * the tab as well: switching to Popular and leaving before it finished loading wrote nothing,
     * so the last good record -- Home -- stood, and the app reopened on Home.
     *
     * <p>So a tab with no position is recorded, but only when it is a different tab from the one
     * the last good record named. Re-recording the same tab without its position is the case the
     * old rule was really guarding: it would throw away a position that is still true, which is how
     * a capture during startup used to scroll the user back to the top of the feed they left.
     */
    @Override
    public void saveResumeState(@NonNull Bundle out) {
        if (sectionsPagerAdapter == null || binding == null) {
            return;
        }
        String tabKey = sectionsPagerAdapter.userKeyAtPosition(
                binding.includedAppBar.viewPagerMainActivity.getCurrentItem());
        if (tabKey == null) {
            return;
        }
        PostFragment currentFragment = sectionsPagerAdapter.getCurrentFragment();
        boolean captured = currentFragment != null && currentFragment.captureResumeState(out);
        if (!captured && tabKey.equals(lastCapturedTabKey)) {
            return;
        }
        out.putString(STATE_RESUME_TAB_KEY, tabKey);
        out.putBoolean(STATE_RESUME_BOTTOM_BAR_HIDDEN, mBottomBarHidden);
        if (captured) {
            lastCapturedTabKey = tabKey;
            saveResumeAppBarOffset(out);
        } else {
            // The record just written carries no position, so there is none left to protect. Left
            // pointing at the tab it used to name, this would refuse the next tab-only capture and
            // resume onto a tab the user had already moved away from.
            lastCapturedTabKey = null;
        }
    }

    @Override
    public void restoreResumeState(@NonNull Bundle state) {
        resumeTabKey = state.getString(STATE_RESUME_TAB_KEY);
        resumeFeed.read(state);
        // The tab this record names is the one whose position it carries, so a capture that cannot
        // describe that same tab must not overwrite it. Without this the first capture of the new
        // session -- a pause before the restored feed has settled -- would do exactly that. A
        // record that carried no position leaves this null: there is nothing to protect.
        lastCapturedTabKey = resumeFeed.isPending() ? resumeTabKey : null;
        if (state.getBoolean(STATE_RESUME_BOTTOM_BAR_HIDDEN, false)) {
            // Left scrolled away, so it comes back scrolled away. Same window as the rotation path:
            // the restore itself calls contentScrollUp, which would show it again.
            mBottomBarHidden = true;
            reHideBottomBarAfterLayout();
        }
        // Without this the feed comes back at the right adapter position but pushed down by the
        // part of the toolbar that was scrolled off when the user left -- every row off by the same
        // constant, which is the same failure the rotation path guards against above.
        restoreResumeAppBarOffset(state, binding.includedAppBar.appbarLayoutMainActivity,
                binding.includedAppBar.viewPagerMainActivity);
    }

    /**
     * Whether the "Show ..." toggle saved under {@code key} adds its items to the pager. Never while
     * tabs are off: the main page is then a single page, and a toggle that still fed it would put its
     * subreddits or multireddits one swipe away behind a strip that isn't there (issue #482).
     */
    private boolean showsTabGroup(String key) {
        return mTabsEnabled
                && mMainActivityTabsSharedPreferences.getBoolean(AccountScope.key(accountName, key), false);
    }

    /**
     * Move to the tab a resume asked for, once it exists.
     *
     * Called after the adapter is built and again after every tab refresh: the dynamic tabs arrive
     * asynchronously from the subscription and multireddit LiveData, so the tab the user left may
     * not be in the list at the moment the pager is first populated.
     */
    private void applyResumeTab() {
        if (resumeTabApplied || resumeTabKey == null || sectionsPagerAdapter == null) {
            return;
        }
        int position = sectionsPagerAdapter.positionOfUserKey(resumeTabKey);
        if (position < 0) {
            return;
        }
        resumeTabApplied = true;
        binding.includedAppBar.viewPagerMainActivity.setCurrentItem(position, false);
    }

    /**
     * Put the tab strip back on the tab it has selected, once the tab views have been laid out.
     *
     * <p>TabLayout works its scroll position out from the tab views' bounds, and a tab view that
     * has just been created, recycled or shifted along by one slot carries nothing useful until the
     * next layout pass -- {@code calculateScrollXForTab} reads whatever it was left with and
     * scrolls somewhere unrelated to the tab it was asked for. Anything that adds, removes or
     * re-selects a tab therefore has to come back and set the scroll again once the strip has been
     * measured. Only the scroll: the indicator already puts itself right in SlidingTabIndicator's
     * onLayout, and the selected tab view is already marked.
     */
    private void anchorTabStripToSelectedTab() {
        TabLayout tabLayout = binding.includedAppBar.tabLayoutMainActivity;
        OneShotPreDrawListener.add(tabLayout, () -> tabLayout.setScrollPosition(
                binding.includedAppBar.viewPagerMainActivity.getCurrentItem(), 0f,
                /* updateSelectedTabView= */ false, /* updateIndicatorPosition= */ false));
    }

    private void handleGoHomeIntent(Intent intent) {
        if (intent.getBooleanExtra(EXTRA_GO_HOME, false)) {
            binding.includedAppBar.viewPagerMainActivity.setCurrentItem(0, false);
            intent.removeExtra(EXTRA_GO_HOME);
        }
    }

    @Override
    public void onLongPress() {
        if (sectionsPagerAdapter != null) {
            sectionsPagerAdapter.goBackToTop();
        }
    }

    @Override
    public void displaySortType() {
        if (sectionsPagerAdapter != null) {
            sectionsPagerAdapter.displaySortTypeInToolbar();
        }
    }

    @Override
    public void fabOptionSelected(int option) {
        switch (option) {
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_SUBMIT_POST:
                PostTypeBottomSheetFragment postTypeBottomSheetFragment = new PostTypeBottomSheetFragment();
                postTypeBottomSheetFragment.show(getSupportFragmentManager(), postTypeBottomSheetFragment.getTag());
                break;
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_REFRESH:
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.refresh();
                }
                break;
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_SORT_TYPE:
                changeSortType();
                break;
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_CHANGE_POST_LAYOUT:
                PostLayoutBottomSheetFragment postLayoutBottomSheetFragment = new PostLayoutBottomSheetFragment();
                postLayoutBottomSheetFragment.show(getSupportFragmentManager(), postLayoutBottomSheetFragment.getTag());
                break;
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_SEARCH:
                Intent intent = new Intent(this, SearchActivity.class);
                startActivity(intent);
                break;
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_SUBREDDIT: {
                goToSubreddit();
                break;
            }
            case FABMoreOptionsBottomSheetFragment.FAB_OPTION_GO_TO_USER: {
                goToUser();
                break;
            }
            case FABMoreOptionsBottomSheetFragment.FAB_HIDE_READ_POSTS: {
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.hideReadPosts();
                }
                break;
            }
            case FABMoreOptionsBottomSheetFragment.FAB_FILTER_POSTS: {
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.filterPosts();
                }
                break;
            }
            case FABMoreOptionsBottomSheetFragment.FAB_GO_TO_TOP: {
                if (sectionsPagerAdapter != null) {
                    sectionsPagerAdapter.goBackToTop();
                }
                break;
            }
        }
    }

    private void goToSubreddit() {
        View rootView = getLayoutInflater().inflate(R.layout.dialog_go_to_thing_edit_text,
                binding.includedAppBar.coordinatorLayoutMainActivity, false);
        TextInputEditText thingEditText = rootView.findViewById(R.id.text_input_edit_text_go_to_thing_edit_text);
        RecyclerView recyclerView = rootView.findViewById(R.id.recycler_view_go_to_thing_edit_text);
        SubredditAutocompleteRecyclerViewAdapter adapter = new SubredditAutocompleteRecyclerViewAdapter(
                this, mCustomThemeWrapper, subredditData -> {
            Utils.hideKeyboard(this);
            Intent intent = new Intent(MainActivity.this, ViewSubredditDetailActivity.class);
            intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subredditData.getName());
            startActivity(intent);

            if (subredditOrUserDialog != null) {
                subredditOrUserDialog.dismiss();
            }
        });
        recyclerView.setAdapter(adapter);

        thingEditText.requestFocus();
        Utils.showKeyboard(this, mHandler, thingEditText);
        thingEditText.setOnEditorActionListener((textView, i, keyEvent) -> {
            if (i == EditorInfo.IME_ACTION_DONE) {
                Utils.hideKeyboard(this);
                Intent subredditIntent = new Intent(this, ViewSubredditDetailActivity.class);
                subredditIntent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, Objects.requireNonNull(thingEditText.getText()).toString().trim());
                startActivity(subredditIntent);

                if (subredditOrUserDialog != null) {
                    subredditOrUserDialog.dismiss();
                }
                return true;
            }
            return false;
        });

        boolean nsfw = mNsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE), false);
        thingEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                if (subredditAutocompleteCall != null && subredditAutocompleteCall.isExecuted()) {
                    subredditAutocompleteCall.cancel();
                }
                if (autoCompleteRunnable != null) {
                    mHandler.removeCallbacks(autoCompleteRunnable);
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {
                String currentQuery = editable.toString().trim();
                if (!currentQuery.isEmpty()) {
                    autoCompleteRunnable = () -> {
                        boolean anonymous = accountName.equals(Account.ANONYMOUS_ACCOUNT);
                        Retrofit autocompleteRetrofit = anonymous ? mRetrofit : mOauthRetrofit;
                        Map<String, String> autocompleteHeaders = anonymous ? new HashMap<>() : APIUtils.getOAuthHeader(accessToken);
                        subredditAutocompleteCall = autocompleteRetrofit.create(RedditAPI.class).subredditAutocomplete(autocompleteHeaders,
                                currentQuery, nsfw);
                        subredditAutocompleteCall.enqueue(new Callback<>() {
                            @Override
                            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                                subredditAutocompleteCall = null;
                                if (response.isSuccessful() && !call.isCanceled()) {
                                    ParseSubredditData.parseSubredditListingData(mExecutor, mHandler,
                                            response.body(), nsfw, new ParseSubredditData.ParseSubredditListingDataListener() {
                                                @Override
                                                public void onParseSubredditListingDataSuccess(ArrayList<SubredditData> subredditData, String after) {
                                                    adapter.setSubreddits(subredditData);
                                                }

                                                @Override
                                                public void onParseSubredditListingDataFail() {

                                                }
                                            });
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<String> call, @NonNull Throwable t) {
                                subredditAutocompleteCall = null;
                            }
                        });
                    };

                    mHandler.postDelayed(autoCompleteRunnable, 500);
                }
            }
        });
        subredditOrUserDialog = new MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.go_to_subreddit)
                .setView(rootView)
                .setPositiveButton(R.string.ok, (dialogInterface, i)
                        -> {
                    Utils.hideKeyboard(this);
                    Intent subredditIntent = new Intent(this, ViewSubredditDetailActivity.class);
                    subredditIntent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, Objects.requireNonNull(thingEditText.getText()).toString().trim());
                    startActivity(subredditIntent);
                })
                .setNegativeButton(R.string.cancel, (dialogInterface, i) -> {
                    Utils.hideKeyboard(this);
                })
                .setOnDismissListener(dialogInterface -> {
                    subredditOrUserDialog = null;
                    Utils.hideKeyboard(this);
                })
                .show();
    }

    private void goToUser() {
        View rootView = getLayoutInflater().inflate(R.layout.dialog_go_to_thing_edit_text, binding.includedAppBar.coordinatorLayoutMainActivity, false);
        TextInputEditText thingEditText = rootView.findViewById(R.id.text_input_edit_text_go_to_thing_edit_text);
        thingEditText.requestFocus();
        Utils.showKeyboard(this, mHandler, thingEditText);
        thingEditText.setOnEditorActionListener((textView, i, keyEvent) -> {
            if (i == EditorInfo.IME_ACTION_DONE) {
                Utils.hideKeyboard(this);
                Intent userIntent = new Intent(this, ViewUserDetailActivity.class);
                userIntent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, Objects.requireNonNull(thingEditText.getText()).toString().trim());
                startActivity(userIntent);

                if (subredditOrUserDialog != null) {
                    subredditOrUserDialog.dismiss();
                }
                return true;
            }
            return false;
        });
        subredditOrUserDialog = new MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.go_to_user)
                .setView(rootView)
                .setPositiveButton(R.string.ok, (dialogInterface, i)
                        -> {
                    Utils.hideKeyboard(this);
                    Intent userIntent = new Intent(this, ViewUserDetailActivity.class);
                    userIntent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, Objects.requireNonNull(thingEditText.getText()).toString().trim());
                    startActivity(userIntent);
                })
                .setNegativeButton(R.string.cancel, (dialogInterface, i) -> {
                    Utils.hideKeyboard(this);
                })
                .setOnDismissListener(dialogInterface -> {
                    subredditOrUserDialog = null;
                    Utils.hideKeyboard(this);
                })
                .show();
    }



    @Override
    public void markPostAsRead(Post post) {
        int readPostsLimit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences);
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.getId(), ReadPostType.READ_POSTS, readPostsLimit);
    }

    private class SectionsPagerAdapter extends FragmentStateAdapter {
        List<MainPageTabInput> tabInputs;
        List<MultiReddit> favoriteMultiReddits;
        List<MultiReddit> multiReddits;
        List<MultiReddit> favoriteUsersMultiReddits;
        List<MultiReddit> usersMultiReddits;
        List<SubscribedSubredditData> favoriteSubscribedSubreddits;
        List<SubscribedSubredditData> subscribedSubreddits;
        // Whether each source's LiveData has emitted yet — merge() must not prune a source's saved
        // items until its live list is actually known (empty != not-loaded).
        boolean favoriteMultiRedditsLoaded;
        boolean multiRedditsLoaded;
        boolean favoriteUsersMultiRedditsLoaded;
        boolean usersMultiRedditsLoaded;
        boolean favoriteSubscribedSubredditsLoaded;
        boolean subscribedSubredditsLoaded;

        SectionsPagerAdapter(FragmentActivity fa, List<MainPageTabInput> tabInputs) {
            super(fa);
            this.tabInputs = tabInputs;
            favoriteMultiReddits = new ArrayList<>();
            multiReddits = new ArrayList<>();
            favoriteUsersMultiReddits = new ArrayList<>();
            usersMultiReddits = new ArrayList<>();
            favoriteSubscribedSubreddits = new ArrayList<>();
            subscribedSubreddits = new ArrayList<>();
        }

        // The ordered tab list flattened into concrete pages: each user tab becomes one page and
        // each group placeholder expands into its dynamic list, with duplicates removed (a tab that
        // is both explicitly added and pulled in by a "Show ..." toggle appears only once — the
        // earliest occurrence wins). Cached and rebuilt whenever the inputs or dynamic lists change.
        @Nullable
        private List<ResolvedTab> resolvedTabsCache;

        private List<ResolvedTab> resolvedTabs() {
            if (resolvedTabsCache == null) {
                resolvedTabsCache = buildResolvedTabs();
            }
            return resolvedTabsCache;
        }

        // Rebuild the resolved tab list and only notify when it has actually changed. The dynamic
        // lists' LiveData re-emit identical data repeatedly during the initial sync, and churning the
        // adapter on each of those was what made the tab strip jump around.
        private void refreshTabs() {
            List<ResolvedTab> newResolved = buildResolvedTabs();
            if (resolvedTabsCache != null && sameResolvedTabs(resolvedTabsCache, newResolved)) {
                return;
            }
            // ViewPager2 keeps its index across a data set change, not its page: the content-based
            // ids below only decide which fragment lands in each slot. So when a tab before the
            // current one drops out (an unsubscribed subreddit arriving from Room), the pager
            // stays at the same index and shows the tab that slid into it -- on a cold start with
            // a resume tab applied before the subscriptions loaded, that put the user one tab
            // past the one they left. Read the current tab's key from the old list, then put the
            // pager back on that tab wherever it is now; if it is the tab that went, the first
            // tab, not whatever took its slot.
            int currentItem = binding.includedAppBar.viewPagerMainActivity.getCurrentItem();
            // Only an existing list can say which tab the pager was on; before the first build
            // userKeyAtPosition would build (and answer from) the new one.
            String currentKey = resolvedTabsCache == null ? null : userKeyAtPosition(currentItem);
            String selectedTabKeyBefore = selectedTabKey();
            resolvedTabsCache = newResolved;
            notifyDataSetChanged();
            // The pager knows about the new list now, so the strip can be brought in line with it.
            syncTabStrip(newResolved);
            if (currentKey != null) {
                int newPosition = positionOfUserKey(currentKey);
                if (newPosition < 0) {
                    newPosition = 0;
                }
                // Against the pager's index now, not the one read at the top: syncTabStrip moves
                // the pager itself when it removes the tab the pager was on, because TabLayout
                // answers that by selecting a neighbour. Comparing with the stale index would skip
                // the re-seat whenever the tab happens to come back to the index it started at,
                // leaving the pager on whatever the neighbour was.
                if (newPosition != binding.includedAppBar.viewPagerMainActivity.getCurrentItem()) {
                    binding.includedAppBar.viewPagerMainActivity.setCurrentItem(newPosition, false);
                }
            }
            // The tab a resume asked for may only now have arrived from the dynamic lists. After
            // the re-seat so a pending resume wins over it.
            applyResumeTab();
            // A tab landing in front of the current one, or the current one going, moves the strip
            // onto a different tab -- and TabLayout worked that move out from tab views this
            // refresh had only just created or shifted, so it scrolled to stale bounds. Set the
            // scroll again once they are real. A tab appended past the end moves neither, and the
            // strip is left exactly where the user had it.
            if (tabLayoutMediator != null
                    && (binding.includedAppBar.viewPagerMainActivity.getCurrentItem() != currentItem
                    || !selectedTabKey().equals(selectedTabKeyBefore))) {
                anchorTabStripToSelectedTab();
            }
        }

        /** The key of the tab the strip has selected, or "" when there is no strip or no selection. */
        private String selectedTabKey() {
            if (tabLayoutMediator == null) {
                return "";
            }
            TabLayout tabLayout = binding.includedAppBar.tabLayoutMainActivity;
            return tabKeyOf(tabLayout.getTabAt(tabLayout.getSelectedTabPosition()));
        }

        /**
         * Bring the tab strip in line with {@code resolved}, adding and removing only the tabs that
         * actually changed.
         *
         * <p>This is the work {@link TabLayoutMediator} would do for us, and the reason it is
         * attached with {@code autoRefresh} off. Its version calls {@code removeAllTabs()} and adds
         * every tab back, and TabLayout hands those tabs their views out of a pool twelve deep: on
         * a strip of more than twelve tabs the view that comes back for position 0 is one that was
         * laid out far along the strip, and it still carries those bounds. The {@code selectTab()}
         * closing the rebuild measures the scroll against them and leaves the strip scrolled into
         * the last tabs. The layout pass that follows corrects the tab views and the indicator, but
         * not the scroll, so it stays there -- which is what a cold start after subscribing to a
         * subreddit looked like, since a new subscription lands at the end of the list and changes
         * it. Touching only the tab that changed leaves every other tab view, and the scroll, alone.
         */
        private void syncTabStrip(List<ResolvedTab> resolved) {
            if (tabLayoutMediator == null) {
                // Tab names are turned off, so there is no strip to keep up to date.
                return;
            }
            TabLayout tabLayout = binding.includedAppBar.tabLayoutMainActivity;
            // The strip itself is the "before" list: each tab carries the key it was configured
            // with, so the diff can never drift away from what is actually on screen.
            List<String> oldKeys = new ArrayList<>();
            for (int i = 0; i < tabLayout.getTabCount(); i++) {
                oldKeys.add(tabKeyOf(tabLayout.getTabAt(i)));
            }
            List<String> newKeys = new ArrayList<>();
            for (ResolvedTab tab : resolved) {
                newKeys.add(MainPageTabsUtils.userKey(tab.postType, tab.name));
            }
            boolean[] keepOld = new boolean[oldKeys.size()];
            boolean[] keepNew = new boolean[newKeys.size()];
            markCommonKeys(oldKeys, newKeys, keepOld, keepNew);
            // Back to front, so the index of every tab still to be looked at stays valid.
            for (int i = oldKeys.size() - 1; i >= 0; i--) {
                if (!keepOld[i]) {
                    tabLayout.removeTabAt(i);
                }
            }
            // Front to back: everything before i already matches, so i is where the tab belongs.
            for (int i = 0; i < newKeys.size(); i++) {
                if (!keepNew[i]) {
                    TabLayout.Tab tab = tabLayout.newTab();
                    tab.setTag(newKeys.get(i));
                    Utils.setTitleWithCustomFontToTab(typeface, tab, resolved.get(i).title);
                    tabLayout.addTab(tab, i, false);
                }
            }
            // Removing the selected tab re-selects its neighbour, but if nothing at all survived
            // there was no neighbour to fall back to and the strip is left with no selection.
            if (tabLayout.getSelectedTabPosition() < 0 && tabLayout.getTabCount() > 0) {
                tabLayout.selectTab(tabLayout.getTabAt(Math.min(
                        binding.includedAppBar.viewPagerMainActivity.getCurrentItem(),
                        tabLayout.getTabCount() - 1)));
            }
            // A tab that survived kept its view, but its label can still have changed underneath it
            // -- a renamed multireddit, or a title edited in Customize Tabs.
            for (int i = 0; i < newKeys.size(); i++) {
                TabLayout.Tab tab = tabLayout.getTabAt(i);
                if (tab != null && !TextUtils.equals(tab.getText(), resolved.get(i).title)) {
                    Utils.setTitleWithCustomFontToTab(typeface, tab, resolved.get(i).title);
                }
            }
        }

        /** The user key a tab was configured with, or "" for a tab that somehow carries none. */
        private String tabKeyOf(@Nullable TabLayout.Tab tab) {
            Object tag = tab == null ? null : tab.getTag();
            return tag instanceof String ? (String) tag : "";
        }

        /**
         * Pair up the keys the two lists have in common, in order, so what is left is the run of
         * removals and insertions that turns one list into the other: everything unmarked in
         * {@code oldKeys} has to go, everything unmarked in {@code newKeys} has to be added, and
         * every tab marked in both keeps the view it already has.
         */
        private void markCommonKeys(List<String> oldKeys, List<String> newKeys,
                                    boolean[] keepOld, boolean[] keepNew) {
            int oldCount = oldKeys.size();
            int newCount = newKeys.size();
            // Matching the shared head and tail off first keeps the table below the size of what
            // actually moved. A subscription arriving or leaving changes one entry, so for the
            // refreshes this runs on in practice there is no table left to fill at all; only a
            // genuine reorder gets that far, and then it is over the reordered stretch alone.
            int head = 0;
            while (head < oldCount && head < newCount && oldKeys.get(head).equals(newKeys.get(head))) {
                keepOld[head] = true;
                keepNew[head] = true;
                head++;
            }
            int tail = 0;
            while (oldCount - 1 - tail >= head && newCount - 1 - tail >= head
                    && oldKeys.get(oldCount - 1 - tail).equals(newKeys.get(newCount - 1 - tail))) {
                keepOld[oldCount - 1 - tail] = true;
                keepNew[newCount - 1 - tail] = true;
                tail++;
            }
            int oldMiddle = oldCount - tail - head;
            int newMiddle = newCount - tail - head;
            if (oldMiddle <= 0 || newMiddle <= 0) {
                // One side of the middle is empty: everything left is a pure removal or insertion.
                return;
            }
            int[][] lengths = new int[oldMiddle + 1][newMiddle + 1];
            for (int i = oldMiddle - 1; i >= 0; i--) {
                for (int j = newMiddle - 1; j >= 0; j--) {
                    lengths[i][j] = oldKeys.get(head + i).equals(newKeys.get(head + j))
                            ? lengths[i + 1][j + 1] + 1
                            : Math.max(lengths[i + 1][j], lengths[i][j + 1]);
                }
            }
            int i = 0;
            int j = 0;
            while (i < oldMiddle && j < newMiddle) {
                if (oldKeys.get(head + i).equals(newKeys.get(head + j))) {
                    keepOld[head + i] = true;
                    keepNew[head + j] = true;
                    i++;
                    j++;
                } else if (lengths[i + 1][j] >= lengths[i][j + 1]) {
                    i++;
                } else {
                    j++;
                }
            }
        }

        private boolean sameResolvedTabs(List<ResolvedTab> a, List<ResolvedTab> b) {
            if (a.size() != b.size()) {
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                ResolvedTab x = a.get(i);
                ResolvedTab y = b.get(i);
                if (x.postType != y.postType
                        || !java.util.Objects.equals(x.name, y.name)
                        || !java.util.Objects.equals(x.title, y.title)) {
                    return false;
                }
            }
            return true;
        }

        private List<ResolvedTab> buildResolvedTabs() {
            if (!mTabsEnabled) {
                MainPageTabInput page = MainPageTabsUtils.singlePage(tabInputs);
                List<ResolvedTab> single = new ArrayList<>();
                single.add(new ResolvedTab(page.postType, page.name,
                        MainPageTabsUtils.getEffectiveTabLabel(MainActivity.this, page)));
                return single;
            }
            java.util.Map<Integer, List<MainPageTabInput>> live = new java.util.HashMap<>();
            java.util.Set<Integer> enabled = new java.util.HashSet<>();
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS,
                    mShowFavoriteMultiReddits, favoriteMultiRedditsLoaded,
                    MainPageTabsUtils.fromMultiReddits(favoriteMultiReddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS));
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS,
                    mShowMultiReddits, multiRedditsLoaded,
                    MainPageTabsUtils.fromMultiReddits(multiReddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS));
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS,
                    mShowFavoriteSubscribedSubreddits, favoriteSubscribedSubredditsLoaded,
                    MainPageTabsUtils.fromSubreddits(favoriteSubscribedSubreddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS));
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS,
                    mShowSubscribedSubreddits, subscribedSubredditsLoaded,
                    MainPageTabsUtils.fromSubreddits(subscribedSubreddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS));
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS,
                    mShowFavoriteUsersMultiReddits, favoriteUsersMultiRedditsLoaded,
                    MainPageTabsUtils.fromMultiReddits(favoriteUsersMultiReddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS));
            collectSource(live, enabled, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS,
                    mShowUsersMultiReddits, usersMultiRedditsLoaded,
                    MainPageTabsUtils.fromMultiReddits(usersMultiReddits, SharedPreferencesUtils.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS));

            List<ResolvedTab> out = new ArrayList<>();
            for (MainPageTabInput t : MainPageTabsUtils.merge(tabInputs, live, enabled)) {
                out.add(new ResolvedTab(t.postType, t.name, MainPageTabsUtils.getEffectiveTabLabel(MainActivity.this, t)));
            }
            return out;
        }

        // A source contributes items only while its toggle is on; a source that is on but hasn't
        // loaded yet is left out of the live map so merge() keeps (rather than prunes) its saved items.
        private void collectSource(java.util.Map<Integer, List<MainPageTabInput>> live, java.util.Set<Integer> enabled,
                                   int source, boolean show, boolean loaded, List<MainPageTabInput> items) {
            if (show) {
                enabled.add(source);
                if (loaded) {
                    live.put(source, items);
                }
            }
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            List<ResolvedTab> resolved = resolvedTabs();
            if (position < 0 || position >= resolved.size()) {
                // Fallback if position is out of bounds, though getItemCount should prevent this.
                return generatePostFragment(SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_POPULAR, "");
            }
            ResolvedTab tab = resolved.get(position);
            return generatePostFragment(tab.postType, tab.name);
        }

        String getPageTitle(int position) {
            List<ResolvedTab> resolved = resolvedTabs();
            if (position < 0 || position >= resolved.size()) {
                return "";
            }
            return resolved.get(position).title;
        }

        private static class ResolvedTab {
            final int postType;
            final String name;
            final String title;

            ResolvedTab(int postType, String name, String title) {
                this.postType = postType;
                this.name = name;
                this.title = title;
            }
        }

        public void setFavoriteMultiReddits(List<MultiReddit> favoriteMultiReddits) {
            this.favoriteMultiReddits = favoriteMultiReddits;
            favoriteMultiRedditsLoaded = true;
            refreshTabs();
        }

        public void setMultiReddits(List<MultiReddit> multiReddits) {
            this.multiReddits = multiReddits;
            multiRedditsLoaded = true;
            refreshTabs();
        }

        public void setFavoriteUsersMultiReddits(List<MultiReddit> favoriteUsersMultiReddits) {
            this.favoriteUsersMultiReddits = favoriteUsersMultiReddits;
            favoriteUsersMultiRedditsLoaded = true;
            refreshTabs();
        }

        public void setUsersMultiReddits(List<MultiReddit> usersMultiReddits) {
            this.usersMultiReddits = usersMultiReddits;
            usersMultiRedditsLoaded = true;
            refreshTabs();
        }

        public void setFavoriteSubscribedSubreddits(List<SubscribedSubredditData> favoriteSubscribedSubreddits) {
            this.favoriteSubscribedSubreddits = favoriteSubscribedSubreddits;
            favoriteSubscribedSubredditsLoaded = true;
            refreshTabs();
        }

        public void setSubscribedSubreddits(List<SubscribedSubredditData> subscribedSubreddits) {
            this.subscribedSubreddits = subscribedSubreddits;
            subscribedSubredditsLoaded = true;
            refreshTabs();
        }

        private Fragment generatePostFragment(int postType, String name) {
            Fragment fragment = buildPostFragment(postType, name);
            // The tab being built is the one the user left, so hand it the feed record. applyTo is
            // one-shot: the pager builds the neighbouring page as well, and a rebuilt adapter would
            // otherwise replay the restore onto a feed the user never left.
            if (resumeTabKey != null
                    && resumeTabKey.equals(MainPageTabsUtils.userKey(postType, name))
                    && fragment.getArguments() != null) {
                resumeFeed.applyTo(fragment.getArguments());
            }
            return fragment;
        }

        private Fragment buildPostFragment(int postType, String name) {
            if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_HOME) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, accountName.equals(Account.ANONYMOUS_ACCOUNT) ? PostType.ANONYMOUS_FRONT_PAGE : PostType.FRONT_PAGE);
                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_ALL) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                bundle.putString(PostFragment.EXTRA_NAME, "all");
                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                bundle.putString(PostFragment.EXTRA_NAME, name);
                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putString(PostFragment.EXTRA_NAME, name);
                boolean isAnonymousLocalMulti = accountName.equals(Account.ANONYMOUS_ACCOUNT)
                        && name != null && name.startsWith("/user/-/m/");
                bundle.putInt(PostFragment.EXTRA_POST_TYPE,
                        isAnonymousLocalMulti ? PostType.ANONYMOUS_MULTIREDDIT : PostType.MULTIREDDIT);
                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_USER) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.USER);
                bundle.putString(PostFragment.EXTRA_USER_NAME, name);
                bundle.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_SUBMITTED);
                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_UPVOTED
                    || postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED
                    || postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_HIDDEN
                    || postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_SAVED) {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.USER);
                bundle.putString(PostFragment.EXTRA_USER_NAME, accountName);
                bundle.putBoolean(PostFragment.EXTRA_DISABLE_READ_POSTS, true);

                if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_UPVOTED) {
                    bundle.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_UPVOTED);
                } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED) {
                    bundle.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_DOWNVOTED);
                } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_HIDDEN) {
                    bundle.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_HIDDEN);
                } else {
                    bundle.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_SAVED);
                }

                fragment.setArguments(bundle);
                return fragment;
            } else if (postType == SharedPreferencesUtils.MAIN_PAGE_TAB_POST_TYPE_SAVED_COMMENTS
                    && !accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                CommentsListingFragment fragment = new CommentsListingFragment();
                Bundle bundle = new Bundle();
                bundle.putString(CommentsListingFragment.EXTRA_USERNAME, accountName);
                bundle.putBoolean(CommentsListingFragment.EXTRA_ARE_SAVED_COMMENTS, true);
                fragment.setArguments(bundle);
                return fragment;
            } else {
                PostFragment fragment = new PostFragment();
                Bundle bundle = new Bundle();
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                bundle.putString(PostFragment.EXTRA_NAME, "popular");
                fragment.setArguments(bundle);
                return fragment;
            }
        }

        @Override
        public int getItemCount() {
            return resolvedTabs().size();
        }

        // Content-based stable ids: a fragment's identity is its tab (type + name), NOT its index.
        // The dynamic tabs load async and reshuffle the list as each source arrives; with position-
        // based ids ViewPager2 would lose track of the current page and drift off the first tab.
        // Keying on content lets it keep the current page (e.g. Home stays first, so it stays put).
        // Derived from the key, never counted out: the ids outlive this adapter in the saved state
        // a recreated activity restores its fragments from. See MainPageTabsUtils#stableTabId.
        private long idForKey(String key) {
            return MainPageTabsUtils.stableTabId(key);
        }

        @Override
        public long getItemId(int position) {
            List<ResolvedTab> resolved = resolvedTabs();
            if (position < 0 || position >= resolved.size()) {
                return RecyclerView.NO_ID;
            }
            ResolvedTab tab = resolved.get(position);
            return idForKey(MainPageTabsUtils.userKey(tab.postType, tab.name));
        }

        /** The user key of the tab at {@code position}, or null if there is no such tab. */
        @Nullable
        String userKeyAtPosition(int position) {
            List<ResolvedTab> resolved = resolvedTabs();
            if (position < 0 || position >= resolved.size()) {
                return null;
            }
            ResolvedTab tab = resolved.get(position);
            return MainPageTabsUtils.userKey(tab.postType, tab.name);
        }

        /** Position of the tab with this user key, or -1 while it is not in the list. */
        int positionOfUserKey(String userKey) {
            List<ResolvedTab> resolved = resolvedTabs();
            for (int i = 0; i < resolved.size(); i++) {
                ResolvedTab tab = resolved.get(i);
                if (userKey.equals(MainPageTabsUtils.userKey(tab.postType, tab.name))) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public boolean containsItem(long itemId) {
            for (ResolvedTab tab : resolvedTabs()) {
                if (idForKey(MainPageTabsUtils.userKey(tab.postType, tab.name)) == itemId) {
                    return true;
                }
            }
            return false;
        }

        // Fragments are stored in the FragmentManager under "f" + getItemId(position). Our item ids
        // are content-based (not the position), so lookups must go through getItemId — never "f" +
        // position, which is only correct while the id/position mapping is the identity.
        @Nullable
        private Fragment rawFragmentAtPosition(int position) {
            if (fragmentManager == null || position < 0 || position >= getItemCount()) {
                return null;
            }
            return fragmentManager.findFragmentByTag("f" + getItemId(position));
        }

        @Nullable
        private PostFragment getCurrentFragment() {
            Fragment fragment = rawFragmentAtPosition(binding.includedAppBar.viewPagerMainActivity.getCurrentItem());
            if (fragment instanceof PostFragment) {
                return (PostFragment) fragment;
            }
            return null;
        }

        @Nullable
        private Fragment getCurrentRawFragment() {
            return rawFragmentAtPosition(binding.includedAppBar.viewPagerMainActivity.getCurrentItem());
        }

        @Nullable
        private PostFragment getFragmentAtPosition(int position) {
            Fragment fragment = rawFragmentAtPosition(position);
            if (fragment instanceof PostFragment) {
                return (PostFragment) fragment;
            }
            return null;
        }

        @Nullable
        private Fragment getRawFragmentAtPosition(int position) {
            return rawFragmentAtPosition(position);
        }

        boolean handleKeyDown(int keyCode) {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                return currentFragment.handleKeyDown(keyCode);
            }
            return false;
        }

        @PostType
        int getCurrentPostType() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                return currentFragment.getPostType();
            }
            return PostType.SUBREDDIT;
        }

        void changeSortType(SortType sortType) {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.changeSortType(sortType);
            }
            displaySortTypeInToolbar();
        }

        public void refresh() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.refresh();
                return;
            }
            Fragment rawFragment = getCurrentRawFragment();
            if (rawFragment instanceof CommentsListingFragment) {
                ((CommentsListingFragment) rawFragment).refresh();
            }
        }

        void changeNSFW(boolean nsfw) {
            for (int i = 0; i < getItemCount(); i++) {
                Fragment fragment = rawFragmentAtPosition(i);
                if (fragment instanceof PostFragment) {
                    ((PostFragment) fragment).changeNSFW(nsfw);
                }
            }
        }

        void changePostLayout(int postLayout) {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.changePostLayout(postLayout);
            }
        }

        void goBackToTop() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.goBackToTop();
                return;
            }
            Fragment rawFragment = getCurrentRawFragment();
            if (rawFragment instanceof CommentsListingFragment) {
                ((CommentsListingFragment) rawFragment).goBackToTop();
            }
        }

        void displaySortTypeInToolbar() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                SortType sortType = currentFragment.getSortType();
                Utils.displaySortTypeInToolbar(sortType, binding.includedAppBar.toolbar);
            }
        }

        void hideReadPosts() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.hideReadPosts();
            }
        }

        void filterPosts() {
            PostFragment currentFragment = getCurrentFragment();
            if (currentFragment != null) {
                currentFragment.filterPosts();
            }
        }
    }
}
