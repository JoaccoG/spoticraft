package io.github.joaccog.spoticraft.infra.sources;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the player's music up to date on a thread of its own. It looks for the music when the game starts and again
 * once the files of a folder settle after a change. It also runs what the player asks for, such as adding a folder, so
 * reading files never holds up the game.
 */
@Singleton
public final class MusicImports implements AutoCloseable {
    /** How long the files of a folder stay unchanged before it looks again, so a copy in progress is read once. */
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
     * Reads the folders the player chose, looks for the music and starts watching the folders.
     *
     * @param report gets every problem it meets, one line each, such as a file it could not read
     */
    public void start(Consumer<String> report) {
        this.report = report;
        worker.execute(() -> {
            try {
                music.load();
            } catch (IOException e) {
                report.accept("Could not read the music folders, so none are read: " + e.getMessage());
            }
            try {
                watcher = new FolderWatcher(this::changed);
            } catch (IOException e) {
                report.accept(
                        "Could not watch the music folders, so changes show on the next start: " + e.getMessage());
            }
            run(music::rescan);
        });
    }

    /** The folders read in place, in the order the player added them. */
    public List<Path> folders() {
        return music.folders();
    }

    /** Whether the track is a copy in the library, which {@link #remove} deletes. */
    public boolean isCopy(String trackId) {
        return music.isCopy(trackId);
    }

    public void addFolder(Path folder) {
        worker.execute(() -> run(() -> music.addFolder(folder)));
    }

    public void removeFolder(Path folder) {
        worker.execute(() -> run(() -> music.removeFolder(folder)));
    }

    /** Copies music files into the library. */
    public void importFiles(List<Path> files) {
        List<Path> copied = List.copyOf(files);
        worker.execute(() -> run(() -> music.importFiles(copied)));
    }

    /** Deletes the copy of a track. A file of a folder stays as it is. */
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
     * Runs a change on the worker, reports what it skipped and watches the folders as they now are. A folder it starts
     * watching may have changed since the change looked at it, so it looks again.
     */
    private void run(Change change) {
        try {
            change.run().forEach(report);
        } catch (IOException | RuntimeException e) {
            report.accept("Could not look for the music: " + e.getMessage());
        }
        FolderWatcher open = watcher;
        if (open != null) {
            List<Path> roots = new ArrayList<>(music.folders());
            roots.add(music.copies());
            if (open.watch(roots)) {
                changed();
            }
        }
    }

    @FunctionalInterface
    private interface Change {
        List<String> run() throws IOException;
    }
}
