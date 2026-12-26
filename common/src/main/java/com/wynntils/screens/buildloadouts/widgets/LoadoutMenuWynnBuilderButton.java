/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.services.wynnbuilder.type.WynnBuilderResult;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.type.ErrorOr;
import java.net.URI;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public class LoadoutMenuWynnBuilderButton extends AbstractWidget implements TooltipProvider {
    private final BuildLoadoutsScreen parent;

    public LoadoutMenuWynnBuilderButton(int x, int y, BuildLoadoutsScreen parent) {
        super(x, y, 20, 20, Component.literal("Loadout Menu WynnBuilder Button"));
        this.parent = parent;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        handleCursor(guiGraphics);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND,
                getX() - 5,
                getY() - 5,
                this.width + 10,
                this.height + 10);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_LIGHT, getX(), getY(), this.width, this.height);

        RenderUtils.drawTexturedRect(guiGraphics, Texture.BUILD_LOADOUTS_WYNN_BUILDER_ICON, getX() + 4, getY() + 4);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;

        this.playDownSound(McUtils.mc().getSoundManager());

        ErrorOr<WynnBuilderResult<URI>> errorOrResult = Services.WynnBuilder.encodeLoadout(parent.getSelectedLoadout());
        if (errorOrResult.hasError()) {
            parent.statusWidget.error(errorOrResult.getError());
            return true;
        }

        Managers.Net.openLink(errorOrResult.getValue().value());
        parent.statusWidget.completed(
                I18n.get("screens.wynntils.buildLoadouts.statusWidget.openedInWynnBuilder"),
                errorOrResult.getValue().warnings());

        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}

    @Override
    public List<Component> getTooltipLines() {
        return List.of(
                Component.translatable("screens.wynntils.buildLoadouts.loadoutMenu.wynnBuilderButton.tooltip.open")
                        .withStyle(ChatFormatting.GOLD));
    }
}
