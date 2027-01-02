/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.core.events.MixinHelper;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.item.ItemAnnotation;
import com.wynntils.mc.event.ItemStackSplitEvent;
import com.wynntils.mc.event.ItemTooltipFlagsEvent;
import com.wynntils.mc.extension.ItemStackExtension;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin implements ItemStackExtension {
    @Unique
    private ItemAnnotation wynntils$wynntilsAnnotation;

    @Unique
    private StyledText wynntils$wynntilsOriginalName;

    @Inject(method = "split(I)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private void splitPost(int amount, CallbackInfoReturnable<ItemStack> cir) {
        MixinHelper.post(new ItemStackSplitEvent((ItemStack) (Object) this, cir.getReturnValue()));
    }

    @ModifyVariable(
            method =
                    "getTooltipLines(Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;",
            at = @At("HEAD"),
            argsOnly = true,
            name = "tooltipFlag")
    private TooltipFlag onGetTooltipLines(TooltipFlag tooltipFlag) {
        ItemStack itemStack = (ItemStack) (Object) this;
        ItemTooltipFlagsEvent event = new ItemTooltipFlagsEvent(itemStack, tooltipFlag);
        MixinHelper.post(event);

        return event.getFlags();
    }

    @Override
    @Unique
    public ItemAnnotation wynntils$getAnnotation() {
        return wynntils$wynntilsAnnotation;
    }

    @Override
    @Unique
    public void wynntils$setAnnotation(ItemAnnotation annotation) {
        this.wynntils$wynntilsAnnotation = annotation;
    }

    @Override
    @Unique
    public StyledText wynntils$getOriginalName() {
        return this.wynntils$wynntilsOriginalName;
    }

    @Override
    @Unique
    public void wynntils$setOriginalName(StyledText name) {
        this.wynntils$wynntilsOriginalName = name;
    }
}
