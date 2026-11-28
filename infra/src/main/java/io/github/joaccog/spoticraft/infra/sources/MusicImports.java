package io.github.joaccog.spoticraft.infra.sources;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the player's music up to date on a thread of its own. It looks for the music when the game starts and again
 * once the files of the {@code imported} folder settle after a change, such as a file the player puts there by hand.
 * It also runs what the player asks for, such as importing a file, so reading files never holds up the game.
 */
@Singleton
public final class MusicImports implements AutoCloseable {
    /** How long the files stay unchanged before it looks again, so a copy in progress is read once. */
    static final Duration SETTLE = Duration.ofSeconds(1);

    private final ImportedMusic music;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("spoticraft-imports").daemon().factory());
    private Consumer<String> report = line -> {};
    private volatile @Nullable FolderWatcher watcher;
    private @Nullable ScheduledFuture<?> pending;

    @Inject
    public MusicImports(ImportedMusic music) {
        this.music = music;
    }

    /**
     * Looks for the music and starts watching the {@code imported} folder.
     *
     * @param report gets every problem it meets, one line each, such as a file it could not read
     */
    public void start(Consumer<String> report) {
        this.report = report;
        worker.execute(() -> {
            try {
                watcher = new FolderWatcher(this::changed);
            } catch (IOException e) {
                report.accept(
                        "Could not watch the imported music, so changes show on the next start: " + e.getMessage());
            }
            run(music::rescan);
        });
    }

    /** Copies music into the library: files, and the music files of folders. */
    public void importFiles(List<Path> files) {
        List<Path> copied = List.copyOf(files);
        worker.execute(() -> run(() -> music.importFiles(copied)));
    }

    /** Deletes the copy of a track. */
    public void remove(String trackId) {
        worker.execute(() -> run(() -> {
            music.remove(trackId);
            return List.of();
        }));
    }

    @Override
    public void close() throws IOException {
        worker.shutdownNow();
        FolderWatcher open = watcher;
        if (open != null) {
            open.close();
        }
    }

    /** Looks again once the files stop changing. */
    private void changed() {
        synchronized (this) {
            ScheduledFuture<?> waiting = pending;
            if (waiting != null) {
                waiting.cancel(false);
            }
            pending = worker.schedule(() -> run(music::rescan), SETTLE.toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    /**
     * Runs a change on the worker, reports what it skipped and watches the {@code imported} folder as it now is. A
     * folder it starts watching may have changed since the change looked at it, so it looks again.
     */
    private void run(Change change) {
        try {
            change.run().forEach(report);
        } catch (IOException | RuntimeException e) {
            report.accept("Could not look for the music: " + e.getMessage());
        }
        FolderWatcher open = watcher;
        if (open != null) {
            if (open.watch(List.of(music.copies()))) {
                changed();
            }
        }
    }

    @FunctionalInterface
    private interface Change {
        List<String> run() throws IOException;
    }
}
