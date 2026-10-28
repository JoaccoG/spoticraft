package io.github.joaccog.spoticraft.gradle.dataset

import com.networknt.schema.SchemaLocation
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SchemaRegistryConfig
import com.networknt.schema.SpecificationVersion
import com.networknt.schema.path.PathType
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
 * Checks the curated dataset (ADR-0007, ADR-0011). Every file must match its JSON Schema. On top of that, the
 * validator checks what a schema cannot express: unique IDs, album files named after their album, and references
 * to composers and tags that exist.
 */
internal class DatasetValidator(private val dataset: Path) {
    private val schemas = dataset.resolve("schemas").toAbsolutePath().normalize()
    private val mapper = JsonMapper.builder().build()

    // Schemas, and the files their $ref points to, are read from the dataset itself and never from the network.
    // Locations are JSON Pointers (/tracks/0/id), like the ones the reference checks report.
    private val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12) { builder ->
        builder.schemas { iri -> localSchema(iri) }
        builder.schemaRegistryConfig(SchemaRegistryConfig.builder().pathType(PathType.JSON_POINTER).build())
    }

    /** Returns every problem found, each one prefixed with its file. An empty list means the dataset is valid. */
    fun validate(): List<String> {
        val problems = mutableListOf<String>()
        val composers = registryIds("composers.json", "composers.schema.json", "composers", problems)
        val tags = registryIds("tags.json", "tags.schema.json", "tags", problems)
        val trackFiles = mutableMapOf<String, String>()
        for (album in albumFiles()) {
            checkAlbum(album, composers, tags, trackFiles, problems)
        }
        return problems
    }

    private fun registryIds(
        fileName: String,
        schemaName: String,
        listName: String,
        problems: MutableList<String>,
    ): Set<String> {
        val file = dataset.resolve(fileName)
        if (!file.exists()) {
            problems += "$fileName: the file is missing"
            return emptySet()
        }
        val registry = read(file, schemaName, problems) ?: return emptySet()
        val ids = mutableSetOf<String>()
        registry.path(listName).forEachIndexed { index, entry ->
            val id = entry.path("id").asString()
            if (!ids.add(id)) {
                problems += "$fileName: /$listName/$index/id: the ID $id appears more than once"
            }
        }
        return ids
    }

    private fun albumFiles(): List<Path> {
        val albums = dataset.resolve("albums")
        if (!albums.isDirectory()) {
            return emptyList()
        }
        return albums.listDirectoryEntries().filter { it.extension == "json" }.sorted()
    }

    private fun checkAlbum(
        file: Path,
        composers: Set<String>,
        tags: Set<String>,
        trackFiles: MutableMap<String, String>,
        problems: MutableList<String>,
    ) {
        val name = relative(file)
        val album = read(file, "album.schema.json", problems) ?: return
        val id = album.path("id").asString()
        if (id != file.nameWithoutExtension) {
            problems += "$name: /id: the album ID $id does not match the file name"
        }
        checkReferences(name, album.path("composers"), "/composers", composers, "composer", problems)
        album.path("tracks").forEachIndexed { index, track ->
            val at = "/tracks/$index"
            val trackId = track.path("id").asString()
            val firstFile = trackFiles.putIfAbsent(trackId, name)
            if (firstFile != null) {
                problems += "$name: $at/id: the track $trackId is already in $firstFile"
            }
            checkReferences(name, track.path("composers"), "$at/composers", composers, "composer", problems)
            checkReferences(name, track.path("tags"), "$at/tags", tags, "tag", problems)
        }
    }

    private fun checkReferences(
        name: String,
        ids: JsonNode,
        at: String,
        known: Set<String>,
        kind: String,
        problems: MutableList<String>,
    ) {
        ids.forEachIndexed { index, id ->
            if (id.asString() !in known) {
                problems += "$name: $at/$index: unknown $kind ${id.asString()}"
            }
        }
    }

    /** Parses the file and checks it against its schema. Returns null when either step fails. */
    private fun read(file: Path, schemaName: String, problems: MutableList<String>): JsonNode? {
        val name = relative(file)
        val node = try {
            mapper.readTree(file.readText())
        } catch (e: JacksonException) {
            problems += "$name: not valid JSON: ${e.originalMessage}"
            return null
        }
        val schemaFile = schemas.resolve(schemaName)
        val errors = registry.getSchema(SchemaLocation.of(schemaFile.toUri().toString())).validate(node)
        errors.forEach { problems += "$name: ${it.instanceLocation}: ${it.message}" }
        return node.takeIf { errors.isEmpty() }
    }

    private fun localSchema(iri: String): String? {
        val uri = URI(iri)
        if (uri.scheme != "file") {
            return null
        }
        val file = Path.of(uri).normalize()
        return if (file.startsWith(schemas) && file.exists()) file.readText() else null
    }

    private fun relative(file: Path): String = dataset.relativize(file).toString().replace('\\', '/')
}
