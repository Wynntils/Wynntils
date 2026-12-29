/*
 * Copyright © Wynntils 2021-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.ContainerCloseEvent;
import com.wynntils.mc.event.ContainerContentsExtractEvent;
import com.wynntils.mc.event.ContainerLabelExtractEvent;
import com.wynntils.mc.event.InventoryKeyPressEvent;
import com.wynntils.mc.event.InventoryMouseClickedEvent;
import com.wynntils.screens.base.TextboxScreen;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Shadow
    public abstract SlotWidget getHoveredSlot();

    @Inject(method = "extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"))
    private void extractContentsPost(GuiGraphicsExtractor graphics, CallbackInfo info) {
        MixinHelper.post(new ContainerContentsExtractEvent((AbstractContainerScreen<?>) (Object) this, graphics));
    }

    @WrapOperation(
            method = "extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
                            ordinal = 0))
    private void extractContainerLabel(
            GuiGraphicsExtractor instance,
            Font font,
            Component str,
            int x,
            int y,
            int color,
            boolean dropShadow,
            Operation<Void> original) {
        ContainerLabelExtractEvent.ContainerLabel event = new ContainerLabelExtractEvent.ContainerLabel(
                (AbstractContainerScreen<?>) (Object) this, instance, color, x, y, str);
        MixinHelper.post(event);

        if (event.isCanceled()) return;

        original.call(instance, font, event.getContainerLabel(), x, y, event.getColor(), dropShadow);
    }

    @WrapOperation(
            method = "extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
                            ordinal = 1))
    private void extractInventoryLabel(
            GuiGraphicsExtractor instance,
            Font font,
            Component str,
            int x,
            int y,
            int color,
            boolean dropShadow,
            Operation<Void> original) {
        ContainerLabelExtractEvent.InventoryLabel event = new ContainerLabelExtractEvent.InventoryLabel(
                (AbstractContainerScreen<?>) (Object) this, instance, color, x, y, str);
        MixinHelper.post(event);

        if (event.isCanceled()) return;

        original.call(instance, font, event.getInventoryLabel(), x, y, event.getColor(), dropShadow);
    }

    @Inject(method = "keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z", at = @At("HEAD"), cancellable = true)
    private void keyPressedPre(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        InventoryKeyPressEvent inventoryKeyPressEvent = new InventoryKeyPressEvent(event, this.getHoveredSlot());
        MixinHelper.post(inventoryKeyPressEvent);
        if (inventoryKeyPressEvent.isCanceled()) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }

    @Inject(
            method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void mousePressedPre(MouseButtonEvent event, boolean isDoubleClick, CallbackInfoReturnable<Boolean> cir) {
        InventoryMouseClickedEvent inventoryMouseClickedEvent =
                new InventoryMouseClickedEvent(event, isDoubleClick, this.getHoveredSlot());
        MixinHelper.post(inventoryMouseClickedEvent);
        if (inventoryMouseClickedEvent.isCanceled()) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }

    @Inject(method = "mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z", at = @At("RETURN"))
    private void mouseDraggedPre(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        TextInputBoxWidget focusedTextInput = ((TextboxScreen) this).wynntils$getFocusedTextInput();

        if (focusedTextInput != null) {
            focusedTextInput.mouseDragged(event, dx, dy);
        }
    }

    @Inject(method = "mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z", at = @At("RETURN"))
    private void mouseReleasedPre(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        TextInputBoxWidget focusedTextInput = ((TextboxScreen) this).wynntils$getFocusedTextInput();

        if (focusedTextInput != null) {
            focusedTextInput.mouseReleased(event);
        }
    }

    @Inject(method = "onClose()V", at = @At("HEAD"), cancellable = true)
    private void onCloseContainerPre(CallbackInfo ci) {
        ContainerCloseEvent.Pre event = new ContainerCloseEvent.Pre();
        MixinHelper.post(event);
        if (event.isCanceled()) {
            ci.cancel();
        }
    }

    @Inject(method = "onClose()V", at = @At("RETURN"))
    private void onCloseContainerPost(CallbackInfo ci) {
        MixinHelper.post(new ContainerCloseEvent.Post());
    }
}
