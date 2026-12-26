/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.wynntils.services.map.MapTexture;
import com.wynntils.utils.render.ExternalTextureUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * One GPU mask texture per map tile, one texel per chunk, red = how clear the chunk is. Sampled with LINEAR filtering
 * by FOG_MASK_PIPELINE so fog fades over a chunk. Masks are rebuilt lazily whenever {@link #invalidate()} was called.
 */
public final class FogMasks {
    private static final int CHUNK_SIZE = 16;
    // One chunk of padding on every side, filled from neighbouring tiles' chunks, so the fade is
    // continuous across tile seams instead of clamping at each tile's edge
    public static final int PADDING_BLOCKS = CHUNK_SIZE;

    private final Map<Identifier, Identifier> identifiers = new HashMap<>();
    private final Map<Identifier, TextureResources> masks = new HashMap<>();
    private final Map<Identifier, Integer> builtVersions = new HashMap<>();

    private int version = 0;

    public void invalidate() {
        version++;
    }

    public void release() {
        masks.forEach(ExternalTextureUtils::release);
        identifiers.clear();
        masks.clear();
        builtVersions.clear();
    }

    /** @param isAnimating whether the mask changes every frame, so it can't be reused from the last one */
    public Identifier maskFor(MapTexture map, ChunkVisibility visibility, boolean isAnimating) {
        Identifier identifier =
                identifiers.computeIfAbsent(map.identifier(), _ -> ExternalTextureUtils.uniqueIdentifier("fog"));
        if (isAnimating || builtVersions.getOrDefault(identifier, -1) != version) {
            try (NativeImage pixels =
                    new NativeImage(maskSize(map.getTextureWidth()), maskSize(map.getTextureHeight()), false)) {
                fill(pixels, map, visibility);
                TextureResources mask = masks.get(identifier);
                if (mask == null) {
                    masks.put(identifier, register(identifier, pixels));
                } else {
                    pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), mask.texture());
                }
            }
            builtVersions.put(identifier, version);
        }
        return identifier;
    }

    private static int maskSize(int blocks) {
        return Math.ceilDiv(blocks, CHUNK_SIZE) + 2;
    }

    private static TextureResources register(Identifier identifier, NativeImage pixels) {
        TextureResources mask = TextureResources.from2dImage(
                identifier::toString, pixels, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        ExternalTextureUtils.register(identifier, mask);
        return mask;
    }

    private static void fill(NativeImage pixels, MapTexture map, ChunkVisibility visibility) {
        // Mask texels line up with the tile only when its origin and size are chunk-aligned, which every tile in
        // maps.json is; MapRenderer relies on the same alignment when it pads the tile UVs
        assert map.getX1() % CHUNK_SIZE == 0 && map.getZ1() % CHUNK_SIZE == 0;
        assert map.getTextureWidth() % CHUNK_SIZE == 0 && map.getTextureHeight() % CHUNK_SIZE == 0;
        int firstChunkX = Math.floorDiv(map.getX1(), CHUNK_SIZE) - 1;
        int firstChunkZ = Math.floorDiv(map.getZ1(), CHUNK_SIZE) - 1;
        for (int z = 0; z < pixels.getHeight(); z++) {
            for (int x = 0; x < pixels.getWidth(); x++) {
                int red = Math.round(visibility.of(firstChunkX + x, firstChunkZ + z) * 255);
                pixels.setPixelABGR(x, z, 0xFF000000 | red);
            }
        }
    }

    @FunctionalInterface
    public interface ChunkVisibility {
        /** From 0 (fogged) to 1 (clear). */
        float of(int chunkX, int chunkZ);
    }
}
