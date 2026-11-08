package io.github.joaccog.spoticraft.core.playback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * The order in which the player goes through a list of tracks, such as the library as it is listed or the results of
 * a search, and where in it the player is.
 *
 * @param tracks the IDs of the list's tracks, as listed
 * @param order the places in {@code tracks} in the order they play
 * @param index where in {@code order} the current track is
 */
public record PlayOrder(List<String> tracks, List<Integer> order, int index) {
    public PlayOrder {
        tracks = List.copyOf(tracks);
        order = List.copyOf(order);
        if (order.size() != tracks.size()) {
            throw new IllegalArgumentException("The order must place each of the " + tracks.size() + " tracks");
        }
        if (index < 0 || index >= order.size()) {
            throw new IllegalArgumentException("No track at " + index + " of " + order.size());
        }
    }

    /**
     * The list as listed, at one of its tracks.
     *
     * @throws IllegalArgumentException when the list does not have the track
     */
    public static PlayOrder of(List<String> tracks, String trackId) {
        int index = tracks.indexOf(trackId);
        if (index < 0) {
            throw new IllegalArgumentException("The list does not have " + trackId);
        }
        return new PlayOrder(tracks, IntStream.range(0, tracks.size()).boxed().toList(), index);
    }

    /**
     * The list as listed, at the track in one of its places. Unlike {@link #of(List, String)}, it tells apart a track
     * the list has more than once.
     *
     * @param place where the track is in the list, from 0
     * @throws IllegalArgumentException when the list has no track there
     */
    public static PlayOrder of(List<String> tracks, int place) {
        return new PlayOrder(tracks, IntStream.range(0, tracks.size()).boxed().toList(), place);
    }

    /** The ID of the current track. */
    public String current() {
        return tracks.get(order.get(index));
    }

    /** The order at the track after this one, starting over when {@code repeat} asks. Empty after the last. */
    public Optional<PlayOrder> next(Repeat repeat) {
        if (index + 1 < order.size()) {
            return Optional.of(at(index + 1));
        }
        return repeat == Repeat.OFF ? Optional.empty() : Optional.of(at(0));
    }

    /** The order at the track before this one, going round to the last when {@code repeat} asks. Empty at the first. */
    public Optional<PlayOrder> previous(Repeat repeat) {
        if (index > 0) {
            return Optional.of(at(index - 1));
        }
        return repeat == Repeat.OFF ? Optional.empty() : Optional.of(at(order.size() - 1));
    }

    /**
     * The IDs of the tracks still to come after the current one, in the order they play. When {@code repeat} goes
     * round, the tracks before the current one follow the last.
     */
    public List<String> upcoming(Repeat repeat) {
        return IntStream.rangeClosed(1, upcomingCount(repeat))
                .mapToObj(step -> tracks.get(order.get((index + step) % order.size())))
                .toList();
    }

    /**
     * The order at one of the tracks still to come, as {@link #upcoming} lists them: one step ahead is the next track.
     * Empty when there is no track that far ahead.
     */
    public Optional<PlayOrder> ahead(int steps, Repeat repeat) {
        if (steps < 1 || steps > upcomingCount(repeat)) {
            return Optional.empty();
        }
        return Optional.of(at((index + steps) % order.size()));
    }

    /**
     * The same list in a random order that starts at the current track, so the track playing keeps playing and the
     * rest follow it shuffled.
     */
    public PlayOrder shuffled(RandomGenerator random) {
        int current = order.get(index);
        List<Integer> rest = new ArrayList<>(IntStream.range(0, tracks.size())
                .filter(place -> place != current)
                .boxed()
                .toList());
        Collections.shuffle(rest, random);
        rest.addFirst(current);
        return new PlayOrder(tracks, rest, 0);
    }

    /** The same list as listed, at the current track. */
    public PlayOrder unshuffled() {
        return new PlayOrder(tracks, IntStream.range(0, tracks.size()).boxed().toList(), order.get(index));
    }

    private int upcomingCount(Repeat repeat) {
        return repeat == Repeat.OFF ? order.size() - index - 1 : order.size() - 1;
    }

    private PlayOrder at(int place) {
        return new PlayOrder(tracks, order, place);
    }
}
