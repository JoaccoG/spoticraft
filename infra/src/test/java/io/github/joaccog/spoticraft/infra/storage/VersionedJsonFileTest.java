package io.github.joaccog.spoticraft.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A playlist file in three versions: version 1 had a {@code title}, version 2 renamed it to {@code name}, and version
 * 3 added {@code tracks}.
 */
class VersionedJsonFileTest {
    @TempDir
    Path folder;

    @Test
    void savesAndLoadsAValueWithItsVersion() throws IOException {
        VersionedJsonFile<Playlist> file = playlists();

        file.save(new Playlist("Nether", List.of("minecraft:records/pigstep")));

        assertThat(file.load()).contains(new Playlist("Nether", List.of("minecraft:records/pigstep")));
        assertThat(Files.readString(file.path()))
                .startsWith("{\n  \"schemaVersion\": 3,\n  \"name\": \"Nether\"")
                .endsWith("}\n");
    }

    @Test
    void loadsNothingWhenTheFileDoesNotExist() throws IOException {
        assertThat(playlists().load()).isEmpty();
    }

    @Test
    void migratesAnOlderFileStepByStepAndKeepsTheOriginal() throws IOException {
        Path path = folder.resolve("nether.json");
        String original = "{\"schemaVersion\": 1, \"title\": \"Nether\"}";
        Files.writeString(path, original);

        assertThat(playlists().load()).contains(new Playlist("Nether", List.of()));

        assertThat(Files.readString(folder.resolve("nether.json.v1.bak"))).isEqualTo(original);
        assertThat(Files.readString(path)).contains("\"schemaVersion\": 3").contains("\"tracks\": []");
    }

    @Test
    void refusesAFileFromANewerSpoticraftAndLeavesItAlone() throws IOException {
        Path path = folder.resolve("nether.json");
        Files.writeString(path, "{\"schemaVersion\": 4, \"name\": \"Nether\"}");

        assertThatThrownBy(() -> playlists().load())
                .isInstanceOf(IOException.class)
                .hasMessage(
                        "nether.json: a newer Spoticraft wrote it with schema version 4, and this one reads up to 3");
        assertThat(Files.readString(path)).isEqualTo("{\"schemaVersion\": 4, \"name\": \"Nether\"}");
    }

    @Test
    void namesWhatIsWrongWithAFile() throws IOException {
        Path path = folder.resolve("nether.json");

        Files.writeString(path, "{\"name\": \"Nether\"}");
        assertThatThrownBy(() -> playlists().load()).hasMessage("nether.json: schemaVersion is missing");

        Files.writeString(path, "{\"schemaVersion\": 1.5}");
        assertThatThrownBy(() -> playlists().load())
                .hasMessage("nether.json: schemaVersion must be a whole number from 1, found 1.5");

        Files.writeString(path, "[]");
        assertThatThrownBy(() -> playlists().load()).hasMessage("nether.json: expected a JSON object");

        Files.writeString(path, "{\"schemaVersion\": 3, \"name\": ");
        assertThatThrownBy(() -> playlists().load()).hasMessageStartingWith("nether.json: not valid JSON: ");

        Files.writeString(path, "{\"schemaVersion\": 3, \"tracks\": []}");
        assertThatThrownBy(() -> playlists().load()).hasMessage("nether.json: the name is missing");
    }

    @Test
    void replacesTheFileWithoutLeavingATemporaryOne() throws IOException {
        VersionedJsonFile<Playlist> file = playlists();
        file.save(new Playlist("Nether", List.of()));

        file.save(new Playlist("Overworld", List.of()));

        assertThat(file.load()).contains(new Playlist("Overworld", List.of()));
        try (var files = Files.list(folder)) {
            assertThat(files).containsExactly(file.path());
        }
    }

    private VersionedJsonFile<Playlist> playlists() {
        return new VersionedJsonFile<>(
                folder.resolve("nether.json"),
                new PlaylistCodec(),
                List.<UnaryOperator<JsonObject>>of(
                        VersionedJsonFileTest::renameTitle, VersionedJsonFileTest::addTracks));
    }

    private static JsonObject renameTitle(JsonObject json) {
        json.add("name", json.remove("title"));
        return json;
    }

    private static JsonObject addTracks(JsonObject json) {
        json.add("tracks", new JsonArray());
        return json;
    }

    private record Playlist(String name, List<String> tracks) {}

    private static final class PlaylistCodec implements VersionedJsonFile.Codec<Playlist> {
        @Override
        public Playlist read(JsonObject json) {
            if (!json.has("name")) {
                throw new IllegalArgumentException("the name is missing");
            }
            List<String> tracks = json.getAsJsonArray("tracks").asList().stream()
                    .map(JsonElement::getAsString)
                    .toList();
            return new Playlist(json.get("name").getAsString(), tracks);
        }

        @Override
        public JsonObject write(Playlist playlist) {
            JsonObject json = new JsonObject();
            json.addProperty("name", playlist.name());
            JsonArray tracks = new JsonArray();
            playlist.tracks().forEach(tracks::add);
            json.add("tracks", tracks);
            return json;
        }
    }
}
