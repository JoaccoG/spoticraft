package io.github.joaccog.spoticraft.common.ui;

import java.time.Duration;
import java.time.Instant;
import net.minecraft.network.chat.Component;

/** How long ago a track played, as a listener says it: "just now", "5 min ago", "yesterday". */
final class PlayedAgo {
    private PlayedAgo() {}

    static Component of(Instant played, Instant now) {
        Duration ago = Duration.between(played, now);
        if (ago.toMinutes() < 1) {
            return Component.translatable("spoticraft.player.played.now");
        }
        if (ago.toHours() < 1) {
            return Component.translatable("spoticraft.player.played.minutes", ago.toMinutes());
        }
        if (ago.toDays() < 1) {
            return Component.translatable("spoticraft.player.played.hours", ago.toHours());
        }
        if (ago.toDays() < 2) {
            return Component.translatable("spoticraft.player.played.yesterday");
        }
        return Component.translatable("spoticraft.player.played.days", ago.toDays());
    }
}
