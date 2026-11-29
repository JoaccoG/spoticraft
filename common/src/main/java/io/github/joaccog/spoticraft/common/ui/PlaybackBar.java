package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.Repeat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The playback bar along the bottom of the player: the playing track on the left, the controls and the progress in
 * the middle, and the queue and volume on the right. The main button plays and pauses, and the buttons around it
 * shuffle, go back, skip and repeat. The heart likes the playing track. The queue button shows and hides Up next. The
 * volume button stays in place, disabled, until that feature lands.
 */
final class PlaybackBar {
    private static final int BUTTON = 14;
    private static final int MAIN = 18;
    private static final int GAP = 4;
    private static final int COVER = 24;
    private static final int PROGRESS_WIDTH = 220;

    private final Box box;
    private final Font font;
    private final Supplier<LibraryState> state;
    private final CoverArt covers;
    private final Consumer<LibraryIntent> dispatch;
    private final IconButton main;
    private final IconButton shuffle;
    private final IconButton previous;
    private final IconButton next;
    private final IconButton repeat;
    private final IconButton queue;
    private final IconButton like;
    private final BooleanSupplier upNextOpen;
    private final List<AbstractWidget> widgets;
    private final int infoWidth;
    private List<Link> links = List.of();

    /**
     * @param upNextOpen whether Up next shows
     * @param toggleUpNext shows Up next, or hides it while it shows
     */
    PlaybackBar(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            CoverArt covers,
            Consumer<LibraryIntent> dispatch,
            BooleanSupplier upNextOpen,
            Runnable toggleUpNext) {
        this.box = box;
        this.upNextOpen = upNextOpen;
        this.font = font;
        this.state = state;
        this.covers = covers;
        this.dispatch = dispatch;
        int progressWidth = Math.min(PROGRESS_WIDTH, box.width() / 4);
        Box progress = new Box(box.x() + (box.width() - progressWidth) / 2, box.y() + MAIN + 9, progressWidth, 2);
        // The track's text ends where the progress bar's left time label begins, with room for the like button.
        int textX = box.x() + 8 + COVER + 8;
        int infoRight = progress.x() - 6 - font.width(SeekBar.WIDEST_TIME) - 6;
        this.infoWidth = Math.max(24, infoRight - textX - BUTTON - 4);
        this.main = IconButton.primary(MAIN, Icon.PLAY, label("play"), this::pressMain);
        this.shuffle = IconButton.plain(
                BUTTON, Icon.SHUFFLE, label("shuffle.on"), () -> dispatch.accept(new LibraryIntent.ToggleShuffle()));
        this.previous = IconButton.plain(
                BUTTON, Icon.PREVIOUS, label("previous"), () -> dispatch.accept(new LibraryIntent.Previous()));
        this.next = IconButton.plain(BUTTON, Icon.NEXT, label("next"), () -> dispatch.accept(new LibraryIntent.Next()));
        this.repeat = IconButton.plain(
                BUTTON, Icon.REPEAT, label("repeat.all"), () -> dispatch.accept(new LibraryIntent.CycleRepeat()));
        List<IconButton> controls = List.of(shuffle, previous, main, next, repeat);
        int controlsWidth = controls.stream().mapToInt(AbstractWidget::getWidth).sum() + GAP * (controls.size() - 1);
        int x = box.x() + (box.width() - controlsWidth) / 2;
        for (IconButton control : controls) {
            control.setPosition(x, box.y() + 4 + (MAIN - control.getHeight()) / 2);
            x += control.getWidth() + GAP;
        }
        IconButton volume = IconButton.soon(BUTTON, Icon.VOLUME, label("volume"));
        this.queue = IconButton.plain(BUTTON, Icon.QUEUE, label("up_next.show"), toggleUpNext);
        this.like = IconButton.plain(BUTTON, Icon.HEART, label("like"), this::pressLike);
        int middle = box.y() + (box.height() - BUTTON) / 2;
        volume.setPosition(box.right() - 8 - BUTTON, middle);
        queue.setPosition(volume.getX() - GAP - BUTTON, middle);
        like.setPosition(textX + infoWidth + 2, middle);
        SeekBar seek = new SeekBar(progress, font, state, dispatch);
        this.widgets = List.of(shuffle, previous, main, next, repeat, seek, queue, volume, like);
    }

    List<AbstractWidget> widgets() {
        return widgets;
    }

    /** Likes the track that plays, or takes its like back. */
    private void pressLike() {
        LibraryState current = state.get();
        Track playingTrack = current.nowPlaying();
        if (playingTrack != null) {
            dispatch.accept(
                    current.likes(playingTrack.id())
                            ? new LibraryIntent.Unlike(playingTrack.id())
                            : new LibraryIntent.Like(playingTrack.id()));
        }
    }

    /** Shows the buttons as the current state asks. Call it before the buttons draw. */
    void update() {
        LibraryState current = state.get();
        boolean holding = current.nowPlaying() != null;
        boolean playing = holding && !current.paused();
        main.show(playing ? Icon.PAUSE : Icon.PLAY, label(playing ? "pause" : "play"));
        boolean showing = upNextOpen.getAsBoolean();
        queue.setToggled(showing);
        queue.show(Icon.QUEUE, label(showing ? "up_next.hide" : "up_next.show"));
        previous.active = holding;
        Track playingTrack = current.nowPlaying();
        boolean liked = playingTrack != null && current.likes(playingTrack.id());
        like.active = holding;
        like.setToggled(liked);
        like.show(liked ? Icon.HEART_FILLED : Icon.HEART, label(liked ? "unlike" : "like"));
        next.active = holding || !current.upNext().queued().isEmpty();
        boolean shuffled = current.modes().shuffle();
        shuffle.setToggled(shuffled);
        shuffle.show(Icon.SHUFFLE, label(shuffled ? "shuffle.off" : "shuffle.on"));
        Repeat mode = current.modes().repeat();
        repeat.setToggled(mode != Repeat.OFF);
        switch (mode) {
            case OFF -> repeat.show(Icon.REPEAT, label("repeat.all"));
            case ALL -> repeat.show(Icon.REPEAT, label("repeat.one"));
            case ONE -> repeat.show(Icon.REPEAT_ONE, label("repeat.off"));
        }
    }

    /** Draws the playing track. Its composers and album light up under the pointer, since a click opens them. */
    void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawNowPlaying(graphics, state.get().nowPlaying(), mouseX, mouseY);
    }

    /** The page a click opens at a point: a composer or the album of the playing track, or null. */
    @Nullable
    TrackCollection linkAt(double x, double y) {
        for (Link link : links) {
            if (link.box().contains(x, y)) {
                return link.target();
            }
        }
        return null;
    }

    private void drawNowPlaying(GuiGraphicsExtractor graphics, @Nullable Track playing, int mouseX, int mouseY) {
        int coverX = box.x() + 8;
        int coverY = box.y() + (box.height() - COVER) / 2;
        Identifier cover = playing == null ? null : covers.of(playing.id());
        if (cover != null) {
            CoverArt.draw(graphics, cover, coverX, coverY, COVER);
        } else {
            graphics.fill(
                    coverX,
                    coverY,
                    coverX + COVER,
                    coverY + COVER,
                    Theme.withAlpha(Theme.ACCENT, playing == null ? 0x20 : 0x40));
            Icon.NOTE.drawCentered(
                    graphics, coverX, coverY, COVER, COVER, playing == null ? Theme.TEXT_FAINT : Theme.ACCENT);
        }
        graphics.outline(coverX, coverY, COVER, COVER, Theme.BORDER);
        int textX = coverX + COVER + 8;
        int width = infoWidth;
        String title = playing == null ? label("idle").getString() : playing.title();
        graphics.text(
                font,
                Paint.fit(font, title, width),
                textX,
                coverY + 3,
                playing == null ? Theme.TEXT_MUTED : Theme.TEXT,
                false);
        links = new ArrayList<>();
        if (playing == null) {
            graphics.text(
                    font,
                    Paint.fit(font, label("idle.hint").getString(), width),
                    textX,
                    coverY + 14,
                    Theme.TEXT_FAINT,
                    false);
        } else {
            drawDetail(graphics, detail(playing), textX, coverY + 14, width, mouseX, mouseY);
        }
    }

    /** Draws the composers and the album one part at a time, so each can be clicked, cut short where they run out. */
    private void drawDetail(
            GuiGraphicsExtractor graphics, List<Part> parts, int left, int y, int width, int mouseX, int mouseY) {
        int x = left;
        int right = left + width;
        for (Part part : parts) {
            String shown = part.text();
            if (x + font.width(shown) > right) {
                shown = Paint.fit(font, shown, right - x);
            }
            int partWidth = font.width(shown);
            if (partWidth == 0) {
                return;
            }
            TrackCollection target = part.target();
            Box box = new Box(x, y - 1, partWidth, font.lineHeight + 1);
            boolean hovered = target != null && box.contains(mouseX, mouseY);
            graphics.text(font, shown, x, y, hovered ? Theme.TEXT : Theme.TEXT_FAINT, false);
            if (target != null) {
                links.add(new Link(box, target));
                if (hovered) {
                    graphics.fill(x, y + font.lineHeight - 1, x + partWidth, y + font.lineHeight, Theme.TEXT);
                }
            }
            x += partWidth;
            if (x >= right) {
                return;
            }
        }
    }

    /**
     * Pauses or resumes the track. With none it plays the queue, and with nothing queued the library from its first
     * track.
     */
    private void pressMain() {
        LibraryState current = state.get();
        if (current.nowPlaying() != null) {
            dispatch.accept(new LibraryIntent.TogglePause());
            return;
        }
        if (!current.upNext().queued().isEmpty()) {
            dispatch.accept(new LibraryIntent.Next());
            return;
        }
        List<String> library = current.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .map(Track::id)
                .toList();
        if (!library.isEmpty()) {
            dispatch.accept(new LibraryIntent.PlayTrack(library.getFirst(), library));
        }
    }

    /** The composers and the album of a track, each leading to its page, with the separators between them. */
    private static List<Part> detail(Track track) {
        List<Part> parts = new ArrayList<>();
        for (Composer composer : track.composers()) {
            if (!parts.isEmpty()) {
                parts.add(new Part(", ", null));
            }
            parts.add(new Part(composer.name(), new TrackCollection.OfComposer(composer.id())));
        }
        Album album = track.album();
        if (album != null) {
            if (!parts.isEmpty()) {
                parts.add(new Part(" · ", null));
            }
            parts.add(new Part(album.title(), new TrackCollection.OfAlbum(album.id())));
        }
        return parts;
    }

    /** A piece of the line under the title, and the page it leads to, or null for a separator. */
    private record Part(String text, @Nullable TrackCollection target) {}

    /** Where a piece that leads to a page showed last. */
    private record Link(Box box, TrackCollection target) {}

    private static Component label(String control) {
        return Component.translatable("spoticraft.player.control." + control);
    }
}
