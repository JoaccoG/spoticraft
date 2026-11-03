package io.github.joaccog.spoticraft.common;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The settings file of this instance, {@code config/spoticraft.json}. It is written with the defaults the first time
 * the game starts, so the player can find and edit it.
 */
@Singleton
final class SettingsFile {
    private static final Logger LOGGER = LoggerFactory.getLogger(SettingsFile.class);
    private static final String LIBRARY = "library";

    private final VersionedJsonFile<Settings> file;

    @Inject
    SettingsFile(Platform platform) {
        this.file = new VersionedJsonFile<>(
                platform.configDirectory().resolve(Spoticraft.MOD_ID + ".json"), new Codec(), List.of());
    }

    Path path() {
        return file.path();
    }

    /**
     * Reads the settings. A file that does not exist yet is written with the defaults. A file that cannot be read
     * stays as it is, and the defaults apply until the player fixes it.
     */
    Settings load() {
        try {
            Optional<Settings> saved = file.load();
            if (saved.isPresent()) {
                return saved.get();
            }
            file.save(Settings.defaults());
        } catch (IOException e) {
            LOGGER.warn("Could not read the settings, so the defaults apply: {}", e.getMessage());
        }
        return Settings.defaults();
    }

    private static final class Codec implements VersionedJsonFile.Codec<Settings> {
        @Override
        public Settings read(JsonObject json) {
            JsonElement library = json.get(LIBRARY);
            if (library == null) {
                return Settings.defaults();
            }
            return switch (library.isJsonPrimitive() ? library.getAsString() : "") {
                case "global" -> new Settings(Settings.Library.GLOBAL);
                case "instance" -> new Settings(Settings.Library.INSTANCE);
                default ->
                    throw new IllegalArgumentException(
                            LIBRARY + " must be \"global\" or \"instance\", found " + library);
            };
        }

        @Override
        public JsonObject write(Settings settings) {
            JsonObject json = new JsonObject();
            json.addProperty(LIBRARY, settings.library().name().toLowerCase(Locale.ROOT));
            return json;
        }
    }
}
