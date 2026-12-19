/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wynntils.core.WynntilsMod;
import com.wynntils.utils.mc.McUtils;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class ExternalTextureUtils {
    private static final AtomicInteger UPLOAD_COUNTER = new AtomicInteger();

    private ExternalTextureUtils() {}

    /**
     * Provides a unique identifier to avoid race conditions and non-unique
     * IDs from different providers overwriting each other.
     */
    public static Identifier uniqueIdentifier(String path) {
        return Identifier.fromNamespaceAndPath(WynntilsMod.MOD_ID, path + "/" + UPLOAD_COUNTER.incrementAndGet());
    }

    /**
     * Registers a texture under the given identifier.
     */
    public static void register(Identifier identifier, TextureResources texture) {
        McUtils.mc().getTextureManager().registerProvider(identifier, new ExternalTextureProvider(texture));
    }

    /**
     * Releases a texture from the texture manager and frees it from memory.
     */
    public static void release(Identifier identifier, TextureResources texture) {
        Runnable release = () -> {
            McUtils.mc().getTextureManager().release(identifier);
            texture.close();
        };

        if (RenderSystem.isOnRenderThread()) {
            release.run();
        } else {
            McUtils.mc().execute(release);
        }
    }
}
