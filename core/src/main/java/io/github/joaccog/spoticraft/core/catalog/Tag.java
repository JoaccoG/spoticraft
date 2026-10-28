package io.github.joaccog.spoticraft.core.catalog;

/**
 * One of the tags the dataset can give a track.
 *
 * @param id the tag's ID in the dataset
 * @param name the name the library shows
 * @param description what the tag means
 */
public record Tag(String id, String name, String description) {}
