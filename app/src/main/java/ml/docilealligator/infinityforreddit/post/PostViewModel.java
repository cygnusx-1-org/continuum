package ml.docilealligator.infinityforreddit.post;

import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelKt;
import androidx.lifecycle.ViewModelProvider;
import androidx.paging.Pager;
import androidx.paging.PagingConfig;
import androidx.paging.PagingData;
import androidx.paging.PagingDataTransforms;
import androidx.paging.PagingLiveData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import ml.docilealligator.infinityforreddit.Constants;
import ml.docilealligator.infinityforreddit.SingleLiveEvent;
import ml.docilealligator.infinityforreddit.account.Account;
import ml.docilealligator.infinityforreddit.account.AccountScope;
import ml.docilealligator.infinityforreddit.apis.RedditAPI;
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase;
import ml.docilealligator.infinityforreddit.moderation.PostModerationEvent;
import ml.docilealligator.infinityforreddit.postfilter.PostFilter;
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface;
import ml.docilealligator.infinityforreddit.thing.SortType;
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import ml.docilealligator.infinityforreddit.utils.SavedPostCache;
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class PostViewModel extends ViewModel {
    /**
     * How close to the end of the loaded posts the next page is asked for. Far enough out that the
     * page lands while the rows it adds are still below the viewport, so their thumbnails can be
     * decoded before they scroll in instead of the page arriving under the user's thumb.
     */
    private static final int PREFETCH_DISTANCE = 30;

    private final Executor executor;
    private final Retrofit retrofit;
    private final RedditDataRoomDatabase redditDataRoomDatabase;
    @Nullable
    private final String accessToken;
    private final String accountName;
    private final SharedPreferences sharedPreferences;
    @Nullable
    private final SharedPreferences postFeedScrolledPositionSharedPreferences;
    @Nullable
    private final SharedPreferences postHistorySharedPreferences;
    @Nullable
    private String name;
    @Nullable
    private String query;
    @Nullable
    private String trendingSource;
    @PostType
    private final int postType;
    private SortType sortType;
    private PostFilter postFilter;
    @Nullable
    private String userWhere;
    /**
     * Whether this feed is a random tab -- r/random, r/randnsfw or r/myrandom -- rather than a
     * subreddit asked for by name.
     *
     * <p>A random tab is a {@link PostType#SUBREDDIT} feed like any other, and {@link #name} holds
     * whichever subreddit the roll landed on rather than the pseudo name, so nothing else here can
     * tell the two apart. Only {@link #isPinnedHere} cares: a random tab labels every post with its
     * own subreddit and draws no pin, exactly as the firehose feeds do.
     */
    private boolean randomSubredditFeed;
    private ReadPostsListInterface readPostsList;
    private final UserProfileImagesBatchLoader loader;
    private final MutableLiveData<Boolean> hideReadPostsValue = new MutableLiveData<>();
    /**
     * Whether the user has asked to hide read posts from the FAB or the toolbar. Kept apart from the
     * automatic setting so that switching the setting off does not bring back posts they hid by hand.
     */
    private boolean hideReadPostsRequested;
    /**
     * Whether the feed is currently showing media posts only -- the gallery layout's "Media Posts
     * Only" setting, which the fragment re-applies whenever the layout it is showing changes
     * (issue #377). Not part of {@link PostFilter}: it is a property of the layout on screen, not
     * of the feed, and it must not follow the user into the card layouts.
     */
    private final MutableLiveData<Boolean> mediaOnlyValue = new MutableLiveData<>(false);
    private final HideReadPostsAndMediaOnlyLiveData hideReadPostsAndMediaOnlyLiveData =
            new HideReadPostsAndMediaOnlyLiveData(hideReadPostsValue, mediaOnlyValue);

    private final LiveData<PagingData<Post>> posts;
    private final LiveData<PagingData<Post>> filteredPosts;
    // Saved-screen search. Only the Saved tab sets this; when non-empty the paging source loads the
    // whole saved listing, filters by the query, and returns every match at once (see
    // PostPagingSource#loadAllUserPostsFiltered). Read on the paging executor when a source is built,
    // written from the main thread, so it is volatile.
    @Nullable
    private volatile String searchQuery;
    // Full unfiltered saved listing shared with the current PostPagingSource so refining the query
    // filters in memory instead of re-walking the listing. Invalidated whenever the listing must be
    // refetched (sort/filter change, refresh, search cleared).
    private final SavedSearchCache<Post> savedSearchCache = new SavedSearchCache<>();
    // The most recently created source, kept so a query change can refresh it in place via
    // invalidate() instead of reposting a LiveData (which would tear down and rebuild the whole
    // pipeline while a slow load-all is still collecting — the rebuild race behind the paging CMEs).
    @Nullable
    private volatile PostPagingSource pagingSource;
    // Resume where I left off. The key is sticky (every source this view model builds accumulates
    // under it); the request to READ from the cache is one-shot, consumed by the first source, so a
    // pull-to-refresh or a sort change goes to the network as it should.
    //
    // volatile for the same reason pagingSource above is: these are written by the fragment on the
    // main thread and read in returnPagingSoruce(), which Paging calls on its fetch dispatcher. A
    // source built from a stale null key accumulates nothing, so the feed silently stops caching
    // itself and the next launch has nothing to resume onto.
    @Nullable
    private volatile String resumeFeedKey;
    private volatile boolean resumeFromCache;
    private volatile int resumeExpectedCount;
    // Handed to every source this view model builds, for the same reason and with the same threading
    // as the resume fields above. See PostPagingSource#refreshPrewarmer.
    @Nullable
    private volatile RefreshPrewarmer<Post> refreshPrewarmer;
    // The country r/popular is narrowed to (issue #510), handed to every source this view model
    // builds. Same threading as the resume fields above. Null on every other feed, and on Everywhere.
    @Nullable
    private volatile PopularGeoFetcher popularGeoFetcher;
    @Nullable
    private volatile String popularGeoFilter;

    private final MutableLiveData<SortType> sortTypeLiveData;
    private final MutableLiveData<PostFilter> postFilterLiveData;
    private final SortTypeAndPostFilterLiveData sortTypeAndPostFilterLiveData;

    public final SingleLiveEvent<PostModerationEvent> moderationEventLiveData = new SingleLiveEvent<>();

    // PostType.FRONT_PAGE
    public PostViewModel(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                         @Nullable String accessToken, @NonNull String accountName,
                         SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                         @Nullable SharedPreferences postHistorySharedPreferences, @PostType int postType,
                         SortType sortType, PostFilter postFilter, ReadPostsListInterface readPostsList,
                         UserProfileImagesBatchLoader loader) {
        this.executor = executor;
        this.retrofit = retrofit;
        this.redditDataRoomDatabase = redditDataRoomDatabase;
        this.accessToken = accessToken;
        this.accountName = accountName;
        this.sharedPreferences = sharedPreferences;
        this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
        this.postHistorySharedPreferences = postHistorySharedPreferences;
        this.postType = postType;
        this.sortType = sortType;
        this.postFilter = postFilter;
        this.readPostsList = readPostsList;
        this.loader = loader;

        sortTypeLiveData = new MutableLiveData<>(sortType);
        postFilterLiveData = new MutableLiveData<>(postFilter);

        sortTypeAndPostFilterLiveData = new SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData);

        Pager<String, Post> pager = new Pager<>(new PagingConfig(100, PREFETCH_DISTANCE, false, 10), this::returnPagingSoruce);

        posts = Transformations.switchMap(sortTypeAndPostFilterLiveData, sortAndPostFilter -> {
            changeSortTypeAndPostFilter(
                    Objects.requireNonNull(sortTypeLiveData.getValue()), Objects.requireNonNull(postFilterLiveData.getValue()));
            return PagingLiveData.cachedIn(PagingLiveData.getLiveData(pager), ViewModelKt.getViewModelScope(this));
        });

        filteredPosts = buildFilteredPosts();

        hideReadPostsValue.setValue(isHideReadPostsAutomaticallyOn());
    }

    // PostType.SUBREDDIT || PostType.ANONYMOUS_FRONT_PAGE || PostType.ANONYMOUS_MULTIREDDIT
    public PostViewModel(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                         @Nullable String accessToken, @NonNull String accountName,
                         SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                         @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String subredditName, @PostType int postType,
                         SortType sortType, PostFilter postFilter, ReadPostsListInterface readPostsList,
                         UserProfileImagesBatchLoader loader, boolean randomSubredditFeed) {
        this.executor = executor;
        this.retrofit = retrofit;
        this.redditDataRoomDatabase = redditDataRoomDatabase;
        this.accessToken = accessToken;
        this.accountName = accountName;
        this.sharedPreferences = sharedPreferences;
        this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
        this.postHistorySharedPreferences = postHistorySharedPreferences;
        this.postType = postType;
        this.sortType = sortType;
        this.postFilter = postFilter;
        this.readPostsList = readPostsList;
        this.loader = loader;
        this.name = subredditName;
        this.randomSubredditFeed = randomSubredditFeed;

        sortTypeLiveData = new MutableLiveData<>(sortType);
        postFilterLiveData = new MutableLiveData<>(postFilter);

        sortTypeAndPostFilterLiveData = new SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData);

        Pager<String, Post> pager = new Pager<>(new PagingConfig(100, PREFETCH_DISTANCE, false, 10), this::returnPagingSoruce);

        posts = Transformations.switchMap(sortTypeAndPostFilterLiveData, sortAndPostFilter -> {
            changeSortTypeAndPostFilter(
                    Objects.requireNonNull(sortTypeLiveData.getValue()), Objects.requireNonNull(postFilterLiveData.getValue()));
            return PagingLiveData.cachedIn(PagingLiveData.getLiveData(pager), ViewModelKt.getViewModelScope(this));
        });

        filteredPosts = buildFilteredPosts();

        hideReadPostsValue.setValue(isHideReadPostsAutomaticallyOn());
    }

    // PostType.MULTIREDDIT
    public PostViewModel(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                         @Nullable String accessToken, @NonNull String accountName,
                         SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                         @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String multiredditPath, @Nullable String query,
                         @PostType int postType, SortType sortType, PostFilter postFilter, ReadPostsListInterface readPostsList,
                         UserProfileImagesBatchLoader loader) {
        this.executor = executor;
        this.retrofit = retrofit;
        this.redditDataRoomDatabase = redditDataRoomDatabase;
        this.accessToken = accessToken;
        this.accountName = accountName;
        this.sharedPreferences = sharedPreferences;
        this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
        this.postHistorySharedPreferences = postHistorySharedPreferences;
        this.postType = postType;
        this.sortType = sortType;
        this.postFilter = postFilter;
        this.readPostsList = readPostsList;
        this.loader = loader;
        this.name = multiredditPath;
        this.query = query;

        sortTypeLiveData = new MutableLiveData<>(sortType);
        postFilterLiveData = new MutableLiveData<>(postFilter);

        sortTypeAndPostFilterLiveData = new SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData);

        Pager<String, Post> pager = new Pager<>(new PagingConfig(100, PREFETCH_DISTANCE, false, 10), this::returnPagingSoruce);

        posts = Transformations.switchMap(sortTypeAndPostFilterLiveData, sortAndPostFilter -> {
            changeSortTypeAndPostFilter(
                    Objects.requireNonNull(sortTypeLiveData.getValue()), Objects.requireNonNull(postFilterLiveData.getValue()));
            return PagingLiveData.cachedIn(PagingLiveData.getLiveData(pager), ViewModelKt.getViewModelScope(this));
        });

        filteredPosts = buildFilteredPosts();

        hideReadPostsValue.setValue(isHideReadPostsAutomaticallyOn());
    }

    // PostPagingSource.TYPE_USER
    public PostViewModel(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                         @Nullable String accessToken, @NonNull String accountName,
                         SharedPreferences sharedPreferences,
                         @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                         @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String username,
                         @PostType int postType, SortType sortType, PostFilter postFilter, @Nullable String userWhere,
                         ReadPostsListInterface readPostsList, UserProfileImagesBatchLoader loader) {
        this.executor = executor;
        this.retrofit = retrofit;
        this.redditDataRoomDatabase = redditDataRoomDatabase;
        this.accessToken = accessToken;
        this.accountName = accountName;
        this.sharedPreferences = sharedPreferences;
        this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
        this.postHistorySharedPreferences = postHistorySharedPreferences;
        this.postType = postType;
        this.sortType = sortType;
        this.postFilter = postFilter;
        this.readPostsList = readPostsList;
        this.loader = loader;
        this.name = username;
        this.userWhere = userWhere;

        sortTypeLiveData = new MutableLiveData<>(sortType);
        postFilterLiveData = new MutableLiveData<>(postFilter);

        sortTypeAndPostFilterLiveData = new SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData);

        Pager<String, Post> pager = new Pager<>(new PagingConfig(100, PREFETCH_DISTANCE, false, 10), this::returnPagingSoruce);

        posts = Transformations.switchMap(sortTypeAndPostFilterLiveData, sortAndPostFilter -> {
            changeSortTypeAndPostFilter(
                    Objects.requireNonNull(sortTypeLiveData.getValue()), Objects.requireNonNull(postFilterLiveData.getValue()));
            return PagingLiveData.cachedIn(PagingLiveData.getLiveData(pager), ViewModelKt.getViewModelScope(this));
        });

        filteredPosts = buildFilteredPosts();

        hideReadPostsValue.setValue(isHideReadPostsAutomaticallyOn());
    }

    // postType == PostType.SEARCH
    public PostViewModel(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                         @Nullable String accessToken, @NonNull String accountName,
                         SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                         @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String subredditName, @Nullable String query,
                         @Nullable String trendingSource, @PostType int postType, SortType sortType, PostFilter postFilter,
                         ReadPostsListInterface readPostsList, UserProfileImagesBatchLoader loader) {
        this.executor = executor;
        this.retrofit = retrofit;
        this.redditDataRoomDatabase = redditDataRoomDatabase;
        this.accessToken = accessToken;
        this.accountName = accountName;
        this.sharedPreferences = sharedPreferences;
        this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
        this.postHistorySharedPreferences = postHistorySharedPreferences;
        this.postType = postType;
        this.sortType = sortType;
        this.postFilter = postFilter;
        this.readPostsList = readPostsList;
        this.loader = loader;
        this.name = subredditName;
        this.query = query;
        this.trendingSource = trendingSource;

        sortTypeLiveData = new MutableLiveData<>(sortType);
        postFilterLiveData = new MutableLiveData<>(postFilter);

        sortTypeAndPostFilterLiveData = new SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData);

        Pager<String, Post> pager = new Pager<>(new PagingConfig(100, PREFETCH_DISTANCE, false, 10), this::returnPagingSoruce);

        posts = Transformations.switchMap(sortTypeAndPostFilterLiveData, sortAndPostFilter -> {
            changeSortTypeAndPostFilter(
                    Objects.requireNonNull(sortTypeLiveData.getValue()), Objects.requireNonNull(postFilterLiveData.getValue()));
            return PagingLiveData.cachedIn(PagingLiveData.getLiveData(pager), ViewModelKt.getViewModelScope(this));
        });

        filteredPosts = buildFilteredPosts();

        hideReadPostsValue.setValue(isHideReadPostsAutomaticallyOn());
    }

    /**
     * The feed as the fragment sees it: {@link #posts} with the two filters that belong to the
     * screen rather than to the listing layered on top -- read posts, once the user has hidden
     * them, and non-media posts, while the gallery layout is showing media only.
     *
     * <p>Both filter the cached paging stream on the way out instead of being handed to the paging
     * source, so toggling either one re-filters what is already loaded rather than refetching the
     * feed. {@link PostFilter}, by contrast, is applied while parsing the response, which is why a
     * change to it costs a whole new fetch.
     */
    private LiveData<PagingData<Post>> buildFilteredPosts() {
        return PagingLiveData.cachedIn(Transformations.switchMap(hideReadPostsAndMediaOnlyLiveData,
                hideReadPostsAndMediaOnly -> Transformations.map(
                        posts,
                        postPagingData -> PagingDataTransforms.filter(
                                postPagingData, executor, this::isPostVisible))), ViewModelKt.getViewModelScope(this));
    }

    private boolean isPostVisible(Post post) {
        if (Boolean.TRUE.equals(hideReadPostsValue.getValue()) && post.isRead() && !isPinnedHere(post)) {
            return false;
        }
        return !Boolean.TRUE.equals(mediaOnlyValue.getValue()) || post.isMediaPost();
    }

    /**
     * Whether {@code post}'s pin belongs to the feed on screen: stickied, on a feed the reader
     * reached by naming one place -- a subreddit's own page, a search, or the other-discussions
     * listing for a single post.
     *
     * <p>Such a post survives hiding read posts. A subreddit's announcement and its daily thread are
     * what a reader comes back to, and hiding read posts is a convenience switched on once rather
     * than a request aimed at any particular post, so opening one should not be what makes it
     * disappear. A post filter is the opposite -- a rule the user wrote -- and {@link
     * PostFilter#isPostAllowed} applies those to pinned posts like any other (issue #420).
     *
     * <p>Reddit sends {@code stickied: true} to every listing that carries the post, not just to the
     * subreddit that pinned it, so the flag alone would also exempt a post pinned somewhere else
     * entirely. Hence the rest of the test: Home and a multireddit are their own post types, and the
     * two {@link PostType#SUBREDDIT} feeds carrying subreddits the reader never opened are ruled out
     * separately -- a firehose (r/all, r/popular, ContinuumAll) by name, and a random tab by {@link
     * #randomSubredditFeed}, whose {@link #name} is whichever subreddit the roll landed on. Each of
     * those labels every post with its own subreddit and draws no pin, so a read post lingering
     * there would have nothing on screen to explain it.
     *
     * <p>The two feeds that are neither: a {@link PostType#SEARCH} run from outside any subreddit
     * has a null {@code name} and is exempt like the rest of search, and a {@code DUPLICATES} feed
     * keys on a post id rather than a subreddit name, which no firehose name can collide with.
     */
    private boolean isPinnedHere(Post post) {
        return post.isStickied()
                && (postType == PostType.SUBREDDIT || postType == PostType.SEARCH
                        || postType == PostType.DUPLICATES)
                && !randomSubredditFeed
                && !Constants.isFirehoseSubreddit(name);
    }

    public LiveData<PagingData<Post>> getPosts() {
        return filteredPosts;
    }

    /**
     * Show only media posts, or stop doing so. Called by the fragment with the gallery layout's
     * "Media Posts Only" setting when the feed is first bound and again whenever the post layout
     * changes, so leaving the gallery layout brings the text, poll and link posts straight back.
     *
     * <p>Only an actual change is posted. Re-posting the current value would make the switchMap
     * tear down and rebuild the filter pipeline while the previous collection is still cancelling,
     * and the two collectors then race over the cached post stream and crash paging with a
     * ConcurrentModificationException -- the same trap {@link #hideReadPosts()} guards against
     * (issue #321).
     */
    public void setMediaOnly(boolean mediaOnly) {
        if (mediaOnly != Boolean.TRUE.equals(mediaOnlyValue.getValue())) {
            mediaOnlyValue.setValue(mediaOnly);
            PostPagingSource currentSource = pagingSource;
            if (currentSource != null) {
                currentSource.setMediaOnly(mediaOnly);
                if (mediaOnly) {
                    // Turning it on can leave nothing on screen: the pages already loaded were
                    // fetched without it and may hold no media at all, and a feed presenting nothing
                    // never asks Paging for more (see PostPagingSource#loadFuture). Reload so those
                    // pages are fetched again by a source that now knows to keep going until it has
                    // something to show. Only on the way on -- turning it off can only add posts
                    // back, and those are already cached.
                    currentSource.invalidate();
                }
            }
        }
    }

    @Nullable
    public String getSearchQuery() {
        return searchQuery;
    }

    // Refreshes the current PostPagingSource in place (invalidate() rebuilds it from the factory with
    // the new query) rather than reposting a LiveData, so the LiveData/cachedIn/read-hidden-filter
    // pipeline is not torn down and rebuilt while a slow load-all is still collecting. A non-empty
    // query makes the source load the whole saved listing, filter it, and return every match at once;
    // an empty query restores the normal paginated listing. Clearing the query drops the cached
    // listing so reopening search refetches.
    public void searchSaved(String query) {
        String normalized = query == null ? "" : query;
        if (!normalized.equals(searchQuery == null ? "" : searchQuery)) {
            searchQuery = normalized;
            if (normalized.isEmpty()) {
                savedSearchCache.invalidate();
            }
            PostPagingSource currentSource = pagingSource;
            if (currentSource != null) {
                currentSource.invalidate();
            }
        }
    }

    public void hideReadPosts() {
        hideReadPostsRequested = true;
        updateHideReadPosts();
    }

    /**
     * Brings both feed filters up to date at once: media-only as the fragment passes it, and
     * Settings > Post History > Hide Read Posts Automatically re-read. The fragment calls this
     * whenever either setting changes: MainActivity outlives a settings change, so its feeds would
     * otherwise keep the hide-read value they were built with, and a refresh would go on showing
     * read posts until the app was restarted (issue #442).
     *
     * <p>Both in one emission: coming back from Settings with both changed would otherwise rebuild
     * the filter pipeline twice back to back, the second while the first collection is still
     * cancelling -- the race behind issue #321.
     */
    public void applyFeedFilters(boolean mediaOnly) {
        hideReadPostsAndMediaOnlyLiveData.hold();
        try {
            setMediaOnly(mediaOnly);
            updateHideReadPosts();
        } finally {
            hideReadPostsAndMediaOnlyLiveData.release();
        }
    }

    private void updateHideReadPosts() {
        boolean hide = hideReadPostsRequested || isHideReadPostsAutomaticallyOn();
        // Only an actual change is posted. Re-setting the same value makes the switchMap tear down and
        // rebuild the filter pipeline while the previous collection is still cancelling; the two
        // collectors then race over the cached post stream and crash paging with a
        // ConcurrentModificationException (issue #321). A real change is the safe single-rebuild case.
        if (hide != Boolean.TRUE.equals(hideReadPostsValue.getValue())) {
            hideReadPostsValue.setValue(hide);
        }
    }

    /**
     * Whether the Post History settings hide read posts in this feed: the main switch, and for a
     * subreddit, a user or a search the switch for that kind of feed as well. The firehose
     * subreddits count as front pages rather than as subreddits the reader chose.
     */
    private boolean isHideReadPostsAutomaticallyOn() {
        SharedPreferences prefs = postHistorySharedPreferences;
        if (prefs == null || !prefs.getBoolean(
                AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_BASE), false)) {
            return false;
        }
        switch (postType) {
            case PostType.FRONT_PAGE:
            case PostType.MULTIREDDIT:
            case PostType.DUPLICATES:
            case PostType.ANONYMOUS_FRONT_PAGE:
            case PostType.ANONYMOUS_MULTIREDDIT:
                return true;
            case PostType.SUBREDDIT:
                return Constants.isFirehoseSubreddit(name) || prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_SUBREDDITS_BASE), false);
            case PostType.SEARCH:
                return prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE), false);
            default:
                // Every other type is built by the user-posts constructor.
                return prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_USERS_BASE), false);
        }
    }

    public PostPagingSource returnPagingSoruce() {
        PostPagingSource paging3PagingSource;
        switch (postType) {
            case PostType.FRONT_PAGE:
                paging3PagingSource = new PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postType, sortType, postFilter, readPostsList);
                break;
            case PostType.SUBREDDIT:
            case PostType.ANONYMOUS_FRONT_PAGE:
            case PostType.ANONYMOUS_MULTIREDDIT:
            case PostType.DUPLICATES:
                paging3PagingSource = new PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, postType, sortType, postFilter, readPostsList);
                break;
            case PostType.MULTIREDDIT:
                paging3PagingSource = new PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, query, postType, sortType, postFilter, readPostsList);
                break;
            case PostType.SEARCH:
                paging3PagingSource = new PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, query, trendingSource, postType, sortType, postFilter, readPostsList);
                break;
            default:
                //User
                paging3PagingSource = new PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, postType, sortType, postFilter, userWhere, searchQuery, savedSearchCache, readPostsList);
                break;
        }
        // Pagination only: the source never drops a post for this, it just refuses to stop on a page
        // the feed would show nothing from. See PostPagingSource#loadFuture.
        paging3PagingSource.setMediaOnly(Boolean.TRUE.equals(mediaOnlyValue.getValue()));
        // Not consumed here. Setting up the feed builds a source and then immediately invalidates
        // it -- the sort/filter LiveData settles a moment after the first one is made -- so a
        // request spent on creation would be spent on a source that never serves a load. The source
        // itself clears the flag once a load has actually used it.
        paging3PagingSource.setResumeRequest(resumeFeedKey, resumeFromCache, resumeExpectedCount);
        paging3PagingSource.setRefreshPrewarmer(refreshPrewarmer);
        paging3PagingSource.setPopularGeoFilter(popularGeoFetcher, popularGeoFilter);
        pagingSource = paging3PagingSource;
        return paging3PagingSource;
    }

    /**
     * Ask the feed to be restored from the resume cache rather than fetched, and to keep writing
     * itself back to {@code feedKey}. Call before the feed is first observed.
     *
     * @param fromCache      whether the first load should come from disk
     * @param expectedCount  how many posts the feed held when it was recorded
     */
    public void setResumeRequest(@Nullable String feedKey, boolean fromCache, int expectedCount) {
        this.resumeFeedKey = feedKey;
        this.resumeFromCache = fromCache;
        this.resumeExpectedCount = expectedCount;
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            // The source is built before the fragment reaches this point, so it needs the request
            // too -- unless it has already served a load, past which a keyless load is a refresh,
            // and a refresh is a request for the top of the listing rather than the cache.
            currentSource.setResumeRequest(feedKey, fromCache && !currentSource.hasLoaded(),
                    expectedCount);
        }
    }

    /**
     * Drop a pending restore without dropping the key. A refresh, a sort change or a filter change
     * is a request for the top of the listing, which is the one thing the cached copy must not
     * serve -- but the feed still records itself for next time.
     */
    public void cancelResumeRestore() {
        resumeFromCache = false;
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            currentSource.setResumeRequest(resumeFeedKey, false, resumeExpectedCount);
        }
    }

    /**
     * Have every refreshed page warmed by {@code refreshPrewarmer} before the feed shows it, or stop
     * with null. The fragment sets it while it has a view and clears it when the view goes, because
     * this view model outlives the view and must not keep it.
     */
    public void setRefreshPrewarmer(@Nullable RefreshPrewarmer<Post> refreshPrewarmer) {
        this.refreshPrewarmer = refreshPrewarmer;
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            currentSource.setRefreshPrewarmer(refreshPrewarmer);
        }
    }

    /**
     * Narrow r/popular to {@code geoFilter}'s country, or show Everywhere with null. Call before the
     * feed is first observed; {@link #changePopularGeoFilter} is for a change after that.
     *
     * @return whether the feed is reloading for it: a view model handed back to a new view, with
     *         the country changed while there was no view to hear it
     */
    public boolean setPopularGeoFilter(PopularGeoFetcher fetcher, @Nullable String geoFilter) {
        boolean changed = !Objects.equals(this.popularGeoFilter, geoFilter);
        this.popularGeoFetcher = fetcher;
        this.popularGeoFilter = geoFilter;
        PostPagingSource currentSource = pagingSource;
        if (currentSource == null) {
            return false;
        }
        if (!currentSource.hasLoaded()) {
            // Built before the fragment got here, as with the resume request.
            currentSource.setPopularGeoFilter(fetcher, geoFilter);
            return false;
        }
        if (changed) {
            // Its pages are the old country's, and a source never mixes two.
            cancelResumeRestore();
            currentSource.invalidate();
            return true;
        }
        return false;
    }

    /**
     * Show r/popular for another country, or Everywhere with null. A different country is a
     * different listing, so the feed reloads from the top rather than from the resume cache.
     *
     * <p>The current source is invalidated rather than a LiveData reposted: Paging builds the next
     * one from {@link #returnPagingSoruce()} with the new country, and the filter pipeline is not
     * torn down and rebuilt while the old collection is still cancelling (the race behind issue
     * #321).
     */
    public void changePopularGeoFilter(@Nullable String geoFilter) {
        this.popularGeoFilter = geoFilter;
        cancelResumeRestore();
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            currentSource.invalidate();
        }
    }

    /** Persist the loaded feed for a later resume, anchored on {@code anchorFullname}. */
    public void storeFeedCache(@Nullable String anchorFullname, @Nullable List<Post> shownPosts) {
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            currentSource.storeFeedCache(anchorFullname, shownPosts);
        }
    }

    // Called by the Saved screen's pull-to-refresh so a refresh while a search is active refetches
    // the listing instead of serving the cached copy. Also drops the persistent hard-TTL cache so a
    // later tab reopen won't serve the pre-refresh list.
    public void invalidateSavedSearchCache() {
        savedSearchCache.invalidate();
        if (PostPagingSource.USER_WHERE_SAVED.equals(userWhere)) {
            SavedPostCache.invalidate();
        }
    }

    // Drops only the in-memory Saved search cache. Used after an in-app save/unsave (the persistent
    // SavedPostCache is already invalidated at the SaveThing funnel), so a search in progress on the
    // Saved tab refetches instead of re-filtering a list that still holds the just-unsaved item.
    public void invalidateInMemorySavedSearchCache() {
        savedSearchCache.invalidate();
    }

    // The "Bypass cache (fetch fresh)" toggle. Drops the persistent and in-memory Saved caches and
    // rebuilds the source, so the reload re-walks the network for the whole history and rewrites the
    // cache, instead of serving the copy still within its TTL.
    public void forceFreshSavedLoad() {
        SavedPostCache.invalidate();
        savedSearchCache.invalidate();
        PostPagingSource currentSource = pagingSource;
        if (currentSource != null) {
            currentSource.invalidate();
        }
    }

    private void changeSortTypeAndPostFilter(SortType sortType, PostFilter postFilter) {
        this.sortType = sortType;
        this.postFilter = postFilter;
    }

    public void changeSortType(SortType sortType) {
        // A different sort reorders the saved listing, so the cached search copy is stale.
        savedSearchCache.invalidate();
        cancelResumeRestore();
        sortTypeLiveData.postValue(sortType);
    }

    public void changePostFilter(PostFilter postFilter) {
        // A different filter changes which items pass, so the cached search copy is stale.
        savedSearchCache.invalidate();
        cancelResumeRestore();
        postFilterLiveData.postValue(postFilter);
    }

    // Used by the anonymous home/multireddit feed, whose subreddit list is assembled locally and can
    // change while this ViewModel is alive (e.g. subscribing from another screen). Updates the names
    // read by returnPagingSoruce() and re-triggers the paging pipeline so a fresh PostPagingSource is
    // built with them. Re-posting the current sort type rebuilds the feed exactly as changeSortType
    // does; without it the cached PagingData (and its stale names) would stick around.
    public void changeSubredditName(@Nullable String name) {
        this.name = name;
        sortTypeLiveData.postValue(sortTypeLiveData.getValue());
    }

    public static class Factory extends ViewModelProvider.NewInstanceFactory {
        private final Executor executor;
        private final Retrofit retrofit;
        private final RedditDataRoomDatabase redditDataRoomDatabase;
        @Nullable
        private String accessToken;
        private String accountName;
        private final SharedPreferences sharedPreferences;
        @Nullable
        private SharedPreferences postFeedScrolledPositionSharedPreferences;
        @Nullable
        private SharedPreferences postHistorySharedPreferences;
        @Nullable
        private String name;
        @Nullable
        private String query;
        @Nullable
        private String trendingSource;
        @PostType
        private final int postType;
        private final SortType sortType;
        private final PostFilter postFilter;
        @Nullable
        private String userWhere;
        /** Passed through to {@link PostViewModel#randomSubredditFeed}; false for every other feed. */
        private boolean randomSubredditFeed;
        private final ReadPostsListInterface readPostsList;
        private final UserProfileImagesBatchLoader loader;

        // Front page
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       @Nullable String accessToken, @NonNull String accountName,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                       @Nullable SharedPreferences postHistorySharedPreferences, @PostType int postType, SortType sortType,
                       PostFilter postFilter, ReadPostsListInterface readPostsList,
                       UserProfileImagesBatchLoader loader) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            this.accessToken = accessToken;
            this.accountName = accountName;
            this.sharedPreferences = sharedPreferences;
            this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            this.readPostsList = readPostsList;
            this.loader = loader;
        }

        // PostType.SUBREDDIT
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       @Nullable String accessToken, @NonNull String accountName,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                       @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String name, @PostType int postType, SortType sortType,
                       PostFilter postFilter, ReadPostsListInterface readPostsList,
                       UserProfileImagesBatchLoader loader, boolean randomSubredditFeed) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            this.accessToken = accessToken;
            this.accountName = accountName;
            this.sharedPreferences = sharedPreferences;
            this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.name = name;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            this.readPostsList = readPostsList;
            this.loader = loader;
            this.randomSubredditFeed = randomSubredditFeed;
        }

        // PostType.MULTIREDDIT
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       @Nullable String accessToken, @NonNull String accountName,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                       SharedPreferences postHistorySharedPreferences, @Nullable String name, @Nullable String query, @PostType int postType, SortType sortType,
                       PostFilter postFilter, ReadPostsListInterface readPostsList,
                       UserProfileImagesBatchLoader loader) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            this.accessToken = accessToken;
            this.accountName = accountName;
            this.sharedPreferences = sharedPreferences;
            this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.name = name;
            this.query = query;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            this.readPostsList = readPostsList;
            this.loader = loader;
        }

        //User posts
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       @Nullable String accessToken, @NonNull String accountName,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                       @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String username, @PostType int postType,
                       SortType sortType, PostFilter postFilter, @Nullable String where, ReadPostsListInterface readPostsList,
                       UserProfileImagesBatchLoader loader) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            this.accessToken = accessToken;
            this.accountName = accountName;
            this.sharedPreferences = sharedPreferences;
            this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.name = username;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            userWhere = where;
            this.readPostsList = readPostsList;
            this.loader = loader;
        }

        // PostType.SEARCH
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       @Nullable String accessToken, @NonNull String accountName,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postFeedScrolledPositionSharedPreferences,
                       @Nullable SharedPreferences postHistorySharedPreferences, @Nullable String name, @Nullable String query, @Nullable String trendingSource,
                       @PostType int postType, SortType sortType, PostFilter postFilter, ReadPostsListInterface readPostsList,
                       UserProfileImagesBatchLoader loader) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            this.accessToken = accessToken;
            this.accountName = accountName;
            this.sharedPreferences = sharedPreferences;
            this.postFeedScrolledPositionSharedPreferences = postFeedScrolledPositionSharedPreferences;
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.name = name;
            this.query = query;
            this.trendingSource = trendingSource;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            this.readPostsList = readPostsList;
            this.loader = loader;
        }

        //Anonymous Front Page
        public Factory(Executor executor, Retrofit retrofit, RedditDataRoomDatabase redditDataRoomDatabase,
                       SharedPreferences sharedPreferences, @Nullable SharedPreferences postHistorySharedPreferences,
                       @Nullable String concatenatedSubredditNames,
                       @PostType int postType, SortType sortType, PostFilter postFilter,
                       ReadPostsListInterface readPostsList, UserProfileImagesBatchLoader loader) {
            this.executor = executor;
            this.retrofit = retrofit;
            this.redditDataRoomDatabase = redditDataRoomDatabase;
            // Anonymous browsing has no account, so this factory previously left accountName null and
            // create() forwarded that null to the view model / paging source. PostPagingSource then
            // both dereferences accountName (e.g. accountName.equals(ANONYMOUS_ACCOUNT) when merging
            // followed-user posts in an anonymous multireddit -> NPE) and, via the null-safe reversed
            // check ANONYMOUS_ACCOUNT.equals(accountName), silently skipped applying the local
            // anonymous vote/hide/save metadata. Using the real anonymous sentinel fixes both.
            this.accountName = Account.ANONYMOUS_ACCOUNT;
            this.sharedPreferences = sharedPreferences;
            // Anonymous browsing marks posts read too, so it honours Hide Read Posts Automatically.
            this.postHistorySharedPreferences = postHistorySharedPreferences;
            this.name = concatenatedSubredditNames;
            this.postType = postType;
            this.sortType = sortType;
            this.postFilter = postFilter;
            this.readPostsList = readPostsList;
            this.loader = loader;
        }

        @NonNull
        @Override
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (postType == PostType.FRONT_PAGE) {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, postType, sortType, postFilter, readPostsList, loader);
            } else if (postType == PostType.SEARCH) {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, name, query, trendingSource, postType, sortType, postFilter, readPostsList, loader);
            } else if (postType == PostType.SUBREDDIT || postType == PostType.DUPLICATES) {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, name, postType, sortType, postFilter, readPostsList, loader,
                        randomSubredditFeed);
            } else if (postType == PostType.MULTIREDDIT) {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, name, query, postType, sortType, postFilter, readPostsList, loader);
            } else if (postType == PostType.ANONYMOUS_FRONT_PAGE || postType == PostType.ANONYMOUS_MULTIREDDIT) {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, name, postType, sortType, postFilter, readPostsList, loader,
                        false);
            } else {
                return (T) new PostViewModel(executor, retrofit, redditDataRoomDatabase, accessToken,
                        accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postHistorySharedPreferences, name, postType, sortType, postFilter, userWhere, readPostsList, loader);
            }
        }
    }

    /**
     * The two feed-level filter flags as one trigger, so the filtered stream is rebuilt once when
     * either changes rather than being wired to whichever one happened to be added first.
     *
     * <p>Emits only on a real change. A MediatorLiveData dispatches every source when it becomes
     * active, so without this an ordinary combine would fire twice on the first observer and
     * rebuild the pipeline twice back to back -- the rebuild race behind issue #321.
     */
    private static class HideReadPostsAndMediaOnlyLiveData extends MediatorLiveData<Pair<Boolean, Boolean>> {
        private final LiveData<Boolean> hideReadPostsValue;
        private final LiveData<Boolean> mediaOnlyValue;
        // While held, a change to either flag waits for release(), which emits once for both.
        private boolean held;

        HideReadPostsAndMediaOnlyLiveData(LiveData<Boolean> hideReadPostsValue, LiveData<Boolean> mediaOnlyValue) {
            this.hideReadPostsValue = hideReadPostsValue;
            this.mediaOnlyValue = mediaOnlyValue;
            addSource(hideReadPostsValue, hideReadPosts -> update());
            addSource(mediaOnlyValue, mediaOnly -> update());
        }

        void hold() {
            held = true;
        }

        void release() {
            held = false;
            update();
        }

        private void update() {
            if (held) {
                return;
            }
            Pair<Boolean, Boolean> hideReadPostsAndMediaOnly =
                    Pair.create(hideReadPostsValue.getValue(), mediaOnlyValue.getValue());
            if (!hideReadPostsAndMediaOnly.equals(getValue())) {
                setValue(hideReadPostsAndMediaOnly);
            }
        }
    }

    private static class SortTypeAndPostFilterLiveData extends MediatorLiveData<Pair<PostFilter, SortType>> {
        public SortTypeAndPostFilterLiveData(LiveData<SortType> sortTypeLiveData, LiveData<PostFilter> postFilterLiveData) {
            addSource(sortTypeLiveData, sortType -> setValue(Pair.create(postFilterLiveData.getValue(), sortType)));
            addSource(postFilterLiveData, postFilter -> setValue(Pair.create(postFilter, sortTypeLiveData.getValue())));
        }
    }

    public void loadAuthorIcons(List<Post> posts, UserProfileImagesBatchLoader.LoadIconListener loadIconListener) {
        loader.loadAuthorImagesInPosts(accessToken, posts, loadIconListener);
    }

    public void approvePost(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        retrofit.create(RedditAPI.class).approveThing(APIUtils.getOAuthHeader(accessToken), params).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setApproved(true);
                    post.setApprovedBy(accountName);
                    post.setApprovedAtUTC(System.currentTimeMillis());
                    post.setRemoved(false, false);
                    moderationEventLiveData.postValue(new PostModerationEvent.Approved(post, position));
                } else {
                    moderationEventLiveData.postValue(new PostModerationEvent.ApproveFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(new PostModerationEvent.ApproveFailed(post, position));
            }
        });
    }

    public void removePost(@NonNull Post post, int position, boolean isSpam) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        params.put(APIUtils.SPAM_KEY, Boolean.toString(isSpam));
        retrofit.create(RedditAPI.class).removeThing(APIUtils.getOAuthHeader(accessToken), params).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setApproved(false);
                    post.setApprovedBy(null);
                    post.setApprovedAtUTC(0);
                    post.setRemoved(true, isSpam);
                    moderationEventLiveData.postValue(isSpam ? new PostModerationEvent.MarkedAsSpam(post, position): new PostModerationEvent.Removed(post, position));
                } else {
                    moderationEventLiveData.postValue(isSpam ? new PostModerationEvent.MarkAsSpamFailed(post, position) : new PostModerationEvent.RemoveFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(isSpam ? new PostModerationEvent.MarkAsSpamFailed(post, position) : new PostModerationEvent.RemoveFailed(post, position));
            }
        });
    }

    public void toggleSticky(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        params.put(APIUtils.STATE_KEY, Boolean.toString(!post.isStickied()));
        params.put(APIUtils.API_TYPE_KEY, APIUtils.API_TYPE_JSON);
        retrofit.create(RedditAPI.class).toggleStickyPost(APIUtils.getOAuthHeader(accessToken), params).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setIsStickied(!post.isStickied());
                    moderationEventLiveData.postValue(post.isStickied() ? new PostModerationEvent.SetStickyPost(post, position): new PostModerationEvent.UnsetStickyPost(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isStickied() ? new PostModerationEvent.UnsetStickyPostFailed(post, position) : new PostModerationEvent.SetStickyPostFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isStickied() ? new PostModerationEvent.UnsetStickyPostFailed(post, position) : new PostModerationEvent.SetStickyPostFailed(post, position));
            }
        });
    }

    public void toggleLock(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        Call<String> call = post.isLocked() ? retrofit.create(RedditAPI.class).unLockThing(APIUtils.getOAuthHeader(accessToken), params) : retrofit.create(RedditAPI.class).lockThing(APIUtils.getOAuthHeader(accessToken), params);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setIsLocked(!post.isLocked());
                    moderationEventLiveData.postValue(post.isLocked() ? new PostModerationEvent.Locked(post, position): new PostModerationEvent.Unlocked(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isLocked() ? new PostModerationEvent.UnlockFailed(post, position) : new PostModerationEvent.LockFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isLocked() ? new PostModerationEvent.UnlockFailed(post, position) : new PostModerationEvent.LockFailed(post, position));
            }
        });
    }

    public void toggleNSFW(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        Call<String> call = post.isNSFW() ? retrofit.create(RedditAPI.class).unmarkNSFW(APIUtils.getOAuthHeader(accessToken), params) : retrofit.create(RedditAPI.class).markNSFW(APIUtils.getOAuthHeader(accessToken), params);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setNSFW(!post.isNSFW());
                    moderationEventLiveData.postValue(post.isNSFW() ? new PostModerationEvent.MarkedNSFW(post, position): new PostModerationEvent.UnmarkedNSFW(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isNSFW() ? new PostModerationEvent.UnmarkNSFWFailed(post, position) : new PostModerationEvent.MarkNSFWFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isNSFW() ? new PostModerationEvent.UnmarkNSFWFailed(post, position) : new PostModerationEvent.MarkNSFWFailed(post, position));
            }
        });
    }

    public void toggleSpoiler(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        Call<String> call = post.isSpoiler() ? retrofit.create(RedditAPI.class).unmarkSpoiler(APIUtils.getOAuthHeader(accessToken), params) : retrofit.create(RedditAPI.class).markSpoiler(APIUtils.getOAuthHeader(accessToken), params);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setSpoiler(!post.isSpoiler());
                    moderationEventLiveData.postValue(post.isSpoiler() ? new PostModerationEvent.MarkedSpoiler(post, position): new PostModerationEvent.UnmarkedSpoiler(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isSpoiler() ? new PostModerationEvent.UnmarkSpoilerFailed(post, position) : new PostModerationEvent.MarkSpoilerFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isSpoiler() ? new PostModerationEvent.UnmarkSpoilerFailed(post, position) : new PostModerationEvent.MarkSpoilerFailed(post, position));
            }
        });
    }

    public void toggleMod(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        params.put(APIUtils.HOW_KEY, post.isModerator() ? APIUtils.HOW_NO : APIUtils.HOW_YES);
        retrofit.create(RedditAPI.class).toggleDistinguishedThing(APIUtils.getOAuthHeader(accessToken), params).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setIsModerator(!post.isModerator());
                    moderationEventLiveData.postValue(post.isModerator() ? new PostModerationEvent.DistinguishedAsMod(post, position) : new PostModerationEvent.UndistinguishedAsMod(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isModerator() ? new PostModerationEvent.UndistinguishAsModFailed(post, position) : new PostModerationEvent.DistinguishAsModFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isModerator() ? new PostModerationEvent.UndistinguishAsModFailed(post, position) : new PostModerationEvent.DistinguishAsModFailed(post, position));
            }
        });
    }

    public void toggleNotification(@NonNull Post post, int position) {
        Map<String, String> params = new HashMap<>();
        params.put(APIUtils.ID_KEY, post.getFullName());
        params.put(APIUtils.STATE_KEY, String.valueOf(!post.isSendReplies()));
        retrofit.create(RedditAPI.class).toggleRepliesNotification(APIUtils.getOAuthHeader(accessToken), params).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<String> call, @NonNull Response<String> response) {
                if (response.isSuccessful()) {
                    post.setSendReplies(!post.isSendReplies());
                    moderationEventLiveData.postValue(post.isSendReplies() ? new PostModerationEvent.SetReceiveNotification(post, position): new PostModerationEvent.UnsetReceiveNotification(post, position));
                } else {
                    moderationEventLiveData.postValue(post.isSendReplies() ? new PostModerationEvent.UnsetReceiveNotificationFailed(post, position) : new PostModerationEvent.SetReceiveNotificationFailed(post, position));
                }
            }

            @Override
            public void onFailure(@NonNull Call<String> call, @NonNull Throwable throwable) {
                moderationEventLiveData.postValue(post.isSendReplies() ? new PostModerationEvent.UnsetReceiveNotificationFailed(post, position) : new PostModerationEvent.SetReceiveNotificationFailed(post, position));
            }
        });
    }

}
