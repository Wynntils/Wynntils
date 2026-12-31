/*
 * Copyright © Wynntils 2021-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback;
import org.lwjgl.sdl.SDL_ClipboardDataCallback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Platform;
import org.lwjgl.system.jni.JNINativeInterface;

public final class SystemUtils {
    private static final boolean USE_BMP = Platform.get() == Platform.WINDOWS;
    private static final String CLIPBOARD_IMAGE_TYPE = USE_BMP ? "image/bmp" : "image/png";

    private static final SDL_ClipboardDataCallback CLIPBOARD_DATA =
            SDL_ClipboardDataCallback.create((userdata, mimeType, size) -> {
                if (!CLIPBOARD_IMAGE_TYPE.equals(MemoryUtil.memUTF8Safe(mimeType))) return MemoryUtil.NULL;

                ByteBuffer data = MemoryUtil.memGlobalRefToObject(userdata);
                MemoryUtil.memPutAddress(size, data.remaining());
                return MemoryUtil.memAddress(data);
            });
    private static final SDL_ClipboardCleanupCallback CLIPBOARD_CLEANUP =
            SDL_ClipboardCleanupCallback.create(JNINativeInterface::DeleteGlobalRef);

    public static void copyImageToClipboard(BufferedImage image) throws IOException {
        ByteBuffer data = USE_BMP ? encodeBmpV5(image) : encodePng(image);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer types = stack.pointers(stack.UTF8(CLIPBOARD_IMAGE_TYPE));
            long ref = JNINativeInterface.NewGlobalRef(data);
            if (!SDLClipboard.SDL_SetClipboardData(CLIPBOARD_DATA, CLIPBOARD_CLEANUP, ref, types)) {
                throw new IOException(SDLError.SDL_GetError());
            }
        }
    }

    private static ByteBuffer encodePng(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", output)) {
            throw new IOException("Missing PNG image writer");
        }
        return ByteBuffer.allocateDirect(output.size())
                .put(output.toByteArray())
                .flip();
    }

    private static ByteBuffer encodeBmpV5(BufferedImage image) {
        // SDL strips the BMP file header and publishes CF_DIBV5 when it sees a 124-byte header.
        int fileHeaderSize = 14;
        int dibHeaderSize = 124;
        int pixelOffset = fileHeaderSize + dibHeaderSize;
        int width = image.getWidth();
        int height = image.getHeight();
        int pixelBytes = Math.multiplyExact(Math.multiplyExact(width, height), Integer.BYTES);
        ByteBuffer bmp = ByteBuffer.allocateDirect(Math.addExact(pixelOffset, pixelBytes))
                .order(ByteOrder.LITTLE_ENDIAN);

        bmp.putShort((short) 0x4D42); // BM
        bmp.putInt(bmp.capacity());
        bmp.putInt(0); // Reserved
        bmp.putInt(pixelOffset);

        bmp.putInt(dibHeaderSize);
        bmp.putInt(width);
        bmp.putInt(height);
        bmp.putShort((short) 1); // Planes
        bmp.putShort((short) 32); // Bits per pixel
        bmp.putInt(3); // BI_BITFIELDS
        bmp.putInt(pixelBytes);
        // Leave resolution, palette and unused color profile fields zeroed.
        bmp.position(fileHeaderSize + 40);
        bmp.putInt(0x00FF0000); // Red
        bmp.putInt(0x0000FF00); // Green
        bmp.putInt(0x000000FF); // Blue
        bmp.putInt(0xFF000000); // Alpha
        bmp.putInt(0x73524742); // LCS_sRGB
        bmp.position(fileHeaderSize + 108);
        bmp.putInt(4); // LCS_GM_IMAGES

        // Positive BMP heights store rows bottom-up. Little-endian ARGB integers give BGRA bytes.
        bmp.position(pixelOffset);
        int[] row = new int[width];
        for (int y = height - 1; y >= 0; y--) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int pixel : row) {
                bmp.putInt(pixel);
            }
        }
        return bmp.flip();
    }

    public static CompletableFuture<NativeImage> createImage(GpuTexture texture) {
        CompletableFuture<NativeImage> future = new CompletableFuture<>();

        int textureWidth = texture.getWidth(0);
        int textureHeight = texture.getHeight(0);

        if (texture.getFormat() != GpuFormat.RGBA8_UNORM) {
            throw new IllegalStateException("Tried to copy non-compatible texture into image");
        }

        GpuBuffer gpuBuffer = RenderSystem.getDevice()
                .createBuffer(
                        () -> "Wynntils SystemUtils#createImage buffer",
                        GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
                        4 * textureWidth * textureHeight);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(texture, gpuBuffer, 0, 0);
        RenderSystem.queueFencedTask(() -> {
            try (GpuBufferSlice.MappedView mappedView = gpuBuffer.map(true, false)) {
                NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, textureWidth, textureHeight, false);

                long stride = 4L * textureWidth;
                long srcBuf = MemoryUtil.memAddress(mappedView.data());
                long dstBuf = nativeImage.getPointer();

                long src = srcBuf;
                long dst = dstBuf + stride * (textureHeight - 1);

                for (int y = 0; y < textureHeight; y++) {
                    MemoryUtil.memCopy(src, dst, stride);
                    src += stride;
                    dst -= stride;
                }

                future.complete(nativeImage);
            }

            gpuBuffer.close();
        });

        return future;
    }

    public static BufferedImage createScreenshot(NativeImage image) {
        BufferedImage bi = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                bi.setRGB(x, y, image.getPixel(x, y));
            }
        }

        return bi;
    }

    public static int getMemUsed() {
        return (int) ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024));
    }

    public static int getMemMax() {
        return (int) (Runtime.getRuntime().maxMemory() / (1024 * 1024));
    }
}
