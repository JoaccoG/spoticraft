package io.github.joaccog.spoticraft.infra.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * A JSON file a player can read, edit and back up, such as the settings or a playlist (ADR-0007). It records the
 * version of its shape in {@code schemaVersion}. A file written by an older Spoticraft is migrated forward when it is
 * loaded: the original is kept beside it as a backup, and the migrated file replaces it.
 *
 * @param <T> what the file holds
 */
public final class VersionedJsonFile<T> {
    private static final String VERSION = "schemaVersion";
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;
    private final Codec<T> codec;
    private final List<UnaryOperator<JsonObject>> migrations;

    /**
     * @param migrations the steps from each version to the next: the first turns version 1 into version 2, and so on.
     *     The current version is one more than their number.
     */
    public VersionedJsonFile(Path file, Codec<T> codec, List<UnaryOperator<JsonObject>> migrations) {
        this.file = file;
        this.codec = codec;
        this.migrations = List.copyOf(migrations);
    }

    /** The version this Spoticraft writes. */
    public int version() {
        return migrations.size() + 1;
    }

    public Path path() {
        return file;
    }

    /**
     * Reads the file, migrating it first when an older Spoticraft wrote it.
     *
     * @return empty when the file does not exist
     * @throws IOException when the file cannot be read, is not valid, or a newer Spoticraft wrote it
     */
    public Optional<T> load() throws IOException {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        JsonObject json = parse();
        int found = versionOf(json);
        if (found > version()) {
            throw invalid("a newer Spoticraft wrote it with schema version " + found + ", and this one reads up to "
                    + version());
        }
        if (found < version()) {
            json = migrate(json, found);
        }
        try {
            return Optional.of(codec.read(json));
        } catch (RuntimeException e) {
            throw invalid(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    /** Writes the value, replacing the file in one step so a crash never leaves it half written. */
    public void save(T value) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty(VERSION, version());
        for (Map.Entry<String, JsonElement> entry : codec.write(value).entrySet()) {
            json.add(entry.getKey(), entry.getValue());
        }
        write(json);
    }

    private JsonObject migrate(JsonObject json, int from) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".v" + from + ".bak");
        Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        JsonObject migrated = json;
        for (int version = from; version < version(); version++) {
            migrated = migrations.get(version - 1).apply(migrated.deepCopy());
            migrated.addProperty(VERSION, version + 1);
        }
        write(migrated);
        return migrated;
    }

    private JsonObject parse() throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) {
                throw invalid("expected a JSON object");
            }
            return root.getAsJsonObject();
        } catch (JsonParseException e) {
            Throwable reason = e.getCause() == null ? e : e.getCause();
            throw invalid("not valid JSON: " + reason.getMessage());
        }
    }

    private int versionOf(JsonObject json) throws IOException {
        JsonElement value = json.get(VERSION);
        if (!(value instanceof JsonPrimitive primitive) || !primitive.isNumber()) {
            throw invalid(VERSION + " is missing");
        }
        int found = primitive.getAsInt();
        if (found < 1 || found != primitive.getAsDouble()) {
            throw invalid(VERSION + " must be a whole number from 1, found " + primitive);
        }
        return found;
    }

    private void write(JsonObject json) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            GSON.toJson(json, writer);
            writer.write('\n');
        }
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private IOException invalid(String problem) {
        return new IOException(file.getFileName() + ": " + problem);
    }

    /** Turns the fields of the file into a value and back. The file's {@code schemaVersion} is not part of it. */
    public interface Codec<T> {
        /** Reads a value. Throws an unchecked exception that names the problem when the fields are wrong. */
        T read(JsonObject json);

        JsonObject write(T value);
    }
}
