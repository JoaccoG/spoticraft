package io.github.joaccog.spoticraft.core.context;

import io.github.joaccog.spoticraft.api.event.Event;

/** What changes in the rules that decide what plays in each place. */
public sealed interface ContextEvent extends Event permits AdjustmentsChanged {}
