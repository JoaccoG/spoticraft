package io.github.joaccog.spoticraft.core.playback;

/**
 * The track that was playing is over.
 *
 * @param reason whether it played to its end or was stopped
 */
public record PlaybackEnded(String trackId, Reason reason) implements PlaybackEvent {
    /** Why a track stopped playing. */
    public enum Reason {
        /** It played to its end. */
        FINISHED,
        /** It was stopped, or another track replaced it. */
        STOPPED
    }
}
