package io.github.joaccog.spoticraft.api.source;

import io.github.joaccog.spoticraft.api.event.Event;

/** What happens to the sources music comes from. */
public sealed interface SourceEvent extends Event permits SourceChanged {}
