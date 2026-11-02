package io.github.joaccog.spoticraft.core.catalog;

/**
 * The catalog was rebuilt from its sources and the dataset.
 *
 * @param trackCount how many tracks it holds now
 * @param curatedCount how many of them the dataset describes
 * @param placedCount how many of them the game plays somewhere
 */
public record CatalogUpdated(int trackCount, int curatedCount, int placedCount) implements CatalogEvent {}
