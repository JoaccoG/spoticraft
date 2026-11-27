package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoSet;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.DatasetParser;
import io.github.joaccog.spoticraft.infra.dataset.GsonDatasetParser;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;

/**
 * The sources the catalog gathers tracks from and the parser of its dataset. Every platform's component includes this
 * module.
 */
@Module
public interface CatalogModule {
    @Binds
    @IntoSet
    TrackSource vanilla(VanillaTrackSource source);

    @Binds
    @IntoSet
    TrackSource imported(ImportedMusic music);

    @Binds
    DatasetParser datasetParser(GsonDatasetParser parser);
}
