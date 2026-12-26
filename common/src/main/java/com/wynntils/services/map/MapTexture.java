/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.wynntils.utils.render.ExternalTextureUtils;
import com.wynntils.utils.type.BoundingBox;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public class MapTexture {
    private final NativeImage texture;

    private Identifier mapIdentifier;
    private TextureResources gpuTexture;
    private boolean closed = false;

    private final String name;
    private final boolean mainArea;

    private final int x1;
    private final int z1;
    private final int x2;
    private final int z2;

    private final int textureWidth;
    private final int textureHeight;

    public MapTexture(String name, NativeImage texture, boolean mainArea, int x1, int z1, int x2, int z2) {
        this.name = name;
        this.texture = texture;
        this.mainArea = mainArea;
        this.x1 = x1;
        this.z1 = z1;
        this.x2 = x2;
        this.z2 = z2;
        this.textureWidth = texture.getWidth();
        this.textureHeight = texture.getHeight();

        assert (x2 - x1 + 1 == textureWidth);
        assert (z2 - z1 + 1 == textureHeight);
    }

    public Identifier identifier() {
        if (closed) return MissingTextureAtlasSprite.getLocation();

        if (gpuTexture == null) {
            try (texture) {
                GpuSampler sampler = RenderSystem.getSamplerCache()
                        .getSampler(
                                AddressMode.CLAMP_TO_EDGE,
                                AddressMode.CLAMP_TO_EDGE,
                                FilterMode.NEAREST,
                                FilterMode.NEAREST,
                                false);
                gpuTexture = TextureResources.from2dImage(() -> name, texture, sampler);
                mapIdentifier = ExternalTextureUtils.uniqueIdentifier("maps/" + name);
                ExternalTextureUtils.register(mapIdentifier, gpuTexture);
            }
        }

        return mapIdentifier;
    }

    public void close() {
        if (closed) return;
        closed = true;

        if (gpuTexture != null) {
            ExternalTextureUtils.release(mapIdentifier, gpuTexture);
            gpuTexture = null;
        } else {
            texture.close();
        }
    }

    public boolean isMainArea() {
        return mainArea;
    }

    public float getTextureXPosition(double posX) {
        return (float) (posX - x1);
    }

    public float getTextureZPosition(double posZ) {
        return (float) (posZ - z1);
    }

    public int getWorldXPosition(double textureX) {
        return (int) Math.round(textureX + x1);
    }

    public int getWorldZPosition(double textureY) {
        return (int) Math.round(textureY + z1);
    }

    public int getX1() {
        return x1;
    }

    public int getZ1() {
        return z1;
    }

    public int getX2() {
        return x2;
    }

    public int getZ2() {
        return z2;
    }

    public BoundingBox getBox() {
        return new BoundingBox(x1, z1, x2, z2);
    }

    public int getTextureHeight() {
        return textureHeight;
    }

    public int getTextureWidth() {
        return textureWidth;
    }
}
