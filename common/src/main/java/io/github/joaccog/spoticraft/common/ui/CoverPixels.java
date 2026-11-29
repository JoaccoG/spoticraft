package io.github.joaccog.spoticraft.common.ui;

/**
 * Fits a picture into a small square for a cover. It keeps the middle square of the picture and averages each block of
 * pixels into one, so a large cover stays smooth when it shrinks. Pixels are ARGB, one int each, row after row.
 */
final class CoverPixels {
    private CoverPixels() {}

    /**
     * Fits a picture into a square.
     *
     * @param pixels the picture, {@code width} by {@code height}
     * @param size the side of the square, which a smaller picture also stretches to
     * @return the square, {@code size} by {@code size}
     */
    static int[] fit(int[] pixels, int width, int height, int size) {
        int side = Math.min(width, height);
        int left = (width - side) / 2;
        int top = (height - side) / 2;
        int[] square = new int[size * size];
        for (int y = 0; y < size; y++) {
            int fromY = top + y * side / size;
            int toY = Math.max(fromY + 1, top + (y + 1) * side / size);
            for (int x = 0; x < size; x++) {
                int fromX = left + x * side / size;
                int toX = Math.max(fromX + 1, left + (x + 1) * side / size);
                square[y * size + x] = average(pixels, width, fromX, toX, fromY, toY);
            }
        }
        return square;
    }

    private static int average(int[] pixels, int width, int fromX, int toX, int fromY, int toY) {
        long alpha = 0;
        long red = 0;
        long green = 0;
        long blue = 0;
        for (int y = fromY; y < toY; y++) {
            for (int x = fromX; x < toX; x++) {
                int pixel = pixels[y * width + x];
                alpha += pixel >>> 24;
                red += (pixel >> 16) & 0xFF;
                green += (pixel >> 8) & 0xFF;
                blue += pixel & 0xFF;
            }
        }
        long count = (long) (toX - fromX) * (toY - fromY);
        return (int) (alpha / count) << 24
                | (int) (red / count) << 16
                | (int) (green / count) << 8
                | (int) (blue / count);
    }
}
