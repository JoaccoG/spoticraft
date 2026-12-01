package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.Player;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.function.BooleanSupplier;

/**
 * Pauses the track while the game's pause menu is open, when the settings ask for it, and plays it again once the
 * menu closes. A track the player paused themself stays paused.
 */
@Singleton
final class GamePause {
    private final BooleanSupplier pause;
    private final Runnable resume;
    private final BooleanSupplier wanted;
    /** Whether the track waits because the game paused it. */
    private boolean holding;

    @Inject
    GamePause(Player player, Preferences preferences) {
        this(
                player::pause,
                player::resume,
                () -> preferences.current().playback().pauseWithGame());
    }

    /**
     * @param pause pauses the track, and tells whether there was one playing to pause
     * @param wanted whether the settings ask to pause with the game
     */
    GamePause(BooleanSupplier pause, Runnable resume, BooleanSupplier wanted) {
        this.pause = pause;
        this.resume = resume;
        this.wanted = wanted;
    }

    /** Follows the pause menu. Call it on every client tick. */
    void tick(boolean pauseMenuOpen) {
        boolean waiting = pauseMenuOpen && wanted.getAsBoolean();
        if (waiting && !holding) {
            holding = pause.getAsBoolean();
        } else if (!waiting && holding) {
            holding = false;
            resume.run();
        }
    }
}
