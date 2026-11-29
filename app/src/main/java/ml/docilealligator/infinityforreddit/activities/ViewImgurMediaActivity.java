package ml.docilealligator.infinityforreddit.activities;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.lifecycle.ViewModelProvider;
import app.futured.hauler.DragDirection;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Named;
import ml.docilealligator.infinityforreddit.CustomFontReceiver;
import ml.docilealligator.infinityforreddit.Infinity;
import ml.docilealligator.infinityforreddit.R;
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback;
import ml.docilealligator.infinityforreddit.WallpaperSetter;
import ml.docilealligator.infinityforreddit.apis.ImgurAPI;
import ml.docilealligator.infinityforreddit.customviews.MediaSwipeDetector;
import ml.docilealligator.infinityforreddit.databinding.ActivityViewImgurMediaBinding;
import ml.docilealligator.infinityforreddit.font.ContentFontFamily;
import ml.docilealligator.infinityforreddit.font.ContentFontStyle;
import ml.docilealligator.infinityforreddit.font.FontFamily;
import ml.docilealligator.infinityforreddit.font.FontStyle;
import ml.docilealligator.infinityforreddit.font.TitleFontFamily;
import ml.docilealligator.infinityforreddit.font.TitleFontStyle;
import ml.docilealligator.infinityforreddit.fragments.ViewImgurImageFragment;
import ml.docilealligator.infinityforreddit.fragments.ViewImgurVideoFragment;
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia;
import ml.docilealligator.infinityforreddit.post.ImgurMedia;
import ml.docilealligator.infinityforreddit.post.Post;
import ml.docilealligator.infinityforreddit.resume.Restorable;
import ml.docilealligator.infinityforreddit.resume.ResumeState;
import ml.docilealligator.infinityforreddit.services.DownloadMediaService;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils;
import ml.docilealligator.infinityforreddit.utils.JSONUtils;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import ml.docilealligator.infinityforreddit.viewmodels.ViewGalleryViewModel;
import okhttp3.OkHttpClient;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ViewImgurMediaActivity extends AppCompatActivity
        implements SetAsWallpaperCallback, CustomFontReceiver, Restorable {

    /** Which image of the album the user was on. See {@link #saveResumeState}. */
    private static final String STATE_RESUME_PAGE = "RP";

    public static final String EXTRA_IMGUR_TYPE = "EIT";
    public static final String EXTRA_IMGUR_ID = "EII";
    /**
     * An {@link ImageHostUtils.Host} name. Present instead of {@link #EXTRA_IMGUR_ID} when this
     * screen is showing an imgchest or imgbb album rather than an Imgur one; see
     * {@link #newImageHostAlbumIntent}.
     */
    public static final String EXTRA_IMAGE_HOST = "EIH_VIMA";
    /** The landing page {@link #EXTRA_IMAGE_HOST}'s album is scraped from. */
    public static final String EXTRA_IMAGE_HOST_PAGE_URL = "EIHPU_VIMA";
    public static final String EXTRA_SUBREDDIT_NAME = "ESN_VIMA";
    public static final String EXTRA_POST_TITLE_KEY = "ET_VIMA";
    public static final String EXTRA_IS_NSFW = "EIN_VIMA";
    public static final int IMGUR_TYPE_GALLERY = 0;
    public static final int IMGUR_TYPE_ALBUM = 1;
    public static final int IMGUR_TYPE_IMAGE = 2;
    private static final String IMGUR_IMAGES_STATE = "IIS";

    @Nullable
    public Typeface typeface;
    @Nullable
    private SectionsPagerAdapter sectionsPagerAdapter;
    @Nullable
    private ArrayList<ImgurMedia> mImages;
    @Nullable
    private String subredditName;
    @Nullable
    private String postTitle;
    private boolean isNsfw;
    /**
     * Whether this screen is showing an imgchest/imgbb album rather than an Imgur one. Only the
     * "download all" label reads it -- everything past {@link #setupViewPager()} is the same list of
     * {@link ImgurMedia} either way.
     */
    private boolean isImageHostAlbum;
    @Nullable
    private String title;
    private boolean isActionBarHidden = false;
    // Resume where I left off. The album is refetched from Imgur -- every extra this screen takes is
    // a string, an int or a boolean, so it replays as it was launched -- and this is the page of it
    // the user was looking at, applied once the album lands.
    private int resumePage = -1;
    @Inject
    @Named("imgur")
    Retrofit imgurRetrofit;
    @Inject
    @Named("image_host")
    OkHttpClient imageHostOkHttpClient;
    @Inject
    @Named("default")
    SharedPreferences sharedPreferences;
    @Inject
    Executor executor;
    private Handler handler;
    private ActivityViewImgurMediaBinding binding;
    ViewGalleryViewModel viewGalleryViewModel;

    private final MediaSwipeDetector swipeDetector = new MediaSwipeDetector(
            () -> getWindow().getDecorView(), this::noteSwipeStart, this::onMediaSwipe);
    private boolean swipeAtStart;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((Infinity) getApplication()).getAppComponent().inject(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        }

        getTheme().applyStyle(R.style.Theme_Normal, true);

        getTheme().applyStyle(FontStyle.valueOf(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.FONT_SIZE_KEY, FontStyle.Normal.name()))).getResId(), true);

        getTheme().applyStyle(TitleFontStyle.valueOf(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.TITLE_FONT_SIZE_KEY, TitleFontStyle.Normal.name()))).getResId(), true);

        getTheme().applyStyle(ContentFontStyle.valueOf(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.CONTENT_FONT_SIZE_KEY, ContentFontStyle.Normal.name()))).getResId(), true);

        getTheme().applyStyle(FontFamily.of(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.FONT_FAMILY_KEY, FontFamily.Default.name()))).getResId(), true);

        getTheme().applyStyle(TitleFontFamily.of(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.TITLE_FONT_FAMILY_KEY, TitleFontFamily.Default.name()))).getResId(), true);

        getTheme().applyStyle(ContentFontFamily.of(Objects.requireNonNull(sharedPreferences
                .getString(SharedPreferencesUtils.CONTENT_FONT_FAMILY_KEY, ContentFontFamily.Default.name()))).getResId(), true);

        binding = ActivityViewImgurMediaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        handler = new Handler(Looper.getMainLooper());

        // Reddit Jr. dropped the "use bottom toolbar in media viewer" option and made the bottom
        // bar the default (it carries the rotate action), so the top toolbar upstream reinstated
        // never shows here.
        binding.toolbarViewImgurMediaActivity.setVisibility(View.GONE);

        viewGalleryViewModel = new ViewModelProvider(this).get(ViewGalleryViewModel.class);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets allInsets = Utils.getInsets(insets, false, false);
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.toolbarViewImgurMediaActivity.getLayoutParams();
                params.topMargin = allInsets.top;
                binding.toolbarViewImgurMediaActivity.setLayoutParams(params);

                viewGalleryViewModel.setInsets(allInsets);
                return WindowInsetsCompat.CONSUMED;
            }
        });

        // Exactly one of these identifies the album: an Imgur id read through Imgur's API, or an
        // image-host page scraped by FetchImageHostMedia. Both are plain strings, so either way the
        // screen still replays from its extras for Restorable.
        ImageHostUtils.Host imageHost = imageHostFromIntent();
        String imageHostPageUrl = getIntent().getStringExtra(EXTRA_IMAGE_HOST_PAGE_URL);
        String imgurId = getIntent().getStringExtra(EXTRA_IMGUR_ID);
        if ((imageHost == null || imageHostPageUrl == null) && imgurId == null) {
            finish();
            return;
        }
        isImageHostAlbum = imageHost != null && imageHostPageUrl != null;

        subredditName = getIntent().getStringExtra(EXTRA_SUBREDDIT_NAME);
        isNsfw = getIntent().getBooleanExtra(EXTRA_IS_NSFW, false);
        postTitle = getIntent().getStringExtra(EXTRA_POST_TITLE_KEY);
        title = getIntent().getStringExtra(EXTRA_POST_TITLE_KEY);

        if (savedInstanceState != null) {
            mImages = savedInstanceState.getParcelableArrayList(IMGUR_IMAGES_STATE);
        } else {
            Bundle resumeState = ResumeState.claim(this);
            if (resumeState != null) {
                restoreResumeState(resumeState);
            }
        }

        if (sharedPreferences.getBoolean(SharedPreferencesUtils.SWIPE_VERTICALLY_TO_GO_BACK_FROM_MEDIA, true)) {
            binding.haulerViewViewImgurMediaActivity.setOnDragDismissedListener(dragDirection -> {
                int slide = dragDirection == DragDirection.UP ? R.anim.slide_out_up : R.anim.slide_out_down;
                finish();
                overridePendingTransition(0, slide);
            });
        } else {
            binding.haulerViewViewImgurMediaActivity.setDragEnabled(false);
        }

        if (mImages == null) {
            fetchMedia(imageHost, imageHostPageUrl, imgurId);
        } else {
            binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
            setupViewPager();
        }

        binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setOnClickListener(
                view -> fetchMedia(imageHost, imageHostPageUrl, imgurId));
    }

    /**
     * The {@link ImageHostUtils.Host} named by {@link #EXTRA_IMAGE_HOST}, or null when the extra is
     * absent or names a host this build no longer knows -- which leaves the Imgur path, and that
     * one finishes the screen if it has no id either.
     */
    @Nullable
    private ImageHostUtils.Host imageHostFromIntent() {
        String name = getIntent().getStringExtra(EXTRA_IMAGE_HOST);
        if (name == null) {
            return null;
        }
        try {
            return ImageHostUtils.Host.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Whether the album came from an image host rather than from Imgur. The overflow menu is
     * inflated by the page fragments, which use this to keep "Download All Imgur Album Media" off a
     * screen showing an imgchest or imgbb album.
     */
    public boolean isImageHostAlbum() {
        return isImageHostAlbum;
    }

    /** Dispatches to whichever of the two sources this screen was launched for. */
    private void fetchMedia(@Nullable ImageHostUtils.Host imageHost,
                            @Nullable String imageHostPageUrl, @Nullable String imgurId) {
        if (imageHost != null && imageHostPageUrl != null) {
            fetchImageHostMedia(imageHost, imageHostPageUrl);
        } else if (imgurId != null) {
            fetchImgurMedia(imgurId);
        }
    }

    /**
     * Scrapes an imgchest or imgbb album off its landing page.
     *
     * <p>Resolution failure is ordinary rather than exceptional -- these are third-party pages whose
     * markup can change any day -- so it lands on the same error view the Imgur branches use, which
     * is a retry button rather than a dead end.
     */
    private void fetchImageHostMedia(ImageHostUtils.Host imageHost, String pageUrl) {
        binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
        binding.progressBarViewImgurMediaActivity.setVisibility(View.VISIBLE);
        executor.execute(() -> {
            ArrayList<ImgurMedia> images =
                    FetchImageHostMedia.fetchSync(imageHostOkHttpClient, imageHost, pageUrl);
            handler.post(() -> {
                // setupViewPager commits a fragment transaction, so a result that arrives after the
                // screen is gone has to be dropped rather than applied.
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                if (images == null) {
                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                } else {
                    mImages = images;
                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
                    setupViewPager();
                }
            });
        });
    }

    /**
     * The intent that opens {@code post}'s imgchest or imgbb album here, or null when the post is
     * not on one of those hosts.
     *
     * <p>Every launch site builds it through this rather than inline: the album is not addressed the
     * way an Imgur one is, and a site that filled in {@link #EXTRA_IMGUR_ID} instead would send the
     * page id to Imgur's API and get a 404 back.
     */
    @Nullable
    public static Intent newImageHostAlbumIntent(Context context, Post post) {
        ImageHostUtils.Host host = post.getImageHost();
        String pageUrl = post.getUrl();
        if (host == null || pageUrl == null) {
            return null;
        }

        Intent intent = new Intent(context, ViewImgurMediaActivity.class);
        intent.putExtra(EXTRA_IMAGE_HOST, host.name());
        intent.putExtra(EXTRA_IMAGE_HOST_PAGE_URL, pageUrl);
        intent.putExtra(EXTRA_SUBREDDIT_NAME, post.getSubredditName());
        intent.putExtra(EXTRA_POST_TITLE_KEY, post.getTitle());
        intent.putExtra(EXTRA_IS_NSFW, post.isNSFW());
        return intent;
    }

    private void fetchImgurMedia(String imgurId) {
        binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
        binding.progressBarViewImgurMediaActivity.setVisibility(View.VISIBLE);
        switch (getIntent().getIntExtra(EXTRA_IMGUR_TYPE, IMGUR_TYPE_IMAGE)) {
            case IMGUR_TYPE_GALLERY:
                imgurRetrofit.create(ImgurAPI.class).getGalleryImages(APIUtils.IMGUR_CLIENT_ID, imgurId)
                        .enqueue(new Callback<>() {
                            @Override
                            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                                if (response.isSuccessful()) {
                                    executor.execute(() -> {
                                        ArrayList<ImgurMedia> images = parseImgurImages(response.body());
                                        handler.post(() -> {
                                            if (images != null) {
                                                mImages = images;
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
                                                setupViewPager();
                                            } else {
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                            }
                                        });
                                    });
                                } else {
                                    binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<String> call, @NonNull Throwable t) {
                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                            }
                        });
                break;
            case IMGUR_TYPE_ALBUM:
                imgurRetrofit.create(ImgurAPI.class).getAlbumImages(APIUtils.IMGUR_CLIENT_ID, imgurId)
                        .enqueue(new Callback<String>() {
                            @Override
                            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                                if (response.isSuccessful()) {
                                    executor.execute(() -> {
                                        ArrayList<ImgurMedia> images = parseImgurImages(response.body());
                                        handler.post(() -> {
                                            if (images != null) {
                                                mImages = images;
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
                                                setupViewPager();
                                            } else {
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                            }
                                        });
                                    });
                                } else {
                                    binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<String> call, @NonNull Throwable t) {
                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                            }
                        });
                break;
            case IMGUR_TYPE_IMAGE:
                imgurRetrofit.create(ImgurAPI.class).getImage(APIUtils.IMGUR_CLIENT_ID, imgurId)
                        .enqueue(new Callback<String>() {
                            @Override
                            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                                if (response.isSuccessful()) {
                                    executor.execute(() -> {
                                        ImgurMedia image = parseImgurImage(response.body());
                                        handler.post(() -> {
                                            if (image != null) {
                                                mImages = new ArrayList<>();
                                                mImages.add(image);
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.GONE);
                                                setupViewPager();
                                            } else {
                                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                            }
                                        });
                                    });
                                } else {
                                    binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                    binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<String> call, @NonNull Throwable t) {
                                binding.progressBarViewImgurMediaActivity.setVisibility(View.GONE);
                                binding.loadImageErrorLinearLayoutViewImgurMediaActivity.setVisibility(View.VISIBLE);
                            }
                        });
                break;
        }
    }

    private void setupViewPager() {
        sectionsPagerAdapter = new SectionsPagerAdapter(getSupportFragmentManager());
        binding.viewPagerViewImgurMediaActivity.setAdapter(sectionsPagerAdapter);
        binding.viewPagerViewImgurMediaActivity.setOffscreenPageLimit(3);
        // Here rather than in onCreate: the album arrives from Imgur after the screen is built, and
        // there is no page to move to until the adapter has one. A page past the end of a shortened
        // album is dropped rather than clamped -- landing on a different image than the one the user
        // left is worse than landing on the first.
        if (resumePage > 0 && mImages != null && resumePage < mImages.size()) {
            binding.viewPagerViewImgurMediaActivity.setCurrentItem(resumePage, false);
        }
        resumePage = -1;
    }

    @Override
    public void saveResumeState(@NonNull Bundle out) {
        if (mImages != null) {
            out.putInt(STATE_RESUME_PAGE, binding.viewPagerViewImgurMediaActivity.getCurrentItem());
        }
    }

    @Override
    public void restoreResumeState(@NonNull Bundle state) {
        resumePage = state.getInt(STATE_RESUME_PAGE, -1);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        swipeDetector.onTouchEvent(ev);
        return super.dispatchTouchEvent(ev);
    }

    private void noteSwipeStart() {
        swipeAtStart = binding.viewPagerViewImgurMediaActivity.getCurrentItem() == 0;
    }

    /** A swipe right with nothing before the current item closes the album. */
    private void onMediaSwipe(MediaSwipeDetector.Direction direction) {
        if (swipeAtStart && direction == MediaSwipeDetector.Direction.RIGHT && !isFinishing()) {
            finish();
            overridePendingTransition(0, R.anim.slide_out_right);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.view_imgur_media_activity, menu);
        for (int i = 0; i < menu.size(); i++) {
            Utils.setTitleWithCustomFontToMenuItem(typeface, menu.getItem(i), null);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.action_download_all_imgur_album_media_view_imgur_media_activity) {
            downloadAllImgurAlbumMedia();
            return true;
        }

        return false;
    }

    public void downloadAllImgurAlbumMedia() {
        ArrayList<ImgurMedia> images = Objects.requireNonNull(mImages);
        // Check if download locations are set for all media types
        // Imgur album can contain images and videos
        String imageDownloadLocation = Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION, ""));
        String videoDownloadLocation = Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION, ""));
        String nsfwDownloadLocation = "";

        boolean needsNsfwLocation = isNsfw &&
                sharedPreferences.getBoolean(SharedPreferencesUtils.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER, false);

        if (needsNsfwLocation) {
            nsfwDownloadLocation = Objects.requireNonNull(sharedPreferences.getString(SharedPreferencesUtils.NSFW_DOWNLOAD_LOCATION, ""));

            if (nsfwDownloadLocation == null || nsfwDownloadLocation.isEmpty()) {
                Log.e("ImgurDownload", "NSFW download location not set but required");
                Toast.makeText(this, R.string.download_location_not_set, Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            // Check for required download locations based on the album content
            boolean hasImage = false;
            boolean hasVideo = false;

            for (ImgurMedia media : images) {
                if (media.getType() == ImgurMedia.TYPE_VIDEO) {
                    hasVideo = true;
                } else {
                    hasImage = true;
                }
            }

            if ((hasImage && (imageDownloadLocation == null || imageDownloadLocation.isEmpty())) ||
                (hasVideo && (videoDownloadLocation == null || videoDownloadLocation.isEmpty()))) {
                Log.e("ImgurDownload", "Required download location not set - " +
                      (hasImage && (imageDownloadLocation == null || imageDownloadLocation.isEmpty()) ? "IMAGE missing" : "") +
                      (hasVideo && (videoDownloadLocation == null || videoDownloadLocation.isEmpty()) ? "VIDEO missing" : ""));
                Toast.makeText(this, R.string.download_location_not_set, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        JobInfo jobInfo = DownloadMediaService.constructImgurAlbumDownloadAllMediaJobInfo(this, 5000000L * images.size(), images, subredditName, isNsfw, title);
        ((JobScheduler) getSystemService(Context.JOB_SCHEDULER_SERVICE)).schedule(jobInfo);

        Toast.makeText(this, R.string.download_started, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelableArrayList(IMGUR_IMAGES_STATE, mImages);
    }

    @Override
    public void setToHomeScreen(int viewPagerPosition) {
        if (mImages != null && viewPagerPosition >= 0 && viewPagerPosition < mImages.size()) {
            WallpaperSetter.set(executor, handler, mImages.get(viewPagerPosition).getLink(), WallpaperSetter.HOME_SCREEN, this,
                    new WallpaperSetter.SetWallpaperListener() {
                        @Override
                        public void success() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.wallpaper_set, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void failed() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.error_set_wallpaper, Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    @Override
    public void setToLockScreen(int viewPagerPosition) {
        if (mImages != null && viewPagerPosition >= 0 && viewPagerPosition < mImages.size()) {
            WallpaperSetter.set(executor, handler, mImages.get(viewPagerPosition).getLink(), WallpaperSetter.LOCK_SCREEN, this,
                    new WallpaperSetter.SetWallpaperListener() {
                        @Override
                        public void success() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.wallpaper_set, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void failed() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.error_set_wallpaper, Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    @Override
    public void setToBoth(int viewPagerPosition) {
        if (mImages != null && viewPagerPosition >= 0 && viewPagerPosition < mImages.size()) {
            WallpaperSetter.set(executor, handler, mImages.get(viewPagerPosition).getLink(), WallpaperSetter.BOTH_SCREENS, this,
                    new WallpaperSetter.SetWallpaperListener() {
                        @Override
                        public void success() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.wallpaper_set, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void failed() {
                            Toast.makeText(ViewImgurMediaActivity.this, R.string.error_set_wallpaper, Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    public int getCurrentPagePosition() {
        return binding.viewPagerViewImgurMediaActivity.getCurrentItem();
    }

    @WorkerThread
    @Nullable
    private static ArrayList<ImgurMedia> parseImgurImages(@Nullable String response) {
        if (response == null) {
            return null;
        }
        try {
            JSONArray jsonArray = new JSONObject(response).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.IMAGES_KEY);
            ArrayList<ImgurMedia> images = new ArrayList<>();
            for (int i = 0; i < jsonArray.length(); i++) {
                try {
                    images.add(parseImgurMediaItem(jsonArray.getJSONObject(i)));
                } catch (JSONException e) {
                    Log.e("ViewImgurMediaActivity", "parseImgurImages failed", e);
                }
            }

            return images;
        } catch (JSONException e) {
            Log.e("ViewImgurMediaActivity", "parseImgurImages failed", e);
        }

        return null;
    }

    /**
     * One item of an Imgur response, album entry or standalone.
     *
     * <p>Imgur serves an animated item as both a .gif and an .mp4, and this screen plays the mp4.
     * The v3 API does not always have one: album 81AzJbD returns {@code "type": "image/gif"} with
     * {@code "mp4": ""} and a perfectly good {@code link} to the .gif. Taking the mp4 on the type
     * alone then built an ImgurMedia with no link at all, and every consumer of it broke the same
     * way — the video page opened with nothing to play, and download and share resolved the empty
     * url against Retrofit's {@code http://localhost/} placeholder base and failed to connect.
     *
     * <p>So the mp4 has to be there to be used. Without one the item is whatever its link says it
     * is, which for these is a GIF the image page renders.
     */
    @WorkerThread
    private static ImgurMedia parseImgurMediaItem(JSONObject image) throws JSONException {
        String id = image.getString(JSONUtils.ID_KEY);
        String title = image.getString(JSONUtils.TITLE_KEY);
        String description = image.getString(JSONUtils.DESCRIPTION_KEY);
        String type = image.getString(JSONUtils.TYPE_KEY);
        // isNull first: optString renders a JSON null as the four characters "null", which would
        // pass the emptiness check below and become the link.
        String mp4 = image.isNull(JSONUtils.MP4_KEY) ? "" : image.optString(JSONUtils.MP4_KEY);

        if (type.contains("gif") && !mp4.isEmpty()) {
            return new ImgurMedia(id, title, description, "video/mp4", mp4);
        }

        return new ImgurMedia(id, title, description, type, image.getString(JSONUtils.LINK_KEY));
    }

    @WorkerThread
    @Nullable
    private static ImgurMedia parseImgurImage(@Nullable String response) {
        if (response == null) {
            return null;
        }
        try {
            return parseImgurMediaItem(new JSONObject(response).getJSONObject(JSONUtils.DATA_KEY));
        } catch (JSONException e) {
            Log.e("ViewImgurMediaActivity", "parseImgurImage failed", e);
        }

        return null;
    }

    @Override
    public void setCustomFont(@Nullable Typeface typeface, @Nullable Typeface titleTypeface, @Nullable Typeface contentTypeface) {
        this.typeface = typeface;
    }

    public boolean isActionBarHidden() {
        return isActionBarHidden;
    }

    public void setActionBarHidden(boolean isActionBarHidden) {
        this.isActionBarHidden = isActionBarHidden;
    }

    private class SectionsPagerAdapter extends FragmentStatePagerAdapter {

        SectionsPagerAdapter(@NonNull FragmentManager fm) {
            super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        }

        @NonNull
        @Override
        public Fragment getItem(int position) {
            ArrayList<ImgurMedia> images = Objects.requireNonNull(mImages);
            ImgurMedia imgurMedia = images.get(position);
            if (imgurMedia.getType() == ImgurMedia.TYPE_VIDEO) {
                ViewImgurVideoFragment fragment = new ViewImgurVideoFragment();
                Bundle bundle = new Bundle();
                bundle.putParcelable(ViewImgurVideoFragment.EXTRA_IMGUR_VIDEO, imgurMedia);
                bundle.putInt(ViewImgurVideoFragment.EXTRA_INDEX, position);
                bundle.putInt(ViewImgurVideoFragment.EXTRA_MEDIA_COUNT, images.size());
                bundle.putString(EXTRA_SUBREDDIT_NAME, subredditName);
                bundle.putBoolean(EXTRA_IS_NSFW, isNsfw);
                bundle.putString(EXTRA_POST_TITLE_KEY, postTitle);
                fragment.setArguments(bundle);
                return fragment;
            } else {
                ViewImgurImageFragment fragment = new ViewImgurImageFragment();
                Bundle bundle = new Bundle();
                bundle.putParcelable(ViewImgurImageFragment.EXTRA_IMGUR_IMAGES, imgurMedia);
                bundle.putInt(ViewImgurImageFragment.EXTRA_INDEX, position);
                bundle.putInt(ViewImgurImageFragment.EXTRA_MEDIA_COUNT, images.size());
                bundle.putString(EXTRA_SUBREDDIT_NAME, subredditName);
                bundle.putBoolean(EXTRA_IS_NSFW, isNsfw);
                bundle.putString(EXTRA_POST_TITLE_KEY, postTitle);
                fragment.setArguments(bundle);
                return fragment;
            }
        }

        @Override
        public int getCount() {
            return Objects.requireNonNull(mImages).size();
        }
    }
}