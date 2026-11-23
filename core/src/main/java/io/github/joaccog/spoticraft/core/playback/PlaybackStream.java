package io.github.joaccog.spoticraft.core.playback;

import java.io.Closeable;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;

/**
 * One track on its way to the speakers. An audio thread decodes and processes it ahead of time into a buffer of a few
 * seconds, and the sound engine reads from that buffer, so a slow decoder never holds up the engine (ADR-0006).
 *
 * <p>Reads happen on one thread at a time: the sound engine's.
 */
public final class PlaybackStream implements Closeable {
    /** Frames the audio thread decodes and processes at once. */
    static final int CHUNK_FRAMES = 4096;
    /** Chunks the buffer holds, about three seconds at 44.1 kHz. */
    static final int BUFFERED_CHUNKS = 32;

    /** Marks the end of the track in the buffer. Chunks of audio are never empty. */
    private static final float[] END = new float[0];

    private static final Duration WAIT_FOR_SPACE = Duration.ofMillis(100);

    private final String trackId;
    private final AudioFormat format;
    private final Duration start;
    private final @Nullable Duration length;
    private final Duration patience;
    private final BlockingQueue<float[]> chunks = new ArrayBlockingQueue<>(BUFFERED_CHUNKS);
    private final CompletableFuture<Void> ended = new CompletableFuture<>();
    private volatile boolean closed;
    /** Whether the sound engine read the whole track, or as far as it could be decoded. */
    private volatile boolean readToEnd;

    private volatile @Nullable IOException failure;

    private float @Nullable [] chunk;
    private int position;
    private boolean drained;

    /**
     * @param start where in the track the stream starts
     * @param length how long the whole track lasts, or null when its decoder cannot tell
     * @param patience how long a read waits for the audio thread before it gives up on the track
     */
    PlaybackStream(String trackId, AudioFormat format, Duration start, @Nullable Duration length, Duration patience) {
        this.trackId = trackId;
        this.format = format;
        this.start = start;
        this.length = length;
        this.patience = patience;
    }

    public String trackId() {
        return trackId;
    }

    public AudioFormat format() {
        return format;
    }

    /** Where in the track the stream starts. */
    public Duration start() {
        return start;
    }

    /** How long the whole track lasts, when its decoder can tell. */
    public Optional<Duration> length() {
        return Optional.ofNullable(length);
    }

    /**
     * Completes once the sound engine has read the whole track or the stream is closed, and completes exceptionally
     * when the track could not be decoded to the end.
     */
    public CompletableFuture<Void> whenEnded() {
        return ended.copy();
    }

    /**
     * Whether the sound engine read the whole track, or as far as it could be decoded. A stream closed before that was
     * cut short.
     */
    public boolean readToEnd() {
        return readToEnd;
    }

    /**
     * Reads the next samples, interleaved by channel. It waits for the audio thread only while it has nothing to
     * return yet. A decoding failure surfaces after the last sample decoded before it.
     *
     * @return how many samples it read, a whole number of frames, or -1 when the track is over or the stream closed
     * @throws IOException when the track cannot be decoded, or the audio thread falls behind for too long
     */
    public int read(float[] samples, int offset, int length) throws IOException {
        int read = 0;
        while (read < length && !closed) {
            float[] current = chunk;
            if (current == null || position == current.length) {
                if (drained) {
                    break;
                }
                current = read == 0 ? next() : chunks.poll();
                if (current == null) {
                    break;
                }
                if (current.length == 0) {
                    drained = true;
                    break;
                }
                chunk = current;
                position = 0;
            }
            int count = Math.min(length - read, current.length - position);
            System.arraycopy(current, position, samples, offset + read, count);
            position += count;
            read += count;
        }
        if (read > 0) {
            return read;
        }
        if (drained) {
            // Only once every sample before the end is handed over, so none of them is lost to a failure.
            finish();
        }
        return -1;
    }

    /** Stops the track. The audio thread stops decoding and every later read returns -1. */
    @Override
    public void close() {
        closed = true;
        chunks.clear();
        ended.complete(null);
    }

    /** Decodes and processes the whole track into the buffer. Runs on an audio thread and closes the source. */
    void fill(PcmSource source, AudioStage.Processor dsp) {
        try (source) {
            int size = CHUNK_FRAMES * format.channels();
            boolean more = true;
            while (more && !closed) {
                float[] samples = new float[size];
                int count = 0;
                try {
                    while (more && count < size) {
                        int read = source.read(samples, count, size - count);
                        more = read >= 0;
                        count += Math.max(read, 0);
                    }
                } finally {
                    // Whatever was decoded before a failure still plays.
                    if (count > 0) {
                        dsp.process(samples, count);
                        put(count == size ? samples : Arrays.copyOf(samples, count));
                    }
                }
            }
        } catch (IOException e) {
            failure = e;
        } catch (RuntimeException e) {
            failure = new IOException("Decoding failed", e);
        } finally {
            put(END);
        }
    }

    private void put(float[] samples) {
        // While the buffer is full, check now and then whether the track was stopped meanwhile.
        boolean queued = false;
        try {
            while (!queued && !closed) {
                queued = chunks.offer(samples, WAIT_FOR_SPACE.toMillis(), TimeUnit.MILLISECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            closed = true;
        }
    }

    private float[] next() throws IOException {
        try {
            float[] next = chunks.poll(patience.toMillis(), TimeUnit.MILLISECONDS);
            if (next == null && !closed) {
                throw fail(new IOException("The audio thread fell behind by more than " + patience.toMillis() + " ms"));
            }
            return next == null ? END : next;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted while waiting for audio");
        }
    }

    private void finish() throws IOException {
        readToEnd = true;
        IOException problem = failure;
        if (problem != null) {
            throw fail(problem);
        }
        ended.complete(null);
    }

    private IOException fail(IOException problem) {
        drained = true;
        readToEnd = true;
        ended.completeExceptionally(problem);
        return problem;
    }
}
