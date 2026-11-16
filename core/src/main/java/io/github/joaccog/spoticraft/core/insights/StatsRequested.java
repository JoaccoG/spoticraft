package io.github.joaccog.spoticraft.core.insights;

/**
 * The listener asked for the statistics of a period. {@link ListeningStatistics} works them out on the bus, away from
 * whoever asked.
 */
public record StatsRequested(StatsPeriod period) implements InsightEvent {}
