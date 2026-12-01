package ml.docilealligator.infinityforreddit;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;
import com.evernote.android.state.StateSaver;
import com.livefront.bridge.Bridge;
import com.livefront.bridge.SavedStateHandler;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Named;
import ml.docilealligator.infinityforreddit.account.AccountSettingsMigration;
import ml.docilealligator.infinityforreddit.account.AnonymousAccountRename;
import ml.docilealligator.infinityforreddit.activities.LockScreenActivity;
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper;
import ml.docilealligator.infinityforreddit.events.ChangeAppLockEvent;
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent;
import ml.docilealligator.infinityforreddit.events.ToggleSecureModeEvent;
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia;
import ml.docilealligator.infinityforreddit.postfilter.PostFilterBlockRecorder;
import ml.docilealligator.infinityforreddit.randomsubreddit.RandomSubredditRepository;
import ml.docilealligator.infinityforreddit.reminder.ReminderManager;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
import ml.docilealligator.infinityforreddit.user.UserTags;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

public class Infinity extends Application implements DefaultLifecycleObserver {
    // Application-context accessor for static helpers that have no Context of their own (e.g.
    // SavedPostCache). Set as early as possible in onCreate().
    @Nullable
    private static Infinity instance;

    @Nullable
    public static android.content.Context getAppContext() {
        return instance == null ? null : instance.getApplicationContext();
    }

    private AppComponent mAppComponent;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    // Written only from ConnectivityManager's callback thread, which delivers every callback
    // serially; volatile so the initial value set here is visible to it.
    private volatile int lastConnectedNetwork = Utils.NETWORK_TYPE_OTHER;
    private boolean appLock;
    private long appLockTimeout;
    private boolean canStartLockScreenActivity = false;
    private boolean isSecureMode;
    @Inject
    public RedditDataRoomDatabase mRedditDataRoomDatabase;
    @Inject
    @Named("default")
    SharedPreferences mSharedPreferences;
    @Inject
    @Named("current_account")
    SharedPreferences mCurrentAccountSharedPreferences;
    @Inject
    @Named("security")
    SharedPreferences mSecuritySharedPreferences;
    @Inject
    @Named("internal")
    SharedPreferences mInternalSharedPreferences;
    @Inject
    @Named("user_tags")
    SharedPreferences mUserTagsSharedPreferences;
    @Inject
    RedditDataRoomDatabase redditDataRoomDatabase;
    @Inject
    CustomThemeWrapper customThemeWrapper;
    @Inject
    Executor executor;
    @Inject
    RandomSubredditRepository randomSubredditRepository;
    @Inject
    ReminderManager reminderManager;

    /**
     * Held in fields on purpose: SharedPreferences keeps only a weak reference to its listeners, so
     * a lambda passed inline would be collected and the mirror would quietly stop updating.
     */
    private final SharedPreferences.OnSharedPreferenceChangeListener shortClipPreferenceListener =
            (sharedPreferences, key) -> {
                if (SharedPreferencesUtils.PLAY_SHORT_CLIP_HOSTS_INLINE.equals(key)) {
                    refreshShortClipPreference();
                }
            };

    /**
     * The setting is per-account, and switching accounts finishes the activities without restarting
     * the process, so nothing else would re-read it: the mirror would keep answering with the
     * previous account's choice until the app was killed.
     */
    private final SharedPreferences.OnSharedPreferenceChangeListener currentAccountListener =
            (sharedPreferences, key) -> {
                if (SharedPreferencesUtils.ACCOUNT_NAME.equals(key)) {
                    refreshShortClipPreference();
                }
            };

    private void refreshShortClipPreference() {
        ShortClipHostUtils.setInlinePlaybackEnabled(mSharedPreferences.getBoolean(
                SharedPreferencesUtils.PLAY_SHORT_CLIP_HOSTS_INLINE, true));
    }

    @Override
    public void onCreate() {
        super.onCreate();

        instance = this;

        mAppComponent = DaggerAppComponent.factory()
                .create(this);

        mAppComponent.inject(this);

        APIUtils.initConfigurableFields(this);

        // ParsePost is static and has no SharedPreferences of its own, so the one setting it needs
        // is mirrored onto ShortClipHostUtils instead of threaded through its eleven call sites.
        // Seeded here and kept current by a listener, so a change takes effect on the next parse
        // without anything having to re-read the preference.
        refreshShortClipPreference();
        mSharedPreferences.registerOnSharedPreferenceChangeListener(shortClipPreferenceListener);
        mCurrentAccountSharedPreferences.registerOnSharedPreferenceChangeListener(currentAccountListener);

        appLock = mSecuritySharedPreferences.getBoolean(SharedPreferencesUtils.APP_LOCK, false);
        appLockTimeout = SharedPreferencesUtils.getLong(mSecuritySharedPreferences, SharedPreferencesUtils.APP_LOCK_TIMEOUT, "600000");
        isSecureMode = mSecuritySharedPreferences.getBoolean(SharedPreferencesUtils.SECURE_MODE, false);

        // The user tags are read on every author bind, so the store is static and given its
        // account-scoped file here rather than threaded through every adapter that shows a name.
        UserTags.install(mUserTagsSharedPreferences);

        // Give the block recorder somewhere to write. Until this runs it silently drops what it is
        // told, which is what keeps PostFilter.isPostAllowed callable from unit tests with no setup.
        PostFilterBlockRecorder.install(executor,
                blocks -> redditDataRoomDatabase.postFilterBlockedSubredditDao().upsertAll(blocks));

        // The anonymous account is stored as ".anonymous" rather than "-" now, so that a username
        // column and a preference key spell it the same way. The rows are handled by a Room
        // migration; this is the current-account name and the one key that encoded the old
        // spelling. First, because everything below reads settings through the account name.
        AnonymousAccountRename.migrate(this);

        // One-time migration: every per-account setting moves onto the single AccountScope key
        // scheme, retiring the five conventions that grew up around it. Also runs the removal of
        // "Forever Disable NSFW", which has to follow it to write canonical keys, and the swap that
        // turned the swipe actions from gesture-named to side-named, which has to precede the
        // first feed reading them.
        AccountSettingsMigration.migrate(this, mInternalSharedPreferences, executor,
                redditDataRoomDatabase);


        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPreCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
                // Pre-created where the platform has it: this runs before the activity's own
                // onCreate, so a screen is on the recorded stack before anything it does there.
                ResumeState.recordCreated(activity);
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle bundle) {
                applySecureMode(activity);
                // And again here, because the Pre callbacks above are API 29 and the framework
                // simply never dispatches them below that -- minSdk is 24. Without this the live
                // stack stayed empty on Android 7 through 9, so nothing was ever recorded and
                // "Resume where I left off" did nothing at all on those releases, silently.
                // recordCreated ignores an activity it already holds, so on 29+ this is a no-op.
                ResumeState.recordCreated(activity);
                // And this one only here: it reads the screen's window, which installs the decor,
                // and doing that before the activity's own onCreate has applied the theme would
                // settle the decor on the wrong one.
                ResumeState.noteContentCreated(activity);
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                ResumeState.onActivityStarted();
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                // Again on every resume: the screens already open when secure mode is switched,
                // MainActivity above all, were created under the old setting.
                applySecureMode(activity);
                if (canStartLockScreenActivity && appLock
                        && System.currentTimeMillis() - mSecuritySharedPreferences.getLong(SharedPreferencesUtils.LAST_FOREGROUND_TIME, 0) >= appLockTimeout
                        && !(activity instanceof LockScreenActivity)) {
                    Intent intent = new Intent(activity, LockScreenActivity.class);
                    activity.startActivity(intent);
                }
                canStartLockScreenActivity = false;
                // The stack has settled with this screen on top. onActivityPaused below records
                // it one transition too early to be right on its own; see onActivityResumed.
                ResumeState.onActivityResumed(Infinity.this);
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
                // The earliest warning that the app may be going away. Dismissing from recents
                // delivers pause, stop and destroy in one burst and then kills the process, so the
                // snapshot is written here rather than waiting for onSaveInstanceState -- which
                // that path never calls at all.
                ResumeState.onActivityPaused(Infinity.this);
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                ResumeState.onActivityStopped(Infinity.this);
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle bundle) {

            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
                ResumeState.recordDestroyed(activity);
            }
        });

        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);

        Bridge.initialize(getApplicationContext(), new SavedStateHandler() {
            @Override
            public void saveInstanceState(@NonNull Object target, @NonNull Bundle state) {
                StateSaver.saveInstanceState(target, state);
            }

            @Override
            public void restoreInstanceState(@NonNull Object target, @Nullable Bundle state) {
                StateSaver.restoreInstanceState(target, state);
            }
        });

        EventBus.builder().addIndex(new EventBusIndex()).installDefaultEventBus();

        // Where resolved imgchest/imgbb albums are remembered between runs, so a post that is one
        // comes back as a full gallery rather than the single-tile placeholder it is parsed as.
        FetchImageHostMedia.init(getFilesDir());

        EventBus.getDefault().register(this);

        registerNetworkStatusCallback();

        reminderManager.checkAndSetAllAlarms();
    }

    /**
     * Data saving and autoplay-on-wifi follow whichever network is currently the default one.
     * ConnectivityManager.CONNECTIVITY_ACTION has been deprecated since API 28 and reports the
     * same transitions this callback does.
     */
    private void registerNetworkStatusCallback() {
        ConnectivityManager connectivityManager = getSystemService(ConnectivityManager.class);
        if (connectivityManager == null) {
            return;
        }

        connectivityManager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                postConnectedNetworkIfChanged();
            }

            @Override
            public void onLost(@NonNull Network network) {
                postConnectedNetworkIfChanged();
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                postConnectedNetworkIfChanged();
            }
        });
    }

    /**
     * onCapabilitiesChanged also fires for changes that leave the transport alone -- validation,
     * bandwidth estimates during an active transfer -- which the broadcast this replaces never
     * reported, so the type is read and compared here, on ConnectivityManager's callback thread,
     * rather than on the main thread. Only a transport that actually changed reaches the main
     * thread, which it has to: every ChangeNetworkStatusEvent subscriber reaches into an adapter
     * and refreshes a RecyclerView.
     */
    private void postConnectedNetworkIfChanged() {
        int connectedNetwork = Utils.getConnectedNetwork(getApplicationContext());
        if (connectedNetwork == lastConnectedNetwork) {
            return;
        }

        lastConnectedNetwork = connectedNetwork;
        mainHandler.post(() -> EventBus.getDefault().post(new ChangeNetworkStatusEvent(connectedNetwork)));
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        canStartLockScreenActivity = true;

        // Opportunistic and cheap: the cadence inside decides whether anything is actually
        // fetched, and a list a few days stale still picks, because every pick is validated
        // against the API at the moment it is made.
        randomSubredditRepository.refreshListsIfDue();
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        if (appLock) {
            mSecuritySharedPreferences.edit().putLong(SharedPreferencesUtils.LAST_FOREGROUND_TIME, System.currentTimeMillis()).apply();
        }
    }

    public AppComponent getAppComponent() {
        return mAppComponent;
    }

    public CustomThemeWrapper getCustomThemeWrapper() {
        return customThemeWrapper;
    }

    @Subscribe
    public void onToggleSecureModeEvent(ToggleSecureModeEvent secureModeEvent) {
        isSecureMode = secureModeEvent.isSecureMode;
    }

    /** Matches {@code activity}'s window to the secure-mode setting, in either direction. */
    public void applySecureMode(Activity activity) {
        Window window = activity.getWindow();
        boolean secure = (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0;
        // Only on a change: setting a window flag relays the window's attributes to the window
        // manager, and this runs on every resume.
        if (secure == isSecureMode) {
            return;
        }
        if (isSecureMode) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    @Subscribe
    public void onChangeAppLockEvent(ChangeAppLockEvent changeAppLockEvent) {
        appLock = changeAppLockEvent.appLock;
        appLockTimeout = changeAppLockEvent.appLockTimeout;
    }
}
