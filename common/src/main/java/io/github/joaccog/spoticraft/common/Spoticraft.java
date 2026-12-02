package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.common.ui.LibraryStore;
import io.github.joaccog.spoticraft.common.ui.PlayerKeys;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.CatalogUpdated;
import io.github.joaccog.spoticraft.core.collections.Likes;
import io.github.joaccog.spoticraft.core.collections.NeverPlay;
import io.github.joaccog.spoticraft.core.collections.Playlists;
import io.github.joaccog.spoticraft.core.insights.HistoryRecorder;
import io.github.joaccog.spoticraft.core.insights.ListeningStatistics;
import io.github.joaccog.spoticraft.core.insights.RecentlyPlayed;
import io.github.joaccog.spoticraft.core.playback.PlaybackCued;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackEvent;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackPaused;
import io.github.joaccog.spoticraft.core.playback.PlaybackResumed;
import io.github.joaccog.spoticraft.core.playback.PlaybackSeeked;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import io.github.joaccog.spoticraft.core.playback.PlayerQueue;
import io.github.joaccog.spoticraft.core.playback.TransportEvent;
import io.github.joaccog.spoticraft.infra.sources.MusicImports;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loader-independent entry point. Each loader builds its component, calls {@link #start()} once and {@link #tick()} at
 * the end of every client tick.
 */
@Singleton
public final class Spoticraft {
    public static final String MOD_ID = "spoticraft";

    private static final Logger LOGGER = LoggerFactory.getLogger(Spoticraft.class);

    private final Platform platform;
    private final EventBus events;
    private final Catalog catalog;
    private final MusicImports imports;
    private final LibraryDatabase library;
    private final HistoryRecorder history;
    private final RecentlyPlayed recentlyPlayed;
    private final ListeningStatistics statistics;
    private final PlayerQueue queue;
    private final Playlists playlists;
    private final Likes likes;
    private final NeverPlay neverPlay;
    private final LibraryStore libraryScreen;
    private final PlayerKeys keys;
    private final SoundEngineOutput output;
    private final GamePause gamePause;
    private final WorldExit worldExit;
    private final SessionKeeper sessions;

    @Inject
    Spoticraft(
            Platform platform,
            EventBus events,
            Catalog catalog,
            MusicImports imports,
            LibraryDatabase library,
            HistoryRecorder history,
            RecentlyPlayed recentlyPlayed,
            ListeningStatistics statistics,
            PlayerQueue queue,
            Playlists playlists,
            Likes likes,
            NeverPlay neverPlay,
            LibraryStore libraryScreen,
            PlayerKeys keys,
            SoundEngineOutput output,
            GamePause gamePause,
            WorldExit worldExit,
            SessionKeeper sessions) {
        this.platform = platform;
        this.events = events;
        this.catalog = catalog;
        this.imports = imports;
        this.library = library;
        this.history = history;
        this.recentlyPlayed = recentlyPlayed;
        this.statistics = statistics;
        this.queue = queue;
        this.playlists = playlists;
        this.likes = likes;
        this.neverPlay = neverPlay;
        this.libraryScreen = libraryScreen;
        this.keys = keys;
        this.output = output;
        this.gamePause = gamePause;
        this.worldExit = worldExit;
        this.sessions = sessions;
    }

    public void start() {
        LOGGER.info("Initializing Spoticraft on {}", platform.name());
        events.subscribe(
                CatalogUpdated.class,
                updated -> LOGGER.info(
                        "The catalog has {} tracks: {} with curated metadata, {} that the game plays somewhere",
                        updated.trackCount(),
                        updated.curatedCount(),
                        updated.placedCount()));
        events.subscribe(PlaybackEvent.class, Spoticraft::log);
        events.subscribe(TransportEvent.class, Spoticraft::log);
        // The catalog listens before the player's music is found, so the tracks it finds reach the library.
        catalog.start();
        sessions.start();
        imports.start(problem -> LOGGER.warn("Skipped some of the player's music: {}", problem));
        LOGGER.info("The library is in {}", library.path().getParent());
        history.start();
        statistics.start();
        try {
            recentlyPlayed.start();
        } catch (IOException e) {
            LOGGER.warn("Could not read the tracks played lately, so the list starts empty: {}", e.getMessage());
        }
        // The queue asks the never-play list what may play, so the list is back before the queue starts.
        neverPlay.start();
        queue.start();
        playlists.start();
        likes.start();
        libraryScreen.start();
        Runtime.getRuntime()
                .addShutdownHook(Thread.ofPlatform().name("spoticraft-shutdown").unstarted(this::close));
    }

    /** Acts on what happened during the client tick that just ended. */
    public void tick() {
        keys.tick();
        Minecraft minecraft = Minecraft.getInstance();
        gamePause.tick(minecraft.isPaused() && minecraft.gui.screen() instanceof PauseScreen);
        worldExit.tick(minecraft.level != null);
        output.tick();
    }

    /**
     * Keeps where the listener left off, stops watching the imported music, saves the listen of the track still
     * playing and closes the library when the game exits, which folds its write-ahead log into the file.
     */
    private void close() {
        sessions.save();
        try {
            imports.close();
        } catch (IOException e) {
            LOGGER.warn("Could not stop watching the imported music: {}", e.getMessage());
        }
        try {
            history.stop();
        } catch (IOException e) {
            LOGGER.warn("Could not save the listen of the track still playing: {}", e.getMessage());
        }
        try {
            library.close();
        } catch (IOException e) {
            LOGGER.warn("Could not close the library: {}", e.getMessage());
        }
    }

    private static void log(PlaybackEvent event) {
        switch (event) {
            case PlaybackStarted started -> LOGGER.info("Playing {} ({})", started.title(), started.trackId());
            case PlaybackCued cued ->
                LOGGER.info(
                        "{} waits at {} ms to be resumed",
                        cued.trackId(),
                        cued.position().toMillis());
            case PlaybackEnded ended ->
                LOGGER.info(
                        "Stopped playing {}: {}",
                        ended.trackId(),
                        ended.reason().name().toLowerCase(Locale.ROOT));
            case PlaybackFailed failed -> LOGGER.warn("Could not play {}: {}", failed.trackId(), failed.problem());
        }
    }

    private static void log(TransportEvent event) {
        String action = switch (event) {
            case PlaybackPaused paused -> "Paused";
            case PlaybackResumed resumed -> "Resumed";
            case PlaybackSeeked seeked -> "Moved";
        };
        LOGGER.info("{} {} at {} ms", action, event.trackId(), event.position().toMillis());
    }
}
