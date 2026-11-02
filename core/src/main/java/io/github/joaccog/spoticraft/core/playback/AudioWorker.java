package io.github.joaccog.spoticraft.core.playback;

import jakarta.inject.Qualifier;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Qualifies the executor of Spoticraft's audio threads, which open, decode and process tracks away from the game's
 * threads (ADR-0006). Every playing track keeps one of its threads busy, so it must not have a fixed size.
 */
@Qualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
public @interface AudioWorker {}
