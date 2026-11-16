package io.github.joaccog.spoticraft.core.playback;

/** When a change of situation in the game cuts the music the listener chose. */
public enum Interruption {
    /** Never: what the listener chose plays on. */
    NEVER,
    /** Only where the game itself cuts its music, such as the dragon fight and the credits. */
    EXCEPTIONAL,
    /** On every change of situation. */
    ALWAYS
}
