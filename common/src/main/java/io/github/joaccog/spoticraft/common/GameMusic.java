package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.Player;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the game's own music quiet while Spoticraft plays a track. Each loader hands it the music the game picks for
 * the moment and plays the music it returns: none while Spoticraft plays.
 *
 * <p>The end credits and the dragon fight cut in as they do in vanilla. When one of them begins, the track Spoticraft
 * plays stops and the game plays its own music. A track the listener picks while the moment lasts plays as usual.
 */
@Singleton
public final class GameMusic {
    /** The sound events of the moments that stop the listener's track when they begin. */
    static final Set<String> CUTS = Set.of("minecraft:music.credits", "minecraft:music.dragon");

    private final BooleanSupplier playing;
    private final Runnable stop;

    /** Whether the music the game picked last cuts in. */
    private boolean cutting;

    @Inject
    GameMusic(Player player) {
        this(() -> player.playing().isPresent(), player::stop);
    }

    /**
     * @param playing whether Spoticraft plays a track
     * @param stop stops the track Spoticraft plays
     */
    GameMusic(BooleanSupplier playing, Runnable stop) {
        this.playing = playing;
        this.stop = stop;
    }

    /** Whether the game's music stays quiet, as Spoticraft plays a track. */
    public boolean muted() {
        return playing.getAsBoolean();
    }

    /**
     * Takes the music the game picks for the moment.
     *
     * @return the music the game plays: the one it picked, or none while Spoticraft plays
     */
    public @Nullable Music select(@Nullable Music picked) {
        String soundEvent =
                picked == null ? null : picked.sound().value().location().toString();
        return letsGamePlay(soundEvent) ? picked : null;
    }

    /**
     * Stops Spoticraft's track when a moment that cuts in begins, and says whether the game may play its music.
     *
     * @param soundEvent the sound event of the music the game picked, or null when it picked none
     */
    synchronized boolean letsGamePlay(@Nullable String soundEvent) {
        boolean cuts = soundEvent != null && CUTS.contains(soundEvent);
        if (cuts && !cutting && playing.getAsBoolean()) {
            stop.run();
        }
        cutting = cuts;
        return !playing.getAsBoolean();
    }
}
