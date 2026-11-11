package io.github.joaccog.spoticraft.common.ui;

/** Where an item dragged in a list of rows of one height lands. */
final class Reorder {
    private Reorder() {}

    /**
     * The place an item goes when the player drops it at a height from the top of the list: before the first other
     * row whose middle is below that height, or after the last.
     *
     * @param count how many rows the list has
     * @param from where the dragged item is, from 0
     * @param rowHeight the height of every row
     * @param offset how far from the top of the list it is dropped
     * @return its place once it is out of the way, or -1 when it stays where it is
     */
    static int to(int count, int from, int rowHeight, int offset) {
        int to = 0;
        for (int place = 0; place < count; place++) {
            if (place != from && place * rowHeight + rowHeight / 2 < offset) {
                to++;
            }
        }
        return to == from ? -1 : to;
    }
}
