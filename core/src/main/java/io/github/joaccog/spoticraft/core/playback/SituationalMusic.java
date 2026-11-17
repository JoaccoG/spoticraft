package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Track;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/**
 * Plays the game's music in place of the game, while the listener plays nothing of their own: a track of the place
 * that fits the situation, after a silence like the game's. What the listener plays comes first, unless the situation
 * cuts it as the {@link Interruption} allows. A track of the situation goes on when the situation changes, unless the
 * new one cuts the music, as the game does. Tracks the {@link TrackFilter} does not allow never play.
 *
 * <p>The game's clock drives it: call {@link #tick} once per game tick, from one thread.
 */
@Singleton
public final class SituationalMusic {
    /** The silence before the first track, in game ticks, as the game waits. */
    static final int STARTING_DELAY = 100;

    private final Catalog catalog;
    private final Player player;
    private final TrackFilter filter;
    private final EventBus events;
    private final RandomGenerator random;

    /** How many ticks of silence are left before the next track. */
    private int delay = STARTING_DELAY;
    /** The situation of the last tick, or null when it had no music. */
    private @Nullable MusicSituation situation;
    /** The track it plays for the situation, or null. */
    private @Nullable AutoTrack playing;
    /** Whether the player held a track on the last tick, playing or paused. */
    private boolean held;
    /** The track it played last, which it does not play twice in a row while the place has others. */
    private @Nullable String last;

    @Inject
    public SituationalMusic(Catalog catalog, Player player, TrackFilter filter, EventBus events) {
        this(catalog, player, filter, events, RandomGenerator.getDefault());
    }

    SituationalMusic(Catalog catalog, Player player, TrackFilter filter, EventBus events, RandomGenerator random) {
        this.catalog = catalog;
        this.player = player;
        this.filter = filter;
        this.events = events;
        this.random = random;
    }

    /**
     * Follows one game tick.
     *
     * @param now the situation in the game, or null where the game has no music
     * @param interruption when a new situation cuts the music the listener chose
     * @param canStart whether a track may start now, which it may not while the world loads
     */
    public synchronized void tick(@Nullable MusicSituation now, Interruption interruption, boolean canStart) {
        String playingId = player.playing().map(Track::id).orElse(null);
        AutoTrack auto = playing;
        if (auto != null && !auto.trackId().equals(playingId)) {
            // Its track ended, or the listener played something else.
            changeTo(null);
            auto = null;
        }
        boolean changed =
                now != null && (situation == null || !situation.place().equals(now.place()));
        situation = now;
        boolean holding = player.progress().isPresent();
        if (now == null) {
            if (auto != null) {
                player.stop();
                changeTo(null);
            }
            delay = 0;
            held = false;
            return;
        }
        if (auto != null) {
            if (!now.replacesMusic() || auto.place().equals(now.place())) {
                held = true;
                return;
            }
            player.stop();
            changeTo(null);
            delay = now.cutInDelay(random);
        } else if (holding) {
            if (!cuts(interruption, now, changed)) {
                held = true;
                return;
            }
            player.stop();
            delay = now.cutInDelay(random);
        }
        if (held) {
            // A track just ended: a silence follows, as long as the situation asks.
            held = false;
            delay = Math.min(delay, now.nextDelay(random));
        }
        delay = Math.min(delay, now.maxDelay());
        if (canStart && --delay <= 0) {
            start(now, null);
        }
    }

    /**
     * Plays another track of the situation now, in place of the one it plays.
     *
     * @return false when it plays nothing for the situation, or the place has no other track
     */
    public synchronized boolean skip() {
        AutoTrack auto = playing;
        MusicSituation now = situation;
        return auto != null && now != null && start(now, auto.trackId());
    }

    /** The track it plays for the situation, if any. */
    public synchronized Optional<AutoTrack> playing() {
        return Optional.ofNullable(playing);
    }

    private static boolean cuts(Interruption interruption, MusicSituation now, boolean changed) {
        return switch (interruption) {
            case NEVER -> false;
            case EXCEPTIONAL -> changed && now.replacesMusic();
            case ALWAYS -> changed;
        };
    }

    /**
     * Starts a track of the situation's place that may play, other than the one it played last while there are
     * others.
     *
     * @param besides a track not to play, or null
     * @return false when the place has no track to play
     */
    private boolean start(MusicSituation now, @Nullable String besides) {
        List<String> allowed = catalog.playedAt(now.place()).stream()
                .map(Track::id)
                .filter(filter::allows)
                .filter(id -> !id.equals(besides))
                .toList();
        List<String> fresh = allowed.stream().filter(id -> !id.equals(last)).toList();
        List<String> pool = fresh.isEmpty() ? allowed : fresh;
        if (pool.isEmpty()) {
            // Nothing to play here: try again after the longest silence.
            delay = Math.max(1, now.maxDelay());
            return false;
        }
        String trackId = pool.get(random.nextInt(pool.size()));
        delay = Integer.MAX_VALUE;
        last = trackId;
        held = true;
        if (!player.play(trackId)) {
            return false;
        }
        changeTo(new AutoTrack(trackId, now.place()));
        return true;
    }

    private void changeTo(@Nullable AutoTrack track) {
        playing = track;
        events.publish(new AutoMusicChanged(track));
    }
}
