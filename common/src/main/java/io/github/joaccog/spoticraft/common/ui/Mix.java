package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.network.chat.Component;

/** Spoticraft's own mixes: fixed lists of tracks picked in the curated dataset, which nobody edits. */
enum Mix {
    COMMUNITY_FAVORITES("community-favorites", "spoticraft.player.mix.favorites"),
    ALL_TIME_CLASSICS("all-time-classics", "spoticraft.player.mix.classics");

    private final String tagId;
    private final String nameKey;

    /**
     * @param tagId the dataset's collection tag that picks the mix's tracks
     */
    Mix(String tagId, String nameKey) {
        this.tagId = tagId;
        this.nameKey = nameKey;
    }

    String tagId() {
        return tagId;
    }

    Component title() {
        return Component.translatable(nameKey);
    }
}
