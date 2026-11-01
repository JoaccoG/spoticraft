package io.github.joaccog.spoticraft.gradle.dataset

import java.nio.file.Path
import kotlin.io.path.copyTo
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DatasetValidatorTest {
    @TempDir
    lateinit var dataset: Path

    @BeforeEach
    fun copySchemas() {
        val schemas = dataset.resolve("schemas").createDirectories()
        Path.of(System.getProperty("spoticraft.dataset.schemas")).listDirectoryEntries("*.json").forEach {
            it.copyTo(schemas.resolve(it.fileName.toString()))
        }
        write("composers.json", """{"schemaVersion": 1, "composers": [{"id": "c418", "name": "C418"}]}""")
        write("tags.json", """{"schemaVersion": 1, "tags": [{"id": "calm", "kind": "mood", "name": "Calm", "description": "Quiet."}]}""")
    }

    @Test
    fun `accepts a valid dataset`() {
        write("albums/volume-alpha.json", album("volume-alpha", track("minecraft:music/game/clark")))

        assertThat(validate()).isEmpty()
    }

    @Test
    fun `accepts a dataset without albums`() {
        assertThat(validate()).isEmpty()
    }

    @Test
    fun `reports values that break the schema`() {
        write(
            "albums/volume-alpha.json",
            album("volume-alpha", """{"id": "Clark.ogg", "title": "Clark", "gameVersion": "1.0"}"""),
        )

        assertThat(validate())
            .containsExactly(
                "albums/volume-alpha.json: /tracks/0/id: does not match the regex pattern ^[a-z0-9_.-]+:[a-z0-9_./-]+$"
            )
    }

    @Test
    fun `reports files that are not JSON`() {
        write("albums/volume-alpha.json", "{")

        assertThat(validate()).singleElement().asString().startsWith("albums/volume-alpha.json: not valid JSON")
    }

    @Test
    fun `reports missing registries`() {
        dataset.resolve("tags.json").toFile().delete()

        assertThat(validate()).containsExactly("tags.json: the file is missing")
    }

    @Test
    fun `reports repeated IDs in a registry`() {
        write(
            "composers.json",
            """{"schemaVersion": 1, "composers": [{"id": "c418", "name": "C418"}, {"id": "c418", "name": "Again"}]}""",
        )

        assertThat(validate()).containsExactly("composers.json: /composers/1/id: the ID c418 appears more than once")
    }

    @Test
    fun `reports an album whose file is named differently`() {
        write("albums/volume-beta.json", album("volume-alpha", track("minecraft:music/game/clark")))

        assertThat(validate())
            .containsExactly("albums/volume-beta.json: /id: the album ID volume-alpha does not match the file name")
    }

    @Test
    fun `reports references to unknown composers and tags`() {
        write(
            "albums/volume-alpha.json",
            album(
                "volume-alpha",
                """{"id": "minecraft:music/game/clark", "title": "Clark", "gameVersion": "1.0",
                   "composers": ["lena-raine"], "tags": ["tense"]}""",
            ),
        )

        assertThat(validate())
            .containsExactly(
                "albums/volume-alpha.json: /tracks/0/composers/0: unknown composer lena-raine",
                "albums/volume-alpha.json: /tracks/0/tags/0: unknown tag tense",
            )
    }

    @Test
    fun `reports a track listed in two albums`() {
        write("albums/volume-alpha.json", album("volume-alpha", track("minecraft:music/game/clark")))
        write("albums/volume-beta.json", album("volume-beta", track("minecraft:music/game/clark")))

        assertThat(validate())
            .containsExactly(
                "albums/volume-beta.json: /tracks/0/id: the track minecraft:music/game/clark is already in " +
                    "albums/volume-alpha.json"
            )
    }

    private fun validate(): List<String> = DatasetValidator(dataset).validate()

    private fun write(name: String, content: String) {
        val file = dataset.resolve(name)
        file.parent.createDirectories()
        file.writeText(content)
    }

    private fun album(id: String, track: String) =
        """{"schemaVersion": 1, "id": "$id", "title": "An album", "year": 2011, "composers": ["c418"],
           "sources": ["https://example.org/album"], "tracks": [$track]}"""

    private fun track(id: String) = """{"id": "$id", "title": "A track", "gameVersion": "1.0", "tags": ["calm"]}"""
}
