/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.core.consumers.atlas.WynntilsAtlasManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AtlasManager.class)
public class AtlasManagerMixin {
    @Shadow
    @Final
    @Mutable
    private static List<AtlasManager.AtlasConfig> KNOWN_ATLASES;

    // We assume here that our WynntilsAtlasManager loads earlier than Minecrafts AtlasManager
    @Inject(method = "<init>", at = @At("HEAD"))
    private static void addAtlas(TextureManager textureManager, int maxMipmapLevels, CallbackInfo ci) {
        List<AtlasManager.AtlasConfig> atlases = new ArrayList<>(KNOWN_ATLASES);

        atlases.addAll(WynntilsAtlasManager.ATLASES);

        KNOWN_ATLASES = List.copyOf(atlases);
    }
}
