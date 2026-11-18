package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.network.chat.Component;

/** The silence between tracks, as the player reads it: "10–20 min", "1–30 s", "5 s" or none. */
final class SilenceText {
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_PER_MINUTE = TICKS_PER_SECOND * 60;

    private SilenceText() {}

    /**
     * @param minDelay the shortest silence, in game ticks
     * @param maxDelay the longest silence, in game ticks
     */
    static Component of(int minDelay, int maxDelay) {
        if (maxDelay <= 0) {
            return Component.translatable("spoticraft.player.silence.none");
        }
        boolean minutes = maxDelay >= TICKS_PER_MINUTE;
        int unit = minutes ? TICKS_PER_MINUTE : TICKS_PER_SECOND;
        String key = minutes ? "spoticraft.player.silence.minutes" : "spoticraft.player.silence.seconds";
        int min = minDelay / unit;
        int max = maxDelay / unit;
        return min == max ? Component.translatable(key, max) : Component.translatable(key + "_range", min, max);
    }
}
