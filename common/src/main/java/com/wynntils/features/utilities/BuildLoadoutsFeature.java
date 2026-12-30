/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.utilities;

import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.consumers.features.properties.RegisterSubFeature;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerLabelExtractEvent;
import com.wynntils.mc.event.ScreenInitEvent;
import com.wynntils.models.containers.containers.CharacterInfoContainer;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.screens.container.widgets.CharacterInfoButton;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UTILITIES)
public class BuildLoadoutsFeature extends Feature {
    @RegisterSubFeature
    private final AutoApplySkillPointsFeature autoApplySkillPoints = new AutoApplySkillPointsFeature();

    @RegisterSubFeature
    private final CharacterInfoIndicatorFeature characterInfoIndicator = new CharacterInfoIndicatorFeature();

    public BuildLoadoutsFeature() {
        super(
                new ProfileDefault.Builder()
                        .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.LITE, ConfigProfile.MINIMAL)
                        .build(),
                List.of(ConfigDependency.functionality(Models.Account.queryRankInfoOnJoin)));
    }

    @SubscribeEvent
    public void onCharacterInfoScreenInit(ScreenInitEvent.Post e) {
        if (!(e.getScreen() instanceof ContainerScreen screen)) return;
        if (!(Models.Container.getCurrentContainer() instanceof CharacterInfoContainer)) return;

        int scrollX = screen.leftPos + CharacterInfoButton.SCROLL_OFFSET;
        int scrollY = screen.topPos + CharacterInfoButton.SCROLL_OFFSET;

        // The container label is drawn on top of the widgets, so the scroll has to be drawn separately, before them
        screen.renderables.addFirst(guiGraphics ->
                RenderUtils.drawTexturedRect(guiGraphics, Texture.CHARACTER_INFO_SCROLL, scrollX, scrollY));

        screen.addRenderableWidget(new LoadoutsButton(screen));
    }

    @SubscribeEvent
    public void onContainerLabelExtract(ContainerLabelExtractEvent.ContainerLabel e) {
        if (!(e.getScreen() instanceof ContainerScreen)) return;
        if (!(Models.Container.getCurrentContainer() instanceof CharacterInfoContainer)) return;

        // Wynncraft's own scroll is a glyph in the container label
        e.setCanceled(true);
    }

    private static final class LoadoutsButton extends CharacterInfoButton {
        private static final int TEXT_PADDING = 4;

        private LoadoutsButton(ContainerScreen screen) {
            super(
                    screen,
                    CENTER_X,
                    Texture.CHARACTER_INFO_CENTER_BUTTON,
                    Texture.CHARACTER_INFO_CENTER_BUTTON_HOVERED,
                    Component.translatable("feature.wynntils.buildLoadouts.button")
                            .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT),
                    List.of());
        }

        @Override
        public void extractContents(GuiGraphicsExtractor guiGraphics) {
            super.extractContents(guiGraphics);

            FontRenderer.getInstance()
                    .renderScrollingText(
                            guiGraphics,
                            StyledText.fromComponent(getMessage()),
                            getX() + getWidth() / 2f,
                            getY() + getHeight() / 2f,
                            getWidth() - TEXT_PADDING * 2,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            TextShadow.OUTLINE);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            McUtils.setScreen(BuildLoadoutsScreen.create());
        }
    }
}
