package io.github.joaccog.spoticraft.core.context;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Map;

/**
 * The listener changed the music of a place, or took a place back to vanilla.
 *
 * @param adjustments every place the listener changed and what they changed there
 */
public record AdjustmentsChanged(Map<Place, PlaceAdjustment> adjustments) implements ContextEvent {
    public AdjustmentsChanged {
        adjustments = Map.copyOf(adjustments);
    }
}
