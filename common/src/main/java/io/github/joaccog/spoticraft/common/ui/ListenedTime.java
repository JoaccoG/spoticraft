package io.github.joaccog.spoticraft.common.ui;

import java.time.Duration;
import net.minecraft.network.chat.Component;

/** How long the listener listened, as they would say it: "2 h 5 min", "12 min". */
final class ListenedTime {
    private ListenedTime() {}

    static Component of(Duration listened) {
        long minutes = listened.toMinutes();
        if (minutes < 1) {
            return Component.translatable("spoticraft.player.listened.under_minute");
        }
        if (minutes < 60) {
            return Component.translatable("spoticraft.player.listened.minutes", minutes);
        }
        return Component.translatable("spoticraft.player.listened.hours", minutes / 60, minutes % 60);
    }
}
