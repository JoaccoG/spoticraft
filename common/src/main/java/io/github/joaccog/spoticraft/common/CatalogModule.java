package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoSet;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.DatasetParser;
import io.github.joaccog.spoticraft.core.sources.MusicImporter;
import io.github.joaccog.spoticraft.core.sources.TrackCovers;
import io.github.joaccog.spoticraft.infra.dataset.GsonDatasetParser;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;
import io.github.joaccog.spoticraft.infra.sources.MusicImports;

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
    MusicImporter importer(MusicImports imports);

    @Binds
    TrackCovers covers(ImportedMusic music);

    @Binds
    DatasetParser datasetParser(GsonDatasetParser parser);
}
