package io.github.joaccog.spoticraft.infra.playback;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.core.playback.PlayOrder;
import io.github.joaccog.spoticraft.core.playback.Session;
import io.github.joaccog.spoticraft.core.playback.SessionStore;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Where the listener left off, in {@code session.json} in the library (ADR-0007): the track, its position in
 * milliseconds, the list with the order it plays in and the queued tracks. With nothing to keep the file goes away.
 */
public final class SessionFile implements SessionStore {
    static final String NAME = "session.json";
    private static final String TRACK = "track";
    private static final String POSITION = "positionMs";
    private static final String LIST = "list";
    private static final String ORDER = "order";
    private static final String INDEX = "index";
    private static final String QUEUED = "queued";
    private static final String FROM_QUEUE = "fromQueue";

    private final DataDirectory directory;

    @Inject
    public SessionFile(DataDirectory directory) {
        this.directory = directory;
    }

    @Override
    public Optional<Session> load() throws IOException {
        return file().load();
    }

    @Override
    public void save(Optional<Session> session) throws IOException {
        if (session.isPresent()) {
            file().save(session.get());
        } else {
            Files.deleteIfExists(path());
        }
    }

    private Path path() {
        return directory.path().resolve(NAME);
    }

    private VersionedJsonFile<Session> file() {
        return new VersionedJsonFile<>(path(), new Codec(), List.of());
    }

    private static final class Codec implements VersionedJsonFile.Codec<Session> {
        @Override
        public Session read(JsonObject json) {
            PlayOrder order = null;
            if (json.has(LIST)) {
                order = new PlayOrder(
                        strings(json, LIST),
                        strings(json, ORDER).stream().map(Integer::valueOf).toList(),
                        json.get(INDEX).getAsInt());
            }
            return new Session(
                    json.get(TRACK).getAsString(),
                    Duration.ofMillis(json.get(POSITION).getAsLong()),
                    order,
                    strings(json, QUEUED),
                    json.has(FROM_QUEUE) && json.get(FROM_QUEUE).getAsBoolean());
        }

        @Override
        public JsonObject write(Session session) {
            JsonObject json = new JsonObject();
            json.addProperty(TRACK, session.trackId());
            json.addProperty(POSITION, session.position().toMillis());
            PlayOrder order = session.order();
            if (order != null) {
                JsonArray list = new JsonArray();
                order.tracks().forEach(list::add);
                json.add(LIST, list);
                JsonArray places = new JsonArray();
                order.order().forEach(places::add);
                json.add(ORDER, places);
                json.addProperty(INDEX, order.index());
            }
            JsonArray queued = new JsonArray();
            session.queued().forEach(queued::add);
            json.add(QUEUED, queued);
            json.addProperty(FROM_QUEUE, session.fromQueue());
            return json;
        }

        /** The texts of a list, as texts, so the places of the order read back as numbers. */
        private static List<String> strings(JsonObject json, String name) {
            @Nullable JsonElement value = json.get(name);
            if (value == null) {
                return List.of();
            }
            if (!value.isJsonArray()) {
                throw new IllegalArgumentException(name + " must be a list, found " + value);
            }
            List<String> strings = new ArrayList<>();
            value.getAsJsonArray().forEach(element -> strings.add(element.getAsString()));
            return strings;
        }
    }
}
