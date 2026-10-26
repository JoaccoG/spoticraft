package io.github.joaccog.spoticraft.core.event;

import jakarta.inject.Qualifier;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Qualifies the shared executor that runs subscribers which did not choose their own. */
@Qualifier
@Documented
@Retention(RetentionPolicy.RUNTIME)
public @interface EventDelivery {}
