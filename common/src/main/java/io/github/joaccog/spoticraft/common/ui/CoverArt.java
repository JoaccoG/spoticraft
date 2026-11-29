package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.joaccog.spoticraft.common.Spoticraft;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.sources.TrackCovers;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The covers the player shows, as textures. A cover loads on a thread of its own the first time it is asked for, and
 * until then the player shows its note. Only imported tracks have covers so far, since the game's albums wait for
 * original art. A track's ID is the hash of its file, so its cover never changes and stays until the textures run
 * over {@link #KEPT}. Call it on the game's thread.
 */
@Singleton
public final class CoverArt {
    /** How many covers stay loaded. The ones used least lately go first. */
    static final int KEPT = 128;

    private final TrackCovers covers;
    private final ExecutorService loader = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("spoticraft-covers").daemon().factory());
    private final Map<String, Identifier> loaded = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Identifier> eldest) {
            if (size() <= KEPT) {
                return false;
            }
            Minecraft.getInstance().getTextureManager().release(eldest.getValue());
            return true;
        }
    };
    private final Set<String> loading = new HashSet<>();
    private final Set<String> missing = new HashSet<>();

    @Inject
    CoverArt(TrackCovers covers) {
        this.covers = covers;
    }

    /** The texture of a track's cover, or null while it loads or when the track has none. */
    public @Nullable Identifier of(String trackId) {
        if (!imported(trackId)) {
            return null;
        }
        Identifier texture = loaded.get(trackId);
        if (texture == null && !missing.contains(trackId) && loading.add(trackId)) {
            loader.execute(() -> load(trackId));
        }
        return texture;
    }

    /**
     * The cover of an album: the cover of its first track that has one. Its tracks load one at a time, so an album
     * without covers costs one file at a time.
     */
    public @Nullable Identifier ofAlbum(List<Track> tracks) {
        for (Track track : tracks) {
            Identifier texture = of(track.id());
            if (texture != null) {
                return texture;
            }
            if (imported(track.id()) && !missing.contains(track.id())) {
                return null;
            }
        }
        return null;
    }

    /** Whether a track comes from the player's own music, whose IDs start with its source. */
    private static boolean imported(String trackId) {
        return trackId.startsWith(ImportedMusic.SOURCE_ID + ":");
    }

    /** Draws a cover's texture as a square. */
    static void draw(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size) {
        graphics.blit(texture, x, y, x + size, y + size, 0, 1, 0, 1);
    }

    private void load(String trackId) {
        NativeImage image = null;
        try {
            Optional<byte[]> cover = covers.cover(trackId);
            if (cover.isPresent()) {
                image = CoverImage.decode(cover.get());
            }
        } catch (IOException | RuntimeException e) {
            // A cover that cannot be read leaves the note in its place.
        }
        NativeImage decoded = image;
        Minecraft.getInstance().execute(() -> loaded(trackId, decoded));
    }

    private void loaded(String trackId, @Nullable NativeImage image) {
        loading.remove(trackId);
        if (image == null) {
            missing.add(trackId);
            return;
        }
        Identifier texture = Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "cover/" + trackId.replace(':', '/'));
        Minecraft.getInstance()
                .getTextureManager()
                .register(texture, new DynamicTexture(() -> "Spoticraft cover " + trackId, image));
        loaded.put(trackId, texture);
    }
}
