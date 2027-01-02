/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.core.events.MixinHelper;
import com.wynntils.mc.event.ItemSwapHandsEvent;
import com.wynntils.mc.event.SetCarriedItemEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public class AbstractContainerMenuMixin {
    @Shadow
    private ItemStack carried;

    @Inject(
            method =
                    "doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void doClickPre(
            int slotIndex, int buttonNum, ContainerInput containerInput, Player player, CallbackInfo ci) {
        if (containerInput == ContainerInput.SWAP) {
            ItemSwapHandsEvent event = new ItemSwapHandsEvent();
            MixinHelper.post(event);
            if (event.isCanceled()) {
                ci.cancel();
                return;
            }
        }
    }

    @Inject(method = "setCarried(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void setCarriedPre(ItemStack carried, CallbackInfo ci) {
        MixinHelper.post(new SetCarriedItemEvent(this.carried, carried));
    }
}
