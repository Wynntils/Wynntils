/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.core.components.Services;
import java.util.List;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DownloadedPackSource.class)
public abstract class DownloadedPackSourceMixin {
    @ModifyArg(
            method = "startReload(Lnet/minecraft/client/resources/server/PackReloadConfig$Callbacks;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/resources/server/DownloadedPackSource;configureSource(Ljava/util/List;)Lnet/minecraft/server/packs/repository/RepositorySource;"),
            index = 0)
    private List<Pack> useDownloadedPreload(List<Pack> packs) {
        return Services.ResourcePack.useDownloadedPreload(packs);
    }
}
