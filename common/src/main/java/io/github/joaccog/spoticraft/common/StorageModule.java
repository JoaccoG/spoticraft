package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import io.github.joaccog.spoticraft.core.collections.Liked;
import io.github.joaccog.spoticraft.core.collections.NeverPlayed;
import io.github.joaccog.spoticraft.core.collections.PlaylistStore;
import io.github.joaccog.spoticraft.core.collections.TrackListStore;
import io.github.joaccog.spoticraft.core.insights.ListeningHistory;
import io.github.joaccog.spoticraft.core.playback.PlayModeStore;
import io.github.joaccog.spoticraft.core.playback.SessionStore;
import io.github.joaccog.spoticraft.infra.insights.SqliteListeningHistory;
import io.github.joaccog.spoticraft.infra.playback.SessionFile;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import java.time.InstantSource;

/** The player's library and what is kept in it (ADR-0007). Every platform's component includes this module. */
@Module
public interface StorageModule {
    @Binds
    DataDirectory dataDirectory(LibraryDirectory directory);

    @Binds
    ListeningHistory listeningHistory(SqliteListeningHistory history);

    @Binds
    InstantSource clock(SystemClock clock);

    @Binds
    PlayModeStore playModes(SettingsPlayModes modes);

    @Binds
    SessionStore session(SessionFile file);

    @Binds
    PlaylistStore playlists(LibraryPlaylists playlists);

    @Binds
    @Liked
    TrackListStore liked(LikedTracksFile file);

    @Binds
    @NeverPlayed
    TrackListStore neverPlay(NeverPlayFile file);
}
