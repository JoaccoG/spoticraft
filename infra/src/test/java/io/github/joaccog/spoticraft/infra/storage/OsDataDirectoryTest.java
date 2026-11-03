package io.github.joaccog.spoticraft.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OsDataDirectoryTest {
    private static final Path HOME = Path.of("/home/steve").toAbsolutePath();
    private static final String ROAMING = HOME.resolve("roaming").toString();
    private static final String DATA = HOME.resolve("data").toString();

    @Test
    void usesTheRoamingAppDataOnWindows() {
        assertThat(OsDataDirectory.of("Windows 11", Map.of("APPDATA", ROAMING), HOME))
                .isEqualTo(Path.of(ROAMING, "Spoticraft"));
        assertThat(OsDataDirectory.of("Windows 11", Map.of(), HOME))
                .isEqualTo(HOME.resolve("AppData/Roaming/Spoticraft"));
    }

    @Test
    void usesApplicationSupportOnMac() {
        assertThat(OsDataDirectory.of("Mac OS X", Map.of("XDG_DATA_HOME", DATA), HOME))
                .isEqualTo(HOME.resolve("Library/Application Support/Spoticraft"));
    }

    @Test
    void followsTheXdgRulesOnLinux() {
        assertThat(OsDataDirectory.of("Linux", Map.of("XDG_DATA_HOME", DATA), HOME))
                .isEqualTo(Path.of(DATA, "spoticraft"));
        assertThat(OsDataDirectory.of("Linux", Map.of(), HOME)).isEqualTo(HOME.resolve(".local/share/spoticraft"));
        assertThat(OsDataDirectory.of("Linux", Map.of("XDG_DATA_HOME", "relative/data"), HOME))
                .as("a relative path does not count")
                .isEqualTo(HOME.resolve(".local/share/spoticraft"));
        assertThat(OsDataDirectory.of("FreeBSD", Map.of("XDG_DATA_HOME", ""), HOME))
                .isEqualTo(HOME.resolve(".local/share/spoticraft"));
    }
}
