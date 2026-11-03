package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import io.github.joaccog.spoticraft.infra.storage.OsDataDirectory;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.nio.file.Path;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Where the player's library lives (ADR-0007). By default it is the operating system's data folder, which every
 * launcher instance shares. The settings can keep it in this instance's {@code spoticraft} folder instead. A
 * development run always keeps it there, so testing never touches the player's real library.
 */
@Singleton
final class LibraryDirectory implements DataDirectory {
    private final Platform platform;
    private final SettingsFile settings;
    private final Supplier<Path> shared;
    private @Nullable Path path;

    @Inject
    LibraryDirectory(Platform platform, SettingsFile settings) {
        this(platform, settings, OsDataDirectory::current);
    }

    /**
     * @param shared the folder every instance shares
     */
    LibraryDirectory(Platform platform, SettingsFile settings, Supplier<Path> shared) {
        this.platform = platform;
        this.settings = settings;
        this.shared = shared;
    }

    /** The folder, chosen the first time it is asked for. Changing the settings takes effect on the next start. */
    @Override
    public synchronized Path path() {
        Path chosen = path;
        if (chosen == null) {
            chosen = choose();
            path = chosen;
        }
        return chosen;
    }

    private Path choose() {
        // The settings are read even in development, so the run writes the same settings file a player gets.
        Settings.Library library = settings.load().library();
        Path instance = platform.gameDirectory().resolve(Spoticraft.MOD_ID);
        if (platform.development()) {
            return instance;
        }
        return switch (library) {
            case GLOBAL -> shared.get();
            case INSTANCE -> instance;
        };
    }
}
