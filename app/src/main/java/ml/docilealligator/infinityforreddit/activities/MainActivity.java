package ml.docilealligator.infinityforreddit.activities;

import static androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO;
import static androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_ENTER_ALWAYS;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL;
import static com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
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
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.OnApplyWindowInsetsListener;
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
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Named;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface;
import ml.docilealligator.infinityforreddit.RedditDataRoomDatabase;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.account.AccountViewModel;
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter;
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.NavigationDrawerRecyclerViewMergedAdapter;
import ml.docilealligator.infinityforreddit.apis.RedditAPI;
import ml.docilealligator.infinityforreddit.asynctasks.AccountManagement;
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit;
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubscribedThings;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTypeBottomSheetFragment;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import ml.docilealligator.infinityforreddit.databinding.ActivityMainBinding;
import ml.docilealligator.infinityforreddit.events.ChangeHideFabInPostFeedEvent;
import ml.docilealligator.infinityforreddit.events.ChangeHideKarmaEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNavigationDrawerSectionsEvent;
import ml.docilealligator.infinityforreddit.events.ChangeRequireAuthToAccountSectionEvent;
import ml.docilealligator.infinityforreddit.events.ChangeShowAvatarOnTheRightInTheNavigationDrawerEvent;
import ml.docilealligator.infinityforreddit.events.NewUserLoggedInEvent;
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent;
import ml.docilealligator.infinityforreddit.events.ShowThumbnailOnTheLeftInCompactLayoutEvent;
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent;
import ml.docilealligator.infinityforreddit.feed.MainFeed;
import ml.docilealligator.infinityforreddit.feed.MainFeedSettings;
import ml.docilealligator.infinityforreddit.fragments.PostFragment;
import ml.docilealligator.infinityforreddit.message.FetchMessage;
import ml.docilealligator.infinityforreddit.message.InboxCount;
import ml.docilealligator.infinityforreddit.message.ReadMessage;
import ml.docilealligator.infinityforreddit.multireddit.FetchMyMultiReddits;
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit;
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.post.PostPagingSource;
import ml.docilealligator.infinityforreddit.post.PostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification;
import ml.docilealligator.infinityforreddit.readpost.ReadPostType;
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils;
import ml.docilealligator.infinityforreddit.resume.FeedResumeState;
import ml.docilealligator.infinityforreddit.resume.Restorable;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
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
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesLiveDataKt;
import ml.docilealligator.infinityforreddit.utils.FloatingButtonAction;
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
    // Resume where I left off: the name of the MainFeed the user was on.
    private static final String STATE_RESUME_FEED = "RMF";
    /** Whether the bottom app bar was scrolled away. See {@link #saveResumeState}. */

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
    RedditDataRoomDatabase mRedditDataRoomDatabase;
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
    @Named("post_layout")
    SharedPreferences mPostLayoutSharedPreferences;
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
    @SuppressWarnings("NullAway.Init")
    private NavigationDrawerRecyclerViewMergedAdapter adapter;
    private FloatingActionButton fab;
    // Tracks the AppBar collapsed/expanded state so it can be persisted across rotation;
    // without this the AppBar resets to expanded on recreate, pushing the post feed down.
    private boolean mAppBarCollapsed = false;
    // Suppression window: set when restoring a rotation where the bottom bar was hidden.
    // While set, all "show" paths (ViewPager onPageSelected, content-scroll-up callbacks
    // triggered by the programmatic scroll restore) are blocked so the bar/FAB stay hidden
    // to match the pre-rotation state. Cleared shortly after the restore settles.
    // Sticky record of whether the bottom app bar is hidden. Landscape uses a navigation
    // rail (no bottom app bar), so we can't read translationY there; this field carries the
    // portrait hidden-state across the landscape intermediate so a P→L→P round trip keeps it.
    private boolean mFetchUserInfoSuccess = false;
    private boolean mFetchSubscriptionsSuccess = false;
    private boolean mFetchMultiredditsSuccess = false;
    private boolean mDrawerOnAccountSwitch = false;
    @Nullable
    private String mMessageFullname;
    @Nullable
    private String mNewAccountName;
    private final FeedResumeState resumeFeed = new FeedResumeState();
    /** The feeds the main page shows, in order; the first is the one the app opens on. */
    private List<MainFeed> feeds = Collections.singletonList(MainFeed.HOME);
    @Nullable
    private String resumeFeedName;
    /**
     * The feed named by the last record that also carried a position, so a later capture with
     * nothing to say about the same feed can leave that record alone. See
     * {@link #saveResumeState}.
     */
    @Nullable
    private String lastCapturedFeedName;
    private boolean hideFab;
    private int mBackButtonAction;
    private int fabOption;
    private ActivityMainBinding binding;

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

        if (savedInstanceState == null) {
            ml.docilealligator.infinityforreddit.update.UpdateUi.checkAutomatically(this);
        }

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

        fab = findViewById(R.id.fab_main_activity);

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

                    setMargins(fab,
                            BaseActivity.IGNORE_MARGIN,
                            BaseActivity.IGNORE_MARGIN,
                            (int) Utils.convertDpToPixel(16,
                            MainActivity.this) + allInsets.right,
                                    (int) Utils.convertDpToPixel(16, MainActivity.this) + allInsets.bottom);

                    binding.includedAppBar.viewPagerMainActivity.setPadding(allInsets.left, 0, allInsets.right, 0);

                    setMargins(binding.includedAppBar.toolbar,
                            allInsets.left,
                            allInsets.top,
                            allInsets.right,
                            BaseActivity.IGNORE_MARGIN);

                    binding.navDrawerFooterMainActivity.setPadding(0, 0, 0, allInsets.bottom);
                    return insets;
                }
            });

        } else {
            binding.drawerLayout.setStatusBarBackgroundColor(mCustomThemeWrapper.getColorPrimaryDark());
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

        // MainActivity is the only activity that survives a trip to Settings, so this has to
        // track the preference rather than being read once.
        SharedPreferencesLiveDataKt.stringLiveData(mSharedPreferences, SharedPreferencesUtils.MAIN_PAGE_BACK_BUTTON_ACTION, "0")
                .observe(this, action -> mBackButtonAction = Integer.parseInt(action));

        fragmentManager = getSupportFragmentManager();

        if (savedInstanceState != null) {
            mFetchUserInfoSuccess = savedInstanceState.getBoolean(FETCH_USER_INFO_STATE);
            mFetchSubscriptionsSuccess = savedInstanceState.getBoolean(FETCH_SUBSCRIPTIONS_STATE);
            mFetchMultiredditsSuccess = savedInstanceState.getBoolean(FETCH_MULTIREDDITS_STATE);
            mDrawerOnAccountSwitch = savedInstanceState.getBoolean(DRAWER_ON_ACCOUNT_SWITCH_STATE);
            mMessageFullname = savedInstanceState.getString(MESSAGE_FULLNAME_STATE);
            mNewAccountName = savedInstanceState.getString(NEW_ACCOUNT_NAME_STATE);
            mAppBarCollapsed = savedInstanceState.getBoolean(APP_BAR_COLLAPSED_STATE, false);
            if (mAppBarCollapsed) {
                // Restore the collapsed AppBar without animation so the post feed isn't pushed
                // down by the re-expanded toolbar on rotation.
                binding.includedAppBar.appbarLayoutMainActivity.setExpanded(false, false);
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
                } else if (currentFeed() != feeds.get(0)) {
                    showFeed(feeds.get(0));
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
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // The pager restores its feed after onCreate, without reporting it as a page change.
        if (sectionsPagerAdapter != null) {
            displayFeedNameInToolbar();
        }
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

    @Override
    protected void applyCustomTheme() {
        int backgroundColor = mCustomThemeWrapper.getBackgroundColor();
        binding.drawerLayout.setBackgroundColor(backgroundColor);
        binding.navigationViewMainActivity.setBackgroundColor(backgroundColor);
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(binding.includedAppBar.appbarLayoutMainActivity, binding.includedAppBar.collapsingToolbarLayoutMainActivity, binding.includedAppBar.toolbar);
        applyFABTheme(fab);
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
                        mExecutor, new Handler(), mNewAccountName, newAccount -> {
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

    @ExperimentalBadgeUtils
    private void bindView() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        bindFab();
        bindNavigationDrawerAndTabs();
    }

    // Sets up the floating action button: its icon, what it does, and where it sits.
    @ExperimentalBadgeUtils
    private void bindFab() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        fabOption = FloatingButtonAction.mainActivity(mSharedPreferences, mBottomAppBarSharedPreference);
        switch (fabOption) {
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_REFRESH:
                fab.setImageResource(R.drawable.ic_refresh_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_refresh));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE:
                fab.setImageResource(R.drawable.ic_sort_toolbar_24dp);
                fab.setContentDescription(getString(R.string.content_description_change_sort_type));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT:
                fab.setImageResource(R.drawable.ic_post_layout_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_change_post_layout));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SEARCH:
                fab.setImageResource(R.drawable.ic_search_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_search));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT:
                fab.setImageResource(R.drawable.ic_subreddit_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_go_to_subreddit));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_USER:
                fab.setImageResource(R.drawable.ic_user_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_go_to_user));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS:
                if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    fab.setImageResource(R.drawable.ic_filter_day_night_24dp);
                    fabOption = SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS;
                    fab.setContentDescription(getString(R.string.content_description_filter_posts));
                } else {
                    fab.setImageResource(R.drawable.ic_hide_read_posts_day_night_24dp);
                    fab.setContentDescription(getString(R.string.content_description_hide_read_posts));
                }
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS:
                fab.setImageResource(R.drawable.ic_filter_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_filter_posts));
                break;
            case SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_TOP:
                fab.setImageResource(R.drawable.ic_keyboard_double_arrow_up_day_night_24dp);
                fab.setContentDescription(getString(R.string.content_description_go_to_top));
                break;
            default:
                if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    fab.setImageResource(R.drawable.ic_filter_day_night_24dp);
                    fabOption = SharedPreferencesUtils.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS;
                    fab.setContentDescription(getString(R.string.content_description_filter_posts));
                } else {
                    fab.setImageResource(R.drawable.ic_add_day_night_24dp);
                    fab.setContentDescription(getString(R.string.content_description_submit_post));
                }
                break;
        }
        fab.setOnClickListener(view -> {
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
        fab.setOnLongClickListener(view -> {
            FABMoreOptionsBottomSheetFragment fabMoreOptionsBottomSheetFragment= new FABMoreOptionsBottomSheetFragment();
            Bundle bundle = new Bundle();
            bundle.putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, accountName.equals(Account.ANONYMOUS_ACCOUNT));
            fabMoreOptionsBottomSheetFragment.setArguments(bundle);
            fabMoreOptionsBottomSheetFragment.show(getSupportFragmentManager(), fabMoreOptionsBottomSheetFragment.getTag());
            return true;
        });
        fab.setVisibility(hideFab ? View.GONE : View.VISIBLE);

    }

    // The Settings row, pinned below the scrolling drawer list.
    private void bindNavigationDrawerFooter() {
        binding.navDrawerFooterDividerMainActivity.setBackgroundColor(mCustomThemeWrapper.getDividerColor());
        binding.navDrawerSettingsMainActivity.textViewItemNavDrawerMenuItem.setText(R.string.settings);
        binding.navDrawerSettingsMainActivity.textViewItemNavDrawerMenuItem.setTextColor(mCustomThemeWrapper.getPrimaryTextColor());
        binding.navDrawerSettingsMainActivity.imageViewItemNavDrawerMenuItem.setImageResource(R.drawable.ic_settings_day_night_24dp);
        binding.navDrawerSettingsMainActivity.imageViewItemNavDrawerMenuItem.setColorFilter(
                mCustomThemeWrapper.getPrimaryIconColor(), android.graphics.PorterDuff.Mode.SRC_IN);
        binding.navDrawerSettingsMainActivity.getRoot().setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
            binding.drawerLayout.closeDrawers();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Back from a subreddit page: pick up the one just visited.
        refreshRecents();
    }

    private void refreshRecents() {
        if (adapter == null) {
            return;
        }
        int limit = SharedPreferencesUtils.getInt(mNavigationDrawerSharedPreferences,
                SharedPreferencesUtils.RECENT_SUBREDDITS_LIMIT,
                String.valueOf(ml.docilealligator.infinityforreddit.recentsubreddits.RecentSubreddits.DEFAULT_LIMIT));
        adapter.setRecentSubreddits(ml.docilealligator.infinityforreddit.recentsubreddits.RecentSubreddits.visible(
                ml.docilealligator.infinityforreddit.recentsubreddits.RecentSubreddits.get(mSharedPreferences, accountName),
                limit));
    }

    @ExperimentalBadgeUtils
    private void bindNavigationDrawerAndTabs() {
        adapter = new NavigationDrawerRecyclerViewMergedAdapter(this, mSharedPreferences,
                mNsfwAndSpoilerSharedPreferences, mNavigationDrawerSharedPreferences, mSecuritySharedPreferences,
                mCustomThemeWrapper, accountName,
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
                        } else if (stringId == R.string.light_theme) {
                            mSharedPreferences.edit().putString(SharedPreferencesUtils.THEME_KEY, SharedPreferencesUtils.THEME_LIGHT).apply();
                            AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_NO);
                            mCustomThemeWrapper.setThemeType(CustomThemeWrapper.LIGHT);
                        } else if (stringId == R.string.dark_theme) {
                            mSharedPreferences.edit().putString(SharedPreferencesUtils.THEME_KEY, SharedPreferencesUtils.THEME_DARK).apply();
                            AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_YES);
                            if (mSharedPreferences.getBoolean(SharedPreferencesUtils.AMOLED_DARK_KEY, false)) {
                                mCustomThemeWrapper.setThemeType(CustomThemeWrapper.AMOLED);
                            } else {
                                mCustomThemeWrapper.setThemeType(CustomThemeWrapper.DARK);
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
                                    mExecutor, new Handler(), false, () -> {
                                        Intent anonymousIntent = new Intent(MainActivity.this, MainActivity.class);
                                        startActivity(anonymousIntent);
                                        finish();
                                    });
                        } else if (stringId == R.string.log_out) {
                            AccountManagement.switchToAnonymousMode(MainActivity.this, mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                                    mExecutor, new Handler(), true,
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
                    public void onFeedClick(MainFeed feed) {
                        showFeed(feed);
                        binding.drawerLayout.closeDrawers();
                    }

                    @Override
                    public void onSubscribedSubredditClick(String subredditName) {
                        Intent intent = new Intent(MainActivity.this, ViewSubredditDetailActivity.class);
                        intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subredditName);
                        startActivity(intent);
                    }

                    @Override
                    public void onRecentPinToggle(String name, int type, boolean pin) {
                        ml.docilealligator.infinityforreddit.recentsubreddits.RecentSubreddits.setPinned(
                                mSharedPreferences, accountName, name, type, pin);
                        refreshRecents();
                    }

                    @Override
                    public void onRecentDismiss(String name, int type) {
                        ml.docilealligator.infinityforreddit.recentsubreddits.RecentSubreddits.remove(
                                mSharedPreferences, accountName, name, type);
                        refreshRecents();
                    }

                    @Override
                    public void onRecentUserClick(String username) {
                        Intent intent = new Intent(MainActivity.this, ViewUserDetailActivity.class);
                        intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, username);
                        startActivity(intent);
                    }

                    @Override
                    public void onAccountClick(@NonNull String accountName) {
                        AccountManagement.switchAccount(mRedditDataRoomDatabase, mCurrentAccountSharedPreferences,
                                mExecutor, new Handler(), accountName, newAccount -> {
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
        SharedPreferencesLiveDataKt.booleanLiveData(mSharedPreferences,
                        SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false)
                .observe(this, enabled -> adapter.setResumeWhereILeftOff(enabled));
        bindNavigationDrawerFooter();
        binding.navDrawerRecyclerViewMainActivity.setLayoutManager(new LinearLayoutManagerBugFixed(this));
        binding.navDrawerRecyclerViewMainActivity.setAdapter(adapter.getConcatAdapter());

        feeds = MainFeedSettings.visible(mNavigationDrawerSharedPreferences);
        sectionsPagerAdapter = new SectionsPagerAdapter(this);
        binding.includedAppBar.viewPagerMainActivity.setAdapter(sectionsPagerAdapter);
        // The feeds are picked from the navigation drawer.
        binding.includedAppBar.viewPagerMainActivity.setUserInputEnabled(false);
        showResumedFeed();

        binding.includedAppBar.viewPagerMainActivity.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (!hideFab) {
                    fab.show();
                }
                displayFeedNameInToolbar();
                sectionsPagerAdapter.displaySortTypeInToolbar();
                // The feed is half of what this screen records, and changing it moves no activity,
                // so nothing would otherwise write it down until the next transition.
                ResumeState.noteStateChanged(MainActivity.this);
            }
        });

        displayFeedNameInToolbar();
        handleGoHomeIntent(getIntent());

        loadSubscriptions();
        loadMultiReddits();

        subscribedSubredditViewModel = new ViewModelProvider(this,
                new SubscribedSubredditViewModel.Factory(mRedditDataRoomDatabase, accountName))
                .get(SubscribedSubredditViewModel.class);
        subscribedSubredditViewModel.getAllSubscribedSubreddits().observe(this, adapter::setSubscribedSubreddits);
        subscribedSubredditViewModel.getAllFavoriteSubscribedSubreddits().observe(this,
                adapter::setFavoriteSubscribedSubreddits);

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
                                    new Handler(),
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
                            InsertMultireddit.insertMultireddits(mExecutor, new Handler(), mRedditDataRoomDatabase,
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
        }
    }

    @ExperimentalBadgeUtils
    private void setInboxCount(int inboxCount) {
        if (adapter != null) {
            adapter.setInboxCount(inboxCount);
        }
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
        } else if (handlePostLayoutMenuItem(itemId)) {
            return true;
        }
        return false;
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
        if (!hideFab) {
            fab.show();
        }
    }

    @Override
    public void contentScrollDown() {
        if (!hideFab) {
            fab.hide();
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
            applyMainFeeds();
            // The number of Recents is one of these settings.
            refreshRecents();
        }
    }

    /** Follows a change to which feeds are offered, or in what order, without a restart. */
    private void applyMainFeeds() {
        List<MainFeed> updated = MainFeedSettings.visible(mNavigationDrawerSharedPreferences);
        if (sectionsPagerAdapter == null || updated.equals(feeds)) {
            return;
        }
        MainFeed shown = currentFeed();
        feeds = updated;
        sectionsPagerAdapter.notifyDataSetChanged();
        binding.includedAppBar.viewPagerMainActivity.setCurrentItem(Math.max(0, feeds.indexOf(shown)), false);
        displayFeedNameInToolbar();
    }

    @Subscribe
    public void onChangeHideFabInPostFeed(ChangeHideFabInPostFeedEvent event) {
        hideFab = event.hideFabInPostFeed;
        fab.setVisibility(hideFab ? View.GONE : View.VISIBLE);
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
     * Record which feed the user was on, where in it they were, and whether the bottom bar was
     * scrolled away.
     *
     * <p>The feed and the position are not the same kind of fact. The feed is one this screen always
     * knows; the position depends on a feed that may still be loading. Requiring both used to lose
     * the feed as well: switching to Popular and leaving before it finished loading wrote nothing,
     * so the last good record -- Home -- stood, and the app reopened on Home.
     *
     * <p>So a feed with no position is recorded, but only when it is a different feed from the one
     * the last good record named. Re-recording the same feed without its position is the case the
     * old rule was really guarding: it would throw away a position that is still true, which is how
     * a capture during startup used to scroll the user back to the top of the feed they left.
     */
    @Override
    public void saveResumeState(@NonNull Bundle out) {
        if (sectionsPagerAdapter == null || binding == null) {
            return;
        }
        String feedName = currentFeed().name();
        PostFragment currentFragment = sectionsPagerAdapter.getCurrentFragment();
        boolean captured = currentFragment != null && currentFragment.captureResumeState(out);
        if (!captured && feedName.equals(lastCapturedFeedName)) {
            return;
        }
        out.putString(STATE_RESUME_FEED, feedName);
        if (captured) {
            lastCapturedFeedName = feedName;
            saveResumeAppBarOffset(out);
        } else {
            // The record just written carries no position, so there is none left to protect. Left
            // pointing at the feed it used to name, this would refuse the next feed-only capture and
            // resume onto a feed the user had already moved away from.
            lastCapturedFeedName = null;
        }
    }

    @Override
    public void restoreResumeState(@NonNull Bundle state) {
        resumeFeedName = state.getString(STATE_RESUME_FEED);
        resumeFeed.read(state);
        // The feed this record names is the one whose position it carries, so a capture that cannot
        // describe that same feed must not overwrite it. Without this the first capture of the new
        // session -- a pause before the restored feed has settled -- would do exactly that. A
        // record that carried no position leaves this null: there is nothing to protect.
        lastCapturedFeedName = resumeFeed.isPending() ? resumeFeedName : null;
        // Without this the feed comes back at the right adapter position but pushed down by the
        // part of the toolbar that was scrolled off when the user left -- every row off by the same
        // constant, which is the same failure the rotation path guards against above.
        restoreResumeAppBarOffset(state, binding.includedAppBar.appbarLayoutMainActivity,
                binding.includedAppBar.viewPagerMainActivity);
    }

    /** Move to the feed a resume asked for. */
    private void showResumedFeed() {
        for (MainFeed feed : feeds) {
            if (feed.name().equals(resumeFeedName)) {
                binding.includedAppBar.viewPagerMainActivity.setCurrentItem(feeds.indexOf(feed), false);
            }
        }
    }

    private MainFeed currentFeed() {
        return feeds.get(binding.includedAppBar.viewPagerMainActivity.getCurrentItem());
    }

    /** Shows a feed, or the first one when the user has hidden it. */
    private void showFeed(MainFeed feed) {
        binding.includedAppBar.viewPagerMainActivity.setCurrentItem(Math.max(0, feeds.indexOf(feed)), false);
        binding.includedAppBar.appbarLayoutMainActivity.setExpanded(true, false);
    }

    private void displayFeedNameInToolbar() {
        setTitle(currentFeed().getTitle());
    }

    private void handleGoHomeIntent(Intent intent) {
        if (intent.getBooleanExtra(EXTRA_GO_HOME, false)) {
            showFeed(MainFeed.HOME);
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
        GoToDialogs.goToSubreddit(this, binding.includedAppBar.coordinatorLayoutMainActivity, mRetrofit, mOauthRetrofit,
                mExecutor, mCustomThemeWrapper, mNsfwAndSpoilerSharedPreferences);
    }

    private void goToUser() {
        GoToDialogs.goToUser(this, binding.includedAppBar.coordinatorLayoutMainActivity);
    }



    @Override
    public void markPostAsRead(Post post) {
        int readPostsLimit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences);
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.getId(), ReadPostType.READ_POSTS, readPostsLimit);
    }

    private class SectionsPagerAdapter extends FragmentStateAdapter {
        SectionsPagerAdapter(FragmentActivity fa) {
            super(fa);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            MainFeed feed = feeds.get(position);
            PostFragment fragment = new PostFragment();
            Bundle bundle = new Bundle();
            String subredditName = feed.getSubredditName();
            if (subredditName == null) {
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, accountName.equals(Account.ANONYMOUS_ACCOUNT) ? PostType.ANONYMOUS_FRONT_PAGE : PostType.FRONT_PAGE);
            } else {
                bundle.putInt(PostFragment.EXTRA_POST_TYPE, PostType.SUBREDDIT);
                bundle.putString(PostFragment.EXTRA_NAME, subredditName);
            }
            // The feed being built is the one the user left, so hand it the feed record. applyTo is
            // one-shot, so a rebuilt adapter does not replay the restore onto a feed the user never
            // left.
            if (feed.name().equals(resumeFeedName)) {
                resumeFeed.applyTo(bundle);
            }
            fragment.setArguments(bundle);
            return fragment;
        }

        @Override
        public int getItemCount() {
            return feeds.size();
        }

        // The ids belong to the feeds rather than to their positions, so a feed keeps its fragment
        // when the user reorders or hides the others.
        @Override
        public long getItemId(int position) {
            return feeds.get(position).ordinal();
        }

        @Override
        public boolean containsItem(long itemId) {
            for (MainFeed feed : feeds) {
                if (feed.ordinal() == itemId) {
                    return true;
                }
            }
            return false;
        }

        // FragmentStateAdapter stores fragments in the FragmentManager under "f" + item id.
        @Nullable
        private Fragment rawFragmentAtPosition(int position) {
            if (fragmentManager == null) {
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
