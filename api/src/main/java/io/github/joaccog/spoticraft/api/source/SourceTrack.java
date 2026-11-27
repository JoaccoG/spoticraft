package io.github.joaccog.spoticraft.api.source;

import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * A track as its source provides it.
 *
 * @param id the resource location of the track's sound file without the {@code .ogg} extension, such as
 *     {@code minecraft:music/game/clark}, or {@code import:sha256/} followed by the hash of an imported file
 *     (ADR-0011)
 * @param title the name the source gives the track, such as the name of an imported file. The library shows it when
 *     the curated dataset does not describe the track. Null when the source has no name for it.
 */
public record SourceTrack(String id, @Nullable String title) {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public SourceTrack {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Not a track ID: " + id);
        }
    }

    /** A track its source has no name for. */
    public SourceTrack(String id) {
        this(id, null);
    }
}
