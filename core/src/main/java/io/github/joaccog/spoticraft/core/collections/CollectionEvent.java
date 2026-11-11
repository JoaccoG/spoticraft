package io.github.joaccog.spoticraft.core.collections;

import io.github.joaccog.spoticraft.api.event.Event;

/** What changes in the listener's collections. */
public sealed interface CollectionEvent extends Event permits LikesChanged, NeverPlayChanged, PlaylistsChanged {}
