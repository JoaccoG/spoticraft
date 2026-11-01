package io.github.joaccog.spoticraft.core.catalog;

/**
 * One of the tags the dataset can give a track.
 *
 * @param id the tag's ID in the dataset
 * @param kind what the tag says about its tracks
 * @param name the name the library shows
 * @param description what the tag means
 */
public record Tag(String id, TagKind kind, String name, String description) {}
