package ml.docilealligator.infinityforreddit.events;

public class ChangeMuteVideosEvent {
    public boolean muteVideos;

    public ChangeMuteVideosEvent(boolean muteVideos) {
        this.muteVideos = muteVideos;
    }
}
