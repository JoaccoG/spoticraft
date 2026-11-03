package io.github.joaccog.spoticraft.core.insights;

import java.time.Duration;
import java.time.Instant;

/**
 * One time the player listened to a track, from the moment it started until it ended.
 *
 * @param startedAt when it started playing
 * @param playedFor how long it played until it ended
 * @param outcome how it ended
 */
public record Listen(String trackId, Instant startedAt, Duration playedFor, Outcome outcome) {
    /** How a listen ended. */
    public enum Outcome {
        /** The track played to its end. */
        FINISHED,
        /** The player stopped it or played something else. */
        STOPPED,
        /** Its audio could not be read to the end. */
        FAILED
    }
}
