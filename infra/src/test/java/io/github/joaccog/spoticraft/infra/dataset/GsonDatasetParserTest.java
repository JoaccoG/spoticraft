package io.github.joaccog.spoticraft.infra.dataset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.DatasetAlbum;
import io.github.joaccog.spoticraft.core.catalog.DatasetTrack;
import io.github.joaccog.spoticraft.core.catalog.InvalidDatasetException;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GsonDatasetParserTest {
    private final GsonDatasetParser parser = new GsonDatasetParser();

    @Test
    void readsComposers() throws InvalidDatasetException {
        String json = """
                {
                  "$schema": "schemas/composers.schema.json",
                  "schemaVersion": 1,
                  "composers": [{"id": "c418", "name": "C418"}, {"id": "lena-raine", "name": "Lena Raine"}]
                }
                """;

        assertThat(parser.composers(new StringReader(json)))
                .containsExactly(new Composer("c418", "C418"), new Composer("lena-raine", "Lena Raine"));
    }

    @Test
    void readsTags() throws InvalidDatasetException {
        String json = """
                {"schemaVersion": 1, "tags": [
                  {"id": "calm", "kind": "mood", "name": "Calm", "description": "Quiet music"},
                  {"id": "favorites", "kind": "collection", "name": "Favorites", "description": "Loved"}
                ]}
                """;

        assertThat(parser.tags(new StringReader(json)))
                .containsExactly(
                        new Tag("calm", TagKind.MOOD, "Calm", "Quiet music"),
                        new Tag("favorites", TagKind.COLLECTION, "Favorites", "Loved"));
    }

    @Test
    void readsAnAlbumWithItsTracks() throws InvalidDatasetException {
        String json = """
                {
                  "$schema": "../schemas/album.schema.json",
                  "schemaVersion": 1,
                  "id": "volume-alpha",
                  "title": "Minecraft - Volume Alpha",
                  "year": 2011,
                  "composers": ["c418"],
                  "sources": ["https://c418.bandcamp.com/album/minecraft-volume-alpha"],
                  "tracks": [
                    {"id": "minecraft:music/game/sweden", "title": "Sweden", "gameVersion": "Alpha v1.0.4",
                     "tags": ["calm"]},
                    {"id": "minecraft:records/cat", "title": "Cat", "gameVersion": "Alpha v1.0.1",
                     "composers": ["c418"], "sources": ["https://minecraft.wiki/w/Music_Disc_Cat"]}
                  ]
                }
                """;

        assertThat(parser.album(new StringReader(json)))
                .isEqualTo(new DatasetAlbum(
                        "volume-alpha",
                        "Minecraft - Volume Alpha",
                        2011,
                        List.of("c418"),
                        List.of(
                                new DatasetTrack(
                                        "minecraft:music/game/sweden",
                                        "Sweden",
                                        "Alpha v1.0.4",
                                        List.of(),
                                        List.of("calm")),
                                new DatasetTrack(
                                        "minecraft:records/cat", "Cat", "Alpha v1.0.1", List.of("c418"), List.of()))));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "{\"tags\": []}                                  | /schemaVersion: is missing",
                "{\"schemaVersion\": 2, \"tags\": []}            | /schemaVersion: expected 1, found 2",
                "{\"schemaVersion\": 1}                          | /tags: is missing",
                "{\"schemaVersion\": 1, \"tags\": {}}            | /tags: expected an array",
                "{\"schemaVersion\": 1, \"tags\": [1]}           | /tags/0: expected an object",
                "{\"schemaVersion\": 1, \"tags\": [{\"id\": 1}]} | /tags/0/id: expected a string",
                "{\"schemaVersion\": 1, \"tags\": [{\"id\": \"calm\"}]} | /tags/0/kind: is missing",
                "{\"schemaVersion\": 1, \"tags\": [{\"id\": \"calm\", \"kind\": \"genre\"}]} | /tags/0/kind: expected mood or collection, found genre",
                "[]                                              | /: expected an object"
            })
    void saysWhereATagsFileIsWrong(String json, String message) {
        assertThatThrownBy(() -> parser.tags(new StringReader(json)))
                .isInstanceOf(InvalidDatasetException.class)
                .hasMessage(message);
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "2011.5     | /year: expected an integer",
                "\"2011\"   | /year: expected an integer",
                "99999999999 | /year: expected an integer"
            })
    void rejectsAYearThatIsNotAnInteger(String year, String message) {
        String json = """
                {"schemaVersion": 1, "id": "a", "title": "A", "year": %s, "composers": [], "tracks": []}
                """.formatted(year);

        assertThatThrownBy(() -> parser.album(new StringReader(json)))
                .isInstanceOf(InvalidDatasetException.class)
                .hasMessage(message);
    }

    @Test
    void namesTheTrackFieldThatIsWrong() {
        String json = """
                {"schemaVersion": 1, "id": "a", "title": "A", "year": 2011, "composers": [],
                 "tracks": [{"id": "minecraft:records/cat", "title": "Cat", "gameVersion": "1.0", "tags": [7]}]}
                """;

        assertThatThrownBy(() -> parser.album(new StringReader(json)))
                .isInstanceOf(InvalidDatasetException.class)
                .hasMessage("/tracks/0/tags/0: expected a string");
    }

    @Test
    void rejectsSomethingThatIsNotJson() {
        assertThatThrownBy(() -> parser.composers(new StringReader("{\"schemaVersion\": 1,")))
                .isInstanceOf(InvalidDatasetException.class)
                .hasMessage("Not valid JSON: End of input at line 1 column 21 path $.schemaVersion");
    }
}
