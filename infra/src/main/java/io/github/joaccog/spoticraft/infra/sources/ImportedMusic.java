package io.github.joaccog.spoticraft.infra.sources;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.source.SourceChanged;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.api.source.TrackTags;
import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.core.playback.AudioLocator;
import io.github.joaccog.spoticraft.core.sources.TrackCovers;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.tags.Picture;
import io.github.joaccog.spoticraft.infra.tags.TagReader;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/**
 * The player's own music: the files Spoticraft keeps a copy of in the {@code imported} folder of the library. Importing
 * always copies, so Spoticraft never reads the player's own folders. Each file is a track identified by the SHA-256 of
 * its content (ADR-0011), so the same song imported twice is one track.
 *
 * <p>The changes run on the caller's thread and read the files, so they belong on a background thread. The tracks and
 * their audio can be read from any thread.
 */
@Singleton
public final class ImportedMusic implements TrackSource, AudioLocator, TrackCovers {
    public static final String SOURCE_ID = "import";
    static final String COPIES = "imported";
    private static final String ID_PREFIX = "import:sha256/";
    private static final Set<String> FORMATS = Set.of("ogg", "mp3", "flac", "wav");

    private final DataDirectory library;
    private final FileHashes hashes;
    private final EventBus events;
    private final TagReader reader;
    private final Map<Path, Tagged> tagged = new HashMap<>();
    private volatile Map<String, MusicFile> files = Map.of();
    private volatile List<SourceTrack> tracks = List.of();

    @Inject
    public ImportedMusic(DataDirectory library, FileHashes hashes, TagReader reader, EventBus events) {
        this.library = library;
        this.hashes = hashes;
        this.reader = reader;
        this.events = events;
    }

    @Override
    public String id() {
        return SOURCE_ID;
    }

    @Override
    public List<SourceTrack> tracks() {
        return tracks;
    }

    @Override
    public Optional<AudioFile> open(String trackId) throws IOException {
        MusicFile file = files.get(trackId);
        return file == null
                ? Optional.empty()
                : Optional.of(new AudioFile(file.format(), Files.newInputStream(file.path())));
    }

    /** The cover inside the file of a track, read from the file each time. */
    @Override
    public Optional<byte[]> cover(String trackId) throws IOException {
        MusicFile file = files.get(trackId);
        return file == null
                ? Optional.empty()
                : reader.cover(file.path(), file.format()).map(Picture::data);
    }

    /** Where the copies live. */
    public Path copies() {
        return library.path().resolve(COPIES);
    }

    /**
     * Looks for the music in the copies, and publishes {@link SourceChanged} when the tracks are not the ones it had.
     *
     * @return what it skipped, such as a file it could not read, one line each
     */
    public synchronized List<String> rescan() throws IOException {
        Map<String, MusicFile> found = new LinkedHashMap<>();
        List<Path> seen = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        if (Files.isDirectory(copies())) {
            for (Map.Entry<Path, String> file : musicIn(copies(), skipped).entrySet()) {
                try {
                    String id = ID_PREFIX + hashes.of(file.getKey());
                    seen.add(file.getKey());
                    found.putIfAbsent(
                            id, new MusicFile(file.getKey(), file.getValue(), tags(file.getKey(), file.getValue())));
                } catch (IOException e) {
                    skipped.add(file.getKey() + ": " + e.getMessage());
                }
            }
        }
        hashes.keepOnly(seen);
        tagged.keySet().retainAll(seen);
        if (!found.equals(files)) {
            files = Map.copyOf(found);
            tracks = found.entrySet().stream()
                    .map(entry ->
                            new SourceTrack(entry.getKey(), entry.getValue().tags()))
                    .sorted(Comparator.comparing(SourceTrack::id))
                    .toList();
            events.publish(new SourceChanged(SOURCE_ID));
        }
        return skipped;
    }

    /**
     * Copies music into the library: each file, and the music files of each folder and the folders inside it. A file
     * whose content the copies already have is left out, as is a file of a format Spoticraft cannot play.
     *
     * @return what it left out and why, one line each
     */
    public synchronized List<String> importFiles(List<Path> paths) throws IOException {
        List<String> left = new ArrayList<>();
        List<Path> music = new ArrayList<>();
        for (Path path : paths) {
            if (Files.isDirectory(path)) {
                SortedMap<Path, String> inside = musicIn(path, left);
                if (inside.isEmpty()) {
                    left.add(path + ": no music files Spoticraft can play");
                }
                music.addAll(inside.keySet());
            } else {
                music.add(path);
            }
        }
        left.addAll(copy(music));
        return left;
    }

    private List<String> copy(List<Path> paths) throws IOException {
        Files.createDirectories(copies());
        Set<String> copied = new HashSet<>(files.keySet());
        List<String> left = new ArrayList<>();
        for (Path path : paths) {
            if (!Files.isRegularFile(path) || format(path) == null) {
                left.add(path + ": not a music file Spoticraft can play");
                continue;
            }
            try {
                String id = ID_PREFIX + FileHashes.hash(path);
                if (copied.add(id)) {
                    Files.copy(path, freeName(path.getFileName().toString()), StandardCopyOption.COPY_ATTRIBUTES);
                }
            } catch (IOException e) {
                left.add(path + ": " + e.getMessage());
            }
        }
        left.addAll(rescan());
        return left;
    }

    /**
     * Deletes the copy of a track.
     *
     * @return false when it has no such track
     */
    public synchronized boolean remove(String trackId) throws IOException {
        MusicFile file = files.get(trackId);
        if (file == null) {
            return false;
        }
        Files.deleteIfExists(file.path());
        rescan();
        return true;
    }

    /** The music files in a folder and the folders inside it, sorted, with their formats. */
    private static SortedMap<Path, String> musicIn(Path root, List<String> skipped) throws IOException {
        SortedMap<Path, String> music = new TreeMap<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                String format = format(file);
                if (attributes.isRegularFile() && format != null) {
                    music.put(file, format);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException problem) {
                skipped.add(file + ": " + problem.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });
        return music;
    }

    /** A name in the copies folder that no file has, from the name of the file being copied. */
    private Path freeName(String name) {
        int dot = name.lastIndexOf('.');
        String stem = name.substring(0, dot);
        String extension = name.substring(dot);
        Path target = copies().resolve(name);
        for (int number = 2; Files.exists(target); number++) {
            target = copies().resolve(stem + " (" + number + ")" + extension);
        }
        return target;
    }

    /** The format of a music file, named by its extension, or null when Spoticraft cannot play it. */
    private static @Nullable String format(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return FORMATS.contains(extension) ? extension : null;
    }

    /**
     * What a file's tags say, read again only when the file changed. A file whose tags say no title is named after the
     * file, and a file whose tags cannot be read has only that name.
     */
    private TrackTags tags(Path file, String format) throws IOException {
        BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
        long modified = attributes.lastModifiedTime().toMillis();
        Tagged known = tagged.get(file);
        if (known != null && known.size() == attributes.size() && known.modified() == modified) {
            return known.tags();
        }
        TrackTags tags;
        try {
            tags = reader.tags(file, format);
        } catch (IOException e) {
            tags = TrackTags.NONE;
        }
        if (tags.title() == null) {
            String name = file.getFileName().toString();
            String title = name.substring(0, name.lastIndexOf('.'));
            tags = new TrackTags(title, tags.artists(), tags.album(), tags.year(), tags.number());
        }
        tagged.put(file, new Tagged(attributes.size(), modified, tags));
        return tags;
    }

    /**
     * One copied music file.
     *
     * @param tags what its tags say, with the name of the file as its title when they say none
     */
    private record MusicFile(Path path, String format, TrackTags tags) {}

    /** The tags of a file as they were when it had this size and time of change. */
    private record Tagged(long size, long modified, TrackTags tags) {}
}
