package io.github.joaccog.spoticraft.core.playback;

import org.jspecify.annotations.Nullable;

/**
 * Spoticraft started a track for the situation in the game, or the one it started is over.
 *
 * @param track the track it plays for the situation, or null when it plays none
 */
public record AutoMusicChanged(@Nullable AutoTrack track) implements SituationEvent {}
