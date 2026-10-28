package io.github.joaccog.spoticraft.core.catalog;

/**
 * The catalog was rebuilt from its sources.
 *
 * @param trackCount how many tracks it holds now
 */
public record CatalogUpdated(int trackCount) implements CatalogEvent {}
