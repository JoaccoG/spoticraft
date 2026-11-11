package io.github.joaccog.spoticraft.core.collections;

import jakarta.inject.Qualifier;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Marks the {@link TrackListStore} that keeps the never-play list. */
@Qualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
public @interface NeverPlayed {}
