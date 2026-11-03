package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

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
        assertThat(Files.readString(game.resolve("config/spoticraft.json")))
                .isEqualTo("{\n  \"schemaVersion\": 1,\n  \"library\": \"global\"\n}\n");
    }

    @Test
    void readsWhatThePlayerSet() throws IOException {
        write("{\"schemaVersion\": 1, \"library\": \"instance\"}");

        assertThat(new SettingsFile(platform()).load()).isEqualTo(new Settings(Settings.Library.INSTANCE));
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
