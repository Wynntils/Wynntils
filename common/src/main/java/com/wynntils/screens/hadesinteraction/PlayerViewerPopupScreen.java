/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.hadesinteraction;

import com.wynntils.core.consumers.screens.WynntilsScreen;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.features.players.HadesFeature;
import com.wynntils.screens.hadesinteraction.widgets.PlayerViewerPopupButton;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.ComponentUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class PlayerViewerPopupScreen extends WynntilsScreen {
    private static final CustomColor HIGHLIGHT_COLOR = CustomColor.fromHexString("#f9e1a0");
    private static final int POPUP_WIDTH = 220;
    private static final int PADDING = 12;
    private static final int TEXT_WIDTH = POPUP_WIDTH - 2 * PADDING;
    private static final int TITLE_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 20;

    private final HadesFeature hadesFeature;
    private final Screen wheelScreen;

    private StyledText description;
    private int popupX;
    private int popupY;
    private int popupHeight;

    private PlayerViewerPopupScreen(HadesFeature hadesFeature, Screen wheelScreen) {
        super(Component.literal("Player Viewer Popup Screen"));
        this.hadesFeature = hadesFeature;
        this.wheelScreen = wheelScreen;
    }

    public static Screen create(HadesFeature hadesFeature, Screen wheelScreen) {
        return new PlayerViewerPopupScreen(hadesFeature, wheelScreen);
    }

    @Override
    protected void doInit() {
        super.doInit();

        description = createDescription();

        int descriptionHeight = (int) FontRenderer.getInstance().calculateRenderHeight(description, TEXT_WIDTH);
        popupHeight = PADDING + TITLE_HEIGHT + descriptionHeight + PADDING + BUTTON_HEIGHT + PADDING;
        popupX = (this.width - POPUP_WIDTH) / 2;
        popupY = (this.height - popupHeight) / 2;

        this.addRenderableWidget(new PlayerViewerPopupButton(
                (this.width - BUTTON_WIDTH) / 2,
                popupY + popupHeight - PADDING - BUTTON_HEIGHT,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                this::onClose));
    }

    @Override
    public void onClose() {
        hadesFeature.showPlayerViewerPopup.store(false);
        McUtils.setScreen(wheelScreen);
    }

    @Override
    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.GUIDE_WIDGET_BACKGROUND, popupX, popupY, POPUP_WIDTH, popupHeight);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable("screens.wynntils.playerViewerPopup.title")
                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)),
                        this.width / 2f,
                        popupY + PADDING,
                        HIGHLIGHT_COLOR,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);

        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        description,
                        popupX + PADDING,
                        popupX + POPUP_WIDTH - PADDING,
                        popupY + PADDING + TITLE_HEIGHT,
                        TEXT_WIDTH,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        TextShadow.NORMAL);

        renderables.forEach(renderable -> renderable.extractRenderState(guiGraphics));
    }

    private StyledText createDescription() {
        Component component = Component.translatable(
                        "screens.wynntils.playerViewerPopup.description",
                        Component.translatable("screens.wynntils.hadesInteractionWheel.viewPlayer")
                                .withColor(HIGHLIGHT_COLOR.asInt()),
                        hadesFeature
                                .openInteractionWheelKeybind
                                .getKeyMapping()
                                .getTranslatedKeyMessage()
                                .copy()
                                .withColor(HIGHLIGHT_COLOR.asInt()),
                        McUtils.options()
                                .keyShift
                                .getTranslatedKeyMessage()
                                .copy()
                                .withColor(HIGHLIGHT_COLOR.asInt()))
                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT);

        return StyledText.fromComponent(ComponentUtils.formattedTextToComponent(component));
    }
}
