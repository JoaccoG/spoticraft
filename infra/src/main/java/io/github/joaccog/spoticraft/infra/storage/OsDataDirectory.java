package io.github.joaccog.spoticraft.infra.storage;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The folder where each operating system expects an application's data, which holds the library every launcher
 * instance shares (ADR-0007):
 *
 * <ul>
 *   <li>Windows: {@code %APPDATA%\Spoticraft};
 *   <li>macOS: {@code ~/Library/Application Support/Spoticraft};
 *   <li>Linux and others: {@code $XDG_DATA_HOME/spoticraft}, which defaults to {@code ~/.local/share/spoticraft}.
 * </ul>
 */
public final class OsDataDirectory {
    private OsDataDirectory() {}

    /** The folder for this machine. */
    public static Path current() {
        return of(System.getProperty("os.name", ""), System.getenv(), Path.of(System.getProperty("user.home")));
    }

    /**
     * The folder for a given system, user and environment.
     *
     * @param osName the {@code os.name} system property
     * @param environment the environment variables
     * @param home the user's home folder
     */
    public static Path of(String osName, Map<String, String> environment, Path home) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            Path appData = absolute(environment.get("APPDATA"));
            return appData != null ? appData.resolve("Spoticraft") : home.resolve("AppData/Roaming/Spoticraft");
        }
        if (os.startsWith("mac")) {
            return home.resolve("Library/Application Support/Spoticraft");
        }
        Path dataHome = absolute(environment.get("XDG_DATA_HOME"));
        return dataHome != null ? dataHome.resolve("spoticraft") : home.resolve(".local/share/spoticraft");
    }

    /** The folder a variable names. Like the XDG rules, it ignores a variable that is empty or a relative path. */
    private static @Nullable Path absolute(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Path path = Path.of(value);
        return path.isAbsolute() ? path : null;
    }
}
