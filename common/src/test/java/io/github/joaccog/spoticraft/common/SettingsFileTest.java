package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.Repeat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsFileTest {
    @TempDir
    Path game;

    @Test
    void writesTheDefaultsTheFirstTime() throws IOException {
        SettingsFile settings = new SettingsFile(platform());

        assertThat(settings.load()).isEqualTo(Settings.defaults());
        assertThat(Files.readString(game.resolve("config/spoticraft.json"))).isEqualTo("""
                        {
                          "schemaVersion": 1,
                          "library": "global",
                          "shuffle": false,
                          "repeat": "off",
                          "pauseWithGame": true,
                          "keepPlayingAfterWorld": true,
                          "trackSubtitles": true,
                          "resumeOnStart": true
                        }
                        """);
    }

    @Test
    void readsWhatThePlayerSet() throws IOException {
        write("{\"schemaVersion\": 1, \"library\": \"instance\", \"shuffle\": true, \"repeat\": \"one\"}");

        assertThat(new SettingsFile(platform()).load())
                .isEqualTo(new Settings(
                        Settings.Library.INSTANCE, new PlayModes(true, Repeat.ONE), Settings.Playback.DEFAULT));
    }

    @Test
    void usesTheDefaultsForWhatIsMissing() throws IOException {
        write("{\"schemaVersion\": 1}");

        assertThat(new SettingsFile(platform()).load()).isEqualTo(Settings.defaults());
    }

    @Test
    void keepsAFileItCannotReadAndUsesTheDefaults() throws IOException {
        String typo = "{\"schemaVersion\": 1, \"library\": \"instnce\"}";
        write(typo);

        assertThat(new SettingsFile(platform()).load()).isEqualTo(Settings.defaults());
        assertThat(Files.readString(game.resolve("config/spoticraft.json"))).isEqualTo(typo);
    }

    @Test
    void savesAChangeOverWhatThePlayerSet() throws IOException {
        write("{\"schemaVersion\": 1, \"library\": \"instance\"}");
        SettingsFile settings = new SettingsFile(platform());

        settings.update(current -> current.withPlayModes(new PlayModes(true, Repeat.ALL)));

        assertThat(settings.load())
                .isEqualTo(new Settings(
                        Settings.Library.INSTANCE, new PlayModes(true, Repeat.ALL), Settings.Playback.DEFAULT));
    }

    @Test
    void savesNoChangeOverAFileItCannotRead() throws IOException {
        String typo = "{\"schemaVersion\": 1, \"repeat\": \"forever\"}";
        write(typo);

        SettingsFile settings = new SettingsFile(platform());

        settings.update(current -> current.withPlayModes(new PlayModes(true, Repeat.ALL)));

        assertThat(Files.readString(game.resolve("config/spoticraft.json"))).isEqualTo(typo);
        assertThat(settings.load().playModes()).isEqualTo(new PlayModes(true, Repeat.ALL));
    }

    @Test
    void readsThePlaybackSettings() throws IOException {
        write(
                "{\"schemaVersion\": 1, \"pauseWithGame\": false, \"keepPlayingAfterWorld\": false, \"trackSubtitles\": false, \"resumeOnStart\": false}");

        assertThat(new SettingsFile(platform()).load().playback())
                .isEqualTo(new Settings.Playback(false, false, false, false));
    }

    @Test
    void readsTheFileOnlyTheFirstTime() throws IOException {
        write("{\"schemaVersion\": 1, \"library\": \"instance\"}");
        SettingsFile settings = new SettingsFile(platform());
        settings.load();

        write("{\"schemaVersion\": 1, \"library\": \"global\"}");

        assertThat(settings.load().library()).isEqualTo(Settings.Library.INSTANCE);
    }

    @Test
    void savesAChangeForTheNextStart() throws IOException {
        new SettingsFile(platform()).update(current -> current.withPlayModes(new PlayModes(true, Repeat.ONE)));

        assertThat(new SettingsFile(platform()).load().playModes()).isEqualTo(new PlayModes(true, Repeat.ONE));
    }

    private void write(String json) throws IOException {
        Path file = game.resolve("config/spoticraft.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }

    private Platform platform() {
        return new Platform() {
            @Override
            public String name() {
                return "Test";
            }

            @Override
            public Path gameDirectory() {
                return game;
            }

            @Override
            public Path configDirectory() {
                return game.resolve("config");
            }

            @Override
            public boolean development() {
                return false;
            }
        };
    }
}
