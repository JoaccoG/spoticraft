package io.github.joaccog.spoticraft.common.ui;

import com.google.common.collect.ImmutableList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The player's icons, drawn pixel by pixel like the game's font, so they stay sharp at every GUI scale. Each one is
 * rows of {@code #} for a lit pixel and {@code .} for an empty one.
 */
enum Icon {
    NOTE("..#####", "..#...#", "..#...#", "..#...#", ".##..##", "###.###", "##..###", "......."),
    PLAY("##.....", "####...", "######.", "#######", "######.", "####...", "##....."),
    PAUSE("##..##", "##..##", "##..##", "##..##", "##..##", "##..##", "##..##"),
    PREVIOUS("##....#", "##..###", "##.####", "#######", "##.####", "##..###", "##....#"),
    NEXT("#....##", "###..##", "####.##", "#######", "####.##", "###..##", "#....##"),
    SHUFFLE("......#..", "##...####", "..#.#..#.", "...#.....", "..#.#..#.", "##...####", "......#.."),
    REPEAT("..#######", ".#......#", "#.......#", "#.......#", "#......#.", "#######..", "..#......"),
    REPEAT_ONE("..#######", ".#..#...#", "#..##...#", "#...#...#", "#..###.#.", "#######..", "..#......"),
    HEART(".##...##.", "#..#.#..#", "#...#...#", "#.......#", ".#.....#.", "..#...#..", "...#.#...", "....#...."),
    HEART_FILLED(
            ".##...##.", "####.####", "#########", "#########", ".#######.", "..#####..", "...###...", "....#...."),
    SEARCH(".###....", "#...#...", "#...#...", "#...#...", ".###....", "....##..", ".....##.", "......##"),
    VOLUME("...#...#.", "..##....#", "####..#.#", "####..#.#", "..##....#", "...#...#."),
    QUEUE("#########", ".........", "#######..", ".........", "#####..#.", "......###"),
    CHEVRON_DOWN("#######", ".#####.", "..###..", "...#..."),
    CHEVRON_RIGHT("#...", "##..", "###.", "####", "###.", "##..", "#..."),
    PLUS("..#..", "..#..", "#####", "..#..", "..#.."),
    FOLDER("###.....", "#..####.", "#......#", "#......#", "#......#", "#......#", "########"),
    CLOSE("#...#", ".#.#.", "..#..", ".#.#.", "#...#"),
    PENCIL("....##", "...#.#", "..#.#.", ".#.#..", "##.#..", "###..."),
    TRASH("..###..", "#######", ".#####.", ".#.#.#.", ".#.#.#.", ".#.#.#.", ".#####."),
    BLOCK("..###..", ".#...#.", "#...#.#", "#..#..#", "#.#...#", ".#...#.", "..###..");

    private final ImmutableList<String> rows;

    Icon(String... rows) {
        this.rows = ImmutableList.copyOf(rows);
    }

    int width() {
        return rows.getFirst().length();
    }

    int height() {
        return rows.size();
    }

    List<String> rows() {
        return rows;
    }

    /** Draws the icon with its top left pixel at the position, filling each run of lit pixels at once. */
    void draw(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int row = 0; row < rows.size(); row++) {
            String pixels = rows.get(row);
            int start = -1;
            for (int column = 0; column <= pixels.length(); column++) {
                boolean lit = column < pixels.length() && pixels.charAt(column) == '#';
                if (lit && start < 0) {
                    start = column;
                } else if (!lit && start >= 0) {
                    graphics.fill(x + start, y + row, x + column, y + row + 1, color);
                    start = -1;
                }
            }
        }
    }

    /** Draws the icon centred in a box. */
    void drawCentered(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        draw(graphics, x + (width - width()) / 2, y + (height - height()) / 2, color);
    }
}
