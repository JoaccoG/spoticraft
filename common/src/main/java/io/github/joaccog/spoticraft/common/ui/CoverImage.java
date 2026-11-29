package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Decodes a cover into a small square image. It uses stb_image, which the game ships and which reads PNG, JPEG and the
 * other formats covers come in. The game's own reader takes PNG only.
 */
final class CoverImage {
    /** The side of a cover in pixels, enough for the largest cover the player draws at the largest GUI scale. */
    static final int SIZE = 96;

    private static final int RGBA = 4;

    private CoverImage() {}

    static NativeImage decode(byte[] data) throws IOException {
        ByteBuffer encoded = MemoryUtil.memAlloc(data.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            encoded.put(data).flip();
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            IntBuffer channels = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(encoded, width, height, channels, RGBA);
            if (pixels == null) {
                throw new IOException("Not a picture Spoticraft can read: " + STBImage.stbi_failure_reason());
            }
            try {
                int[] argb = new int[width.get(0) * height.get(0)];
                for (int pixel = 0; pixel < argb.length; pixel++) {
                    int at = pixel * RGBA;
                    argb[pixel] = (pixels.get(at + 3) & 0xFF) << 24
                            | (pixels.get(at) & 0xFF) << 16
                            | (pixels.get(at + 1) & 0xFF) << 8
                            | (pixels.get(at + 2) & 0xFF);
                }
                return image(CoverPixels.fit(argb, width.get(0), height.get(0), SIZE));
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        } finally {
            MemoryUtil.memFree(encoded);
        }
    }

    private static NativeImage image(int[] square) {
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                image.setPixel(x, y, square[y * SIZE + x]);
            }
        }
        return image;
    }
}
