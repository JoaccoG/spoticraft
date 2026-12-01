package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.Player;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.function.BooleanSupplier;

/**
 * Stops the track when the player leaves a world, unless the settings keep it playing in the title screen. Moving to
 * another dimension keeps the player in the world, so the track goes on.
 */
@Singleton
final class WorldExit {
    private final Runnable stop;
    private final BooleanSupplier keep;
    private boolean inWorld;

    @Inject
    WorldExit(Player player, Preferences preferences) {
        this(player::stop, () -> preferences.current().playback().keepAfterWorld());
    }

    /**
     * @param keep whether the settings keep the track playing after a world
     */
    WorldExit(Runnable stop, BooleanSupplier keep) {
        this.stop = stop;
        this.keep = keep;
    }

    /** Follows whether the player is in a world. Call it on every client tick. */
    void tick(boolean inWorld) {
        if (this.inWorld && !inWorld && !keep.getAsBoolean()) {
            stop.run();
        }
        this.inWorld = inWorld;
    }
}
