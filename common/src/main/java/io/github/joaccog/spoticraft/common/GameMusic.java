package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.playback.Interruption;
import io.github.joaccog.spoticraft.core.playback.MusicSituation;
import io.github.joaccog.spoticraft.core.playback.Player;
import io.github.joaccog.spoticraft.core.playback.SituationalMusic;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * Takes the game's music over. Each loader hands it the music the game picks for the moment, and lets the game play
 * none of it: Spoticraft plays the situation's music in its place, through its own player. The music frequency the
 * player set in the game's options still decides the silence between tracks.
 */
@Singleton
public final class GameMusic {
    /** The longest silence between tracks for each music frequency, in game ticks, as the game counts it. */
    private static final int DEFAULT_GAP = 20 * 60 * 20;

    private static final int FREQUENT_GAP = 10 * 60 * 20;
    private static final int CONSTANT_GAP = 100;

    private final Player player;
    private final SituationalMusic situational;
    private final SettingsFile settings;

    /** The music the game picked last, or null where it has none. */
    private volatile @Nullable Music picked;

    private @Nullable Interruption interruption;

    @Inject
    GameMusic(Player player, SituationalMusic situational, SettingsFile settings) {
        this.player = player;
        this.situational = situational;
        this.settings = settings;
    }

    public boolean muted() {
        return player.playing().isPresent();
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
        MusicManager.MusicFrequency frequency =
                minecraft.options.musicFrequency().get();
        if (frequency == MusicManager.MusicFrequency.CONSTANT) {
            return new MusicSituation(place, CONSTANT_GAP, CONSTANT_GAP, music.replaceCurrentMusic());
        }
        int longest = frequency == MusicManager.MusicFrequency.FREQUENT ? FREQUENT_GAP : DEFAULT_GAP;
        int min = Math.min(music.minDelay(), longest);
        int max = Math.max(min, Math.min(music.maxDelay(), longest));
        return new MusicSituation(place, min, max, music.replaceCurrentMusic());
    }
}
