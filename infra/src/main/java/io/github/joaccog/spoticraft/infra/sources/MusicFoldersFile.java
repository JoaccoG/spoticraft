package io.github.joaccog.spoticraft.infra.sources;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The folders Spoticraft reads music from in place, in {@code music-folders.json} in the library (ADR-0007). The
 * absolute paths are under {@code folders}, in the order the player added them.
 */
public final class MusicFoldersFile {
    static final String NAME = "music-folders.json";
    private static final String FOLDERS = "folders";

    private final DataDirectory directory;

    @Inject
    public MusicFoldersFile(DataDirectory directory) {
        this.directory = directory;
    }

    /**
     * Reads the folders.
     *
     * @return no folders when the file does not exist yet
     * @throws IOException when the file cannot be read or is not valid
     */
    public List<Path> load() throws IOException {
        return file().load().orElse(List.of());
    }

    public void save(List<Path> folders) throws IOException {
        file().save(folders);
    }

    private VersionedJsonFile<List<Path>> file() {
        return new VersionedJsonFile<>(directory.path().resolve(NAME), new Codec(), List.of());
    }

    private static final class Codec implements VersionedJsonFile.Codec<List<Path>> {
        @Override
        public List<Path> read(JsonObject json) {
            JsonElement value = json.get(FOLDERS);
            if (value == null) {
                return List.of();
            }
            if (!value.isJsonArray()) {
                throw new IllegalArgumentException(FOLDERS + " must be a list, found " + value);
            }
            List<Path> folders = new ArrayList<>();
            for (JsonElement element : value.getAsJsonArray()) {
                if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException(FOLDERS + " must hold only paths, found " + element);
                }
                try {
                    folders.add(Path.of(element.getAsString()));
                } catch (InvalidPathException e) {
                    throw new IllegalArgumentException(
                            FOLDERS + " holds a path this system cannot read: " + element, e);
                }
            }
            return folders;
        }

        @Override
        public JsonObject write(List<Path> folders) {
            JsonArray paths = new JsonArray();
            folders.forEach(
                    folder -> paths.add(folder.toAbsolutePath().normalize().toString()));
            JsonObject json = new JsonObject();
            json.add(FOLDERS, paths);
            return json;
        }
    }
}
