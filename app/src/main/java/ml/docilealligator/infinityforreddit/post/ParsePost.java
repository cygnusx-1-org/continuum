package ml.docilealligator.infinityforreddit.post;

import android.net.Uri;
import android.os.Handler;
import android.text.Html;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ml.docilealligator.infinityforreddit.postfilter.PostFilter;
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface;
import ml.docilealligator.infinityforreddit.thing.MediaMetadata;
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils;
import ml.docilealligator.infinityforreddit.utils.JSONUtils;
import ml.docilealligator.infinityforreddit.utils.MlbUrlUtils;
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils;
import ml.docilealligator.infinityforreddit.utils.Utils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Created by alex on 3/21/18.
 */

public class ParsePost {
    @WorkerThread
    @Nullable
    public static LinkedHashSet<Post> parsePostsSync(@Nullable String response, int nPosts, PostFilter postFilter, @Nullable ReadPostsListInterface readPostsList) {
        if (response == null) {
            return null;
        }
        try {
            return parsePostsSync(new JSONObject(response), nPosts, postFilter, readPostsList);
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Overload taking an already-parsed listing so a caller that also needs the raw JSON (e.g. the
    // Saved cache) doesn't have to parse the response body a second time.
    @Nullable
    public static LinkedHashSet<Post> parsePostsSync(@Nullable JSONObject jsonResponse, int nPosts, PostFilter postFilter, @Nullable ReadPostsListInterface readPostsList) {
        if (jsonResponse == null) {
            return null;
        }
        LinkedHashSet<Post> newPosts = new LinkedHashSet<>();
        try {
            JSONArray allPostsData = jsonResponse.getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY);

            //Posts listing
            int numberOfPosts = (nPosts < 0 || nPosts > allPostsData.length()) ?
                    allPostsData.length() : nPosts;

            ArrayList<String> newPostsIds = new ArrayList<>();
            for (int i = 0; i < numberOfPosts; i++) {
                try {
                    if (!allPostsData.getJSONObject(i).getString(JSONUtils.KIND_KEY).equals("t3")) {
                        continue;
                    }
                    JSONObject data = allPostsData.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY);
                    Post post = parseBasicData(data);
                    if (PostFilter.isPostAllowed(post, postFilter)) {
                        newPosts.add(post);
                        newPostsIds.add(post.getId());
                    }
                } catch (JSONException e) {
                    Log.e("ParsePost", "parsePostsSync failed", e);
                }
            }

            if (readPostsList != null) {
                Set<String> readPostsIds = readPostsList.getReadPostsIdsByIds(newPostsIds);
                for (Post post: newPosts) {
                    if (readPostsIds.contains(post.getId())) {
                        post.markAsRead();
                    }
                }
            }

            return newPosts;
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Nullable
    public static String getLastItem(@Nullable String response) {
        if (response == null) {
            return null;
        }
        try {
            return getLastItem(new JSONObject(response));
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Nullable
    public static String getLastItem(@Nullable JSONObject response) {
        if (response == null) {
            return null;
        }
        try {
            JSONObject object = response.getJSONObject(JSONUtils.DATA_KEY);
            return object.isNull(JSONUtils.AFTER_KEY) ? null : object.getString(JSONUtils.AFTER_KEY);
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    // The /duplicates/{id} endpoint returns a two-element array: index 0 is the original post and
    // index 1 is the listing of other submissions of the same URL. Pull element 1 and parse it as a
    // normal posts listing.
    @Nullable
    public static LinkedHashSet<Post> parseDuplicatePostsSync(@Nullable String response, PostFilter postFilter, @Nullable ReadPostsListInterface readPostsList) {
        try {
            String duplicatesListing = new JSONArray(response).getJSONObject(1).toString();
            return parsePostsSync(duplicatesListing, -1, postFilter, readPostsList);
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Nullable
    public static String getDuplicatesLastItem(@Nullable String response) {
        try {
            JSONObject object = new JSONArray(response).getJSONObject(1).getJSONObject(JSONUtils.DATA_KEY);
            return object.isNull(JSONUtils.AFTER_KEY) ? null : object.getString(JSONUtils.AFTER_KEY);
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }


    public static void parsePost(Executor executor, Handler handler, String response, ParsePostListener parsePostListener) {
        executor.execute(() -> {
            try {
                JSONArray allData = new JSONArray(response).getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY);
                if (allData.length() == 0) {
                    handler.post(parsePostListener::onParsePostFail);
                    return;
                }
                JSONObject data = allData.getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY);
                Post post = parseBasicData(data);
                handler.post(() -> parsePostListener.onParsePostSuccess(post));
            } catch (JSONException e) {
                e.printStackTrace();
                handler.post(parsePostListener::onParsePostFail);
            }
        });
    }

    @WorkerThread
    @Nullable
    public static Post parsePostSync(String response) {
        try {
            JSONArray allData = new JSONArray(response).getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY);
            if (allData.length() == 0) {
                return null;
            }
            JSONObject data = allData.getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY);
            return parseBasicData(data);
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    @WorkerThread
    public static Post parseBasicData(JSONObject data) throws JSONException {
        String id = data.getString(JSONUtils.ID_KEY);
        String fullName = data.getString(JSONUtils.NAME_KEY);
        String subredditName = data.getString(JSONUtils.SUBREDDIT_KEY);
        String subredditNamePrefixed = data.getString(JSONUtils.SUBREDDIT_NAME_PREFIX_KEY);
        String subredditIconUrl = null;
        try {
            JSONObject srDetail = data.getJSONObject(JSONUtils.SR_DETAIL_KEY);
            if (srDetail.isNull(JSONUtils.COMMUNITY_ICON_KEY)) {
                subredditIconUrl = "";
            } else {
                subredditIconUrl = srDetail.getString(JSONUtils.COMMUNITY_ICON_KEY);
            }
            if (subredditIconUrl.isEmpty() && !srDetail.isNull(JSONUtils.ICON_IMG_KEY)) {
                subredditIconUrl = srDetail.getString(JSONUtils.ICON_IMG_KEY);
            }
        } catch (JSONException e) {
            Log.e("ParsePost", "parseBasicData failed", e);
        }
        String author = data.getString(JSONUtils.AUTHOR_KEY);
        String authorFullname = data.has(JSONUtils.AUTHOR_FULLNAME_KEY) ? data.getString(JSONUtils.AUTHOR_FULLNAME_KEY) : "";
        StringBuilder authorFlairHTMLBuilder = new StringBuilder();
        if (data.has(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY)) {
            JSONArray flairArray = data.getJSONArray(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY);
            for (int i = 0; i < flairArray.length(); i++) {
                JSONObject flairObject = flairArray.getJSONObject(i);
                String e = flairObject.getString(JSONUtils.E_KEY);
                if (e.equals("text")) {
                    authorFlairHTMLBuilder.append(Html.escapeHtml(flairObject.getString(JSONUtils.T_KEY)));
                } else if (e.equals("emoji")) {
                    authorFlairHTMLBuilder.append("<img src=\"").append(Html.escapeHtml(flairObject.getString(JSONUtils.U_KEY))).append("\">");
                }
            }
        }
        String authorFlair = data.isNull(JSONUtils.AUTHOR_FLAIR_TEXT_KEY) ? "" : data.getString(JSONUtils.AUTHOR_FLAIR_TEXT_KEY);
        String distinguished = data.getString(JSONUtils.DISTINGUISHED_KEY);
        String suggestedSort = data.has(JSONUtils.SUGGESTED_SORT_KEY) ? data.getString(JSONUtils.SUGGESTED_SORT_KEY) : null;
        long postTime = data.getLong(JSONUtils.CREATED_UTC_KEY) * 1000;
        String title = data.getString(JSONUtils.TITLE_KEY);
        int score = data.getInt(JSONUtils.SCORE_KEY);
        int voteType;
        int nComments = data.getInt(JSONUtils.NUM_COMMENTS_KEY);
        int upvoteRatio = (int) (data.getDouble(JSONUtils.UPVOTE_RATIO_KEY) * 100);
        boolean hidden = data.getBoolean(JSONUtils.HIDDEN_KEY);
        boolean spoiler = data.getBoolean(JSONUtils.SPOILER_KEY);
        boolean nsfw = data.getBoolean(JSONUtils.NSFW_KEY);
        boolean stickied = data.getBoolean(JSONUtils.STICKIED_KEY);
        boolean archived = data.getBoolean(JSONUtils.ARCHIVED_KEY);
        boolean locked = data.getBoolean(JSONUtils.LOCKED_KEY);
        boolean saved = data.getBoolean(JSONUtils.SAVED_KEY);
        boolean sendReplies = data.getBoolean(JSONUtils.SEND_REPLIES_KEY);
        boolean deleted = !data.isNull(JSONUtils.REMOVED_BY_CATEGORY_KEY) && data.getString(JSONUtils.REMOVED_BY_CATEGORY_KEY).equals("deleted");
        boolean removed = !data.isNull(JSONUtils.REMOVED_BY_CATEGORY_KEY) && data.getString(JSONUtils.REMOVED_BY_CATEGORY_KEY).equals("moderator");
        boolean canModPost = data.getBoolean(JSONUtils.CAN_MOD_POST_KEY);
        boolean approved = data.has(JSONUtils.APPROVED_KEY) && data.getBoolean(JSONUtils.APPROVED_KEY);
        long approvedAtUTC = data.has(JSONUtils.APPROVED_AT_UTC_KEY) ? (data.isNull(JSONUtils.APPROVED_AT_UTC_KEY) ? 0 : data.getLong(JSONUtils.APPROVED_AT_UTC_KEY) * 1000) : 0;
        String approvedBy = data.has(JSONUtils.APPROVED_BY_KEY) ? data.getString(JSONUtils.APPROVED_BY_KEY) : null;
        boolean spam = data.has(JSONUtils.SPAM_KEY) && data.getBoolean(JSONUtils.SPAM_KEY);

        StringBuilder postFlairHTMLBuilder = new StringBuilder();
        String flair = "";
        if (data.has(JSONUtils.LINK_FLAIR_RICHTEXT_KEY)) {
            JSONArray flairArray = data.getJSONArray(JSONUtils.LINK_FLAIR_RICHTEXT_KEY);
            for (int i = 0; i < flairArray.length(); i++) {
                JSONObject flairObject = flairArray.getJSONObject(i);
                String e = flairObject.getString(JSONUtils.E_KEY);
                if (e.equals("text")) {
                    postFlairHTMLBuilder.append(Html.escapeHtml(flairObject.getString(JSONUtils.T_KEY)));
                } else if (e.equals("emoji")) {
                    postFlairHTMLBuilder.append("<img src=\"").append(Html.escapeHtml(flairObject.getString(JSONUtils.U_KEY))).append("\">");
                }
            }
            flair = postFlairHTMLBuilder.toString();
        }

        if (flair.equals("") && data.has(JSONUtils.LINK_FLAIR_TEXT_KEY) && !data.isNull(JSONUtils.LINK_FLAIR_TEXT_KEY)) {
            flair = data.getString(JSONUtils.LINK_FLAIR_TEXT_KEY);
        }

        if (data.isNull(JSONUtils.LIKES_KEY)) {
            voteType = 0;
        } else {
            voteType = data.getBoolean(JSONUtils.LIKES_KEY) ? 1 : -1;
            score -= voteType;
        }

        String permalink = Html.fromHtml(data.getString(JSONUtils.PERMALINK_KEY)).toString();
        String thumbnailUrl = data.isNull(JSONUtils.THUMBNAIL_KEY) ? "" : data.getString(JSONUtils.THUMBNAIL_KEY);
        // Read here, before the crosspost branch below reassigns `data` to the parent post: an edit
        // belongs to this post, not to the post it crossposts. Reddit sends `false` (-> 0) when the
        // post was never edited and the edit time in seconds otherwise.
        long editedTimeMillis = data.optLong(JSONUtils.EDITED_KEY) * 1000;
        ArrayList<Post.Preview> previews = new ArrayList<>();

        // A link post that points at another Reddit post carries that post's image as a preview, but
        // served from the external-preview host. That host isn't reliably loadable here, while the
        // canonical preview.redd.it host (the same signed asset, used by the linked post itself) is.
        // Rewrite only for reddit links so genuine external-link previews (news sites, etc.) keep
        // their external-preview URLs. See the r/bestof -> r/MadeMeSmile case.
        String linkDomain = data.optString(JSONUtils.DOMAIN_KEY, "");
        boolean linksToReddit = linkDomain.equals("reddit.com") || linkDomain.endsWith(".reddit.com");

        if (data.has(JSONUtils.PREVIEW_KEY)) {
            JSONObject images = data.getJSONObject(JSONUtils.PREVIEW_KEY).getJSONArray(JSONUtils.IMAGES_KEY).getJSONObject(0);
            String previewUrl = normalizeRedditPreviewHost(images.getJSONObject(JSONUtils.SOURCE_KEY).getString(JSONUtils.URL_KEY), linksToReddit);
            int previewWidth = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.WIDTH_KEY);
            int previewHeight = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.HEIGHT_KEY);
            previews.add(new Post.Preview(previewUrl, previewWidth, previewHeight, "", ""));

            JSONArray thumbnailPreviews = images.getJSONArray(JSONUtils.RESOLUTIONS_KEY);

            for (int i = 0; i < thumbnailPreviews.length(); i++) {
                JSONObject thumbnailPreview = thumbnailPreviews.getJSONObject(i);
                String thumbnailPreviewUrl = normalizeRedditPreviewHost(thumbnailPreview.getString(JSONUtils.URL_KEY), linksToReddit);
                int thumbnailPreviewWidth = thumbnailPreview.getInt(JSONUtils.WIDTH_KEY);
                int thumbnailPreviewHeight = thumbnailPreview.getInt(JSONUtils.HEIGHT_KEY);

                previews.add(new Post.Preview(thumbnailPreviewUrl, thumbnailPreviewWidth, thumbnailPreviewHeight, "", ""));
            }
        }

        Map<String, MediaMetadata> mediaMetadataMap = JSONUtils.parseMediaMetadata(data);

        if (data.has(JSONUtils.CROSSPOST_PARENT_LIST) && data.getJSONArray(JSONUtils.CROSSPOST_PARENT_LIST).length() > 0) {
            //Cross post
            JSONObject parentData = data.getJSONArray(JSONUtils.CROSSPOST_PARENT_LIST).getJSONObject(0);

            // If the parent embeds its own media inline in the body (e.g. a self/text post with
            // images), inherit its media_metadata so the crosspost renders those images inline just
            // like the parent does, and drop the Reddit-generated preview — which would otherwise
            // show only a blurry duplicate of the same image above the body. See issue #317.
            Map<String, MediaMetadata> parentMediaMetadataMap = JSONUtils.parseMediaMetadata(parentData);
            boolean parentEmbedsInlineMedia = parentMediaMetadataMap != null && !parentMediaMetadataMap.isEmpty();
            if (parentEmbedsInlineMedia) {
                mediaMetadataMap = parentMediaMetadataMap;
                previews = new ArrayList<>();
                parentData.remove(JSONUtils.PREVIEW_KEY);
            }

            // Extract previews from parent post if available
            ArrayList<Post.Preview> parentPreviews = new ArrayList<>();

            if (!parentEmbedsInlineMedia && parentData.has(JSONUtils.PREVIEW_KEY)) {
                JSONObject images = parentData.getJSONObject(JSONUtils.PREVIEW_KEY).getJSONArray(JSONUtils.IMAGES_KEY).getJSONObject(0);
                String previewUrl = images.getJSONObject(JSONUtils.SOURCE_KEY).getString(JSONUtils.URL_KEY);
                int previewWidth = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.WIDTH_KEY);
                int previewHeight = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.HEIGHT_KEY);
                parentPreviews.add(new Post.Preview(previewUrl, previewWidth, previewHeight, "", ""));

                JSONArray thumbnailPreviews = images.getJSONArray(JSONUtils.RESOLUTIONS_KEY);

                for (int i = 0; i < thumbnailPreviews.length(); i++) {
                    JSONObject thumbnailPreview = thumbnailPreviews.getJSONObject(i);
                    String thumbnailPreviewUrl = thumbnailPreview.getString(JSONUtils.URL_KEY);
                    int thumbnailPreviewWidth = thumbnailPreview.getInt(JSONUtils.WIDTH_KEY);
                    int thumbnailPreviewHeight = thumbnailPreview.getInt(JSONUtils.HEIGHT_KEY);

                    parentPreviews.add(new Post.Preview(thumbnailPreviewUrl, thumbnailPreviewWidth, thumbnailPreviewHeight, "", ""));
                }
            }

            // Use parent previews if current post doesn't have any
            if (previews.isEmpty() && !parentPreviews.isEmpty()) {
                previews = parentPreviews;
            }

            // Use parent thumbnail if current post doesn't have a valid thumbnail — but not when the
            // parent embeds its media inline: the body shows it, and the small thumbnail would only
            // be upscaled into a blurry duplicate above the body (issue #317).
            String parentThumbnailUrl = parentData.isNull(JSONUtils.THUMBNAIL_KEY) ? "" : parentData.getString(JSONUtils.THUMBNAIL_KEY);

            if (!parentEmbedsInlineMedia
                && (thumbnailUrl == null || thumbnailUrl.isEmpty() || thumbnailUrl.equals("self") || thumbnailUrl.equals("default"))
                && parentThumbnailUrl != null && !parentThumbnailUrl.isEmpty() && !parentThumbnailUrl.equals("self") && !parentThumbnailUrl.equals("default")) {
                thumbnailUrl = parentThumbnailUrl;
            }

            //data.getJSONArray(JSONUtils.CROSSPOST_PARENT_LIST).getJSONObject(0) out of bounds????????????
            data = data.getJSONArray(JSONUtils.CROSSPOST_PARENT_LIST).getJSONObject(0);
            Post crosspostParent = parseBasicData(data);
            Post post = parseData(data, permalink, id, fullName, subredditName, subredditNamePrefixed,
                    subredditIconUrl, author, authorFullname, authorFlair, authorFlairHTMLBuilder.toString(),
                    postTime, title, previews, mediaMetadataMap,
                    score, voteType, nComments, upvoteRatio, flair, hidden, spoiler, nsfw, stickied,
                    archived, locked, saved, sendReplies, deleted, removed, true, canModPost, approved,
                    approvedAtUTC, approvedBy, spam, distinguished, suggestedSort, thumbnailUrl);
            post.setCrosspostParentId(crosspostParent.getId());
            post.setEditedTimeMillis(editedTimeMillis);

            return post;
        } else {
            Post post = parseData(data, permalink, id, fullName, subredditName, subredditNamePrefixed,
                    subredditIconUrl, author, authorFullname, authorFlair, authorFlairHTMLBuilder.toString(),
                    postTime, title, previews, mediaMetadataMap,
                    score, voteType, nComments, upvoteRatio, flair, hidden,
                    spoiler, nsfw, stickied, archived, locked, saved, sendReplies, deleted, removed, false,
                    canModPost, approved, approvedAtUTC, approvedBy, spam, distinguished, suggestedSort,
                    thumbnailUrl);
            post.setEditedTimeMillis(editedTimeMillis);

            return post;
        }
    }

    /** Whether {@code data} carries the {@code media.reddit_video} object a Reddit video post plays from. */
    private static boolean hasRedditVideo(JSONObject data) {
        JSONObject media = data.optJSONObject(JSONUtils.MEDIA_KEY);
        return media != null && media.optJSONObject(JSONUtils.REDDIT_VIDEO_KEY) != null;
    }

    private static String normalizeRedditPreviewHost(String url, boolean linksToReddit) {
        if (linksToReddit && url != null) {
            return url.replace("://external-preview.redd.it/", "://preview.redd.it/");
        }
        return url;
    }

    // `locked` is unread here but is one of ~30 positional boolean parameters mirroring the
    // Post constructor; dropping it from this signature and its 7 call sites risks silently
    // misaligning the neighbouring booleans, so it stays.
    @SuppressWarnings("UnusedVariable")
    private static Post parseData(JSONObject data, String permalink, String id, String fullName,
                                  String subredditName, String subredditNamePrefixed, @Nullable String subredditIconUrl,
                                  String author, @Nullable String authorFullname, String authorFlair, String authorFlairHTML,
                                  long postTimeMillis, String title, ArrayList<Post.Preview> previews,
                                  @Nullable Map<String, MediaMetadata> mediaMetadataMap, int score, int voteType,
                                  int nComments, int upvoteRatio, String flair, boolean hidden,
                                  boolean spoiler, boolean nsfw, boolean stickied, boolean archived,
                                  boolean locked, boolean saved, boolean sendReplies, boolean deleted,
                                  boolean removed, boolean isCrosspost, boolean canModPost, boolean approved,
                                  long approvedAtUTC, @Nullable String approvedBy, boolean spam,
                                  String distinguished, @Nullable String suggestedSort, String thumbnailUrl) throws JSONException {
        Post post;
        // Working copy: the deleted-gallery demotion below clears the thumbnail, and this is what
        // gets assigned to the post at the end of the method.
        String resolvedThumbnailUrl = thumbnailUrl;

        boolean isVideo = data.getBoolean(JSONUtils.IS_VIDEO_KEY);
        String url = Html.fromHtml(data.getString(JSONUtils.URL_KEY)).toString();
        Uri uri = Uri.parse(url);
        String path = uri.getPath();
        if (path == null) {
            path = "";
        }

        if (!data.has(JSONUtils.PREVIEW_KEY) && previews.isEmpty()) {
            if (url.contains(permalink)) {
                //Text post
                int postType = Post.TEXT_TYPE;
                post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                        authorFlair, authorFlairHTML, postTimeMillis, title, permalink, score, postType,
                        voteType, nComments, upvoteRatio, flair, hidden, spoiler, nsfw,
                        stickied, archived, locked, saved, sendReplies, isCrosspost, canModPost, approved,
                        approvedAtUTC, approvedBy, removed, spam, distinguished, suggestedSort);
            } else {
                if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                    //Image post
                    int postType = Post.IMAGE_TYPE;

                    post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                            authorFlair, authorFlairHTML, postTimeMillis, title, url, permalink, score,
                            postType, voteType, nComments, upvoteRatio, flair, hidden,
                            spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost, canModPost,
                            approved, approvedAtUTC, approvedBy, removed, spam, distinguished, suggestedSort);

                    if (previews.isEmpty()) {
                        if ("i.redgifs.com".equals(uri.getAuthority())) {
                            //No preview link (Not able to load redgifs image)
                            post.setPostType(Post.NO_PREVIEW_LINK_TYPE);
                        } else {
                            previews.add(new Post.Preview(url, 0, 0, "", ""));
                        }
                    } else if ("i.redgifs.com".equals(uri.getAuthority())) {
                        post.setUrl(previews.get(previews.size() - 1).getPreviewUrl());
                    }

                    post.setPreviews(previews);
                } else {
                    // A removed crosspost's parent can say is_video with no media object, which has
                    // nothing to play; it is an ordinary link post then.
                    if (isVideo && hasRedditVideo(data)) {
                        //No preview video post
                        JSONObject redditVideoObject = data.getJSONObject(JSONUtils.MEDIA_KEY).getJSONObject(JSONUtils.REDDIT_VIDEO_KEY);
                        int postType = Post.VIDEO_TYPE;
                        String videoUrl = Html.fromHtml(redditVideoObject.getString(JSONUtils.HLS_URL_KEY)).toString();
                        String videoDownloadUrl = redditVideoObject.getString(JSONUtils.FALLBACK_URL_KEY);

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies,
                                isCrosspost, canModPost, approved, approvedAtUTC, approvedBy, removed,
                                spam, distinguished, suggestedSort);

                        post.setVideoUrl(videoUrl);
                        post.setVideoDownloadUrl(videoDownloadUrl);
                    } else {
                        //No preview link post
                        int postType = Post.NO_PREVIEW_LINK_TYPE;
                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                url, permalink, score, postType, voteType, nComments, upvoteRatio,
                                flair, hidden, spoiler, nsfw, stickied, archived, locked, saved,
                                sendReplies, isCrosspost, canModPost, approved, approvedAtUTC,
                                approvedBy, removed, spam, distinguished, suggestedSort);
                        if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                            post.setSelfText("");
                        } else {
                            Utils.ParseRedditMediaBlockResult result =
                                    Utils.parseRedditImagesBlock(
                                            Utils.modifyMarkdown(
                                                    Utils.trimTrailingWhitespace(
                                                            data.getString(JSONUtils.SELFTEXT_KEY)
                                                    )
                                            ),
                                            mediaMetadataMap
                                    );
                            post.setSelfText(result.parsedMarkdown);
                            mediaMetadataMap = result.mediaMetadataMap;
                        }

                        applyExternalVideoHost(post, data, url, uri, path, true);
                    }
                }
            }
        } else {
            if (previews.isEmpty()) {
                if (data.has(JSONUtils.PREVIEW_KEY)) {
                    JSONObject images = data.getJSONObject(JSONUtils.PREVIEW_KEY).getJSONArray(JSONUtils.IMAGES_KEY).getJSONObject(0);
                    String previewUrl = images.getJSONObject(JSONUtils.SOURCE_KEY).getString(JSONUtils.URL_KEY);
                    int previewWidth = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.WIDTH_KEY);
                    int previewHeight = images.getJSONObject(JSONUtils.SOURCE_KEY).getInt(JSONUtils.HEIGHT_KEY);
                    previews.add(new Post.Preview(previewUrl, previewWidth, previewHeight, "", ""));

                    JSONArray thumbnailPreviews = images.getJSONArray(JSONUtils.RESOLUTIONS_KEY);
                    for (int i = 0; i < thumbnailPreviews.length(); i++) {
                        JSONObject thumbnailPreview = images.getJSONArray(JSONUtils.RESOLUTIONS_KEY).getJSONObject(i);
                        String thumbnailPreviewUrl = thumbnailPreview.getString(JSONUtils.URL_KEY);
                        int thumbnailPreviewWidth = thumbnailPreview.getInt(JSONUtils.WIDTH_KEY);
                        int thumbnailPreviewHeight = thumbnailPreview.getInt(JSONUtils.HEIGHT_KEY);

                        previews.add(new Post.Preview(thumbnailPreviewUrl, thumbnailPreviewWidth, thumbnailPreviewHeight, "", ""));
                    }
                }
            }

            if (isVideo && hasRedditVideo(data)) {
                //Video post
                JSONObject redditVideoObject = data.getJSONObject(JSONUtils.MEDIA_KEY).getJSONObject(JSONUtils.REDDIT_VIDEO_KEY);
                int postType = Post.VIDEO_TYPE;
                String videoUrl = Html.fromHtml(redditVideoObject.getString(JSONUtils.HLS_URL_KEY)).toString();
                String videoDownloadUrl = redditVideoObject.getString(JSONUtils.FALLBACK_URL_KEY);

                post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                        authorFlair, authorFlairHTML, postTimeMillis, title, permalink, score, postType, voteType,
                        nComments, upvoteRatio, flair, hidden, spoiler, nsfw, stickied,
                        archived, locked, saved, sendReplies, isCrosspost, canModPost, approved, approvedAtUTC,
                        approvedBy, removed, spam, distinguished, suggestedSort);

                post.setPreviews(previews);
                post.setVideoUrl(videoUrl);
                post.setVideoDownloadUrl(videoDownloadUrl);
            } else if (data.has(JSONUtils.PREVIEW_KEY)) {
                if (data.getJSONObject(JSONUtils.PREVIEW_KEY).has(JSONUtils.REDDIT_VIDEO_PREVIEW_KEY)) {
                    int postType = Post.VIDEO_TYPE;
                    String authority = uri.getAuthority();

                    // The hls stream inside REDDIT_VIDEO_PREVIEW_KEY can sometimes lack an audio track
                    if (authority != null && authority.contains("imgur.com") && (path.endsWith(".gifv") || path.endsWith(".mp4"))) {
                        if (path.endsWith(".gifv")) {
                            url = url.substring(0, url.length() - 5) + ".mp4";
                        }

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies,
                                isCrosspost, canModPost, approved, approvedAtUTC, approvedBy, removed,
                                spam, distinguished, suggestedSort);
                        post.setPreviews(previews);
                        post.setVideoUrl(url);
                        post.setVideoDownloadUrl(url);
                        post.setIsImgur(true);
                    } else {
                        //Gif video post (HLS) and maybe Redgifs

                        String videoUrl = Html.fromHtml(data.getJSONObject(JSONUtils.PREVIEW_KEY)
                                .getJSONObject(JSONUtils.REDDIT_VIDEO_PREVIEW_KEY).getString(JSONUtils.HLS_URL_KEY)).toString();
                        String videoDownloadUrl = data.getJSONObject(JSONUtils.PREVIEW_KEY)
                                .getJSONObject(JSONUtils.REDDIT_VIDEO_PREVIEW_KEY).getString(JSONUtils.FALLBACK_URL_KEY);

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies,
                                isCrosspost, canModPost, approved, approvedAtUTC, approvedBy, removed,
                                spam, distinguished, suggestedSort);
                        post.setPreviews(previews);
                        post.setVideoUrl(videoUrl);
                        post.setVideoDownloadUrl(videoDownloadUrl);
                    }
                    post.setVideoFallBackDirectUrl(Html.fromHtml(data.getJSONObject(JSONUtils.PREVIEW_KEY)
                            .getJSONObject(JSONUtils.REDDIT_VIDEO_PREVIEW_KEY).getString(JSONUtils.FALLBACK_URL_KEY)).toString());
                } else {
                    if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                        //Image post
                        int postType = Post.IMAGE_TYPE;

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                url, permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost,
                                canModPost, approved, approvedAtUTC, approvedBy, removed, spam, distinguished,
                                suggestedSort);

                        if (previews.isEmpty()) {
                            if ("i.redgifs.com".equals(uri.getAuthority())) {
                                //No preview link (Not able to load redgifs image)
                                post.setPostType(Post.NO_PREVIEW_LINK_TYPE);
                            } else {
                                previews.add(new Post.Preview(url, 0, 0, "", ""));
                            }
                        } else if ("i.redgifs.com".equals(uri.getAuthority())) {
                            post.setUrl(previews.get(previews.size() - 1).getPreviewUrl());
                        }
                        post.setPreviews(previews);
                    } else if (path.endsWith(".gif")) {
                        //Gif post
                        int postType = Post.GIF_TYPE;
                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                url, permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost,
                                canModPost, approved, approvedAtUTC, approvedBy, removed, spam, distinguished,
                                suggestedSort);

                        post.setPreviews(previews);
                        post.setVideoUrl(url);

                        try {
                            String mp4Variant = data.getJSONObject(JSONUtils.PREVIEW_KEY)
                                    .getJSONArray(JSONUtils.IMAGES_KEY).getJSONObject(0)
                                    .getJSONObject(JSONUtils.VARIANTS_KEY).getJSONObject(JSONUtils.MP4_KEY)
                                    .getJSONObject(JSONUtils.SOURCE_KEY).getString(JSONUtils.URL_KEY);
                            if (!mp4Variant.isEmpty()) {
                                post.setMp4Variant(mp4Variant);
                            }
                        } catch (Exception ignore) {
                            Log.d("ParsePost", "parseData: ignoring Exception", ignore);
                        }
                    } else if (uri.getAuthority() != null && uri.getAuthority().contains("imgur.com") && (path.endsWith(".gifv") || path.endsWith(".mp4"))) {
                        // Imgur gifv/mp4
                        int postType = Post.VIDEO_TYPE;

                        if (url.endsWith("gifv")) {
                            url = url.substring(0, url.length() - 5) + ".mp4";
                        }

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                url, permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost,
                                canModPost, approved, approvedAtUTC, approvedBy, removed, spam, distinguished,
                                suggestedSort);
                        post.setPreviews(previews);
                        post.setVideoUrl(url);
                        post.setVideoDownloadUrl(url);
                        post.setIsImgur(true);
                    } else if (path.endsWith(".mp4")) {
                        //Video post
                        int postType = Post.VIDEO_TYPE;

                        post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                url, permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost,
                                canModPost, approved, approvedAtUTC, approvedBy, removed, spam, distinguished,
                                suggestedSort);
                        post.setPreviews(previews);
                        post.setVideoUrl(url);
                        post.setVideoDownloadUrl(url);
                    } else {
                        if (url.contains(permalink)) {
                            //Text post but with a preview
                            int postType = Post.TEXT_TYPE;

                            post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                    authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                    permalink, score, postType, voteType, nComments, upvoteRatio, flair,
                                    hidden, spoiler, nsfw, stickied, archived, locked, saved, sendReplies,
                                    isCrosspost, canModPost, approved, approvedAtUTC, approvedBy, removed,
                                    spam, distinguished, suggestedSort);

                            //Need attention
                            post.setPreviews(previews);
                        } else {
                            //Link post
                            int postType = Post.LINK_TYPE;

                            post = new Post(id, fullName, subredditName, subredditNamePrefixed, author,
                                    authorFullname, authorFlair, authorFlairHTML, postTimeMillis, title,
                                    url, permalink, score, postType, voteType, nComments, upvoteRatio,
                                    flair, hidden, spoiler, nsfw, stickied, archived, locked, saved,
                                    sendReplies, isCrosspost, canModPost, approved, approvedAtUTC,
                                    approvedBy, removed, spam, distinguished, suggestedSort);

                            if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                                post.setSelfText("");
                            } else {
                                Utils.ParseRedditMediaBlockResult result =
                                        Utils.parseRedditImagesBlock(
                                                Utils.modifyMarkdown(
                                                        Utils.trimTrailingWhitespace(
                                                                data.getString(JSONUtils.SELFTEXT_KEY)
                                                        )
                                                ),
                                                mediaMetadataMap
                                        );
                                post.setSelfText(result.parsedMarkdown);
                                mediaMetadataMap = result.mediaMetadataMap;
                            }

                            post.setPreviews(previews);

                            applyExternalVideoHost(post, data, url, uri, path, false);
                        }
                    }
                }
            } else {
                if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                    //Image post
                    int postType = Post.IMAGE_TYPE;

                    post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                            authorFlair, authorFlairHTML, postTimeMillis, title, url, permalink, score,
                            postType, voteType, nComments, upvoteRatio, flair, hidden,
                            spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost, canModPost,
                            approved, approvedAtUTC, approvedBy, removed, spam, distinguished,
                            suggestedSort);

                    if (previews.isEmpty()) {
                        if ("i.redgifs.com".equals(uri.getAuthority())) {
                            //No preview link (Not able to load redgifs image)
                            post.setPostType(Post.NO_PREVIEW_LINK_TYPE);
                        } else {
                            previews.add(new Post.Preview(url, 0, 0, "", ""));
                        }
                    } else if ("i.redgifs.com".equals(uri.getAuthority())) {
                        post.setUrl(previews.get(previews.size() - 1).getPreviewUrl());
                    }
                    post.setPreviews(previews);
                } else if (path.endsWith(".mp4")) {
                    //Video post
                    int postType = Post.VIDEO_TYPE;

                    post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                            authorFlair, authorFlairHTML, postTimeMillis, title, url, permalink, score,
                            postType, voteType, nComments, upvoteRatio, flair, hidden,
                            spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost, canModPost,
                            approved, approvedAtUTC, approvedBy, removed, spam, distinguished, suggestedSort);
                    post.setPreviews(previews);
                    post.setVideoUrl(url);
                    post.setVideoDownloadUrl(url);
                } else {
                    //CP No Preview Link post
                    int postType = Post.NO_PREVIEW_LINK_TYPE;

                    post = new Post(id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                            authorFlair, authorFlairHTML, postTimeMillis, title, url, permalink, score,
                            postType, voteType, nComments, upvoteRatio, flair, hidden,
                            spoiler, nsfw, stickied, archived, locked, saved, sendReplies, isCrosspost, canModPost,
                            approved, approvedAtUTC, approvedBy, removed, spam, distinguished, suggestedSort);
                    //Need attention
                    if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                        post.setSelfText("");
                    } else {
                        Utils.ParseRedditMediaBlockResult result =
                                Utils.parseRedditImagesBlock(
                                        Utils.modifyMarkdown(
                                                Utils.trimTrailingWhitespace(
                                                        data.getString(JSONUtils.SELFTEXT_KEY)
                                                )
                                        ),
                                        mediaMetadataMap
                                );
                        post.setSelfText(result.parsedMarkdown);
                        mediaMetadataMap = result.mediaMetadataMap;
                    }

                    applyExternalVideoHost(post, data, url, uri, path, false);
                }
            }
        }

        if (post.getPostType() == Post.VIDEO_TYPE) {
            applyExternalVideoHost(post, data, url, uri, path, false);
        } else if (post.getPostType() == Post.LINK_TYPE || post.getPostType() == Post.NO_PREVIEW_LINK_TYPE) {
            if (!data.isNull(JSONUtils.GALLERY_DATA_KEY)) {
                try {
                    JSONArray galleryIdsArray = data.getJSONObject(JSONUtils.GALLERY_DATA_KEY).getJSONArray(JSONUtils.ITEMS_KEY);
                    JSONObject galleryObject = data.getJSONObject(JSONUtils.MEDIA_METADATA_KEY);
                    ArrayList<Post.Gallery> gallery = new ArrayList<>();
                    // Only read for items the listing reports as failed; see FailedRedditMedia.
                    String thumbnailMediaId = FailedRedditMedia.thumbnailMediaId(thumbnailUrl, galleryIdsArray);
                    String failedItemExtension = FailedRedditMedia.extension(thumbnailUrl, thumbnailMediaId);
                    for (int i = 0; i < galleryIdsArray.length(); i++) {
                        JSONObject galleryItem = galleryIdsArray.getJSONObject(i);
                        String galleryId = galleryItem.getString(JSONUtils.MEDIA_ID_KEY);
                        String galleryItemCaption = "";
                        String galleryItemCaptionUrl = "";
                        if (galleryItem.has(JSONUtils.CAPTION_KEY)) {
                            galleryItemCaption = galleryItem.getString(JSONUtils.CAPTION_KEY).trim();
                        }

                        if (galleryItem.has(JSONUtils.CAPTION_URL_KEY)) {
                            galleryItemCaptionUrl = galleryItem.getString(JSONUtils.CAPTION_URL_KEY).trim();
                        }

                        // A deleted image keeps its `gallery_data` entry but loses its
                        // `media_metadata` one. getJSONObject would throw on the first such item and
                        // the catch below would discard the whole list, so a gallery that lost one
                        // image lost the ones it still had -- and now gets demoted to a text post
                        // with no images at all. Skip the missing item and keep the survivors; only
                        // a gallery with nothing left reaches the demotion.
                        JSONObject singleGalleryObject = galleryObject.optJSONObject(galleryId);
                        if (singleGalleryObject == null) {
                            continue;
                        }
                        // An entry can also be present without the `m` and `s` keys the lines below
                        // need. "failed" is the shape Reddit's listing gives an image leased with a
                        // filepath (other API clients, and Reddit Jr.'s own older galleries), though
                        // the images are fine and served from i.redd.it: build those from the media
                        // id (FailedRedditMedia). Skip any other such entry exactly like a missing
                        // one -- reading it would throw and cost the gallery its good images too.
                        String mimeType = singleGalleryObject.optString(JSONUtils.M_KEY);
                        JSONObject sourceObject = singleGalleryObject.optJSONObject(JSONUtils.S_KEY);
                        if (mimeType.isEmpty() || sourceObject == null) {
                            if (!FailedRedditMedia.isReportedFailed(singleGalleryObject)
                                    || galleryItem.optBoolean(JSONUtils.IS_DELETED_KEY)) {
                                continue;
                            }
                            String failedMimeType = "image/" + failedItemExtension;
                            String failedItemUrl = FailedRedditMedia.sourceUrl(galleryId, failedItemExtension);
                            if (previews.isEmpty() && Post.Gallery.isStillImage(failedMimeType)) {
                                // The thumbnail is the only size the listing gives, and only for its
                                // own item and when it is not a crop; 0x0 is the cards' "size unknown".
                                boolean sizeKnown = galleryId.equals(thumbnailMediaId)
                                        && FailedRedditMedia.thumbnailIsUncropped(thumbnailUrl);
                                previews.add(new Post.Preview(failedItemUrl,
                                        sizeKnown ? data.optInt(JSONUtils.THUMBNAIL_WIDTH_KEY) : 0,
                                        sizeKnown ? data.optInt(JSONUtils.THUMBNAIL_HEIGHT_KEY) : 0,
                                        galleryItemCaption, galleryItemCaptionUrl));
                            }
                            // No fallback: the url already is the i.redd.it original the fallback
                            // would otherwise name, and downloads prefer the fallback when one is set.
                            gallery.add(new Post.Gallery(failedMimeType, failedItemUrl, "",
                                    subredditName + "-" + galleryId + "." + failedItemExtension,
                                    galleryItemCaption, galleryItemCaptionUrl));
                            continue;
                        }
                        String galleryItemUrl;
                        if (Post.Gallery.isStillImage(mimeType)) {
                            galleryItemUrl = sourceObject.optString(JSONUtils.U_KEY);
                        } else if (mimeType.contains("gif")) {
                            galleryItemUrl = sourceObject.optString(JSONUtils.GIF_KEY);
                        } else {
                            galleryItemUrl = sourceObject.optString(JSONUtils.MP4_KEY);
                        }
                        // A type this code reads wrongly lands on a key the source does not have.
                        // Skip that one item: a throw here would reach the catch below with the
                        // list half built, and the post would be demoted to text with no images.
                        if (galleryItemUrl.isEmpty()) {
                            continue;
                        }

                        if (previews.isEmpty() && Post.Gallery.isStillImage(mimeType)) {
                            previews.add(new Post.Preview(galleryItemUrl, sourceObject.getInt(JSONUtils.X_KEY),
                                    sourceObject.getInt(JSONUtils.Y_KEY), galleryItemCaption, galleryItemCaptionUrl));
                        }

                        Post.Gallery postGalleryItem = new Post.Gallery(mimeType, galleryItemUrl, "", subredditName + "-" + galleryId + "." + mimeType.substring(mimeType.lastIndexOf("/") + 1), galleryItemCaption, galleryItemCaptionUrl);

                        // For issue #558
                        // Construct a fallback image url
                        if (Post.Gallery.isStillImage(mimeType)) {
                            postGalleryItem.setFallbackUrl("https://i.redd.it/" + galleryId + "." +  mimeType.substring(mimeType.lastIndexOf("/") + 1));
                            postGalleryItem.setHasFallback(true);
                        }

                        // Pick a resolution-bounded preview (Reddit caps `p` at 1080 wide) for
                        // inline feed/post-detail rendering. This avoids decoding the full-size
                        // source (often several thousand px) into a bitmap on every bind, which
                        // keeps the result in Glide's memory cache far longer. For GIFs/videos the
                        // `p` previews are static stills, which is what the feed shows until gif
                        // autoplay picks that tile — only then is the source (often tens of MB)
                        // loaded, for that one tile. The full-screen media view is unaffected: it
                        // always loads `url` (the source) directly, never feedPreviewUrl.
                        //
                        // The largest is only the default. All of them are kept, with the source's
                        // size, so a tile wider than 1080px can pick something that covers it --
                        // see GalleryTileStill.
                        if (singleGalleryObject.has(JSONUtils.P_KEY)) {
                            JSONArray previewsArray = singleGalleryObject.getJSONArray(JSONUtils.P_KEY);
                            String bestPreviewUrl = null;
                            int bestPreviewWidth = -1;
                            ArrayList<Post.Preview> downscales = new ArrayList<>();
                            for (int p = 0; p < previewsArray.length(); p++) {
                                JSONObject previewObject = previewsArray.getJSONObject(p);
                                if (previewObject.has(JSONUtils.U_KEY) && previewObject.has(JSONUtils.X_KEY)) {
                                    int previewWidth = previewObject.getInt(JSONUtils.X_KEY);
                                    String previewUrl = previewObject.getString(JSONUtils.U_KEY);
                                    downscales.add(new Post.Preview(previewUrl, previewWidth,
                                            previewObject.optInt(JSONUtils.Y_KEY), "", ""));
                                    if (previewWidth > bestPreviewWidth) {
                                        bestPreviewWidth = previewWidth;
                                        bestPreviewUrl = previewUrl;
                                    }
                                }
                            }
                            postGalleryItem.feedPreviewUrl = bestPreviewUrl;
                            postGalleryItem.downscales = downscales;
                        }
                        postGalleryItem.sourceWidth = sourceObject.optInt(JSONUtils.X_KEY);
                        postGalleryItem.sourceHeight = sourceObject.optInt(JSONUtils.Y_KEY);

                        gallery.add(postGalleryItem);
                    }

                    if (!gallery.isEmpty()) {
                        post.setPostType(Post.GALLERY_TYPE);
                        post.setGallery(gallery);
                        post.setPreviews(previews);
                    }
                } catch (JSONException e) {
                    /*
                    https://www.reddit.com/r/Leathercraft/comments/1qo3jrv/one_year_of_patina/.json?raw_json=1

                    "gallery_data": {
"items": [
{
"media_id": "2ik58hyditfg1",
"id": 849724223
},
{
"media_id": "1a9oi91fitfg1",
"id": 849724224
}
]
}
                     */
                    Log.e("ParsePost", "parseData failed", e);
                }

                // The gallery did not survive: its `gallery_data` items resolve to nothing in
                // `media_metadata`, which is what Reddit leaves behind once the images are deleted.
                // Left in the link family the post is labelled LINK and offers to open its own
                // `https://www.reddit.com/gallery/<id>` url -- a page that is this post. It is not
                // really a text post either, but with no images left that is the closest honest
                // type, and it is the one the self-referential `url.contains(permalink)` tests
                // above would already have picked if a gallery url contained its permalink. Null
                // the url to match how those branches build a text post. This has to run after the
                // upgrade attempt, never before it: a healthy gallery reaches here as a link type
                // too, and demoting early would cost it its gallery.
                if (post.getPostType() == Post.LINK_TYPE || post.getPostType() == Post.NO_PREVIEW_LINK_TYPE) {
                    post.setPostType(Post.TEXT_TYPE);
                    post.setUrl(null);
                    // Drop the thumbnail with it. It is a 140px remnant of images Reddit no longer
                    // serves, and both the feed and the post detail will synthesise a full-width
                    // preview out of any thumbnail they are handed -- the blurry upscale this
                    // demotion exists to remove. Without this the upscale only disappears for a
                    // post whose body happens to embed its own media, which is the rarer case:
                    // once the images are gone `media_metadata` holds inline-body entries only, so
                    // a deleted gallery with a plain text body has none and keeps the blurry
                    // header. Cleared on the local because the tail of this method assigns
                    // `post.setThumbnailUrl(...)` last and would put it straight back.
                    resolvedThumbnailUrl = "";
                }
            } else if (post.getPostType() == Post.LINK_TYPE) {
                applyExternalVideoHost(post, data, url, uri, path, false);
                if (post.getPostType() == Post.LINK_TYPE) {
                    applyExternalImageHost(post, uri, url);
                }
            }
        }

        if (post.getPostType() != Post.LINK_TYPE && post.getPostType() != Post.NO_PREVIEW_LINK_TYPE) {
            if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                post.setSelfText("");
            } else {
                Utils.ParseRedditMediaBlockResult result = Utils.parseRedditImagesBlock(
                        Utils.modifyMarkdown(
                                Utils.trimTrailingWhitespace(
                                        data.getString(JSONUtils.SELFTEXT_KEY)
                                )
                        ),
                        mediaMetadataMap
                );
                String selfText = result.parsedMarkdown;
                mediaMetadataMap = result.mediaMetadataMap;
                post.setSelfText(selfText);

                String inlineBodyImageId = null;
                if (post.getPostType() == Post.TEXT_TYPE) {
                    inlineBodyImageId = applyInlineBodyImagePreview(post, selfText, mediaMetadataMap);
                }

                if (data.isNull(JSONUtils.SELFTEXT_HTML_KEY)) {
                    post.setSelfTextPlainTrimmed("");
                } else {
                    String selfTextPlain = Utils.trimTrailingWhitespace(
                            Html.fromHtml(data.getString(JSONUtils.SELFTEXT_HTML_KEY))).toString();
                    post.setSelfTextPlain(selfTextPlain);

                    boolean spoilerInBody = false;
                    if (!selfText.equals("")) {
                        spoilerInBody = SPOILER_IN_BODY_PATTERN.matcher(
                                selfText.substring(0, Math.min(selfText.length(), 400))).find();
                    }

                    if (spoilerInBody) {
                        post.setSelfTextPlainTrimmed("");
                    } else {
                        post.setSelfTextPlainTrimmed(snippet(selfTextPlain, mediaMetadataMap));
                        if (inlineBodyImageId != null) {
                            applyInlineImageSnippetSplit(post, selfTextPlain, inlineBodyImageId,
                                    mediaMetadataMap);
                        }
                    }
                }
            }
        }

        post.setThumbnailUrl(resolvedThumbnailUrl);
        post.setMediaMetadataMap(mediaMetadataMap);
        post.setSubredditIconUrl(subredditIconUrl);
        return post;
    }

    /**
     * An image the body embeds from {@code preview.redd.it} or {@code i.redd.it}, as
     * {@link Utils#parseRedditImagesBlock} leaves it: markdown image syntax around the URL, whose
     * {@code (\w+)} id is the key {@code media_metadata} describes it under. A bare URL the author
     * typed has been rewritten into this form by the time this runs, and only for an id
     * {@code media_metadata} carries -- the same ids the body renders inline.
     */
    private static final Pattern INLINE_BODY_IMAGE_PATTERN = Pattern.compile(
            "!\\[[^\\]]*]\\((https://(?:preview|i)\\.redd\\.it/(\\w+)\\.(?:jpg|jpeg|png)[^)\\s]*)\\)");

    /**
     * Any Reddit-hosted image or gif URL, in the plain selftext where no markdown survives -- or the
     * "Processing img &lt;id&gt;..." Reddit writes there instead for an image it reports as failed,
     * which {@link FailedRedditMedia} turns back into the image. Read the id with
     * {@link #inlineMediaId}.
     */
    private static final Pattern INLINE_MEDIA_URL_PATTERN = Pattern.compile(
            "https://(?:preview|i)\\.redd\\.it/(\\w+)\\.(?:jpg|jpeg|png|gif)(?:\\?\\S*)?|Processing img (\\w+)\\.{3}");

    /** The media id an {@link #INLINE_MEDIA_URL_PATTERN} match names, from whichever form matched. */
    @Nullable
    private static String inlineMediaId(Matcher matcher) {
        String id = matcher.group(1);
        return id != null ? id : matcher.group(2);
    }

    /** A run of blank lines, left where a stripped URL had a paragraph to itself. */
    private static final Pattern SPOILER_IN_BODY_PATTERN = Pattern.compile(">!.+!<");
    private static final Pattern BLANK_LINE_RUN_PATTERN = Pattern.compile("\\n[ \\t]*(?:\\n[ \\t]*){2,}");

    /**
     * Gives a text post Reddit built no {@code preview} for the first image its body embeds, at the
     * sizes {@code media_metadata} lists for it, and records where in the body that image sits.
     *
     * <p>Reddit derives a text post's {@code preview} from the first link in the body, not from the
     * images uploaded into it, so a post that leads with an uploaded image (the markdown editor
     * writes one as a bare {@code preview.redd.it} URL) can arrive with {@code media_metadata} and
     * no {@code preview} at all. With nothing in {@code previews} the feed drew such a post as
     * plain text, its image reduced to a URL in the snippet, while reddit.com's feed shows the
     * image. A post that does have a {@code preview} keeps it, and is not marked as showing an
     * inline body image -- Reddit's preview is a separate image that the body does not render.
     *
     * <p>The post detail is unaffected either way: it renders the image inline from the body and,
     * because the post embeds inline media, never stacks a preview above it (issue #317).
     *
     * @return the {@code media_metadata} id of the image the card will show, or {@code null} when
     *         this post gets no preview out of its body. The snippet is split around that image,
     *         so the caller needs to know which one it was.
     */
    @Nullable
    private static String applyInlineBodyImagePreview(Post post, String selfText,
                                                      @Nullable Map<String, MediaMetadata> mediaMetadataMap) {
        if (!post.getPreviews().isEmpty() || mediaMetadataMap == null || mediaMetadataMap.isEmpty()) {
            return null;
        }

        Matcher matcher = INLINE_BODY_IMAGE_PATTERN.matcher(selfText);
        while (matcher.find()) {
            String id = matcher.group(2);
            MediaMetadata mediaMetadata = id == null ? null : mediaMetadataMap.get(id);
            if (mediaMetadata == null || !"Image".equalsIgnoreCase(mediaMetadata.e)) {
                continue;
            }

            // Largest first, like a parsed `preview` block, so the feed's size selection applies.
            ArrayList<Post.Preview> previews = new ArrayList<>();
            MediaMetadata.MediaItem original = mediaMetadata.original;
            previews.add(new Post.Preview(original.url, original.x, original.y, "", ""));
            MediaMetadata.MediaItem downscaled = mediaMetadata.downscaled;
            if (downscaled != original) {
                previews.add(new Post.Preview(downscaled.url, downscaled.x, downscaled.y, "", ""));
            }

            post.setPreviews(previews);
            post.setInlineBodyImagePreview(true);
            return id;
        }

        return null;
    }

    /**
     * Splits the feed snippet around the image the card shows, so the card reads in the body's own
     * order: the words that come before that image go above it and the words that follow it go
     * below, the way the post detail renders them and the way reddit.com does.
     *
     * <p>The split is made on the plain text before anything is cleaned out of it, because the
     * image arrives there as the bare URL the author typed -- the same URL {@link #snippet} then
     * removes from each half. A body whose image was written as {@code [caption](url)} carries no
     * URL in its plain text at all (the anchor renders as its caption), so nothing is found and
     * both halves are left unset; the card then shows the whole snippet above the image, which is
     * what it did before this existed.
     */
    private static void applyInlineImageSnippetSplit(Post post, String selfTextPlain, String imageId,
                                                     @Nullable Map<String, MediaMetadata> mediaMetadataMap) {
        Matcher matcher = INLINE_MEDIA_URL_PATTERN.matcher(selfTextPlain);
        while (matcher.find()) {
            if (imageId.equals(inlineMediaId(matcher))) {
                post.setSelfTextPlainTrimmedBeforeInlineImage(
                        snippet(selfTextPlain.substring(0, matcher.start()), mediaMetadataMap));
                post.setSelfTextPlainTrimmedAfterInlineImage(
                        snippet(selfTextPlain.substring(matcher.end()), mediaMetadataMap));
                return;
            }
        }
    }

    /**
     * A feed snippet: the plain body without the URLs of the media it renders inline, with the
     * blank lines those URLs left behind closed up, and cut to the 250 characters a card has room
     * for.
     */
    private static String snippet(String selfTextPlain,
                                  @Nullable Map<String, MediaMetadata> mediaMetadataMap) {
        // The feed snippet is plain text, so an image the body embeds arrives in it as the bare URL
        // the author typed -- a line of `preview.redd.it/...?s=<signature>` among the words,
        // crowding out the little room a card has. The card draws that image; the URL is what the
        // reader already sees.
        String kept = withoutInlineMediaUrls(selfTextPlain, mediaMetadataMap);
        // A URL on a line of its own leaves the blank line above it and the one below it touching.
        kept = BLANK_LINE_RUN_PATTERN.matcher(kept).replaceAll("\n\n").trim();
        return kept.length() > 250 ? kept.substring(0, 250) : kept;
    }

    /**
     * {@code selfTextPlain} without the URLs of the media the body renders inline -- the ones
     * {@code media_metadata} describes. Everything else, including a link to an image this post
     * does not host, is left alone: only media the reader is already being shown is dropped.
     */
    private static String withoutInlineMediaUrls(String selfTextPlain,
                                                 @Nullable Map<String, MediaMetadata> mediaMetadataMap) {
        if (selfTextPlain.isEmpty() || mediaMetadataMap == null || mediaMetadataMap.isEmpty()) {
            return selfTextPlain;
        }

        Matcher matcher = INLINE_MEDIA_URL_PATTERN.matcher(selfTextPlain);
        StringBuilder kept = new StringBuilder(selfTextPlain.length());
        int copied = -1;
        while (matcher.find()) {
            String id = inlineMediaId(matcher);
            if (id == null || !mediaMetadataMap.containsKey(id)) {
                continue;
            }
            kept.append(selfTextPlain, Math.max(copied, 0), matcher.start());
            copied = matcher.end();
        }
        if (copied < 0) {
            return selfTextPlain;
        }

        kept.append(selfTextPlain, copied, selfTextPlain.length());
        return kept.toString();
    }

    /**
     * Promotes a link post to {@link Post#VIDEO_TYPE} when its URL is one this app can play, and
     * records whatever the player will need to resolve it later.
     *
     * <p>Five parse paths reach this: the no-preview link, the link with a preview, the crosspost,
     * the late pass over a post that already came out as video, and the late upgrade from
     * {@code LINK_TYPE}. They used to hold five copies of the same host chain, which drifted -- a
     * host added to only some of them classified differently depending on which listing shape the
     * post arrived in. One copy now, so a new host is one edit.
     *
     * <p>{@code allowTumblr} exists because the tumblr arm only ever ran on the no-preview path. A
     * tumblr .mp4 that has a preview is already caught by the generic .mp4 branch above, and
     * running the arm on every path would change how those render.
     *
     * <p>{@link Post#setVideoUrl} is left pointing at the share page for hosts that need a network
     * round trip to find their MP4. The post's own {@code url} is never rewritten, so copy link,
     * open in browser and share keep naming the page the poster linked.
     */
    private static void applyExternalVideoHost(Post post, JSONObject data, String url, Uri uri,
                                               String path, boolean allowTumblr) {
        String authority;
        try {
            authority = uri.getAuthority();
        } catch (IllegalArgumentException e) {
            // Uri parses lazily, so a malformed URL throws on the first accessor rather than at
            // Uri.parse(). Only the already-video path used to guard this; all five want it.
            Log.d("ParsePost", "applyExternalVideoHost: ignoring IllegalArgumentException", e);
            return;
        }

        if (authority == null) {
            return;
        }

        if (authority.contains("redgifs.com")) {
            String redgifsId = getRedgifsId(data);
            if (redgifsId != null) {
                post.setPostType(Post.VIDEO_TYPE);
                post.setIsRedgifs(true);
                post.setVideoUrl(getRedgifsVideoUrl(redgifsId));
                post.setVideoDownloadUrl(post.getVideoUrl());
                post.setRedgifsId(redgifsId);
            }
            return;
        }

        if (authority.equals("streamable.com")) {
            post.setPostType(Post.VIDEO_TYPE);
            post.setIsStreamable(true);
            post.setVideoUrl(url);
            post.setStreamableShortCode(url.substring(url.lastIndexOf("/") + 1));
            return;
        }

        if (allowTumblr && authority.contains("tumblr.com") && path.endsWith(".mp4")) {
            post.setPostType(Post.VIDEO_TYPE);
            post.setIsTumblr(true);
            post.setVideoUrl(url);
            return;
        }

        if (ShortClipHostUtils.getInlinePlaybackEnabled()) {
            ShortClipHostUtils.Host shortClipHost = ShortClipHostUtils.hostOf(uri);
            if (shortClipHost != null) {
                String clipId = ShortClipHostUtils.clipIdOf(shortClipHost, uri);
                if (clipId != null) {
                    post.setPostType(Post.VIDEO_TYPE);
                    post.setShortClipHost(shortClipHost);
                    post.setShortClipId(clipId);
                    post.setVideoUrl(url);
                    return;
                }
            }
        }

        if (MlbUrlUtils.isMlbClip(uri)) {
            // Already a direct MP4, so there is nothing to resolve. This arm exists because Reddit
            // generates no preview for these links, and the generic .mp4 promotion above only runs
            // on the branch for posts that have one -- so r/baseball highlights arrived as link
            // cards.
            post.setPostType(Post.VIDEO_TYPE);
            post.setIsMlbClip(true);
            post.setVideoUrl(url);
            post.setVideoDownloadUrl(url);
        }
    }

    /**
     * Promotes a link post whose URL is an image host's landing page to an image post.
     *
     * <p>Reddit types {@code imgchest.com/p/<id>} and {@code imgbb.com/<id>} as
     * {@code post_hint: link}, correctly — the URL is an HTML page, and the image is on a separate
     * CDN host. It does still generate a preview for them, which is what the promoted image card
     * draws; the caller only reaches here on the {@link Post#LINK_TYPE} arm, so a post Reddit gave
     * no preview stays a link rather than becoming an image card with an empty slot.
     *
     * <p>The post's own {@code url} is deliberately not rewritten, for the same reason as the clip
     * hosts: copy link, open in browser and share should keep naming the page the poster linked.
     * Finding the images behind it needs a network round trip, so that is left to
     * {@link FetchImageHostMedia}, which runs when the album is opened rather than when the feed is
     * bound — the card already has Reddit's preview to draw, so nothing here needs the real
     * images. There is consequently no point at which a post could be demoted back to a link:
     * a failed scrape surfaces as the album viewer's retry view, and a failed download as a
     * download error.
     */
    private static void applyExternalImageHost(Post post, Uri uri, String url) {
        ImageHostUtils.Host imageHost = ImageHostUtils.hostOf(uri);
        if (imageHost == null) {
            return;
        }

        String albumId = ImageHostUtils.albumIdOf(imageHost, uri);
        if (albumId == null) {
            return;
        }

        post.setImageHost(imageHost);
        post.setImageHostId(albumId);

        // A gallery post, not an image post, because that is what it is: the card has to swipe, and
        // the one that does is already built.
        //
        // The preview is what decides whether it can be one at all, and that decision must not
        // depend on the album cache below: a post promoted only once its album happened to be
        // cached would render as a link card on one refresh and a gallery card on the next, which
        // is exactly the redraw this feature exists to remove.
        Post.Preview cover = post.getPreviews().isEmpty() ? null : post.getPreviews().get(0);
        if (cover == null) {
            return;
        }

        // An album already read this session comes back whole rather than being seeded with its
        // cover and scraped a second time. Every screen re-parses the post -- a feed refresh, a
        // vote, the detail screen refetching it by id on a resume -- and a re-parse that dropped
        // back to the single cover tile is what made a carousel the user had swiped snap to image
        // one, stop being swipeable until the page had been read again, and report settling on
        // tile zero, which overwrote the page they were on.
        ArrayList<Post.Gallery> resolved = FetchImageHostMedia.cachedGallery(
                url, post.getSubredditName(), post.getId());
        if (resolved != null) {
            post.setResolvedImageHostGallery(resolved);
        } else {
            // Not read yet. How many images it holds cannot be known here -- the URL names the
            // album, not its contents, and finding out means reading the page -- so the gallery is
            // seeded with the cover Reddit previewed for us and the rest is filled in when the row
            // resolves it. See Post#setResolvedImageHostGallery.
            ArrayList<Post.Gallery> seed = new ArrayList<>(1);
            seed.add(new Post.Gallery("image/jpg", cover.getPreviewUrl(), cover.getPreviewUrl(),
                    post.getSubredditName() + "-" + post.getId() + ".jpg", "", ""));
            post.setGallery(seed);
        }
        post.setPostType(Post.GALLERY_TYPE);
    }

    // Package-private so FetchRemovedPost can rebuild a recovered redgifs post the same way a live
    // one is parsed (VIDEO_TYPE + isRedgifs, media.redgifs.com/<id>.mp4).
    @Nullable
    static String getRedgifsId(JSONObject data) {
        try {
            String redgifsId = data.getJSONObject(JSONUtils.MEDIA_KEY).getJSONObject(JSONUtils.O_EMBED_KEY).getString(JSONUtils.THUMBNAIL_URL_KEY);
            redgifsId = redgifsId.substring(redgifsId.lastIndexOf("/") + 1);
            int dashIndex = redgifsId.lastIndexOf("-");
            if (dashIndex >= 0) {
                return redgifsId.substring(0, dashIndex);
            }

            return null;
        } catch (JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    static String getRedgifsVideoUrl(String redgifsId) {
        return "https://media.redgifs.com/" + redgifsId + ".mp4";
    }

    public interface ParsePostsListingListener {
        void onParsePostsListingSuccess(LinkedHashSet<Post> newPostData, String lastItem);
        void onParsePostsListingFail();
    }

    public interface ParsePostListener {
        void onParsePostSuccess(Post post);
        void onParsePostFail();
    }
}
