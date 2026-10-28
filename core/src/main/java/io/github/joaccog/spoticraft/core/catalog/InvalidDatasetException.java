package io.github.joaccog.spoticraft.core.catalog;

import java.io.Serial;

/** A dataset file that cannot be read: it is not JSON, misses a field or has a value of the wrong type. */
public final class InvalidDatasetException extends Exception {
    @Serial
    private static final long serialVersionUID = 1L;

    public InvalidDatasetException(String message) {
        super(message);
    }

    public InvalidDatasetException(String message, Throwable cause) {
        super(message, cause);
    }
}
