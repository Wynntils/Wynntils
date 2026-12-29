/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.ChatComponentExtractEvent;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The ChatComponent.LineConsumer inside ChatComponent#render
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$1")
public abstract class ChatComponentTextMixin {
    @Unique
    private GuiMessage.Line wynntils$currentLine;

    @Inject(method = "accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V", at = @At("HEAD"))
    private void captureLine(GuiMessage.Line line, int lineIndex, float alpha, CallbackInfo ci) {
        this.wynntils$currentLine = line;
    }

    @WrapOperation(
            method = "accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;handleMessage(IFLnet/minecraft/util/FormattedCharSequence;)Z"))
    private boolean wrapHandleMessage(
            ChatComponent.ChatGraphicsAccess access,
            int y,
            float opacity,
            FormattedCharSequence text,
            Operation<Boolean> original) {
        GuiGraphicsExtractor graphics = null;

        if (access instanceof ChatComponent.DrawingBackgroundGraphicsAccess bg) {
            graphics = bg.graphics;
        } else if (access instanceof ChatComponent.DrawingFocusedGraphicsAccess fg) {
            graphics = fg.graphics;
        }

        if (graphics != null && this.wynntils$currentLine != null) {
            MixinHelper.post(new ChatComponentExtractEvent.Text(
                    graphics, this.wynntils$currentLine, McUtils.mc().font, y, ARGB.white(opacity)));
        }

        return original.call(access, y, opacity, text);
    }
}
