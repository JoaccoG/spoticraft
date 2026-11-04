package io.github.joaccog.spoticraft.common.ui;

/** What the player asks for on the library screen (ADR-0005). The screen dispatches it and never acts on its own. */
public sealed interface LibraryIntent {
    /** Play a track in place of the one playing. */
    record PlayTrack(String trackId) implements LibraryIntent {}

    /** Stop the track that is playing. */
    record Stop() implements LibraryIntent {}
}
