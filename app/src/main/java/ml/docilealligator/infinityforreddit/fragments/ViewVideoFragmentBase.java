package ml.docilealligator.infinityforreddit.fragments;

import static ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_BACK_INCREMENT_MS;
import static ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS;

import android.Manifest;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.MenuRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.util.Util;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector;
import androidx.media3.exoplayer.trackselection.TrackSelector;
import androidx.media3.ui.PlayerView;
import com.google.android.material.button.MaterialButton;
import com.google.common.collect.ImmutableList;
import javax.inject.Inject;
import javax.inject.Named;
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.AppComponent;
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PlaybackSpeedBottomSheetFragment;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.RotateButton;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.videoautoplay.DurationAwareSeekPlayer;
import ml.docilealligator.infinityforreddit.viewmodels.ViewGalleryViewModel;
import okhttp3.OkHttpClient;

/**
 * The video page shared by the Imgur and Reddit gallery viewers: one player with a rotate, speed,
 * mute, download and share bar. What differs between the two is only where the video comes from,
 * how it is described and how a download job is built, which the subclasses supply.
 */
public abstract class ViewVideoFragmentBase extends Fragment {

    public static final String EXTRA_INDEX = "EI";
    public static final String EXTRA_MEDIA_COUNT = "EMC";
    private static final int PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE = 0;
    private static final String IS_MUTE_STATE = "IMS";
    private static final String POSITION_STATE = "PS";
    private static final String PLAYBACK_SPEED_STATE = "PSS";
    private static final String ROTATION_STATE = "RS";

    protected AppCompatActivity activity;
    private ExoPlayer player;
    private DataSource.Factory dataSourceFactory;
    private boolean wasPlaying = false;
    private boolean isMute = false;
    private boolean isDownloading = false;
    private int playbackSpeed = 100;
    private Player.Listener playerListener;
    @Inject
    @Named("media3")
    OkHttpClient mOkHttpClient;
    @Inject
    @Named("default")
    SharedPreferences mSharedPreferences;
    @Inject
    VideoMuteManager mVideoMuteManager;
    @UnstableApi
    @Inject
    SimpleCache mSimpleCache;
    private ViewVideoFragmentBindingAdapter binding;
    private int currentRotation = 0; // Track current rotation in degrees (0, 90, 180, 270)
    private @Nullable View rotatableVideoView; // The video surface to rotate (excludes playback controls)
    ViewGalleryViewModel viewGalleryViewModel;

    protected abstract ViewVideoFragmentBindingAdapter inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container);

    protected abstract void inject(@NonNull AppComponent appComponent);

    /** Reads the video out of the fragment's arguments; called once, before anything is built. */
    protected abstract void readVideoArguments(@NonNull Bundle arguments);

    protected abstract String getVideoUrl();

    @Nullable
    protected abstract Typeface getTypeface();

    protected abstract void setActionBarHidden(boolean hidden);

    /** Takes the 1-based position and the count: "Video %1$d of %2$d". */
    @StringRes
    protected abstract int getTitleFormatRes();

    /** Shows the Download All button and says what it downloads. */
    protected abstract void setUpDownloadAll(@NonNull ImageView downloadAllButton);

    @MenuRes
    protected abstract int getMenuRes();

    protected abstract boolean isNsfw(@NonNull Bundle arguments);

    /** The job that saves, or with {@code share} shares, this video; null when it cannot be built. */
    @Nullable
    protected abstract JobInfo createDownloadJob(@NonNull Bundle arguments, boolean share);


    @OptIn(markerClass = UnstableApi.class)
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = inflateBinding(inflater, container);

        inject(((Infinity) activity.getApplication()).getAppComponent());

        setHasOptionsMenu(true);

        Typeface typeface = getTypeface();
        if (typeface != null) {
            binding.getTitleTextView().setTypeface(typeface);
        }

        activity.setVolumeControlStream(AudioManager.STREAM_MUSIC);

        readVideoArguments(requireArguments());

        binding.getPlayerView().setControllerVisibilityListener((PlayerView.ControllerVisibilityListener) visibility -> {
            switch (visibility) {
                case View.GONE:
                    activity.getWindow().getDecorView().setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_IMMERSIVE);
                    setActionBarHidden(true);
                    binding.getBottomAppBar().setVisibility(View.GONE);
                    break;
                case View.VISIBLE:
                    activity.getWindow().getDecorView().setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
                    setActionBarHidden(false);
                    binding.getBottomAppBar().setVisibility(View.VISIBLE);
            }
        });

        TrackSelector trackSelector = new DefaultTrackSelector(activity);
        player = new ExoPlayer.Builder(activity)
                .setTrackSelector(trackSelector)
                .setRenderersFactory(new DefaultRenderersFactory(activity).setEnableDecoderFallback(true))
                .setSeekBackIncrementMs(VIDEO_SEEK_BACK_INCREMENT_MS)
                .setSeekForwardIncrementMs(VIDEO_SEEK_FORWARD_INCREMENT_MS)
                .build();
        binding.getPlayerView().setPlayer(new DurationAwareSeekPlayer(player));
        rotatableVideoView = binding.getPlayerView().getVideoSurfaceView();
        player.addListener(new Player.Listener() {
            @Override
            public void onVideoSizeChanged(@NonNull VideoSize videoSize) {
                if (currentRotation != 0) {
                    applyRotation();
                }
            }
        });
        dataSourceFactory = new CacheDataSource.Factory().setCache(mSimpleCache)
                .setUpstreamDataSourceFactory(new OkHttpDataSource.Factory(mOkHttpClient).setUserAgent(APIUtils.USER_AGENT));
        player.prepare();
        player.setMediaSource(new ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(getVideoUrl())));

        if (savedInstanceState != null) {
            playbackSpeed = savedInstanceState.getInt(PLAYBACK_SPEED_STATE);
            currentRotation = savedInstanceState.getInt(ROTATION_STATE);
        } else {
            playbackSpeed = SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.DEFAULT_PLAYBACK_SPEED, "100");
        }
        setPlaybackSpeed(playbackSpeed);
        preparePlayer(savedInstanceState);

        binding.getTitleTextView().setText(getString(getTitleFormatRes(),
                getArguments().getInt(EXTRA_INDEX) + 1, getArguments().getInt(EXTRA_MEDIA_COUNT)));

        binding.getBottomAppBar().setVisibility(View.VISIBLE);

        binding.getDownloadButton().setOnClickListener(view -> {
            if (isDownloading) {
                return;
            }
            isDownloading = true;
            requestPermissionAndDownload();
        });

        binding.getPlaybackSpeedButton().setOnClickListener(view -> {
            changePlaybackSpeed();
        });

        binding.getShareButton().setOnClickListener(view -> shareVideo());

        RotateButton.bind(binding.getRotateButton(), this::rotateRight, this::rotateLeft);
        setUpDownloadAll(binding.getDownloadAllButton());

        viewGalleryViewModel = new ViewModelProvider(requireActivity()).get(ViewGalleryViewModel.class);
        viewGalleryViewModel.getInsets().observe(getViewLifecycleOwner(), insets -> {
            ViewGroup.LayoutParams lp = binding.getController().getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams marginParams = (ViewGroup.MarginLayoutParams) lp;

                marginParams.bottomMargin = insets.bottom;
                marginParams.setMarginStart(insets.left);
                marginParams.setMarginEnd(insets.right);

                binding.getController().setLayoutParams(marginParams);
            }
        });

        return binding.getRoot();
    }

    private void rotateLeft() {
        currentRotation = (currentRotation - 90 + 360) % 360;
        applyRotation();
    }

    private void rotateRight() {
        currentRotation = (currentRotation + 90) % 360;
        applyRotation();
    }

    private void applyRotation() {
        if (rotatableVideoView == null) {
            return;
        }

        rotatableVideoView.setRotation(currentRotation);

        VideoSize videoSize = player != null ? player.getVideoSize() : VideoSize.UNKNOWN;
        float scale = 1.0f;
        if ((currentRotation == 90 || currentRotation == 270)
                && videoSize.width > 0 && videoSize.height > 0) {
            boolean isVerticalVideo = videoSize.height > videoSize.width;
            if (isVerticalVideo) {
                float screenWidth = getResources().getDisplayMetrics().widthPixels;
                float screenHeight = getResources().getDisplayMetrics().heightPixels;
                scale = screenWidth / screenHeight;
            } else {
                scale = (float) videoSize.width / videoSize.height;
            }
        }

        rotatableVideoView.setScaleX(scale);
        rotatableVideoView.setScaleY(scale);
    }

    private void changePlaybackSpeed() {
        PlaybackSpeedBottomSheetFragment playbackSpeedBottomSheetFragment = new PlaybackSpeedBottomSheetFragment();
        Bundle bundle = new Bundle();
        bundle.putInt(PlaybackSpeedBottomSheetFragment.EXTRA_PLAYBACK_SPEED, playbackSpeed);
        playbackSpeedBottomSheetFragment.setArguments(bundle);
        playbackSpeedBottomSheetFragment.show(getChildFragmentManager(), playbackSpeedBottomSheetFragment.getTag());
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(getMenuRes(), menu);
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            Utils.setTitleWithCustomFontToMenuItem(getTypeface(), item, null);
        }
        super.onCreateOptionsMenu(menu, inflater);
    }

    /** The Download menu item: the same path as the Download button on the bar. */
    protected final void onDownloadMenuItem() {
        isDownloading = true;
        requestPermissionAndDownload();
    }

    protected final void onPlaybackSpeedMenuItem() {
        changePlaybackSpeed();
    }

    public void setPlaybackSpeed(int speed100X) {
        this.playbackSpeed = speed100X;
        player.setPlaybackParameters(new PlaybackParameters((float) (speed100X / 100.0)));
    }

    private void requestPermissionAndDownload() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(activity,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {

                // Permission is not granted
                // No explanation needed; request the permission
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE);
            } else {
                // Permission has already been granted
                download();
            }
        } else {
            download();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE && grantResults.length > 0) {
            if (grantResults[0] == PackageManager.PERMISSION_DENIED) {
                Toast.makeText(activity, R.string.no_storage_permission, Toast.LENGTH_SHORT).show();
                isDownloading = false;
            } else if (grantResults[0] == PackageManager.PERMISSION_GRANTED && isDownloading) {
                download();
            }
        }
    }

    private void download() {
        isDownloading = false;

        Bundle arguments = getArguments();
        if (arguments == null) {
            Toast.makeText(activity, R.string.downloading_media_failed_cannot_download_media, Toast.LENGTH_SHORT).show();
            return;
        }

        // Videos are saved to the video location, or the NSFW one when that is set apart
        String downloadLocation;
        if (isNsfw(arguments) && mSharedPreferences.getBoolean(SharedPreferencesUtils.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER, false)) {
            downloadLocation = mSharedPreferences.getString(SharedPreferencesUtils.NSFW_DOWNLOAD_LOCATION, "");
        } else {
            downloadLocation = mSharedPreferences.getString(SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION, "");
        }

        if (downloadLocation == null || downloadLocation.isEmpty()) {
            Toast.makeText(activity, R.string.download_location_not_set, Toast.LENGTH_SHORT).show();
            return;
        }

        JobInfo jobInfo = createDownloadJob(arguments, false);
        if (jobInfo == null) {
            Toast.makeText(activity, R.string.downloading_media_failed_cannot_download_media, Toast.LENGTH_SHORT).show();
            return;
        }
        ((JobScheduler) activity.getSystemService(Context.JOB_SCHEDULER_SERVICE)).schedule(jobInfo);

        Toast.makeText(activity, R.string.download_started, Toast.LENGTH_SHORT).show();
    }

    /**
     * Shares the file rather than a link, the way the image page beside this one does. The service
     * writes a share to the cache and skips the download folder entirely, so this needs neither the
     * storage permission {@link #download()} asks for nor a configured download location.
     */
    private void shareVideo() {
        Bundle arguments = getArguments();
        JobInfo jobInfo = arguments == null ? null : createDownloadJob(arguments, true);
        if (jobInfo == null) {
            Toast.makeText(activity, R.string.downloading_media_failed_cannot_download_media, Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(activity, R.string.preparing_video_for_sharing, Toast.LENGTH_SHORT).show();
        ((JobScheduler) activity.getSystemService(Context.JOB_SCHEDULER_SERVICE)).schedule(jobInfo);
    }

    private void preparePlayer(@Nullable Bundle savedInstanceState) {
        if (mSharedPreferences.getBoolean(SharedPreferencesUtils.LOOP_VIDEO, true)) {
            player.setRepeatMode(Player.REPEAT_MODE_ALL);
        } else {
            player.setRepeatMode(Player.REPEAT_MODE_OFF);
        }
        wasPlaying = true;

        if (savedInstanceState != null) {
            long position = savedInstanceState.getLong(POSITION_STATE);
            if (position > 0) {
                player.seekTo(position);
            }
            isMute = savedInstanceState.getBoolean(IS_MUTE_STATE);
            if (isMute) {
                player.setVolume(0f);
                binding.getMuteButton().setIconResource(R.drawable.ic_mute_24dp);
            } else {
                player.setVolume(1f);
                binding.getMuteButton().setIconResource(R.drawable.ic_unmute_24dp);
            }
        } else if (mVideoMuteManager.startsMuted()) {
            isMute = true;
            player.setVolume(0f);
            binding.getMuteButton().setIconResource(R.drawable.ic_mute_24dp);
        } else {
            binding.getMuteButton().setIconResource(R.drawable.ic_unmute_24dp);
        }

        MaterialButton playPauseButton = binding.getRoot().findViewById(R.id.exo_play_pause_button_exo_playback_control_view);
        Drawable playDrawable = ResourcesCompat.getDrawable(getResources(), R.drawable.ic_play_arrow_24dp, null);
        Drawable pauseDrawable = ResourcesCompat.getDrawable(getResources(), R.drawable.ic_pause_24dp, null);
        playPauseButton.setOnClickListener(view -> {
            Util.handlePlayPauseButtonAction(player);
        });

        playerListener = new Player.Listener() {
            @Override
            public void onEvents(@NonNull Player player, @NonNull Player.Events events) {
                if (events.containsAny(
                        Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED)) {
                    playPauseButton.setIcon(Util.shouldShowPlayButton(player) ? playDrawable : pauseDrawable);
                }
            }

            @Override
            public void onTracksChanged(@NonNull Tracks tracks) {
                ImmutableList<Tracks.Group> trackGroups = tracks.getGroups();
                if (!trackGroups.isEmpty()) {
                    for (int i = 0; i < trackGroups.size(); i++) {
                        Tracks.Group group = trackGroups.get(i);
                        if (group.length == 0) {
                            continue;
                        }
                        String mimeType = group.getTrackFormat(0).sampleMimeType;
                        if (mimeType != null && mimeType.contains("audio")) {
                            binding.getMuteButton().setVisibility(View.VISIBLE);
                            binding.getMuteButton().setOnClickListener(view -> {
                                if (isMute) {
                                    isMute = false;
                                    player.setVolume(1f);
                                    binding.getMuteButton().setIconResource(R.drawable.ic_unmute_24dp);
                                } else {
                                    isMute = true;
                                    player.setVolume(0f);
                                    binding.getMuteButton().setIconResource(R.drawable.ic_mute_24dp);
                                }
                                mVideoMuteManager.setMuted(isMute);
                            });
                            break;
                        }
                    }
                } else {
                    binding.getMuteButton().setVisibility(View.GONE);
                }
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (isPlaying) {
                    activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            }
        };
        player.addListener(playerListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        // A neighbouring page was set up before the reader tapped mute on another one.
        Boolean remembered = mVideoMuteManager.getMasterMutingOption();
        if (remembered != null) {
            isMute = remembered;
            player.setVolume(isMute ? 0f : 1f);
            binding.getMuteButton().setIconResource(isMute ? R.drawable.ic_mute_24dp : R.drawable.ic_unmute_24dp);
        }
        if (wasPlaying) {
            player.setPlayWhenReady(true);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        wasPlaying = player.getPlayWhenReady();
        player.setPlayWhenReady(false);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(IS_MUTE_STATE, isMute);
        outState.putLong(POSITION_STATE, player.getCurrentPosition());
        outState.putInt(PLAYBACK_SPEED_STATE, playbackSpeed);
        outState.putInt(ROTATION_STATE, currentRotation);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (playerListener != null) {
            player.removeListener(playerListener);
        }
        player.seekToDefaultPosition();
        player.stop();
        player.release();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        activity = (AppCompatActivity) context;
    }
}
