package io.github.joaccog.spoticraft.common;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.Repeat;
import io.github.joaccog.spoticraft.infra.storage.VersionedJsonFile;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;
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
    private static final String SHUFFLE = "shuffle";
    private static final String REPEAT = "repeat";
    private static final String PAUSE_WITH_GAME = "pauseWithGame";
    private static final String KEEP_AFTER_WORLD = "keepPlayingAfterWorld";
    private static final String SUBTITLES = "trackSubtitles";
    private static final String RESUME = "resumeOnStart";

    private final VersionedJsonFile<Settings> file;
    private @Nullable Settings current;

    @Inject
    SettingsFile(Platform platform) {
        this.file = new VersionedJsonFile<>(
                platform.configDirectory().resolve(Spoticraft.MOD_ID + ".json"), new Codec(), List.of());
    }

    Path path() {
        return file.path();
    }

    /**
     * The settings, read from the file the first time and kept from then on. A file that does not exist yet is written
     * with the defaults. A file that cannot be read stays as it is, and the defaults apply until the player fixes it.
     */
    synchronized Settings load() {
        Settings settings = current;
        if (settings == null) {
            settings = read();
            current = settings;
        }
        return settings;
    }

    private Settings read() {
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

    /**
     * Changes the settings and saves them. A file that cannot be read stays as it is, so the player's own edits are
     * never lost, and the change lasts only until the game closes.
     */
    synchronized void update(UnaryOperator<Settings> change) {
        Settings changed = change.apply(load());
        current = changed;
        try {
            // Reading the file first leaves a file the player broke as it is.
            file.load();
            file.save(changed);
        } catch (IOException e) {
            LOGGER.warn("Could not save the settings, so the change lasts until the game closes: {}", e.getMessage());
        }
    }

    private static final class Codec implements VersionedJsonFile.Codec<Settings> {
        @Override
        public Settings read(JsonObject json) {
            Settings defaults = Settings.defaults();
            Settings.Library library = choice(json, LIBRARY, Settings.Library.class, defaults.library());
            boolean shuffle = flag(json, SHUFFLE, defaults.playModes().shuffle());
            Repeat repeat =
                    choice(json, REPEAT, Repeat.class, defaults.playModes().repeat());
            Settings.Playback playback = new Settings.Playback(
                    flag(json, PAUSE_WITH_GAME, defaults.playback().pauseWithGame()),
                    flag(json, KEEP_AFTER_WORLD, defaults.playback().keepAfterWorld()),
                    flag(json, SUBTITLES, defaults.playback().subtitles()),
                    flag(json, RESUME, defaults.playback().resume()));
            return new Settings(library, new PlayModes(shuffle, repeat), playback);
        }

        private static <E extends Enum<E>> E choice(JsonObject json, String name, Class<E> type, E fallback) {
            JsonElement value = json.get(name);
            if (value == null) {
                return fallback;
            }
            String chosen = value.isJsonPrimitive() ? value.getAsString() : "";
            for (E option : type.getEnumConstants()) {
                if (option.name().toLowerCase(Locale.ROOT).equals(chosen)) {
                    return option;
                }
            }
            throw new IllegalArgumentException(name + " must be one of " + options(type) + ", found " + value);
        }

        private static boolean flag(JsonObject json, String name, boolean fallback) {
            JsonElement value = json.get(name);
            if (value == null) {
                return fallback;
            }
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
                return value.getAsBoolean();
            }
            throw new IllegalArgumentException(name + " must be true or false, found " + value);
        }

        private static String options(Class<? extends Enum<?>> type) {
            StringBuilder names = new StringBuilder();
            for (Enum<?> option : type.getEnumConstants()) {
                names.append(names.isEmpty() ? "" : ", ")
                        .append('"')
                        .append(option.name().toLowerCase(Locale.ROOT))
                        .append('"');
            }
            return names.toString();
        }

        @Override
        public JsonObject write(Settings settings) {
            JsonObject json = new JsonObject();
            json.addProperty(LIBRARY, settings.library().name().toLowerCase(Locale.ROOT));
            json.addProperty(SHUFFLE, settings.playModes().shuffle());
            json.addProperty(REPEAT, settings.playModes().repeat().name().toLowerCase(Locale.ROOT));
            json.addProperty(PAUSE_WITH_GAME, settings.playback().pauseWithGame());
            json.addProperty(KEEP_AFTER_WORLD, settings.playback().keepAfterWorld());
            json.addProperty(SUBTITLES, settings.playback().subtitles());
            json.addProperty(RESUME, settings.playback().resume());
            return json;
        }
    }
}
