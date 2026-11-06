package io.github.joaccog.spoticraft.core.playback;

import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * Where the player stands in the track it holds. While the track plays, its position moves on with the clock, so one
 * snapshot tells the position at any later moment.
 *
 * @param trackId the track the player holds
 * @param position where the track stood at {@code since}, or where it stands while it does not play
 * @param since when the track started playing from {@code position}, or null while it does not play
 * @param length how long the track lasts, or null until its decoder tells
 * @param paused whether the listener paused the track
 */
public record PlaybackProgress(
        String trackId,
        Duration position,
        @Nullable Instant since,
        @Nullable Duration length,
        boolean paused) {
    /** Whether the track is playing, as opposed to opening or paused. */
    public boolean playing() {
        return since != null;
    }

    /** Where the track stands at {@code now}, never past its end. */
    public Duration positionAt(Instant now) {
        Instant start = since;
        Duration moved = start == null || now.isBefore(start) ? position : position.plus(Duration.between(start, now));
        return length == null || moved.compareTo(length) < 0 ? moved : length;
    }
}
