package io.github.joaccog.spoticraft.infra.collections;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A list of track IDs in its own file in the library (ADR-0007), such as {@code liked.json} for the liked tracks. The
 * IDs are under {@code tracks}, in order.
 */
public final class TrackListFile {
    private static final String TRACKS = "tracks";

    private final DataDirectory directory;
    private final String name;

    /**
     * @param name the file's name in the library, such as {@code liked.json}
     */
    public TrackListFile(DataDirectory directory, String name) {
        this.directory = directory;
        this.name = name;
    }

    public String name() {
        return name;
    }

    /**
     * Reads the IDs.
     *
     * @return empty when the file does not exist yet
     * @throws IOException when the file cannot be read or is not valid
     */
    public Optional<List<String>> load() throws IOException {
        return file().load();
    }

    public void save(List<String> trackIds) throws IOException {
        file().save(trackIds);
    }

    private VersionedJsonFile<List<String>> file() {
        return new VersionedJsonFile<>(directory.path().resolve(name), new Codec(), List.of());
    }

    private static final class Codec implements VersionedJsonFile.Codec<List<String>> {
        @Override
        public List<String> read(JsonObject json) {
            JsonElement value = json.get(TRACKS);
            if (value == null) {
                return List.of();
            }
            if (!value.isJsonArray()) {
                throw new IllegalArgumentException(TRACKS + " must be a list, found " + value);
            }
            List<String> trackIds = new ArrayList<>();
            for (JsonElement element : value.getAsJsonArray()) {
                if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException(TRACKS + " must hold only track IDs, found " + element);
                }
                trackIds.add(element.getAsString());
            }
            return trackIds;
        }

        @Override
        public JsonObject write(List<String> trackIds) {
            JsonArray tracks = new JsonArray();
            trackIds.forEach(tracks::add);
            JsonObject json = new JsonObject();
            json.add(TRACKS, tracks);
            return json;
        }
    }
}
