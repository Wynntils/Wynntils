/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.wynntils;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.chat.type.RecipientType;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.StyledTextUtils;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.WYNNTILS)
public class ToggleWarningFeature extends Feature {
    private static final Pattern BEACON_DISABLED_PATTERN =
            Pattern.compile("^§a(?:\uE008\uE002|\uE001) You can no longer see the compass beacon!$");
    private static final Pattern SCOREBOARD_DISABLED_PATTERN =
            Pattern.compile("^§a(?:\uE008\uE002|\uE001) You will no longer see the task scoreboard!$");
    private static final Pattern DAMAGE_NUMBERS_DISABLED_PATTERN =
            Pattern.compile("^§a(?:\uE008\uE002|\uE001) You will no longer see damage numbers when dealing damage$");

    public ToggleWarningFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent
    public void onChatMessage(ChatMessageEvent.Match event) {
        if (event.getRecipientType() != RecipientType.INFO) return;

        StyledText message = StyledTextUtils.unwrap(event.getMessage()).stripAlignment();

        if (message.matches(BEACON_DISABLED_PATTERN)) {
            sendWarning("feature.wynntils.toggleWarning.beaconDisabled", "/toggle beacon");
        } else if (message.matches(SCOREBOARD_DISABLED_PATTERN)) {
            sendWarning("feature.wynntils.toggleWarning.scoreboardDisabled", "/toggle sb");
        } else if (message.matches(DAMAGE_NUMBERS_DISABLED_PATTERN)) {
            sendWarning("feature.wynntils.toggleWarning.damageNumbersDisabled", "/toggle damageNumbers");
        }
    }

    private void sendWarning(String translationKey, String command) {
        MutableComponent warningMessage = Component.translatable(translationKey).withStyle(ChatFormatting.DARK_RED);
        MutableComponent reenableMessage = Component.translatable("feature.wynntils.toggleWarning.clickToEnable")
                .withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(command)));

        McUtils.sendWynntilsPrefixMessage(warningMessage.append("\n").append(reenableMessage));
    }
}
