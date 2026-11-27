package io.github.joaccog.spoticraft.infra.sources;

import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Tells when anything changes inside some folders and the folders inside them. It waits for changes on a thread of
 * its own and runs its callback there, once per batch of changes the system reports.
 */
final class FolderWatcher implements AutoCloseable {
    private final WatchService service;
    private final Runnable onChange;
    private final Map<Path, WatchKey> keys = new HashMap<>();

    FolderWatcher(Runnable onChange) throws IOException {
        this.service = FileSystems.getDefault().newWatchService();
        this.onChange = onChange;
        Thread.ofPlatform().name("spoticraft-folder-watcher").daemon().start(this::run);
    }

    /**
     * Watches these folders and every folder inside them from now on, and stops watching any other. A folder that
     * does not exist is left out.
     *
     * @return whether it started watching a folder it did not watch before, whose changes until now it missed
     */
    synchronized boolean watch(Collection<Path> roots) {
        Map<Path, WatchKey> watched = new HashMap<>();
        boolean[] started = {false};
        for (Path root : roots) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try {
                Files.walkFileTree(root, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) {
                        WatchKey key = keys.get(folder);
                        try {
                            if (key == null || !key.isValid()) {
                                key = folder.register(
                                        service,
                                        StandardWatchEventKinds.ENTRY_CREATE,
                                        StandardWatchEventKinds.ENTRY_DELETE,
                                        StandardWatchEventKinds.ENTRY_MODIFY);
                                started[0] = true;
                            }
                            watched.put(folder, key);
                        } catch (IOException | ClosedWatchServiceException e) {
                            // A folder it cannot watch still has its music found on the next scan.
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException problem) {
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException e) {
                // The walk skips what it cannot read, so only a vanished root ends up here.
            }
        }
        keys.forEach((folder, key) -> {
            if (!watched.containsKey(folder)) {
                key.cancel();
            }
        });
        keys.clear();
        keys.putAll(watched);
        return started[0];
    }

    @Override
    public void close() throws IOException {
        service.close();
    }

    private void run() {
        try {
            while (true) {
                WatchKey key = service.take();
                key.pollEvents();
                key.reset();
                onChange.run();
            }
        } catch (ClosedWatchServiceException | InterruptedException closed) {
            // The watcher was closed, so the thread ends.
        }
    }
}
