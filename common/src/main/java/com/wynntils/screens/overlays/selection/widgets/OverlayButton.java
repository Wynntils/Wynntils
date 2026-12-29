/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.overlays.selection.widgets;

import com.google.common.collect.Lists;
import com.google.common.collect.Streams;
import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Managers;
import com.wynntils.core.consumers.overlays.CustomNameProperty;
import com.wynntils.core.consumers.overlays.Overlay;
import com.wynntils.core.text.StyledText;
import com.wynntils.overlays.custombars.CustomBarOverlayBase;
import com.wynntils.overlays.infobox.InfoBoxOverlay;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import com.wynntils.screens.base.widgets.WynntilsButton;
import com.wynntils.screens.overlays.selection.OverlaySettingsScreen;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.ComponentUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class OverlayButton extends WynntilsButton {
    private static final CustomColor ENABLED_COLOR = new CustomColor(0, 220, 0, 255);
    private static final CustomColor ENABLED_COLOR_BORDER = new CustomColor(0, 116, 0, 255);
    private static final CustomColor ENABLED_COLOR_BORDER_HOVERED = new CustomColor(0, 66, 0, 255);

    private static final CustomColor DISABLED_COLOR = new CustomColor(0, 0, 0, 255);
    private static final CustomColor DISABLED_COLOR_BORDER = new CustomColor(60, 60, 60, 255);
    private static final CustomColor DISABLED_COLOR_BORDER_HOVERED = new CustomColor(10, 10, 10, 255);

    private static final CustomColor DISABLED_FEATURE_COLOR = new CustomColor(255, 0, 0, 255);
    private static final CustomColor DISABLED_FEATURE_COLOR_BORDER = new CustomColor(120, 0, 0, 255);
    private static final CustomColor DISABLED_FEATURE_COLOR_BORDER_HOVERED = new CustomColor(70, 0, 0, 255);

    private static final List<Component> EDIT_NAME_TOOLTIP =
            List.of(Component.translatable("screens.wynntils.overlaySettings.editName"));

    private static final List<Component> SAVE_NAME_TOOLTIP =
            List.of(Component.translatable("screens.wynntils.overlaySettings.stopEdit"));

    private static final List<Component> VIEW_TOOLTIP =
            List.of(Component.translatable("screens.wynntils.overlaySettings.viewTooltip"));

    private final List<Component> descriptionTooltip;
    private final Overlay overlay;
    private final OverlaySettingsScreen settingsScreen;

    private String textToRender;
    private TextInputBoxWidget editInput;

    public OverlayButton(int x, int y, int width, int height, Overlay overlay, OverlaySettingsScreen settingsScreen) {
        super(x, y, width, height, Component.literal(overlay.getTranslatedName()));

        this.overlay = overlay;
        this.settingsScreen = settingsScreen;

        // Use custom name of overlay if present
        if (overlay instanceof CustomNameProperty customNameProperty) {
            if (!customNameProperty.getCustomName().get().isEmpty()) {
                textToRender = customNameProperty.getCustomName().get();
            } else {
                textToRender = overlay.getTranslatedName();
            }
        } else {
            textToRender = overlay.getTranslatedName();
        }

        // Display a tooltip with delete instructions for info boxes and custom bars.
        if (overlay instanceof InfoBoxOverlay) {
            descriptionTooltip = ComponentUtils.wrapTooltips(
                    Streams.concat(VIEW_TOOLTIP.stream(), EDIT_NAME_TOOLTIP.stream())
                            .toList(),
                    150);
        } else if (overlay instanceof CustomBarOverlayBase) {
            descriptionTooltip = ComponentUtils.wrapTooltips(
                    Streams.concat(VIEW_TOOLTIP.stream(), EDIT_NAME_TOOLTIP.stream())
                            .toList(),
                    150);
        } else {
            descriptionTooltip = ComponentUtils.wrapTooltips(VIEW_TOOLTIP, 150);
        }

        if (overlay instanceof CustomNameProperty customNameOverlay) {
            editInput = new TextInputBoxWidget(x, y, width, height, null, settingsScreen);

            editInput.setVisible(false);
            String currentName = customNameOverlay.getCustomName().get();

            if (currentName.isEmpty()) {
                editInput.setTextBoxInput(overlay.getTranslatedName());
            } else {
                editInput.setTextBoxInput(currentName);
            }
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics) {
        boolean enabled = Managers.Overlay.isEnabled(overlay);

        RenderUtils.drawRect(guiGraphics, getRectColor(enabled).withAlpha(100), getX(), getY(), width, height);

        RenderUtils.drawRectBorders(
                guiGraphics, getBorderColor(enabled), getX(), getY(), getX() + width, getY() + height, 2);

        FontRenderer.getInstance()
                .renderScrollingText(
                        guiGraphics,
                        StyledText.fromString(textToRender),
                        getX() + 2,
                        getY() + (height / 2f),
                        width - 4,
                        CommonColors.WHITE,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL,
                        1.0f);

        if (editInput != null) {
            editInput.extractRenderState(guiGraphics);
        }

        // Don't want to display tooltip when the tile is outside the mask from the screen
        if (isHovered
                && (guiGraphics.mouseY() <= settingsScreen.getConfigMaskTopY()
                        || guiGraphics.mouseY() >= settingsScreen.getConfigMaskBottomY())) {
            isHovered = false;
        }

        // Display tooltip, if the parent feature is disabled then display that.
        // Otherwise, display the description/save tooltip depending on if info box/custom bar
        // name is being edited
        if (isHovered) {
            if (!overlay.isParentEnabled()) {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(
                                ComponentUtils.wrapTooltips(
                                        List.of(Component.translatable(
                                                "screens.wynntils.overlaySettings.parentDisabled",
                                                overlay.getParentTranslatedName())),
                                        200),
                                Component::getVisualOrderText),
                        guiGraphics.mouseX(),
                        guiGraphics.mouseY());
            } else {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(
                                (editInput != null && editInput.isVisible()) ? SAVE_NAME_TOOLTIP : descriptionTooltip,
                                Component::getVisualOrderText),
                        guiGraphics.mouseX(),
                        guiGraphics.mouseY());
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        // Prevent interaction when the tile is outside of the mask from the screen, same applies and released
        if ((event.y() <= settingsScreen.getConfigMaskTopY() || event.y() >= settingsScreen.getConfigMaskBottomY())) {
            return false;
        }

        if (editInput != null && editInput.isVisible() && editInput.mouseClicked(event, isDoubleClick)) {
            return true;
        }

        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (isSelected() && editInput != null) {
                editInput.setVisible(true);
                settingsScreen.wynntils$setFocusedTextInput(editInput);
            } else {
                settingsScreen.selectOverlay(overlay);
            }
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        // Prevent interaction when the tile is outside of the mask from the screen, same applies and released
        if ((event.y() <= settingsScreen.getConfigMaskTopY() || event.y() >= settingsScreen.getConfigMaskBottomY())) {
            return false;
        }

        if (editInput != null) {
            editInput.mouseReleased(event);
        }

        return super.mouseReleased(event);
    }

    @Override
    public void onPress(InputWithModifiers input) {}

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN && editInput != null && editInput.isVisible()) {
            editInput.setVisible(false);

            if (overlay instanceof CustomNameProperty customNameOverlay) {
                customNameOverlay.setCustomName(editInput.getTextBoxInput());

                if (editInput.getTextBoxInput().isEmpty()) {
                    textToRender = overlay.getTranslatedName();
                } else {
                    textToRender = editInput.getTextBoxInput();
                }
            }

            return true;
        }

        return false;
    }

    @Override
    public void setY(int y) {
        super.setY(y);

        if (editInput != null) {
            editInput.setY(y);
        }
    }

    public Overlay getOverlay() {
        return overlay;
    }

    public void hideEditInput() {
        if (editInput != null) {
            editInput.setVisible(false);
        }
    }

    private CustomColor getRectColor(boolean enabled) {
        if (isSelected()) {
            return CommonColors.GRAY;
        }

        if (!overlay.isParentEnabled()) return DISABLED_FEATURE_COLOR;

        return enabled ? ENABLED_COLOR : DISABLED_COLOR;
    }

    private CustomColor getBorderColor(boolean enabled) {
        if (isSelected()) {
            return isHovered ? CommonColors.LIGHT_GRAY : CommonColors.WHITE;
        }

        if (!overlay.isParentEnabled()) {
            return isHovered ? DISABLED_FEATURE_COLOR_BORDER_HOVERED : DISABLED_FEATURE_COLOR_BORDER;
        }

        return enabled
                ? (isHovered ? ENABLED_COLOR_BORDER_HOVERED : ENABLED_COLOR_BORDER)
                : (isHovered ? DISABLED_COLOR_BORDER_HOVERED : DISABLED_COLOR_BORDER);
    }

    private boolean isSelected() {
        return settingsScreen.getSelectedOverlay() == overlay;
    }
}
