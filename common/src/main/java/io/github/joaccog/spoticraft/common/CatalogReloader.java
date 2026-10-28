package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Rebuilds the catalog whenever the game loads its resources: at startup and after every resource pack change. Each
 * loader registers it as a client reload listener under {@link #ID}.
 */
@Singleton
public final class CatalogReloader extends SimplePreparableReloadListener<List<SourceTrack>> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "catalog");

    private final VanillaTrackSource vanilla;
    private final Catalog catalog;

    @Inject
    CatalogReloader(VanillaTrackSource vanilla, Catalog catalog) {
        this.vanilla = vanilla;
        this.catalog = catalog;
    }

    /** Scans the resources on the game's background workers. */
    @Override
    protected List<SourceTrack> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return vanilla.scan(resources);
    }

    /** Swaps in what the scan found and rebuilds the catalog, on the game's main thread. */
    @Override
    protected void apply(List<SourceTrack> scanned, ResourceManager resources, ProfilerFiller profiler) {
        vanilla.update(scanned);
        catalog.refresh(Dataset.empty());
    }
}
