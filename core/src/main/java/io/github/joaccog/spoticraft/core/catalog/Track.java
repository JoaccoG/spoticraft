package io.github.joaccog.spoticraft.core.catalog;

/**
 * A track in the catalog.
 *
 * @param id the track's ID (ADR-0011)
 * @param title the name the library shows
 * @param source the ID of the source that provides it
 */
public record Track(String id, String title, String source) {}
