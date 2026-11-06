package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.Event;

/** What changes in the {@link PlayerQueue}: the tracks it plays after the current one. */
public sealed interface QueueEvent extends Event permits UpNextChanged {}
