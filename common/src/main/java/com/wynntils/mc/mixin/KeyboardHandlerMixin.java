/*
 * Copyright © Wynntils 2021-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.KeyInputEvent;
import com.wynntils.mc.event.KeyMappingEvent;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"), cancellable = true)
    private void keyPressPre(long handle, int action, KeyEvent event, CallbackInfo ci) {
        KeyInputEvent keyInputEvent = new KeyInputEvent(event, action);
        MixinHelper.post(keyInputEvent);
        if (keyInputEvent.isCanceled()) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "keyPress",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V"))
    private void onKeyMappingSet(InputConstants.Key key, boolean state, Operation<Void> original) {
        KeyMappingEvent event =
                new KeyMappingEvent(key, state ? KeyMappingEvent.Operation.SET : KeyMappingEvent.Operation.UNSET);
        MixinHelper.post(event);

        if (!event.isCanceled()) {
            original.call(key, state);
        }
    }

    @WrapOperation(
            method = "keyPress",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    private void onKeyMappingClick(InputConstants.Key key, Operation<Void> original) {
        KeyMappingEvent event = new KeyMappingEvent(key, KeyMappingEvent.Operation.CLICK);
        MixinHelper.post(event);

        if (!event.isCanceled()) {
            original.call(key);
        }
    }
}
