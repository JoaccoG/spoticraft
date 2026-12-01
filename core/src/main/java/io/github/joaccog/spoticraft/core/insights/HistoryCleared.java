package io.github.joaccog.spoticraft.core.insights;

/** The player cleared the listening history, so what came from it starts over. */
public record HistoryCleared() implements InsightEvent {}
