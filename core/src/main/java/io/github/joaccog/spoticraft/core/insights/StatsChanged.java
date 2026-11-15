package io.github.joaccog.spoticraft.core.insights;

/** The statistics of the period the listener asked for, worked out anew. */
public record StatsChanged(ListeningStats stats) implements InsightEvent {}
