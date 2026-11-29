package io.github.joaccog.spoticraft.common.ui;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What the library lists, as the chips beside the search field pick it. */
enum LibraryFilter {
    /** Every track, grouped by album. */
    ALL,
    /** Every track in one list by title. */
    TRACKS,
    ALBUMS,
    COMPOSERS,
    PLAYLISTS;

    Component label() {
        return Component.translatable("spoticraft.player.filter." + name().toLowerCase(Locale.ROOT));
    }

    /** Whether the chip lists anything yet. The rest wait for their own lists. */
    boolean ready() {
        return this == ALL || this == TRACKS || this == ALBUMS;
    }
}
