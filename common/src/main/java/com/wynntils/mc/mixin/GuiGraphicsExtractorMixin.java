/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.ItemCooldownExtractEvent;
import com.wynntils.mc.event.ItemCountOverlayExtractEvent;
import com.wynntils.mc.event.TooltipExtractEvent;
import com.wynntils.mc.extension.GuiGraphicsExtractorExtension;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fc;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements GuiGraphicsExtractorExtension {
    @Unique
    private double wynntils$wynntilsContentScale = 1.0;

    @Inject(
            method =
                    "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
            at = @At("HEAD"))
    private void tooltipPre(
            Font font,
            List<ClientTooltipComponent> lines,
            int xo,
            int yo,
            ClientTooltipPositioner positioner,
            Identifier style,
            int linesBeforeExtraSpace,
            CallbackInfo ci) {
        MixinHelper.post(
                new TooltipExtractEvent.Pre((GuiGraphicsExtractor) (Object) this, lines, linesBeforeExtraSpace));
    }

    @WrapOperation(
            method =
                    "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
    private Vector2ic wrapTooltipPositioning(
            ClientTooltipPositioner instance,
            int screenWidth,
            int screenHeight,
            int mouseX,
            int mouseY,
            int tooltipWidth,
            int tooltipHeight,
            Operation<Vector2ic> operation) {
        TooltipExtractEvent.Position event = new TooltipExtractEvent.Position((GuiGraphicsExtractor) (Object) this);
        MixinHelper.post(event);

        ClientTooltipPositioner positioner = event.getPositioner() != null ? event.getPositioner() : instance;
        return operation.call(positioner, screenWidth, screenHeight, mouseX, mouseY, tooltipWidth, tooltipHeight);
    }

    @Inject(
            method =
                    "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
            at = @At("RETURN"))
    private void tooltipPost(
            Font font,
            List<ClientTooltipComponent> lines,
            int xo,
            int yo,
            ClientTooltipPositioner positioner,
            Identifier style,
            int linesBeforeExtraSpace,
            CallbackInfo ci) {
        MixinHelper.post(new TooltipExtractEvent.Post((GuiGraphicsExtractor) (Object) this));
    }

    @ModifyVariable(
            method =
                    "itemCount(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD"),
            argsOnly = true,
            name = "overrideItemCount")
    private String itemCountPre(
            String overrideItemCount,
            Font font,
            ItemStack itemStack,
            int x,
            int y,
            String ignored,
            @Share("wynntilsCountOverlayColor") LocalIntRef wynntilsCountOverlayColor) {
        if (!MixinHelper.onWynncraft()) {
            wynntilsCountOverlayColor.set(0xFFFFFFFF);
            return overrideItemCount;
        }

        String count = (itemStack.getCount() == 1) ? null : String.valueOf(itemStack.getCount());
        String countString = (overrideItemCount == null) ? count : overrideItemCount;

        ItemCountOverlayExtractEvent event = new ItemCountOverlayExtractEvent(itemStack, countString, 0xFFFFFFFF);
        MixinHelper.post(event);
        wynntilsCountOverlayColor.set(event.getCountColor());

        return event.getCountString();
    }

    @Inject(
            method = "itemCooldown(Lnet/minecraft/world/item/ItemStack;II)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(Lnet/minecraft/client/gui/GuiPipeline;IIIII)V"),
            cancellable = true)
    private void itemCooldownPre(ItemStack itemStack, int x, int y, CallbackInfo ci) {
        ItemCooldownExtractEvent event = new ItemCooldownExtractEvent(itemStack);
        MixinHelper.post(event);

        if (event.isCanceled()) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method =
                    "itemCount(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void changeCountOverlayColor(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            String str,
            int x,
            int y,
            int color,
            boolean dropShadow,
            Operation<Void> original,
            @Share("wynntilsCountOverlayColor") LocalIntRef wynntilsCountOverlayColor) {
        original.call(guiGraphics, font, str, x, y, wynntilsCountOverlayColor.get(), dropShadow);
    }

    @Override
    @Unique
    public void wynntils$setContentScale(double contentScale) {
        wynntils$wynntilsContentScale = contentScale;
    }

    @Override
    @Unique
    public ScreenRectangle wynntils$contentToRealSpace(ScreenRectangle rectangle) {
        int left = wynntils$contentToRealSpace(rectangle.left());
        int top = wynntils$contentToRealSpace(rectangle.top());

        return new ScreenRectangle(
                left,
                top,
                wynntils$contentToRealSpace(rectangle.right()) - left,
                wynntils$contentToRealSpace(rectangle.bottom()) - top);
    }

    @ModifyReturnValue(
            method = {"mouseX()I", "mouseY()I"},
            at = @At("RETURN"))
    private int mouseToContentSpace(int original) {
        return (int) Math.floor(original / wynntils$wynntilsContentScale);
    }

    // Scissors are whole GUI pixels, and rounding a scaled one down cuts off the right and bottom edge of the content
    @WrapOperation(
            method = "enableScissor(IIII)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/navigation/ScreenRectangle;transformAxisAligned(Lorg/joml/Matrix3x2fc;)Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    private ScreenRectangle roundContentScissorOutwards(
            ScreenRectangle rectangle, Matrix3x2fc pose, Operation<ScreenRectangle> original) {
        if (wynntils$wynntilsContentScale == 1.0) return original.call(rectangle, pose);

        return rectangle.transformMaxBounds(pose);
    }

    // The scissor stack is in real GUI space, but the mouse position is in content space
    @WrapOperation(
            method = "containsPointInScissor(II)Z",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack;containsPoint(II)Z"))
    private boolean scaleContentScissorHover(
            GuiGraphicsExtractor.ScissorStack stack, int x, int y, Operation<Boolean> original) {
        return original.call(stack, wynntils$contentToRealSpace(x), wynntils$contentToRealSpace(y));
    }

    // Deferred tooltips are drawn after the content scale has been reset, so they have to be in real GUI space
    @ModifyVariable(
            method =
                    "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZI)V",
            at = @At("HEAD"),
            argsOnly = true,
            name = "xo")
    private int deferredTooltipXToRealSpace(int xo) {
        return wynntils$contentToRealSpace(xo);
    }

    @ModifyVariable(
            method =
                    "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZI)V",
            at = @At("HEAD"),
            argsOnly = true,
            name = "yo")
    private int deferredTooltipYToRealSpace(int yo) {
        return wynntils$contentToRealSpace(yo);
    }

    @Unique
    private int wynntils$contentToRealSpace(int coordinate) {
        return (int) Math.floor(coordinate * wynntils$wynntilsContentScale);
    }
}
