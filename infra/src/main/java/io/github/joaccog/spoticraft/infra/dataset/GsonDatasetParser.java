package io.github.joaccog.spoticraft.infra.dataset;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.DatasetAlbum;
import io.github.joaccog.spoticraft.core.catalog.DatasetParser;
import io.github.joaccog.spoticraft.core.catalog.DatasetTrack;
import io.github.joaccog.spoticraft.core.catalog.InvalidDatasetException;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import jakarta.inject.Inject;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the dataset files with the Gson that Minecraft ships. The build validates the dataset against its JSON
 * Schemas, so this parser checks only what the catalog needs: the schema version, the fields it reads and their
 * types. Errors name the field with a JSON Pointer, such as {@code /tracks/0/title}.
 */
public final class GsonDatasetParser implements DatasetParser {
    private static final int SCHEMA_VERSION = 1;

    @Inject
    public GsonDatasetParser() {}

    @Override
    public List<Composer> composers(Reader file) throws InvalidDatasetException {
        List<Composer> composers = new ArrayList<>();
        for (Node composer : read(file).objects("composers")) {
            composers.add(new Composer(composer.string("id"), composer.string("name")));
        }
        return composers;
    }

    @Override
    public List<Tag> tags(Reader file) throws InvalidDatasetException {
        List<Tag> tags = new ArrayList<>();
        for (Node tag : read(file).objects("tags")) {
            tags.add(new Tag(tag.string("id"), kind(tag), tag.string("name"), tag.string("description")));
        }
        return tags;
    }

    private static TagKind kind(Node tag) throws InvalidDatasetException {
        String kind = tag.string("kind");
        return switch (kind) {
            case "mood" -> TagKind.MOOD;
            case "collection" -> TagKind.COLLECTION;
            default -> throw tag.invalid("kind", "expected mood or collection, found " + kind);
        };
    }

    @Override
    public DatasetAlbum album(Reader file) throws InvalidDatasetException {
        Node album = read(file);
        List<DatasetTrack> tracks = new ArrayList<>();
        for (Node track : album.objects("tracks")) {
            tracks.add(new DatasetTrack(
                    track.string("id"),
                    track.string("title"),
                    track.string("gameVersion"),
                    track.optionalStrings("composers"),
                    track.optionalStrings("tags")));
        }
        return new DatasetAlbum(
                album.string("id"), album.string("title"), album.integer("year"), album.strings("composers"), tracks);
    }

    private static Node read(Reader file) throws InvalidDatasetException {
        JsonElement root;
        try {
            root = JsonParser.parseReader(file);
        } catch (JsonParseException e) {
            // Gson wraps the reader's own error, whose message already says where the JSON breaks.
            Throwable reason = e.getCause() == null ? e : e.getCause();
            throw new InvalidDatasetException("Not valid JSON: " + reason.getMessage(), e);
        }
        if (!root.isJsonObject()) {
            throw new InvalidDatasetException("/: expected an object");
        }
        Node node = new Node(root.getAsJsonObject(), "");
        int version = node.integer("schemaVersion");
        if (version != SCHEMA_VERSION) {
            throw new InvalidDatasetException("/schemaVersion: expected " + SCHEMA_VERSION + ", found " + version);
        }
        return node;
    }

    /** A JSON object and its location in the file, so every error says where it happened. */
    private record Node(JsonObject json, String pointer) {
        String string(String field) throws InvalidDatasetException {
            JsonPrimitive value = primitive(field);
            if (!value.isString()) {
                throw invalid(field, "expected a string");
            }
            return value.getAsString();
        }

        int integer(String field) throws InvalidDatasetException {
            JsonPrimitive value = primitive(field);
            if (!value.isNumber()) {
                throw invalid(field, "expected an integer");
            }
            try {
                return new BigDecimal(value.getAsString()).intValueExact();
            } catch (ArithmeticException | NumberFormatException e) {
                throw invalid(field, "expected an integer");
            }
        }

        List<String> strings(String field) throws InvalidDatasetException {
            JsonArray array = array(field);
            List<String> strings = new ArrayList<>();
            for (int i = 0; i < array.size(); i++) {
                JsonElement item = array.get(i);
                if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                    throw invalid(field + "/" + i, "expected a string");
                }
                strings.add(item.getAsString());
            }
            return strings;
        }

        List<String> optionalStrings(String field) throws InvalidDatasetException {
            return json.has(field) ? strings(field) : List.of();
        }

        List<Node> objects(String field) throws InvalidDatasetException {
            JsonArray array = array(field);
            List<Node> objects = new ArrayList<>();
            for (int i = 0; i < array.size(); i++) {
                JsonElement item = array.get(i);
                if (!item.isJsonObject()) {
                    throw invalid(field + "/" + i, "expected an object");
                }
                objects.add(new Node(item.getAsJsonObject(), pointer + "/" + field + "/" + i));
            }
            return objects;
        }

        private JsonArray array(String field) throws InvalidDatasetException {
            JsonElement value = required(field);
            if (!value.isJsonArray()) {
                throw invalid(field, "expected an array");
            }
            return value.getAsJsonArray();
        }

        private JsonPrimitive primitive(String field) throws InvalidDatasetException {
            JsonElement value = required(field);
            if (!value.isJsonPrimitive()) {
                throw invalid(field, "expected a value");
            }
            return value.getAsJsonPrimitive();
        }

        private JsonElement required(String field) throws InvalidDatasetException {
            JsonElement value = json.get(field);
            if (value == null || value.isJsonNull()) {
                throw invalid(field, "is missing");
            }
            return value;
        }

        private InvalidDatasetException invalid(String field, String problem) {
            return new InvalidDatasetException(pointer + "/" + field + ": " + problem);
        }
    }
}
