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
import java.awt.image.RenderedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback;
import org.lwjgl.sdl.SDL_ClipboardDataCallback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.jni.JNINativeInterface;

public final class SystemUtils {
    private static final SDL_ClipboardDataCallback CLIPBOARD_DATA =
            SDL_ClipboardDataCallback.create((userdata, mimeType, size) -> {
                if (!"image/png".equals(MemoryUtil.memUTF8Safe(mimeType))) return MemoryUtil.NULL;

                ByteBuffer png = MemoryUtil.memGlobalRefToObject(userdata);
                MemoryUtil.memPutAddress(size, png.remaining());
                return MemoryUtil.memAddress(png);
            });
    private static final SDL_ClipboardCleanupCallback CLIPBOARD_CLEANUP =
            SDL_ClipboardCleanupCallback.create(JNINativeInterface::DeleteGlobalRef);

    public static void copyImageToClipboard(RenderedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", output)) {
            throw new IOException("Missing PNG image writer");
        }
        ByteBuffer pngBuffer = ByteBuffer.allocateDirect(output.size())
                .put(output.toByteArray())
                .flip();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer types = stack.pointers(stack.UTF8("image/png"));

            long ref = JNINativeInterface.NewGlobalRef(pngBuffer);
            if (!SDLClipboard.SDL_SetClipboardData(CLIPBOARD_DATA, CLIPBOARD_CLEANUP, ref, types)) {
                throw new IOException(SDLError.SDL_GetError());
            }
        }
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
