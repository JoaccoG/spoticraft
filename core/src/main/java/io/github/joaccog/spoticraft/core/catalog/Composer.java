package io.github.joaccog.spoticraft.core.catalog;

/**
 * Someone who composed music in the catalog.
 *
 * @param id the composer's ID in the dataset, such as {@code lena-raine}
 * @param name the name the library shows
 */
public record Composer(String id, String name) {}
