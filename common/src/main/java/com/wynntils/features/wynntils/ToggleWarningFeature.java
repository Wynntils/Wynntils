/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.wynntils;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.utils.mc.McUtils;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.WYNNTILS)
public class ToggleWarningFeature extends Feature {
    private static final Pattern BEACON_DISABLED_PATTERN =
            Pattern.compile("You can no longer see the compass beacon!");
    private static final Pattern SCOREBOARD_DISABLED_PATTERN =
            Pattern.compile("You will no longer see the task scoreboard!");
    private static final Pattern DAMAGE_NUMBERS_DISABLED_PATTERN =
            Pattern.compile("You will no longer see damage numbers when dealing");

    public ToggleWarningFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent
    public void onChatMessage(ChatMessageEvent.Match event) {
        if (event.getRecipientType() != RecipientType.INFO) return;

        String message = event.getMessage().getStringWithoutFormatting();

        if (BEACON_DISABLED_PATTERN.matcher(message).find()) {
            sendWarning("feature.wynntils.toggleWarning.beaconDisabled", "/toggle beacon");
        } else if (SCOREBOARD_DISABLED_PATTERN.matcher(message).find()) {
            sendWarning("feature.wynntils.toggleWarning.scoreboardDisabled", "/toggle sb");
        } else if (DAMAGE_NUMBERS_DISABLED_PATTERN.matcher(message).find()) {
            sendWarning("feature.wynntils.toggleWarning.damageNumbersDisabled", "/toggle damageNumbers");
        }
    }

    private void sendWarning(String translationKey, String command) {
        MutableComponent warningMessage =
                Component.translatable(translationKey).withStyle(ChatFormatting.YELLOW);
        MutableComponent reenableMessage = Component.translatable("feature.wynntils.toggleWarning.clickToEnable")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(command)));

        McUtils.sendWynntilsPrefixMessage(warningMessage.append(" ").append(reenableMessage));
    }
}
