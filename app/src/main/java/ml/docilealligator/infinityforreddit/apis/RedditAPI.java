package ml.docilealligator.infinityforreddit.apis;

import androidx.annotation.Nullable;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.Map;
import ml.docilealligator.infinityforreddit.thing.SortType;
import ml.docilealligator.infinityforreddit.utils.APIUtils;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.FieldMap;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.HeaderMap;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface RedditAPI {
    @FormUrlEncoded
    @POST("api/v1/access_token")
    Call<String> getAccessToken(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("r/{subredditName}/about.json?raw_json=1")
    Call<String> getSubredditData(@Path("subredditName") @Nullable String subredditName);

    @GET("r/{subredditName}/about.json?raw_json=1")
    Call<String> getSubredditDataOauth(@Path("subredditName") @Nullable String subredditName, @HeaderMap Map<String, String> headers);

    @GET("subreddits/mine/subscriber?raw_json=1")
    Call<String> getSubscribedThing(@Query("after") @Nullable String lastItem, @HeaderMap Map<String, String> headers);

    @GET("api/v1/me?raw_json=1")
    Call<String> getMyInfo(@HeaderMap Map<String, String> headers);

    @FormUrlEncoded
    @POST("api/vote")
    Call<String> voteThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("comments/{id}.json?raw_json=1")
    Call<String> getPostOauth(@Path("id") @Nullable String id, @HeaderMap Map<String, String> headers);

    @GET("comments/{id}.json?raw_json=1")
    Call<String> getPost(@Path("id") @Nullable String id);

    @GET("user/{username}/about.json?raw_json=1")
    Call<String> getUserData(@Path("username") @Nullable String username);

    @GET("user/{username}/about.json?raw_json=1&limit=100")
    Call<String> getUserDataOauth(@HeaderMap Map<String, String> headers, @Path("username") @Nullable String username);

    @GET("user/{username}/comments.json?raw_json=1&limit=100")
    Call<String> getUserComments(@Path("username") @Nullable String username, @Query("after") @Nullable String after,
                                 @Query("sort") SortType.Type sortType, @Query("t") @Nullable SortType.Time sortTime);

    @GET("user/{username}/comments.json?raw_json=1&limit=100")
    Call<String> getUserCommentsOauth(@HeaderMap Map<String, String> headers, @Path("username") @Nullable String username,
                                      @Query("after") @Nullable String after, @Query("sort") SortType.Type sortType,
                                      @Query("t") @Nullable SortType.Time sortTime);

    @GET("user/{username}/{where}.json?&type=comments&raw_json=1&limit=100")
    Call<String> getUserSavedCommentsOauth(@Path("username") @Nullable String username, @Path("where") @Nullable String where,
                                           @Query("after") @Nullable String lastItem, @Query("sort") SortType.Type sortType,
                                           @Query("t") @Nullable SortType.Time sortTime, @HeaderMap Map<String, String> headers);

    @FormUrlEncoded
    @POST("api/subscribe")
    Call<String> subredditSubscription(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("/api/info.json?raw_json=1")
    Call<String> getInfo(@Query("id") String id);

    @GET("/api/info.json?raw_json=1")
    Call<String> getInfoOauth(@Query("id") String id, @HeaderMap Map<String, String> headers);

    // Mixed post+comment listing (no type filter) used by Local Saved reconcile to collect the
    // fullnames currently present in the user's /saved listing.
    @GET("user/{username}/{where}.json?raw_json=1&limit=100")
    Call<String> getSavedThingsForReconcileOauth(@HeaderMap Map<String, String> headers,
                                                 @Path("username") @Nullable String username,
                                                 @Path("where") @Nullable String where,
                                                 @Query("after") @Nullable String after);

    @GET("subreddits/search.json?raw_json=1&limit=100")
    Call<String> searchSubreddits(@Query("q") @Nullable String subredditName, @Query("after") @Nullable String after,
                                  @Query("sort") SortType.Type sort, @Query("include_over_18") int nsfw,
                                  @HeaderMap Map<String, String> headers);

    @GET("search.json?raw_json=1&type=user&limit=100")
    Call<String> searchUsers(@Query("q") String profileName, @Query("after") @Nullable String after,
                             @Query("sort") SortType.Type sort, @Query("include_over_18") int nsfw);

    // raw_json=1: the response's comment/message body is parsed into the local model, and without it
    // Reddit html-escapes '>', '<' and '&', which then surface as "&gt;" in Edit (issue #497).
    @FormUrlEncoded
    @POST("api/comment?raw_json=1")
    Call<String> sendCommentOrReplyToMessage(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("api/del")
    Call<String> delete(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("api/submit")
    Call<String> submit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("api/crosspostable_subreddits?raw_json=1")
    Call<String> getCrosspostableSubreddits(@HeaderMap Map<String, String> headers, @Query("sr_name") String sourceSubredditName);

    @GET("api/v1/{subredditName}/post_requirements?raw_json=1")
    Call<String> getPostRequirements(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @FormUrlEncoded
    @POST("api/media/asset.json?raw_json=1&gilding_detail=1")
    Call<String> uploadImage(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("r/{subredditName}/api/link_flair_v2.json?raw_json=1")
    Call<String> getFlairs(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @GET("/r/{subredditName}/about/rules.json?raw_json=1")
    Call<String> getRules(@Path("subredditName") @Nullable String subredditName);

    /** The subreddit's old-Reddit stylesheet and its uploaded images, for comment faces. */
    @GET("/r/{subredditName}/about/stylesheet.json?raw_json=1")
    Call<String> getSubredditStylesheet(@Path("subredditName") String subredditName);

    @GET("/r/{subredditName}/about/rules.json?raw_json=1")
    Call<String> getRulesOauth(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @GET("/comments/{id}/placeholder/{singleCommentId}.json?raw_json=1")
    Call<String> getPostAndCommentsSingleThreadByIdOauth(@Path("id") @Nullable String id, @Path("singleCommentId") String singleCommentId,
                                                         @Query("sort") SortType.Type sortType, @Query("context") @Nullable String contextNumber,
                                                         @HeaderMap Map<String, String> headers);

    @GET("/comments/{id}.json?raw_json=1")
    Call<String> getPostAndCommentsByIdOauth(@Path("id") @Nullable String id, @Query("sort") SortType.Type sortType,
                                             @HeaderMap Map<String, String> headers);

    @GET("/comments/{id}/placeholder/{singleCommentId}.json?raw_json=1")
    Call<String> getPostAndCommentsSingleThreadById(@Path("id") @Nullable String id, @Path("singleCommentId") String singleCommentId,
                                                    @Query("sort") SortType.Type sortType, @Query("context") @Nullable String contextNumber);

    @GET("/comments/{id}.json?raw_json=1")
    Call<String> getPostAndCommentsById(@Path("id") @Nullable String id, @Query("sort") SortType.Type sortType);

    @Multipart
    @POST(".")
    Call<String> uploadMediaToAWS(@PartMap() Map<String, RequestBody> params, @Part() MultipartBody.Part file);

    // raw_json=1: an edited comment's returned body replaces the local one; see
    // sendCommentOrReplyToMessage (issue #497).
    @FormUrlEncoded
    @POST("/api/editusertext?raw_json=1")
    Call<String> editPostOrComment(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/marknsfw")
    Call<String> markNSFW(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/unmarknsfw")
    Call<String> unmarkNSFW(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/spoiler")
    Call<String> markSpoiler(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/unspoiler")
    Call<String> unmarkSpoiler(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("{subredditNamePrefixed}/api/selectflair")
    Call<String> selectFlair(@Path("subredditNamePrefixed") String subredditName, @HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("/message/{where}.json?raw_json=1&limit=100")
    Call<String> getMessages(@HeaderMap Map<String, String> headers, @Path("where") @Nullable String where, @Query("after") @Nullable String after);

    @FormUrlEncoded
    @POST("/api/read_message")
    Call<String> readMessage(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> ids);

    @FormUrlEncoded
    @POST("/api/save")
    Call<String> save(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/unsave")
    Call<String> unsave(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/hide")
    Call<String> hide(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/unhide")
    Call<String> unhide(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/favorite")
    Call<String> favoriteThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("/api/multi/mine?expand_srs=true&raw_json=1")
    Call<String> getMyMultiReddits(@HeaderMap Map<String, String> headers);

    @GET("/api/multi/user/{username}?expand_srs=true&raw_json=1")
    Call<String> getUserMultiReddits(@HeaderMap Map<String, String> headers, @Path("username") @Nullable String username);

    @GET("/api/multi/user/{username}?expand_srs=true&raw_json=1")
    Call<String> getPublicUserMultiReddits(@Path("username") @Nullable String username);

    @FormUrlEncoded
    @POST("/api/multi/favorite?raw_json=1&gilding_detail=1")
    Call<String> favoriteMultiReddit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/multi/multipath?raw_json=1")
    Call<String> createMultiReddit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @PUT("/api/multi/multipath")
    Call<String> updateMultiReddit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @DELETE("/api/multi/multipath")
    Call<String> deleteMultiReddit(@HeaderMap Map<String, String> headers, @Query("multipath") @Nullable String multipath);

    @GET("/api/multi/multipath?expand_srs=true&raw_json=1")
    Call<String> getMultiRedditInfo(@HeaderMap Map<String, String> headers, @Query("multipath") @Nullable String multipath);

    @GET("/api/multi/multipath?expand_srs=true")
    ListenableFuture<Response<String>> getMultiRedditInfoListenableFuture(@HeaderMap Map<String, String> headers, @Query("multipath") @Nullable String multipath);

    @GET("/api/multi{multipath}?expand_srs=true&raw_json=1")
    Call<String> getPublicMultiRedditInfo(@Path(value = "multipath", encoded = true) String multipath);

    @FormUrlEncoded
    @POST("/api/report")
    Call<String> report(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/compose")
    Call<String> composePrivateMessage(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("api/block_user")
    Call<String> blockUser(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("r/{subredditName}/api/user_flair_v2.json?raw_json=1")
    Call<String> getUserFlairs(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @FormUrlEncoded
    @POST("/r/{subredditName}/api/selectflair?raw_json=1")
    Call<String> selectUserFlair(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params,
                                 @Path("subredditName") @Nullable String subredditName);

    @FormUrlEncoded
    @POST("api/v2/gold/gild")
    Call<String> awardThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    /**
     * Confirms a whole batch of candidate subreddit names in one request, comma-separated. A live
     * subreddit comes back with non-null {@code subscribers}, a banned or private one with null,
     * and a deleted one not at all. Used by the random-subreddit pick, which cannot ask Reddit for
     * randomness any more: {@code r/random} and {@code r/randnsfw} now resolve as banned subreddits.
     */
    @GET("/api/info.json?raw_json=1")
    Call<String> getSubredditsInfo(@HeaderMap Map<String, String> headers, @Query("sr_name") String subredditNames);

    @POST("/api/read_all_messages")
    Call<String> readAllMessages(@HeaderMap Map<String, String> headers);


    @FormUrlEncoded
    @PUT("/api/multi{multipath}/r/{subredditName}")
    Call<String> addSubredditToMultiReddit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params,
                                           @Path(value = "multipath", encoded = true) String multipath, @Path("subredditName") @Nullable String subredditName);

    @FormUrlEncoded
    @POST("/api/quarantine_option?raw_json=1")
    Call<String> optInQuarantinedSubreddit(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("/api/subreddit_autocomplete_v2?typeahead_active=true&include_profiles=false&raw_json=1")
    Call<String> subredditAutocomplete(@HeaderMap Map<String, String> headers, @Query("query") String query,
                                       @Query("include_over_18") boolean nsfw);

    @POST("/api/submit_gallery_post.json?resubmit=true&raw_json=1")
    Call<String> submitGalleryPost(@HeaderMap Map<String, String> headers, @Body String body);

    @POST("/api/submit_poll_post.json?resubmit=true&raw_json=1&gilding_detail=1")
    Call<String> submitPollPost(@HeaderMap Map<String, String> headers, @Body String body);

    @GET("/api/trending_searches_v1.json?withAds=0&raw_json=1&gilding_detail=1")
    Call<String> getTrendingSearches();

    @GET("/api/trending_searches_v1.json?withAds=0&raw_json=1&gilding_detail=1")
    Call<String> getTrendingSearchesOauth(@HeaderMap Map<String, String> headers);

    @GET("/r/{subredditName}/wiki/{wikiPage}.json?raw_json=1")
    Call<String> getWikiPage(@Path("subredditName") @Nullable String subredditName, @Path("wikiPage") String wikiPage);

    @GET("{sortType}?raw_json=1&limit=100&sr_detail=1")
    ListenableFuture<Response<String>> getBestPostsListenableFuture(@Path("sortType") SortType.Type sortType, @Query("t") @Nullable SortType.Time sortTime,
                                                                    @Query("after") @Nullable String lastItem, @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    ListenableFuture<Response<String>> getSubredditBestPostsOauthListenableFuture(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                            @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem, @Query("limit") int limit,
                                            @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    ListenableFuture<Response<String>> getSubredditBestPostsListenableFuture(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                                                             @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem, @Query("limit") int limit);

    /**
     * A listing narrowed to one country with {@code geo_filter}. Reddit only honours the filter
     * for its own website's token, so this goes out with that token rather than the account's: see
     * {@code PopularGeoFetcher}.
     */
    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    Call<String> getSubredditPostsWithGeoFilter(@Path("subredditName") String subredditName, @Path("sortType") SortType.Type sortType,
                                                @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem,
                                                @Query("limit") int limit, @Query("geo_filter") String geoFilter,
                                                @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    ListenableFuture<Response<String>> getAnonymousFrontPageOrMultiredditPostsListenableFuture(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                                                             @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem, @Query("limit") int limit,
                                                                                               @Header("User-Agent") String userAgent);

    // No type=links filter: on mixed listings (saved/upvoted/downvoted/hidden) Reddit's server-side
    // type filter terminates deep pagination early (~400 items), so we fetch the full post+comment
    // listing and drop comments client-side in ParsePost (t3 check). submitted is links-only anyway.
    @GET("user/{username}/{where}.json?raw_json=1&sr_detail=1")
    ListenableFuture<Response<String>> getUserPostsOauthListenableFuture(@Header(APIUtils.AUTHORIZATION_KEY) String authorization,
                                                                         @Path("username") @Nullable String username,
                                                                         @Path("where") @Nullable String where,
                                                                         @Query("after") @Nullable String lastItem,
                                                                         @Query("sort") @Nullable SortType.Type sortType,
                                                                         @Query("t") @Nullable SortType.Time sortTime,
                                                                         @Query("limit") int limit);

    @GET("user/{username}/submitted.json?raw_json=1&sr_detail=1")
    ListenableFuture<Response<String>> getUserPostsListenableFuture(@Path("username") @Nullable String username, @Query("after") @Nullable String lastItem,
                                                                    @Query("sort") SortType.Type sortType, @Query("t") @Nullable SortType.Time sortTime,
                                                                    @Query("limit") int limit);

    @GET("duplicates/{id}.json?raw_json=1&limit=100&sr_detail=1")
    ListenableFuture<Response<String>> getDuplicatesOauthListenableFuture(@Path("id") @Nullable String id, @Query("after") @Nullable String after,
                                                                          @HeaderMap Map<String, String> headers);

    @GET("duplicates/{id}.json?raw_json=1&limit=100&sr_detail=1")
    ListenableFuture<Response<String>> getDuplicatesListenableFuture(@Path("id") @Nullable String id, @Query("after") @Nullable String after,
                                                                     @Header("User-Agent") String userAgent);

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    ListenableFuture<Response<String>> searchPostsOauthListenableFuture(@Query("q") @Nullable String query, @Query("after") @Nullable String after,
                                  @Query("sort") SortType.Type sort, @Query("t") @Nullable SortType.Time sortTime,
                                  @Query("source") @Nullable String source,
                                  @HeaderMap Map<String, String> headers);

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    ListenableFuture<Response<String>> searchPostsListenableFuture(@Query("q") @Nullable String query, @Query("after") @Nullable String after,
                                                                   @Query("sort") SortType.Type sort, @Query("t") @Nullable SortType.Time sortTime,
                                                                   @Query("source") @Nullable String source);

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    ListenableFuture<Response<String>> searchPostsInSpecificSubredditOauthListenableFuture(@Path("subredditName") @Nullable String subredditName,
                                                     @Query("q") @Nullable String query, @Query("sort") SortType.Type sort,
                                                     @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String after,
                                                     @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    ListenableFuture<Response<String>> searchPostsInSpecificSubredditListenableFuture(@Path("subredditName") @Nullable String subredditName,
                                                                                      @Query("q") @Nullable String query, @Query("sort") SortType.Type sort,
                                                                                      @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String after);

    @GET("{multipath}/{sortType}.json?raw_json=1&limit=100&sr_detail=1")
    ListenableFuture<Response<String>> getMultiRedditPostsListenableFuture(@Path(value = "multipath", encoded = true) @Nullable String multiPath,
                                                                           @Path(value = "sortType", encoded = true) SortType.Type sortType,
                                                                           @Query("after") @Nullable String after, @Query("t") @Nullable SortType.Time sortTime);
    @GET("{multipath}/{sortType}.json?raw_json=1&sr_detail=1")
    ListenableFuture<Response<String>> getMultiRedditPostsOauthListenableFuture(@Path(value = "multipath", encoded = true) @Nullable String multiPath,
                                                                                @Path(value = "sortType", encoded = true) SortType.Type sortType,
                                                                                @Query("after") @Nullable String after, @Query("t") @Nullable SortType.Time sortTime,
                                                                                @HeaderMap Map<String, String> headers,
                                                                                @Query("limit") int limit);

    @GET("{multipath}/search.json?raw_json=1&limit=100&type=link&restrict_sr=on&sr_detail=true&include_over_18=1&always_show_media=1&sr_detail=1")
    ListenableFuture<Response<String>> searchMultiRedditPostsListenableFuture(@Path(value = "multipath", encoded = true) @Nullable String multiPath, @Query("q") @Nullable String query,
                                                                              @Query("after") @Nullable String after,
                                                                              @Query("sort") SortType.Type sortType,
                                                                              @Query("t") @Nullable SortType.Time sortTime);

    @GET("{multipath}/search.json?raw_json=1&limit=100&type=link&restrict_sr=on&sr_detail=true&include_over_18=1&always_show_media=1&sr_detail=1")
    ListenableFuture<Response<String>> searchMultiRedditPostsOauthListenableFuture(@Path(value = "multipath", encoded = true) @Nullable String multiPath, @Query("q") @Nullable String query,
                                                                                   @Query("after") @Nullable String after,
                                                                                   @Query("sort") SortType.Type sortType,
                                                                                   @Query("t") @Nullable SortType.Time sortTime,
                                                                                   @HeaderMap Map<String, String> headers);

    @GET("{sortType}?raw_json=1&limit=100&sr_detail=1")
    Call<String> getBestPosts(@Path("sortType") SortType.Type sortType, @Query("t") @Nullable SortType.Time sortTime,
                              @Query("after") @Nullable String lastItem, @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    Call<String> getSubredditBestPostsOauth(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                            @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem,
                                            @Query("limit") int limit,
                                            @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    Call<String> getSubredditBestPosts(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                       @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem,
                                       @Query("limit") int limit);

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    Call<String> getAnonymousFrontPageOrMultiredditPosts(@Path("subredditName") @Nullable String subredditName, @Path("sortType") SortType.Type sortType,
                                                         @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String lastItem, @Query("limit") int limit,
                                                         @Header("User-Agent") String userAgent);

    @GET("user/{username}/{where}.json?&type=links&raw_json=1&limit=100&sr_detail=1")
    Call<String> getUserPostsOauth(@Path("username") @Nullable String username, @Path("where") @Nullable String where,
                                                                         @Query("after") @Nullable String lastItem, @Query("sort") SortType.Type sortType,
                                                                         @Query("t") @Nullable SortType.Time sortTime, @HeaderMap Map<String, String> headers);

    @GET("user/{username}/submitted.json?raw_json=1&limit=100&sr_detail=1")
    Call<String> getUserPosts(@Path("username") @Nullable String username, @Query("after") @Nullable String lastItem,
                              @Query("sort") SortType.Type sortType, @Query("t") @Nullable SortType.Time sortTime);

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    Call<String> searchPostsOauth(@Query("q") @Nullable String query, @Query("after") @Nullable String after,
                                                                        @Query("sort") SortType.Type sort, @Query("t") @Nullable SortType.Time sortTime,
                                                                        @Query("source") @Nullable String source,
                                                                        @HeaderMap Map<String, String> headers);

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    Call<String> searchPosts(@Query("q") @Nullable String query, @Query("after") @Nullable String after,
                             @Query("sort") SortType.Type sort, @Query("t") @Nullable SortType.Time sortTime,
                             @Query("source") @Nullable String source);

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    Call<String> searchPostsInSpecificSubredditOauth(@Path("subredditName") @Nullable String subredditName,
                                                                                           @Query("q") @Nullable String query, @Query("sort") SortType.Type sort,
                                                                                           @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String after,
                                                                                           @HeaderMap Map<String, String> headers);

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    Call<String> searchPostsInSpecificSubreddit(@Path("subredditName") @Nullable String subredditName,
                                                @Query("q") @Nullable String query, @Query("sort") SortType.Type sort,
                                                @Query("t") @Nullable SortType.Time sortTime, @Query("after") @Nullable String after);

    @GET("{multipath}?raw_json=1&limit=100&sr_detail=1")
    Call<String> getMultiRedditPosts(@Path(value = "multipath", encoded = true) @Nullable String multiPath,
                                     @Query("after") @Nullable String after, @Query("t") @Nullable SortType.Time sortTime);

    @GET("{multipath}.json?raw_json=1&limit=100&sr_detail=1")
    Call<String> getMultiRedditPostsOauth(@Path(value = "multipath", encoded = true) @Nullable String multiPath,
                                                                                @Query("after") @Nullable String after, @Query("t") @Nullable SortType.Time sortTime,
                                                                                @HeaderMap Map<String, String> headers);

    @POST("r/{subredditName}/api/delete_sr_icon")
    Call<String> deleteSrIcon(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @POST("r/{subredditName}/api/delete_sr_banner")
    Call<String> deleteSrBanner(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @Multipart
    @POST("r/{subredditName}/api/upload_sr_img")
    Call<String> uploadSrImg(@HeaderMap Map<String, String> headers,
                             @Path("subredditName") @Nullable String subredditName,
                             @PartMap Map<String, RequestBody> params,
                             @Part MultipartBody.Part file);

    @GET("r/{subredditName}/about/edit?raw_json=1")
    Call<String> getSubredditSetting(@HeaderMap Map<String, String> headers, @Path("subredditName") @Nullable String subredditName);

    @FormUrlEncoded
    @POST("/api/site_admin")
    Call<String> postSiteAdmin(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/sendreplies")
    Call<String> toggleRepliesNotification(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @GET("/api/user_data_by_account_ids.json")
    Call<String> loadPartialUserDataOauth(@Query("ids") String commaSeparatedUserFullNames, @HeaderMap Map<String, String> headers);

    @GET("/api/user_data_by_account_ids.json")
    Call<String> loadPartialUserData(@Query("ids") String commaSeparatedUserFullNames);

    @FormUrlEncoded
    @POST("/api/approve")
    Call<String> approveThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/remove")
    Call<String> removeThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/set_subreddit_sticky")
    Call<String> toggleStickyPost(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/lock")
    Call<String> lockThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/unlock")
    Call<String> unLockThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);

    @FormUrlEncoded
    @POST("/api/distinguish")
    Call<String> toggleDistinguishedThing(@HeaderMap Map<String, String> headers, @FieldMap Map<String, String> params);
}
