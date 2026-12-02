package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/**
 * Plays a list of tracks one after another through the {@link Player}: the list the listener chose a track from, in
 * order or shuffled, and repeated as they ask. Tracks the listener queues play first, in the order they set, and the
 * list goes on where it was once they are done. Tracks the {@link TrackFilter} does not allow never play: going on,
 * back or ahead skips them. The modes are kept for the next game. Safe to use from any thread.
 */
@Singleton
public final class PlayerQueue {
    /** How long a track plays before "previous" starts it over instead of going back to the track before. */
    static final Duration RESTART_AFTER = Duration.ofSeconds(3);

    private final Player player;
    private final EventBus events;
    private final InstantSource clock;
    private final PlayModeStore store;
    private final TrackFilter filter;
    private final RandomGenerator random;

    /** Where the player is in the list it goes through, or null when it goes through none. */
    private @Nullable PlayOrder order;

    /** The IDs of the tracks the listener queued, in the order they play. */
    private final List<String> queued = new ArrayList<>();

    /** The track the queue played last, or null before the first. */
    private @Nullable String current;

    /** Whether that track came from the tracks queued rather than from the list. */
    private boolean fromQueue;

    private PlayModes modes = PlayModes.DEFAULT;

    @Inject
    public PlayerQueue(Player player, EventBus events, InstantSource clock, PlayModeStore store, TrackFilter filter) {
        this(player, events, clock, store, filter, RandomGenerator.getDefault());
    }

    PlayerQueue(
            Player player,
            EventBus events,
            InstantSource clock,
            PlayModeStore store,
            TrackFilter filter,
            RandomGenerator random) {
        this.player = player;
        this.events = events;
        this.clock = clock;
        this.store = store;
        this.filter = filter;
        this.random = random;
    }

    /** Takes back the saved modes and starts following the player, to go on when a track ends. Call it once. */
    public void start() {
        PlayModes saved = store.load();
        synchronized (this) {
            modes = saved;
        }
        events.subscribe(PlaybackEnded.class, this::ended);
    }

    /**
     * Plays a track and makes the list it was chosen from the one to go through.
     *
     * @param tracks the IDs of the list's tracks, as listed. A list without the track plays the track alone.
     * @return false when the player does not know the track or the filter does not allow it
     */
    public synchronized boolean play(List<String> tracks, String trackId) {
        if (!filter.allows(trackId)) {
            return false;
        }
        PlayOrder chosen = PlayOrder.of(tracks.contains(trackId) ? tracks : List.of(trackId), trackId);
        return playAt(modes.shuffle() ? chosen.shuffled(random) : chosen);
    }

    /**
     * Plays the track at a place in a list and makes the list the one to go through. It tells apart a track the list
     * has more than once.
     *
     * @param tracks the IDs of the list's tracks, as listed
     * @param place where the track is in the list, from 0
     * @return false when the list has no track there, the player does not know the track or the filter does not allow
     *     it
     */
    public synchronized boolean play(List<String> tracks, int place) {
        if (place < 0 || place >= tracks.size() || !filter.allows(tracks.get(place))) {
            return false;
        }
        PlayOrder chosen = PlayOrder.of(tracks, place);
        return playAt(modes.shuffle() ? chosen.shuffled(random) : chosen);
    }

    /**
     * Plays a whole list from its first track, or from any of its tracks when shuffling, and makes it the one to go
     * through.
     *
     * @param tracks the IDs of the list's tracks, as listed
     * @return false when the list has no track the filter allows or the player does not know the track
     */
    public synchronized boolean playAll(List<String> tracks) {
        List<Integer> allowed = IntStream.range(0, tracks.size())
                .filter(place -> filter.allows(tracks.get(place)))
                .boxed()
                .toList();
        if (allowed.isEmpty()) {
            return false;
        }
        return play(tracks, modes.shuffle() ? allowed.get(random.nextInt(allowed.size())) : allowed.getFirst());
    }

    /**
     * Plays the first queued track, or else the next track of the list, going round to the first when repeating.
     *
     * @return false with nothing queued at the end of the list, or when there is no list
     */
    public synchronized boolean next() {
        while (!queued.isEmpty()) {
            String trackId = queued.removeFirst();
            if (filter.allows(trackId)) {
                return playQueued(trackId);
            }
        }
        PlayOrder listed = order;
        return listed != null
                && step(listed, order -> order.next(modes.repeat()))
                        .map(this::playAt)
                        .orElse(false);
    }

    /**
     * The order at the first track the filter allows, going one step at a time from a track. Empty when it runs out of
     * the list or goes all the way round.
     */
    private Optional<PlayOrder> step(PlayOrder from, Function<PlayOrder, Optional<PlayOrder>> move) {
        PlayOrder at = from;
        for (int steps = 0; steps < from.order().size(); steps++) {
            Optional<PlayOrder> moved = move.apply(at);
            if (moved.isEmpty()) {
                return moved;
            }
            at = moved.get();
            if (filter.allows(at.current())) {
                return moved;
            }
        }
        return Optional.empty();
    }

    /** Queues a track after the tracks already queued. */
    public synchronized void add(String trackId) {
        queued.addLast(trackId);
        announce();
    }

    /** Queues a track before the tracks already queued, so it plays next. */
    public synchronized void addNext(String trackId) {
        queued.addFirst(trackId);
        announce();
    }

    /**
     * Where the listener is now: the track the player holds and where it stands, with the list and the queue around it.
     *
     * @return empty when the player holds no track
     */
    public synchronized Optional<Session> session() {
        Optional<PlaybackProgress> progress = player.progress();
        if (progress.isEmpty()) {
            return Optional.empty();
        }
        PlaybackProgress at = progress.get();
        return Optional.of(new Session(at.trackId(), at.positionAt(clock.instant()), order, queued, fromQueue));
    }

    /**
     * Takes back where the listener left off. The track waits paused at its place until the listener resumes it, and
     * the list and the queue go on from it.
     *
     * @return false when the player no longer knows the track, in which case nothing changes
     */
    public synchronized boolean restore(Session session) {
        if (!player.cue(session.trackId(), session.position())) {
            return false;
        }
        order = session.order();
        queued.clear();
        queued.addAll(session.queued());
        current = session.trackId();
        fromQueue = session.fromQueue();
        announce();
        return true;
    }

    /** What plays after the current track. */
    public synchronized UpNext upNext() {
        PlayOrder listed = order;
        return new UpNext(queued, listed == null ? List.of() : listed.upcoming(modes.repeat()));
    }

    /**
     * Takes a track out of the queue. The listener sees the queue as it was a moment ago, so the track must still be
     * at the place they saw it.
     *
     * @param place where in the queue the track is, from 0
     * @return false when that track is no longer there
     */
    public synchronized boolean remove(int place, String trackId) {
        if (!queuedAt(place, trackId)) {
            return false;
        }
        queued.remove(place);
        announce();
        return true;
    }

    /**
     * Moves a queued track to another place in the queue, shifting the tracks in between.
     *
     * @param from where the track is, from 0
     * @param to where it goes, as a place in the queue once it is out of the way
     * @return false when that track is no longer there or the place is past the end
     */
    public synchronized boolean move(int from, int to, String trackId) {
        if (!queuedAt(from, trackId) || to < 0 || to >= queued.size()) {
            return false;
        }
        queued.add(to, queued.remove(from));
        announce();
        return true;
    }

    /**
     * Starts the track over once it has played for a few seconds, and otherwise plays the track before it: for a
     * queued track, the list's track it came after. The first track of a list that does not repeat starts over.
     *
     * @return false when nothing is playing
     */
    public synchronized boolean previous() {
        Optional<PlaybackProgress> progress = player.progress();
        if (progress.isEmpty()) {
            return false;
        }
        PlayOrder listed = order;
        if (listed == null || progress.get().positionAt(clock.instant()).compareTo(RESTART_AFTER) > 0) {
            return player.seek(Duration.ZERO);
        }
        if (fromQueue && filter.allows(listed.current())) {
            return playAt(listed);
        }
        Optional<PlayOrder> before = step(listed, order -> order.previous(modes.repeat()));
        return before.isPresent() ? playAt(before.get()) : player.seek(Duration.ZERO);
    }

    /** How the player goes through the list. */
    public synchronized PlayModes modes() {
        return modes;
    }

    /**
     * Shuffles the rest of the list after the playing track, or puts it back as listed. The playing track goes on.
     */
    public synchronized void shuffle(boolean on) {
        change(modes.withShuffle(on));
        PlayOrder listed = order;
        if (listed != null) {
            order = on ? listed.shuffled(random) : listed.unshuffled();
        }
        announce();
    }

    /** Sets what the player does at the end of a track or of the list. */
    public synchronized void repeat(Repeat mode) {
        change(modes.withRepeat(mode));
        announce();
    }

    private void change(PlayModes changed) {
        if (!changed.equals(modes)) {
            modes = changed;
            store.save(changed);
        }
    }

    /**
     * Plays a queued track now. The tracks queued before it are dropped, as if they had played.
     *
     * @param place where in the queue the track is, from 0
     * @return false when that track is no longer there
     */
    public synchronized boolean jumpToQueued(int place, String trackId) {
        if (!queuedAt(place, trackId) || !filter.allows(trackId)) {
            return false;
        }
        queued.subList(0, place + 1).clear();
        return playQueued(trackId);
    }

    /**
     * Plays one of the list's tracks still to come now, skipping the ones before it. The queue stays as it is.
     *
     * @param steps how far ahead the track is: 1 for the list's next track
     * @return false when that track is no longer that far ahead
     */
    public synchronized boolean jumpAhead(int steps, String trackId) {
        PlayOrder listed = order;
        if (listed == null || !filter.allows(trackId)) {
            return false;
        }
        Optional<PlayOrder> ahead = listed.ahead(steps, modes.repeat());
        return ahead.isPresent() && ahead.get().current().equals(trackId) && playAt(ahead.get());
    }

    private boolean queuedAt(int place, String trackId) {
        return place >= 0 && place < queued.size() && queued.get(place).equals(trackId);
    }

    private boolean playAt(PlayOrder next) {
        order = next;
        current = next.current();
        fromQueue = false;
        boolean playing = player.play(next.current());
        announce();
        return playing;
    }

    private boolean playQueued(String trackId) {
        current = trackId;
        fromQueue = true;
        boolean playing = player.play(trackId);
        announce();
        return playing;
    }

    private void announce() {
        events.publish(new UpNextChanged(upNext()));
    }

    /** Goes on once the current track plays to its end. A track stopped by hand or by another one leaves it be. */
    private synchronized void ended(PlaybackEnded ended) {
        String finished = current;
        if (finished == null
                || ended.reason() != PlaybackEnded.Reason.FINISHED
                || !ended.trackId().equals(finished)) {
            return;
        }
        if (modes.repeat() == Repeat.ONE && filter.allows(finished)) {
            player.play(finished);
            return;
        }
        next();
    }
}
