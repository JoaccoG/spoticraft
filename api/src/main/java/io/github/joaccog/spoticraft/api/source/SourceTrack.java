package io.github.joaccog.spoticraft.api.source;

import java.util.regex.Pattern;

/**
 * A track as its source provides it.
 *
 * @param id the resource location of the track's sound file without the {@code .ogg} extension, such as
 *     {@code minecraft:music/game/clark}, or {@code import:sha256/} followed by the hash of an imported file
 *     (ADR-0011)
 * @param tags what the source knows about the track on its own
 */
public record SourceTrack(String id, TrackTags tags) {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public SourceTrack {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Not a track ID: " + id);
        }
    }

    /** A track its source knows nothing about. */
    public SourceTrack(String id) {
        this(id, TrackTags.NONE);
    }
}
