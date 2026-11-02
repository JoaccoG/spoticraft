package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlaybackStream;

/**
 * Creates the sound that plays a stream. The sound engine asks for a sound file by default, so each loader binds a
 * factory whose sounds reach the engine with their stream instead.
 */
public interface PipelineSounds {
    PipelineSound create(PlaybackStream stream);
}
