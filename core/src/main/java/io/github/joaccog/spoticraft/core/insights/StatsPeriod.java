package io.github.joaccog.spoticraft.core.insights;

import java.time.Duration;
import java.time.Instant;

/** How far back the listening statistics look. */
public enum StatsPeriod {
    /** The last seven days. */
    WEEK,
    /** The last thirty days. */
    MONTH,
    /** Every listen the history has. */
    ALL_TIME;

    /** The moment the period starts, seen from now. */
    public Instant since(Instant now) {
        return switch (this) {
            case WEEK -> now.minus(Duration.ofDays(7));
            case MONTH -> now.minus(Duration.ofDays(30));
            case ALL_TIME -> Instant.EPOCH;
        };
    }
}
