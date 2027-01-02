/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.ChatComponentClickedEvent;
import com.wynntils.mc.event.ChatScreenKeyTypedEvent;
import com.wynntils.mc.event.ChatScreenSendEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        ChatScreenKeyTypedEvent chatScreenKeyTypedEvent = new ChatScreenKeyTypedEvent(event);
        MixinHelper.post(chatScreenKeyTypedEvent);
        if (chatScreenKeyTypedEvent.isCanceled()) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }

    @Inject(
            method = "handleComponentClicked(Lnet/minecraft/network/chat/Style;Z)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void onComponentClicked(Style clicked, boolean allowInsertions, CallbackInfoReturnable<Boolean> cir) {
        ChatComponentClickedEvent event = new ChatComponentClickedEvent(clicked, allowInsertions);
        MixinHelper.post(event);

        if (event.isCanceled()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "handleChatInput(Ljava/lang/String;Z)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientPacketListener;sendChat(Ljava/lang/String;)V"),
            cancellable = true)
    private void onPlayerChatSend(String msg, boolean addToRecent, CallbackInfo ci) {
        ChatScreenSendEvent event = new ChatScreenSendEvent(msg, addToRecent);
        MixinHelper.post(event);
        if (event.isCanceled()) {
            ci.cancel();
        }
    }
}
