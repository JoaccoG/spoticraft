package io.github.joaccog.spoticraft.core.catalog;

import io.github.joaccog.spoticraft.api.event.Event;

/** What happens in the catalog. */
public sealed interface CatalogEvent extends Event permits CatalogUpdated {}
