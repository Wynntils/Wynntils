/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.widgets;

import com.google.common.collect.Lists;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.models.seaskipper.type.SeaskipperDestination;
import com.wynntils.screens.base.widgets.WynntilsButton;
import com.wynntils.screens.maps.CustomSeaskipperScreen;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.RenderDirection;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

public class SeaskipperDestinationButton extends WynntilsButton {
    private final SeaskipperDestination destination;
    private final CustomSeaskipperScreen seaskipperScreen;

    public SeaskipperDestinationButton(
            int x,
            int y,
            int width,
            int height,
            SeaskipperDestination destination,
            CustomSeaskipperScreen seaskipperScreen) {
        super(x, y, width, height, Component.literal("Destination Button"));
        this.destination = destination;
        this.seaskipperScreen = seaskipperScreen;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawScalingHoverableTexturedRect(
                guiGraphics,
                Texture.DESTINATION_BUTTON,
                this.getX(),
                this.getY(),
                width,
                height,
                isHovered,
                RenderDirection.VERTICAL);

        float x = this.getX() + this.width * 0.05f;
        float y = this.getY() + this.height * 0.16f;

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                "screens.wynntils.customSeaskipperScreen.destination",
                                destination.profile().destination(),
                                destination.profile().combatLevel())),
                        x,
                        y + 1,
                        CommonColors.BLACK,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.TOP,
                        TextShadow.NONE,
                        this.height * 0.032f);

        CustomColor priceColor;

        if (Models.Emerald.getAmountInInventory() >= destination.item().getPrice()) {
            priceColor = CommonColors.GREEN;
        } else {
            priceColor = CommonColors.RED;
        }

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                "screens.wynntils.customSeaskipperScreen.cost",
                                destination.item().getPrice())),
                        x,
                        y + 13,
                        priceColor,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE,
                        this.height * 0.032f);

        if (isHovered) {
            List<Component> tooltip;

            if (seaskipperScreen.getSelectedDestination() == destination) {
                tooltip = List.of(Component.translatable(
                                "screens.wynntils.customSeaskipperScreen.travelToDestination",
                                destination.profile().destination())
                        .withStyle(ChatFormatting.GRAY));
            } else {
                tooltip = List.of(Component.translatable(
                                "screens.wynntils.customSeaskipperScreen.select",
                                destination.profile().destination())
                        .withStyle(ChatFormatting.GRAY));
            }

            guiGraphics.setTooltipForNextFrame(
                    Lists.transform(tooltip, Component::getVisualOrderText),
                    guiGraphics.mouseX(),
                    guiGraphics.mouseY());
        }
    }

    @Override
    public void onPress(InputWithModifiers input) {}

    public SeaskipperDestination getDestination() {
        return destination;
    }
}
