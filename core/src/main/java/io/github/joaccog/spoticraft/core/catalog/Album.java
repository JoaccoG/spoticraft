package io.github.joaccog.spoticraft.core.catalog;

/**
 * The album a track belongs to.
 *
 * @param id the album's ID in the dataset
 * @param title the name the library shows
 * @param year the year the album was released
 */
public record Album(String id, String title, int year) {}
