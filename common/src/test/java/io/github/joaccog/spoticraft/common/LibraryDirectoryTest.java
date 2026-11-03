package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LibraryDirectoryTest {
    @TempDir
    Path game;

    @TempDir
    Path shared;

    @Test
    void keepsTheLibraryInTheSharedFolderByDefault() {
        assertThat(directory(false).path()).isEqualTo(shared);
    }

    @Test
    void keepsTheLibraryInTheInstanceWhenTheSettingsSaySo() throws IOException {
        Files.createDirectories(game.resolve("config"));
        Files.writeString(game.resolve("config/spoticraft.json"), "{\"schemaVersion\": 1, \"library\": \"instance\"}");

        assertThat(directory(false).path()).isEqualTo(game.resolve("spoticraft"));
    }

    @Test
    void keepsTheLibraryOfADevelopmentRunInItsOwnFolder() {
        assertThat(directory(true).path()).isEqualTo(game.resolve("spoticraft"));
        assertThat(game.resolve("config/spoticraft.json"))
                .as("written like a player's")
                .exists();
    }

    @Test
    void choosesTheFolderOnce() throws IOException {
        LibraryDirectory directory = directory(false);
        Path first = directory.path();
        Files.writeString(game.resolve("config/spoticraft.json"), "{\"schemaVersion\": 1, \"library\": \"instance\"}");

        assertThat(directory.path()).isEqualTo(first);
    }

    private LibraryDirectory directory(boolean development) {
        Platform platform = new Platform() {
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
                return development;
            }
        };
        return new LibraryDirectory(platform, new SettingsFile(platform), () -> shared);
    }
}
