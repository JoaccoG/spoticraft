package io.github.joaccog.spoticraft.infra.collections;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * The playlists in the library (ADR-0007): one file per playlist in the {@code playlists} folder, named after the
 * playlist's ID, so each one can be backed up or handed over on its own. How the listener sorts them is in
 * {@code playlists.json} beside the folder.
 */
public final class PlaylistFiles {
    static final String FOLDER = "playlists";
    static final String ORDER = "playlists.json";
    private static final String SUFFIX = ".json";

    private final DataDirectory directory;

    @Inject
    public PlaylistFiles(DataDirectory directory) {
        this.directory = directory;
    }

    /**
     * Reads every playlist in the folder. A file that cannot be read is left out and left as it is.
     *
     * @param skipped told about each file left out and why
     * @throws IOException when the folder cannot be listed
     */
    public List<Playlist> load(BiConsumer<Path, IOException> skipped) throws IOException {
        Path folder = folder();
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        List<Playlist> playlists = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*" + SUFFIX)) {
            for (Path path : files) {
                try {
                    file(path).load().ifPresent(playlists::add);
                } catch (IOException e) {
                    skipped.accept(path, e);
                }
            }
        }
        return playlists;
    }

    public void save(Playlist playlist) throws IOException {
        file(folder().resolve(fileName(playlist.id()))).save(playlist);
    }

    public void delete(String id) throws IOException {
        Files.deleteIfExists(folder().resolve(fileName(id)));
    }

    /**
     * How the listener sorts their playlists.
     *
     * @return empty when they never changed it
     */
    public Optional<PlaylistOrder> loadOrder() throws IOException {
        return orderFile().load();
    }

    public void saveOrder(PlaylistOrder order) throws IOException {
        orderFile().save(order);
    }

    private Path folder() {
        return directory.path().resolve(FOLDER);
    }

    private VersionedJsonFile<PlaylistOrder> orderFile() {
        return new VersionedJsonFile<>(directory.path().resolve(ORDER), new OrderCodec(), List.of());
    }

    private static VersionedJsonFile<Playlist> file(Path path) {
        String name = path.getFileName().toString();
        return new VersionedJsonFile<>(
                path, new PlaylistCodec(name.substring(0, name.length() - SUFFIX.length())), List.of());
    }

    /** The file name of a playlist. An ID that could reach outside the folder is refused. */
    private static String fileName(String id) {
        if (!id.matches("[A-Za-z0-9-]+")) {
            throw new IllegalArgumentException("Not a playlist ID: " + id);
        }
        return id + SUFFIX;
    }

    private static List<String> strings(JsonObject json, String name) {
        JsonElement value = json.get(name);
        if (value == null) {
            return List.of();
        }
        if (!value.isJsonArray()) {
            throw new IllegalArgumentException(name + " must be a list, found " + value);
        }
        List<String> strings = new ArrayList<>();
        for (JsonElement element : value.getAsJsonArray()) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(name + " must hold only text, found " + element);
            }
            strings.add(element.getAsString());
        }
        return strings;
    }

    private static String text(JsonObject json, String name) {
        JsonElement value = json.get(name);
        if (value == null
                || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(name + " must be text, found " + value);
        }
        return value.getAsString();
    }

    private static JsonArray array(List<String> strings) {
        JsonArray array = new JsonArray();
        strings.forEach(array::add);
        return array;
    }

    /** A playlist's fields. Its ID is the file's name. */
    private record PlaylistCodec(String id) implements VersionedJsonFile.Codec<Playlist> {
        @Override
        public Playlist read(JsonObject json) {
            Instant created;
            try {
                created = Instant.parse(text(json, "created"));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("created must be a time such as 2026-11-08T22:00:00Z", e);
            }
            return new Playlist(id, text(json, "name"), created, strings(json, "tracks"));
        }

        @Override
        public JsonObject write(Playlist playlist) {
            JsonObject json = new JsonObject();
            json.addProperty("name", playlist.name());
            json.addProperty("created", playlist.created().toString());
            json.add("tracks", array(playlist.tracks()));
            return json;
        }
    }

    private static final class OrderCodec implements VersionedJsonFile.Codec<PlaylistOrder> {
        @Override
        public PlaylistOrder read(JsonObject json) {
            String sort = text(json, "sort");
            for (PlaylistSort option : PlaylistSort.values()) {
                if (option.name().toLowerCase(Locale.ROOT).equals(sort)) {
                    return new PlaylistOrder(option, strings(json, "order"));
                }
            }
            throw new IllegalArgumentException(
                    "sort must be \"recent\", \"name\" or \"custom\", found \"" + sort + "\"");
        }

        @Override
        public JsonObject write(PlaylistOrder order) {
            JsonObject json = new JsonObject();
            json.addProperty("sort", order.sort().name().toLowerCase(Locale.ROOT));
            json.add("order", array(order.custom()));
            return json;
        }
    }
}
