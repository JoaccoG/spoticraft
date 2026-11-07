package io.github.joaccog.spoticraft.common.ui;

/**
 * The player's colours, as ARGB: dark translucent panels over the blurred game, light text, and one violet accent.
 * Moods keep the colours the dataset curation used.
 */
final class Theme {
    /** Dims the blurred game behind the panels. */
    static final int BACKDROP = 0x73060709;

    static final int PANEL = 0xCC0C0D12;
    static final int BAR = 0xE00C0D12;
    static final int MENU = 0xF2181922;
    static final int BORDER = 0x1AFFFFFF;
    static final int DIVIDER = 0x14FFFFFF;

    static final int TEXT = 0xFFF2F0EA;
    static final int TEXT_MUTED = 0xFFA9A6B8;
    static final int TEXT_FAINT = 0xFF8F8CA3;

    static final int HOVER = 0x0FFFFFFF;
    static final int SELECTED = 0x1AFFFFFF;
    static final int FIELD = 0x14FFFFFF;

    static final int ACCENT = 0xFFB9A3FF;
    static final int NOW_FILL = 0x338C6EF0;
    static final int NOW_BORDER = 0x8CA68BFF;
    static final int NOW_TEXT = 0xFFD9CCFF;
    static final int LIGHT = 0xFFEFEAFF;
    static final int ON_LIGHT = 0xFF16131F;
    static final int LIVE = 0xFF7FD99A;

    private Theme() {}

    /** The colour of a mood tag, or the muted text colour for a mood it does not know. */
    static int mood(String id) {
        return switch (id) {
            case "calm" -> 0xFF7FD99A;
            case "eerie" -> 0xFFC7A8FF;
            case "energetic" -> 0xFFF5B766;
            case "melancholic" -> 0xFF86B6F7;
            default -> TEXT_MUTED;
        };
    }

    /** The same colour with another alpha, from 0 to 255. */
    static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}
