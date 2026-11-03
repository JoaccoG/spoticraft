package io.github.joaccog.spoticraft.common.ui;

/** A rectangle in GUI pixels. */
record Box(int x, int y, int width, int height) {
    int right() {
        return x + width;
    }

    int bottom() {
        return y + height;
    }

    /** The same box, smaller by the padding on every side. */
    Box inset(int padding) {
        return new Box(x + padding, y + padding, Math.max(0, width - 2 * padding), Math.max(0, height - 2 * padding));
    }

    boolean contains(double pointX, double pointY) {
        return pointX >= x && pointX < right() && pointY >= y && pointY < bottom();
    }
}
