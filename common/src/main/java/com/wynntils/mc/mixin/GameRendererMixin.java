/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.RegisterPictureInPictureRenderersEvent;
import com.wynntils.mc.extension.GameRendererExtension;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
public class GameRendererMixin implements GameRendererExtension {
    @Unique
    private RenderTarget wynntils_overridenRenderTarget;

    @ModifyArg(
            method = "<init>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/render/GuiRenderer;<init>(Lnet/minecraft/client/renderer/state/gui/GuiRenderState;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;Ljava/util/List;)V"),
            index = 2)
    private List<PictureInPictureRenderer<?>> registerRenderers(List<PictureInPictureRenderer<?>> vanilla) {
        List<PictureInPictureRenderer<?>> renderers = new ArrayList<>(vanilla);
        MixinHelper.postAlways(new RegisterPictureInPictureRenderersEvent(renderers));
        return renderers;
    }

    @WrapMethod(method = "mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;")
    private RenderTarget mainRenderTarget(Operation<RenderTarget> operation) {
        if (this.wynntils_overridenRenderTarget != null) {
            return this.wynntils_overridenRenderTarget;
        }

        return operation.call();
    }

    @Override
    public void wynntils$setOverridenRenderTarget(RenderTarget renderTarget) {
        this.wynntils_overridenRenderTarget = renderTarget;
    }
}
