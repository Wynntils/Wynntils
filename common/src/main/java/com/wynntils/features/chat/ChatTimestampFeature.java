/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.chat;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.mc.event.AddGuiMessageLineEvent;
import com.wynntils.mc.event.ChatComponentExtractEvent;
import com.wynntils.mc.extension.GuiMessageExtension;
import com.wynntils.mc.extension.GuiMessageLineExtension;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.Pair;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.CHAT)
public class ChatTimestampFeature extends Feature {
    @Persisted
    private final Config<String> formatPattern = new Config<>("HH:mm:ss");

    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern(formatPattern.get(), Locale.ROOT);
    private int timestampWidth = 0;

    public ChatTimestampFeature() {
        super(ProfileDefault.DISABLED);
    }

    @Override
    protected void onConfigUpdate(Config<?> config) {
        // Try to set the new format string and if it fails revert to the default
        try {
            formatter = DateTimeFormatter.ofPattern(formatPattern.get(), Locale.ROOT);
        } catch (Exception e) {
            formatter = null;

            McUtils.sendErrorToClient(I18n.get("feature.wynntils.chatTimestamp.invalidFormatMsg"));
        }
    }

    // We only format the timestamp when adding the line to improve performance
    @SubscribeEvent
    public void onGuiMessageLineAdd(AddGuiMessageLineEvent event) {
        GuiMessageExtension messageExtension = (GuiMessageExtension) (Object) event.getMessage();
        ((GuiMessageLineExtension) (Object) event.getLine())
                .wynntils$setCreated(messageExtension.wynntils$getCreated());

        if (formatter == null) return;

        GuiMessageLineExtension extension = (GuiMessageLineExtension) (Object) event.getLine();

        extension.wynntils$setTimestamp(Component.empty()
                .append(Component.literal("[").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(extension.wynntils$getCreated().format(formatter))
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY)));
    }

    @SubscribeEvent
    public void onChatComponentExtractPre(ChatComponentExtractEvent.Pre event) {
        timestampWidth = 0;

        for (GuiMessage.Line line : event.getChatComponent().trimmedMessages) {
            GuiMessageLineExtension extension = (GuiMessageLineExtension) (Object) line;
            Optional<Pair<Component, Integer>> timestamp = extension.wynntils$getTimestamp();

            if (timestamp.isEmpty()) continue;

            timestampWidth = Math.max(timestampWidth, timestamp.get().b());
        }
    }

    @SubscribeEvent
    public void onChatComponentExtractTranslate(ChatComponentExtractEvent.Translate event) {
        if (timestampWidth != 0) {
            // Moves the vanilla chatbox to the right
            event.setX(event.getX() + 4 + timestampWidth);
        }
    }

    @SubscribeEvent
    public void onChatComponentExtractBackground(ChatComponentExtractEvent.Background event) {
        if (timestampWidth == 0) return;

        event.getGuiGraphics().pose().pushMatrix();
        event.getGuiGraphics().pose().translate((float) -(timestampWidth + 4), 0f);

        event.getGuiGraphics()
                .fill(
                        -2,
                        event.getRenderY() + event.getLineHeight(),
                        timestampWidth - 2,
                        event.getRenderY(),
                        CommonColors.BLACK.withAlpha(event.getOpacity()).asInt());

        event.getGuiGraphics().pose().popMatrix();
    }

    @SubscribeEvent
    public void onChatComponentExtractText(ChatComponentExtractEvent.Text event) {
        if (timestampWidth == 0) return;

        GuiMessageLineExtension extension = (GuiMessageLineExtension) (Object) event.getLine();

        if (extension.wynntils$getTimestamp().isEmpty()) return;

        event.getGuiGraphics().pose().pushMatrix();
        event.getGuiGraphics()
                .pose()
                .translate(-(extension.wynntils$getTimestamp().get().b() + 4f), 0f);

        event.getGuiGraphics()
                .text(
                        event.getFont(),
                        extension.wynntils$getTimestamp().get().a(),
                        0,
                        event.getRenderY(),
                        (event.getTextOpacity()));

        event.getGuiGraphics().pose().popMatrix();
    }
}
