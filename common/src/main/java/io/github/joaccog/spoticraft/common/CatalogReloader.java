package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Rebuilds the catalog whenever the game loads its resources: at startup and after every resource pack change. Each
 * loader registers it as a client reload listener under {@link #ID}.
 */
@Singleton
public final class CatalogReloader extends SimplePreparableReloadListener<CatalogReloader.Scan> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "catalog");

    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogReloader.class);

    private final VanillaTrackSource vanilla;
    private final DatasetLoader datasets;
    private final SoundEventLoader soundEvents;
    private final Catalog catalog;

    @Inject
    CatalogReloader(VanillaTrackSource vanilla, DatasetLoader datasets, SoundEventLoader soundEvents, Catalog catalog) {
        this.vanilla = vanilla;
        this.datasets = datasets;
        this.soundEvents = soundEvents;
        this.catalog = catalog;
    }

    /** Scans the music and reads the dataset and the sound events on the game's background workers. */
    @Override
    protected Scan prepare(ResourceManager resources, ProfilerFiller profiler) {
        DatasetLoader.Loaded loaded = datasets.load(resources);
        loaded.problems().forEach(problem -> LOGGER.warn("Skipped part of the dataset: {}", problem));
        return new Scan(vanilla.scan(resources), loaded.dataset(), soundEvents.load(resources));
    }

    /** Swaps in what the scan found and rebuilds the catalog, on the game's main thread. */
    @Override
    protected void apply(Scan scan, ResourceManager resources, ProfilerFiller profiler) {
        vanilla.update(scan.vanilla());
        catalog.refresh(scan.dataset(), scan.placements());
    }

    /** What one reload found in the resources. */
    record Scan(List<SourceTrack> vanilla, Dataset dataset, Placements placements) {}
}
