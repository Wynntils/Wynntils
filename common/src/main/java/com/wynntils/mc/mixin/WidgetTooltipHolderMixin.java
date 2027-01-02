/*
 * Copyright © Wynntils 2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.mc.extension.GuiGraphicsExtractorExtension;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(WidgetTooltipHolder.class)
public abstract class WidgetTooltipHolderMixin {
    @ModifyVariable(
            method =
                    "refreshTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V",
            at = @At("HEAD"),
            argsOnly = true)
    private ScreenRectangle widgetRectangleToRealSpace(ScreenRectangle rectangle, GuiGraphicsExtractor guiGraphics) {
        return ((GuiGraphicsExtractorExtension) guiGraphics).wynntils$contentToRealSpace(rectangle);
    }
}
