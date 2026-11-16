package io.github.joaccog.spoticraft.core.insights;

/** A listen was saved in the history, so what the history tells has changed. */
public record ListenRecorded(Listen listen) implements InsightEvent {}
