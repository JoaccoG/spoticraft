package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.Event;

/** What changes in the music Spoticraft chooses for the situation in the game. */
public sealed interface SituationEvent extends Event permits AutoMusicChanged {}
