package io.github.joaccog.spoticraft.core.playback;

/** Keeps the listener's {@link PlayModes} from one game to the next. It deals with its own failures. */
public interface PlayModeStore {
    /** The modes saved last, or {@link PlayModes#DEFAULT} when there are none or they cannot be read. */
    PlayModes load();

    void save(PlayModes modes);
}
