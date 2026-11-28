package io.github.joaccog.spoticraft.common.ui;

import java.nio.ByteBuffer;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileCallbackI;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;

/**
 * Opens the system's own dialogs to pick music files or folders. The game's window runs on SDL, which offers them. The
 * dialog may answer on another thread, so the picked paths reach the game's main thread. Picking nothing gives no
 * call at all.
 */
final class MusicPicker {
    /** The extensions of the formats Spoticraft plays, as SDL's filter takes them. */
    private static final String MUSIC = "mp3;flac;ogg;wav";

    private MusicPicker() {}

    /** Lets the player pick music files. */
    static void pickFiles(String filterName, Consumer<List<Path>> picked) {
        ByteBuffer name = MemoryUtil.memUTF8(filterName);
        ByteBuffer pattern = MemoryUtil.memUTF8(MUSIC);
        SDL_DialogFileFilter.Buffer filters = SDL_DialogFileFilter.calloc(1);
        filters.get(0).set(name, pattern);
        Answer answer = new Answer(picked, () -> {
            filters.free();
            MemoryUtil.memFree(name);
            MemoryUtil.memFree(pattern);
        });
        SDLDialog.SDL_ShowOpenFileDialog(
                answer.callback, MemoryUtil.NULL, window(), filters, (CharSequence) null, true);
    }

    /** Lets the player pick folders. */
    static void pickFolders(Consumer<List<Path>> picked) {
        Answer answer = new Answer(picked, () -> {});
        SDLDialog.SDL_ShowOpenFolderDialog(answer.callback, MemoryUtil.NULL, window(), (CharSequence) null, true);
    }

    private static long window() {
        return Minecraft.getInstance().getWindow().handle();
    }

    /**
     * Waits for a dialog's answer. It frees the native memory the dialog used once the answer is back on the main
     * thread, since the dialog may read it until it answers.
     */
    private static final class Answer implements SDL_DialogFileCallbackI {
        private final Consumer<List<Path>> picked;
        private final Runnable free;
        private final SDL_DialogFileCallback callback;

        Answer(Consumer<List<Path>> picked, Runnable free) {
            this.picked = picked;
            this.free = free;
            this.callback = SDL_DialogFileCallback.create(this);
        }

        @Override
        public void invoke(long userdata, long list, int filter) {
            List<Path> paths = paths(list);
            Minecraft.getInstance().execute(() -> {
                free.run();
                callback.free();
                if (!paths.isEmpty()) {
                    picked.accept(paths);
                }
            });
        }

        /** Reads the list of picked paths, which ends with a null pointer. An error gives a null list. */
        private static List<Path> paths(long list) {
            List<Path> paths = new ArrayList<>();
            if (list == MemoryUtil.NULL) {
                return paths;
            }
            for (int at = 0; ; at++) {
                long entry = MemoryUtil.memGetAddress(list + (long) at * Pointer.POINTER_SIZE);
                if (entry == MemoryUtil.NULL) {
                    return paths;
                }
                @Nullable Path path = path(MemoryUtil.memUTF8(entry));
                if (path != null) {
                    paths.add(path);
                }
            }
        }

        private static @Nullable Path path(String text) {
            try {
                return Path.of(text);
            } catch (InvalidPathException e) {
                return null;
            }
        }
    }
}
