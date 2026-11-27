package io.github.joaccog.spoticraft.api.source;

/**
 * A source has other tracks than before, such as when the player adds a music file. The catalog asks every source for
 * its tracks again.
 *
 * @param sourceId the {@link TrackSource#id()} of the source
 */
public record SourceChanged(String sourceId) implements SourceEvent {}
