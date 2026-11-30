package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

/** What the settings page reads and changes: the settings of this instance and where the library lives. */
@Singleton
public final class Preferences {
    private final SettingsFile settings;
    private final DataDirectory library;

    @Inject
    Preferences(SettingsFile settings, DataDirectory library) {
        this.settings = settings;
        this.library = library;
    }

    /** The settings as they are now. */
    public Settings current() {
        return settings.load();
    }

    /** Changes the settings and saves them for the next start. */
    public void update(UnaryOperator<Settings> change) {
        settings.update(change);
    }

    /** The folder the library lives in this session, which holds the player's data and their imported music. */
    public Path libraryFolder() {
        return library.path();
    }
}
