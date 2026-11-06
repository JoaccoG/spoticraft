package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlayModeStore;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import jakarta.inject.Inject;

/** Keeps shuffle and repeat in the settings file, where the player can also set them by hand. */
final class SettingsPlayModes implements PlayModeStore {
    private final SettingsFile settings;

    @Inject
    SettingsPlayModes(SettingsFile settings) {
        this.settings = settings;
    }

    @Override
    public PlayModes load() {
        return settings.load().playModes();
    }

    @Override
    public void save(PlayModes modes) {
        settings.update(current -> current.withPlayModes(modes));
    }
}
