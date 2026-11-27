package io.github.joaccog.spoticraft.api.source;

import java.util.List;

/**
 * Somewhere music comes from: the game itself, another mod, a resource pack or the player's files.
 *
 * <p>The catalog asks every source for its tracks when the game loads its resources and again after every reload. A
 * source whose tracks change at other times publishes {@link SourceChanged}, and the catalog asks again. A source
 * answers with what it provides at that moment, so {@link #tracks()} returns quickly and never blocks.
 */
public interface TrackSource {
    /** Names the source in the library, for example {@code minecraft} or the ID of the mod that adds it. */
    String id();

    /** The tracks this source provides right now. */
    List<SourceTrack> tracks();
}
