package ml.docilealligator.infinityforreddit.events;

/** Asks the open post screen showing {@code postId} to scroll to its first comment. */
public class ScrollToCommentsEvent {
    public final String postId;

    public ScrollToCommentsEvent(String postId) {
        this.postId = postId;
    }
}
