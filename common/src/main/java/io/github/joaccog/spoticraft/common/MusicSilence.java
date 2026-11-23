package io.github.joaccog.spoticraft.common;

import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;

/**
 * The silence between tracks of a music, as the game waits it: the range the music asks for, capped by the game's
 * "Music Frequency" option.
 *
 * @param minDelay the shortest silence, in game ticks
 * @param maxDelay the longest silence, in game ticks
 */
record MusicSilence(int minDelay, int maxDelay) {
    /** The longest silence between tracks for each music frequency, in game ticks, as the game counts it. */
    private static final int DEFAULT_GAP = 20 * 60 * 20;

    private static final int FREQUENT_GAP = 10 * 60 * 20;
    private static final int CONSTANT_GAP = 100;

    static MusicSilence of(Music music, MusicManager.MusicFrequency frequency) {
        if (frequency == MusicManager.MusicFrequency.CONSTANT) {
            return new MusicSilence(CONSTANT_GAP, CONSTANT_GAP);
        }
        int longest = frequency == MusicManager.MusicFrequency.FREQUENT ? FREQUENT_GAP : DEFAULT_GAP;
        int min = Math.min(music.minDelay(), longest);
        return new MusicSilence(min, Math.max(min, Math.min(music.maxDelay(), longest)));
    }
}
