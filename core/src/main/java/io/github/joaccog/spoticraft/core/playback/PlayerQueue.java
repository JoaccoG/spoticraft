package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.time.InstantSource;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/**
 * Plays a list of tracks one after another through the {@link Player}: the list the listener chose a track from, in
 * order or shuffled, and repeated as they ask. The modes are kept for the next game. Safe to use from any thread.
 */
@Singleton
public final class PlayerQueue {
    /** How long a track plays before "previous" starts it over instead of going back to the track before. */
    static final Duration RESTART_AFTER = Duration.ofSeconds(3);

    private final Player player;
    private final EventBus events;
    private final InstantSource clock;
    private final PlayModeStore store;
    private final RandomGenerator random;

    /** Where the player is in the list it goes through, or null when it goes through none. */
    private @Nullable PlayOrder order;

    private PlayModes modes = PlayModes.DEFAULT;

    @Inject
    public PlayerQueue(Player player, EventBus events, InstantSource clock, PlayModeStore store) {
        this(player, events, clock, store, RandomGenerator.getDefault());
    }

    PlayerQueue(Player player, EventBus events, InstantSource clock, PlayModeStore store, RandomGenerator random) {
        this.player = player;
        this.events = events;
        this.clock = clock;
        this.store = store;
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
     * @return false when the player does not know the track
     */
    public synchronized boolean play(List<String> tracks, String trackId) {
        PlayOrder chosen = PlayOrder.of(tracks.contains(trackId) ? tracks : List.of(trackId), trackId);
        return playAt(modes.shuffle() ? chosen.shuffled(random) : chosen);
    }

    /**
     * Plays the next track of the list, going round to the first when repeating.
     *
     * @return false at the end of the list, or when there is no list
     */
    public synchronized boolean next() {
        PlayOrder current = order;
        return current != null && current.next(modes.repeat()).map(this::playAt).orElse(false);
    }

    /**
     * Starts the track over once it has played for a few seconds, and otherwise plays the track before it. The first
     * track of a list that does not repeat starts over.
     *
     * @return false when nothing is playing
     */
    public synchronized boolean previous() {
        Optional<PlaybackProgress> progress = player.progress();
        if (progress.isEmpty()) {
            return false;
        }
        PlayOrder current = order;
        if (current == null || progress.get().positionAt(clock.instant()).compareTo(RESTART_AFTER) > 0) {
            return player.seek(Duration.ZERO);
        }
        Optional<PlayOrder> before = current.previous(modes.repeat());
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
        PlayOrder current = order;
        if (current != null) {
            order = on ? current.shuffled(random) : current.unshuffled();
        }
    }

    /** Sets what the player does at the end of a track or of the list. */
    public synchronized void repeat(Repeat mode) {
        change(modes.withRepeat(mode));
    }

    private void change(PlayModes changed) {
        if (!changed.equals(modes)) {
            modes = changed;
            store.save(changed);
        }
    }

    private boolean playAt(PlayOrder next) {
        order = next;
        return player.play(next.current());
    }

    /** Goes on once the current track plays to its end. A track stopped by hand or by another one leaves it be. */
    private synchronized void ended(PlaybackEnded ended) {
        PlayOrder current = order;
        if (current == null
                || ended.reason() != PlaybackEnded.Reason.FINISHED
                || !ended.trackId().equals(current.current())) {
            return;
        }
        if (modes.repeat() == Repeat.ONE) {
            player.play(current.current());
            return;
        }
        current.next(modes.repeat()).ifPresent(this::playAt);
    }
}
