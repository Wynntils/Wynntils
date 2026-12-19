/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers.widgets.providermanager;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Services;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.maps.managers.ProviderManagementScreen;
import com.wynntils.services.mapdata.providers.json.JsonProviderInfo;
import com.wynntils.utils.FileUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.io.File;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public class RemoveProviderButton extends AbstractWidget implements TooltipProvider {
    private final int x;
    private final int y;
    private final ProviderManagementScreen parent;

    public RemoveProviderButton(int x, int y, int width, int height, ProviderManagementScreen parent) {
        super(x, y, width, height, Component.literal("Remove Provider Button"));
        this.x = x;
        this.y = y;
        this.parent = parent;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        handleCursor(guiGraphics);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.MANAGER_WIDGET_BACKGROUND_RED, x, y, this.width, this.height);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                "screens.wynntils.map.managers.providerManager.removeProviderButton.text")),
                        x + this.width / 2f,
                        y + this.height / 2f,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;

        JsonProviderInfo providerInfo = parent.getSelectedJsonProviderInfo().orElse(null);
        if (providerInfo == null) return true;

        switch (providerInfo.providerType()) {
            case LOCAL -> {
                File providerFile = new File(providerInfo.providerFilePath());
                FileUtils.deleteFile(providerFile);

                if (providerFile.exists()) {
                    McUtils.sendErrorToClient(I18n.get(
                            "screens.wynntils.map.managers.providerManager.removeProviderButton.error.deleteFailed",
                            providerFile.getName()));
                    return true;
                }

                Services.MapData.removeJsonProvider(providerInfo.providerId());
            }
            case REMOTE -> Services.MapData.removeJsonProvider(providerInfo.providerId());
            case BUNDLED -> {
                return true;
            }
        }

        parent.providerScrollBarWidget.populateWidgets();
        parent.setSelectedProvider("", null);

        this.playDownSound(McUtils.mc().getSoundManager());

        return true;
    }

    @Override
    public List<Component> getTooltipLines() {
        boolean isLocal = parent.getSelectedJsonProviderInfo()
                .map(info -> info.providerType() == JsonProviderInfo.JsonProviderType.LOCAL)
                .orElse(false);

        if (!isLocal) return List.of();

        return List.of(Component.translatable(
                "screens.wynntils.map.managers.providerManager.removeProviderButton.tooltip.local"));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}
}
