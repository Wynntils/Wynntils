/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps;

import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.WynntilsScreen;
import com.wynntils.core.text.StyledText;
import com.wynntils.features.map.MapFogOfWarFeature;
import com.wynntils.screens.base.widgets.WynntilsButton;
import com.wynntils.services.map.MapTexture;
import com.wynntils.services.mapdata.fog.DiscoveryRecord;
import com.wynntils.services.mapdata.fog.FogMasks;
import com.wynntils.services.mapdata.fog.FogOverlay;
import com.wynntils.services.mapdata.fog.FogStyle;
import com.wynntils.services.mapdata.fog.RevealShape;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.MapRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.BoundingBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Shows every fog style on the same half-discovered piece of the map, and lets the user pick one. */
public final class FogStyleScreen extends WynntilsScreen {
    private static final int COLUMNS = 3;
    private static final int ROWS = Math.ceilDiv(FogStyle.values().length, COLUMNS);
    private static final int GAP = 8;
    private static final int TITLE_HEIGHT = 28;
    private static final int LABEL_HEIGHT = 12;
    private static final int BACK_BUTTON_HEIGHT = 20;
    private static final int MAX_PREVIEW_WIDTH = 200;
    private static final float PREVIEW_ASPECT_RATIO = 1.6f;

    // Around Detlas, which has roads, buildings, forest and water close together
    private static final int PREVIEW_X = 450;
    private static final int PREVIEW_Z = -1550;
    private static final int PREVIEW_BLOCKS_ACROSS = 480;
    private static final int PREVIEW_REVEAL_RADIUS = 6;

    private final Screen previousScreen;
    private final DiscoveryRecord previewRecord = new DiscoveryRecord();
    private final FogMasks previewMasks = new FogMasks();

    private FogStyleScreen(Screen previousScreen) {
        super(Component.translatable("screens.wynntils.fogStyle.name"));

        this.previousScreen = previousScreen;
        previewRecord.reveal(
                PREVIEW_X - PREVIEW_BLOCKS_ACROSS / 4f, PREVIEW_Z, PREVIEW_REVEAL_RADIUS, RevealShape.CIRCLE);
    }

    public static Screen create(Screen previousScreen) {
        return new FogStyleScreen(previousScreen);
    }

    @Override
    protected void doInit() {
        super.doInit();

        int widthForCards = (this.width - GAP * (COLUMNS + 1)) / COLUMNS;
        int heightForCards = (this.height - TITLE_HEIGHT - BACK_BUTTON_HEIGHT - GAP * (ROWS + 1)) / ROWS - LABEL_HEIGHT;
        int previewWidth =
                Math.min(MAX_PREVIEW_WIDTH, Math.min(widthForCards, (int) (heightForCards * PREVIEW_ASPECT_RATIO)));
        int cardHeight = (int) (previewWidth / PREVIEW_ASPECT_RATIO) + LABEL_HEIGHT;

        int startX = (this.width - previewWidth * COLUMNS - GAP * (COLUMNS - 1)) / 2;
        int gridHeight = cardHeight * ROWS + GAP * (ROWS - 1);
        int startY = TITLE_HEIGHT + (this.height - TITLE_HEIGHT - BACK_BUTTON_HEIGHT - GAP * 2 - gridHeight) / 2;

        for (FogStyle style : FogStyle.values()) {
            int x = startX + style.ordinal() % COLUMNS * (previewWidth + GAP);
            int y = startY + style.ordinal() / COLUMNS * (cardHeight + GAP);
            this.addRenderableWidget(new FogStyleButton(x, y, previewWidth, cardHeight, style));
        }

        this.addRenderableWidget(
                Button.builder(Component.translatable("screens.wynntils.fogStyle.back"), _ -> onClose())
                        .bounds(this.width / 2 - 50, this.height - BACK_BUTTON_HEIGHT - GAP, 100, BACK_BUTTON_HEIGHT)
                        .build());
    }

    @Override
    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.doExtractRenderState(guiGraphics);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(this.title),
                        this.width / 2f,
                        TITLE_HEIGHT / 2f,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
    }

    @Override
    public void onClose() {
        McUtils.setScreen(previousScreen);
    }

    @Override
    public void removed() {
        previewMasks.release();
    }

    private final class FogStyleButton extends WynntilsButton {
        private final FogStyle style;

        private FogStyleButton(int x, int y, int width, int height, FogStyle style) {
            super(x, y, width, height, Component.literal(EnumUtils.toNiceString(style)));

            this.style = style;
            if (style == FogStyle.CUSTOM) {
                setTooltip(Tooltip.create(Component.translatable("screens.wynntils.fogStyle.customHint")));
            }
        }

        @Override
        public void extractContents(GuiGraphicsExtractor guiGraphics) {
            int previewHeight = getHeight() - LABEL_HEIGHT;
            renderPreview(guiGraphics, previewHeight);

            boolean isSelected = style == fogOfWar().fogStyle.get();
            CustomColor color = isSelected
                    ? CommonColors.ORANGE
                    : (isHovered() || isFocused()) ? CommonColors.WHITE : CommonColors.LIGHT_GRAY;
            RenderUtils.drawRectBorders(
                    guiGraphics, color, getX(), getY(), getX() + getWidth(), getY() + previewHeight, 1);
            FontRenderer.getInstance()
                    .renderText(
                            guiGraphics,
                            StyledText.fromComponent(getMessage()),
                            getX() + getWidth() / 2f,
                            getY() + getHeight(),
                            color,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.BOTTOM,
                            TextShadow.NORMAL);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            fogOfWar().fogStyle.setValue(style);
            Managers.Config.saveConfig();
        }

        private void renderPreview(GuiGraphicsExtractor guiGraphics, int previewHeight) {
            RenderUtils.drawRect(guiGraphics, CommonColors.BLACK, getX(), getY(), getWidth(), previewHeight);

            float scale = (float) getWidth() / PREVIEW_BLOCKS_ACROSS;
            float centerX = getX() + getWidth() / 2f;
            float centerZ = getY() + previewHeight / 2f;
            BoundingBox view = BoundingBox.centered(PREVIEW_X, PREVIEW_Z, PREVIEW_BLOCKS_ACROSS, previewHeight / scale);

            for (MapTexture map : Services.Map.getMapsForBoundingBox(view)) {
                MapRenderer.renderMapTile(guiGraphics, map, PREVIEW_X, PREVIEW_Z, centerX, centerZ, scale, view);
                FogOverlay fog = new FogOverlay(
                        style,
                        previewMasks.maskFor(map, (x, z) -> previewRecord.isDiscoveredChunk(x, z) ? 1 : 0, false),
                        FogMasks.PADDING_BLOCKS,
                        Services.FogOfWar.fogColor(style));
                MapRenderer.renderFogOverlay(
                        guiGraphics, map, fog, PREVIEW_X, PREVIEW_Z, centerX, centerZ, scale, view);
            }
        }

        private static MapFogOfWarFeature fogOfWar() {
            return Managers.Feature.getFeatureInstance(MapFogOfWarFeature.class);
        }
    }
}
