/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.mixin;

import com.wynntils.mc.extension.GuiMessageLineExtension;
import com.wynntils.utils.render.TextRenderer;
import com.wynntils.utils.type.Pair;
import java.time.LocalDateTime;
import java.util.Optional;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiMessage.Line.class)
public abstract class GuiMessageLineMixin implements GuiMessageLineExtension {
    @Unique
    private LocalDateTime wynntils$createdAt;

    @Unique
    private Optional<Pair<Component, Integer>> wynntils$timestamp;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void init(GuiMessage parent, FormattedCharSequence content, boolean endOfEntry, CallbackInfo ci) {
        wynntils$timestamp = Optional.empty();
    }

    @Unique
    @Override
    public LocalDateTime wynntils$getCreated() {
        return wynntils$createdAt;
    }

    @Unique
    @Override
    public void wynntils$setCreated(LocalDateTime date) {
        wynntils$createdAt = date;
    }

    @Unique
    @Override
    public Optional<Pair<Component, Integer>> wynntils$getTimestamp() {
        return wynntils$timestamp;
    }

    @Unique
    @Override
    public void wynntils$setTimestamp(Component component) {
        wynntils$timestamp = Optional.of(
                Pair.of(component, TextRenderer.getInstance().getFont().width(component)));
    }
}
