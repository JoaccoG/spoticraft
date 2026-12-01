package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.Event;

/** What changes in what Spoticraft knows about the listener's listening. */
public sealed interface InsightEvent extends Event
        permits HistoryCleared, ListenRecorded, RecentlyPlayedChanged, StatsChanged, StatsRequested {}
