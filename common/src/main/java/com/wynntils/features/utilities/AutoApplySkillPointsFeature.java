/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.utilities;

import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.mc.event.ScreenInitEvent;
import com.wynntils.models.containers.containers.CharacterInfoContainer;
import com.wynntils.screens.container.widgets.CharacterInfoButton;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UTILITIES)
public class AutoApplySkillPointsFeature extends Feature {
    public AutoApplySkillPointsFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.LITE, ConfigProfile.MINIMAL)
                .build());
    }

    @SubscribeEvent
    public void onCharacterInfoScreenInit(ScreenInitEvent.Post e) {
        if (!(e.getScreen() instanceof ContainerScreen screen)) return;
        if (!(Models.Container.getCurrentContainer() instanceof CharacterInfoContainer)) return;

        screen.addRenderableWidget(new ApplySkillPointsButton(screen));
    }

    private static final class ApplySkillPointsButton extends CharacterInfoButton {
        private static final Component TITLE = Component.translatable("feature.wynntils.autoApplySkillPoints.name");

        private ApplySkillPointsButton(ContainerScreen screen) {
            super(
                    screen,
                    LEFT_X,
                    Texture.CHARACTER_INFO_BUTTON_LEFT,
                    Texture.CHARACTER_INFO_BUTTON_LEFT_HOVERED,
                    TITLE,
                    List.of(TITLE.copy().withStyle(ChatFormatting.GOLD)));
        }

        @Override
        public void extractContents(GuiGraphicsExtractor guiGraphics) {
            super.extractContents(guiGraphics);
            RenderUtils.drawTexturedRect(guiGraphics, Texture.CHARACTER_INFO_APPLY_SKILL_POINT_ICON, getX(), getY());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Models.SkillPoint.applyForEquipment(
                    McUtils::sendErrorToClient,
                    message -> McUtils.sendWynntilsPrefixMessage(
                            Component.literal(message).withStyle(ChatFormatting.GREEN)));
        }
    }
}
