package io.github.joaccog.spoticraft.infra.context;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What the listener changed in the music of each place, in {@code game_music.json} in the library (ADR-0007). Each
 * place under {@code places} has its {@code place}, the {@code playlist} it plays and how ({@code use}), and the
 * tracks it leaves out ({@code left_out}).
 */
public final class GameMusicFile {
    public static final String NAME = "game_music.json";

    private static final String PLACES = "places";
    private static final String PLACE = "place";
    private static final String PLAYLIST = "playlist";
    private static final String USE = "use";
    private static final String LEFT_OUT = "left_out";

    private final DataDirectory directory;

    public GameMusicFile(DataDirectory directory) {
        this.directory = directory;
    }

    /**
     * Reads the changes.
     *
     * @return empty when the file does not exist yet
     * @throws IOException when the file cannot be read or is not valid
     */
    public Optional<Map<Place, PlaceAdjustment>> load() throws IOException {
        return file().load();
    }

    public void save(Map<Place, PlaceAdjustment> adjustments) throws IOException {
        file().save(adjustments);
    }

    private VersionedJsonFile<Map<Place, PlaceAdjustment>> file() {
        return new VersionedJsonFile<>(directory.path().resolve(NAME), new Codec(), List.of());
    }

    private static final class Codec implements VersionedJsonFile.Codec<Map<Place, PlaceAdjustment>> {
        @Override
        public Map<Place, PlaceAdjustment> read(JsonObject json) {
            JsonElement value = json.get(PLACES);
            if (value == null) {
                return Map.of();
            }
            if (!value.isJsonArray()) {
                throw new IllegalArgumentException(PLACES + " must be a list, found " + value);
            }
            Map<Place, PlaceAdjustment> adjustments = new HashMap<>();
            for (JsonElement element : value.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    throw new IllegalArgumentException(PLACES + " must hold only places, found " + element);
                }
                JsonObject place = element.getAsJsonObject();
                adjustments.put(PlaceKeys.parse(text(place, PLACE)), adjustment(place));
            }
            return adjustments;
        }

        private static PlaceAdjustment adjustment(JsonObject place) {
            String playlist = place.has(PLAYLIST) ? text(place, PLAYLIST) : null;
            PlaylistUse use = place.has(USE) ? use(text(place, USE)) : PlaylistUse.ADD;
            List<String> leftOut = new ArrayList<>();
            JsonElement tracks = place.get(LEFT_OUT);
            if (tracks != null) {
                if (!tracks.isJsonArray()) {
                    throw new IllegalArgumentException(LEFT_OUT + " must be a list, found " + tracks);
                }
                for (JsonElement track : tracks.getAsJsonArray()) {
                    if (!track.isJsonPrimitive() || !track.getAsJsonPrimitive().isString()) {
                        throw new IllegalArgumentException(LEFT_OUT + " must hold only track IDs, found " + track);
                    }
                    leftOut.add(track.getAsString());
                }
            }
            return new PlaceAdjustment(playlist, use, leftOut);
        }

        private static PlaylistUse use(String name) {
            try {
                return PlaylistUse.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(USE + " must be add or only, found " + name, e);
            }
        }

        private static String text(JsonObject json, String key) {
            @Nullable JsonElement value = json.get(key);
            if (value == null
                    || !value.isJsonPrimitive()
                    || !value.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(key + " must be text, found " + value);
            }
            return value.getAsString();
        }

        @Override
        public JsonObject write(Map<Place, PlaceAdjustment> adjustments) {
            JsonArray places = new JsonArray();
            adjustments.entrySet().stream()
                    .sorted(Comparator.comparing(entry -> PlaceKeys.of(entry.getKey())))
                    .forEach(entry -> places.add(write(entry.getKey(), entry.getValue())));
            JsonObject json = new JsonObject();
            json.add(PLACES, places);
            return json;
        }

        private static JsonObject write(Place place, PlaceAdjustment adjustment) {
            JsonObject json = new JsonObject();
            json.addProperty(PLACE, PlaceKeys.of(place));
            String playlist = adjustment.playlistId();
            if (playlist != null) {
                json.addProperty(PLAYLIST, playlist);
                json.addProperty(USE, adjustment.use().name().toLowerCase(Locale.ROOT));
            }
            JsonArray leftOut = new JsonArray();
            adjustment.leftOut().forEach(leftOut::add);
            json.add(LEFT_OUT, leftOut);
            return json;
        }
    }
}
