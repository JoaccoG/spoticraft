package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.playback.Interruption;
import io.github.joaccog.spoticraft.core.playback.MusicSituation;
import io.github.joaccog.spoticraft.core.playback.SituationalMusic;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * Takes the game's music over. Each loader hands it the music the game picks for the moment, and lets the game play
 * none of it: Spoticraft plays the situation's music in its place, through its own player. The music frequency the
 * player set in the game's options still decides the silence between tracks.
 */
@Singleton
public final class GameMusic {
    private final SituationalMusic situational;
    private final SettingsFile settings;

    /** The music the game picked last, or null where it has none. */
    private volatile @Nullable Music picked;

    private @Nullable Interruption interruption;

    @Inject
    GameMusic(SituationalMusic situational, SettingsFile settings) {
        this.situational = situational;
        this.settings = settings;
    }

    /**
     * Takes the music the game picks for the moment and leaves the game none to play.
     *
     * @return the music the game plays: none
     */
    public @Nullable Music select(@Nullable Music music) {
        picked = music;
        return null;
    }

    /** Plays the situation's music as the game would. Call it at the end of every client tick. */
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Music music = picked;
        MusicSituation situation = music == null ? null : situation(music, minecraft);
        situational.tick(situation, interruption(), !(minecraft.gui.screen() instanceof LevelLoadingScreen));
    }

    /** When a new situation cuts the player's music, read from the settings the first time it is needed. */
    private Interruption interruption() {
        Interruption read = interruption;
        if (read == null) {
            read = settings.load().situationInterrupts();
            interruption = read;
        }
        return read;
    }

    private static MusicSituation situation(Music music, Minecraft minecraft) {
        Place place = Place.of(music.sound().value().location().toString());
        MusicSilence silence =
                MusicSilence.of(music, minecraft.options.musicFrequency().get());
        return new MusicSituation(place, silence.minDelay(), silence.maxDelay(), music.replaceCurrentMusic());
    }
}
