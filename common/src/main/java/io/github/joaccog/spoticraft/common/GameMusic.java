package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.Player;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Keeps the game's own music quiet while Spoticraft plays a track. Each loader asks it whenever the game picks the
 * music for the moment, and gives the game no music to pick while it is muted.
 */
@Singleton
public final class GameMusic {
    private final Player player;

    @Inject
    GameMusic(Player player) {
        this.player = player;
    }

    public boolean muted() {
        return player.playing().isPresent();
    }
}
