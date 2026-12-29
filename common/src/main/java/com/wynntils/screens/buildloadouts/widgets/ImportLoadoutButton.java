/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.tooltip.builders.LoadoutTooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.wynnbuilder.type.WynnBuilderResult;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.ErrorOr;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public class ImportLoadoutButton extends AbstractButton implements ItemTooltipProvider {
    private static final long CLIPBOARD_CHECK_DELAY_MS = 1000;

    private final BuildLoadoutsScreen parent;
    private String overwriteName = null;
    private String clipboard = null;
    private long lastClipboardCheck = 0;
    private LoadoutTooltipBuilder tooltipBuilder = null;
    private List<Component> errorTooltip = List.of();

    public ImportLoadoutButton(int x, int y, BuildLoadoutsScreen parent) {
        super(x, y, 123, 20, Component.literal("Import Loadout Button"));
        this.parent = parent;
        this.active = false;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics) {
        checkClipboard();
        handleCursor(guiGraphics);

        String name = parent.newLoadoutInputWidget.getTextBoxInput();
        Texture background = Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_BLUE;
        if (!active) {
            background = Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_DARKBLUE;
        } else if (name.equals(overwriteName)) {
            background = Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_RED;
        }
        RenderUtils.drawNineSliceScalingTexturedRect(guiGraphics, background, getX(), getY(), this.width, this.height);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                "screens.wynntils.buildLoadouts.newLoadoutMenu.importLoadout.import")),
                        getX() + this.width / 2f,
                        getY() + this.height / 2f,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
    }

    @Override
    public void onPress(InputWithModifiers input) {}

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (!active || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;

        this.playDownSound(Minecraft.getInstance().getSoundManager());

        String name = parent.newLoadoutInputWidget.getTextBoxInput();
        if (name.isEmpty()) {
            showWarning("screens.wynntils.buildLoadouts.newLoadoutMenu.makeNewLoadout.noNameError");
            return true;
        }

        if (Services.loadout.hasLoadout(name) && !name.equals(overwriteName)) {
            showWarning("screens.wynntils.buildLoadouts.newLoadoutMenu.makeNewLoadout.overwriteError");
            overwriteName = name;
            return true;
        }

        overwriteName = null;
        ErrorOr<WynnBuilderResult<Loadout>> errorOrResult = Services.WynnBuilder.decodeLoadout(clipboard, name);
        if (errorOrResult.hasError()) {
            parent.statusWidget.error(errorOrResult.getError());
            return true;
        }

        boolean favorited = Services.loadout.hasLoadout(name)
                && Services.loadout.getLoadout(name).favorited();
        Services.loadout.saveLoadout(name, errorOrResult.getValue().value());
        Services.loadout.setFavorited(name, favorited);
        Loadout loadout = Services.loadout.getLoadout(name);

        parent.newLoadoutInputWidget.setTextBoxInput("");
        parent.setCurrentCategory(loadout.getMenuCategory());
        parent.setSelectedLoadout(loadout);
        parent.statusWidget.completed(
                I18n.get("screens.wynntils.buildLoadouts.statusWidget.loadoutImported"),
                errorOrResult.getValue().warnings());

        return true;
    }

    // Inactive widgets are never hovered by default, but the tooltip explains why the button is inactive
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && areCoordinatesInRectangle(mouseX, mouseY);
    }

    private void checkClipboard() {
        long now = Util.getMillis();
        if (clipboard != null && now - lastClipboardCheck < CLIPBOARD_CHECK_DELAY_MS) return;
        lastClipboardCheck = now;

        String newClipboard = McUtils.mc().keyboardHandler.getClipboard();
        // Without the data every link is invalid, so keep checking until it is available
        if (newClipboard.equals(clipboard) && Services.WynnBuilder.hasData()) return;
        clipboard = newClipboard;

        ErrorOr<WynnBuilderResult<Loadout>> errorOrResult = Services.WynnBuilder.decodeLoadout(clipboard, "");
        active = !errorOrResult.hasError();
        if (active) {
            WynnBuilderResult<Loadout> result = errorOrResult.getValue();
            tooltipBuilder = Handlers.Tooltip.buildNew(
                    result.value(), result.warnings().size(), true, ItemSourceType.ENCODED, "WynnBuilder");
        } else {
            tooltipBuilder = null;
            errorTooltip = List.of(
                    Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.importLoadout.tooltip.title")
                            .withStyle(ChatFormatting.GOLD),
                    Component.translatable(
                                    "screens.wynntils.buildLoadouts.newLoadoutMenu.importLoadout.tooltip.description")
                            .withStyle(ChatFormatting.GRAY),
                    Component.empty(),
                    Component.literal(errorOrResult.getError()).withStyle(ChatFormatting.RED));
        }
    }

    private void showWarning(String translationKey) {
        parent.newLoadoutInfoWidget.setText(StyledText.fromComponent(Component.translatable(translationKey)), false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}

    @Override
    public void extractHoveredItemTooltip(GuiGraphicsExtractor guiGraphics) {
        List<Component> lines =
                tooltipBuilder == null ? errorTooltip : tooltipBuilder.getTooltipLines(Models.Character.getClassType());
        Identifier background =
                tooltipBuilder == null ? null : tooltipBuilder.getTier().getTooltipStyle(false);

        parent.extractInRealSpace(
                guiGraphics,
                () -> RenderUtils.extractTooltip(
                        guiGraphics, lines, guiGraphics.mouseX(), guiGraphics.mouseY(), background));
    }
}
