package io.github.joaccog.spoticraft.core.catalog;

import org.jspecify.annotations.Nullable;

/**
 * The album a track belongs to.
 *
 * @param id the album's ID: its ID in the dataset, or one made from the tags of the tracks that name it
 * @param title the name the library shows
 * @param year the year the album was released, or null when nothing says
 */
public record Album(String id, String title, @Nullable Integer year) {}
