/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.wynntils.core.text.StyledText;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.ComponentUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

public class StatusWidget extends ScrollListWidget {
    private static final int MAX_LINES_PER_PAGE = 6;
    private static final int WIDTH = 133 - 10;
    private static final int HEIGHT = 85;
    private static final int HEADER_HEIGHT = 17;
    private static final int LINE_HEIGHT = 9;
    private static final int LINE_HEIGHT_PADDING = 1;
    private static final int LINE_HEIGHT_EDGE_PADDING = 4;
    private static final int LINE_WIDTH_PADDING = 5;

    private String text = "";
    private CustomColor color = CommonColors.WHITE;
    private List<String> warnings = List.of();
    private List<AbstractWidget> lineWidgets = new ArrayList<>();

    public StatusWidget(int x, int y) {
        super(x, y, WIDTH, HEIGHT, LINE_HEIGHT, LINE_HEIGHT_PADDING, LINE_HEIGHT_EDGE_PADDING, MAX_LINES_PER_PAGE);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractWidgetRenderState(guiGraphics);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(
                                Component.translatable("screens.wynntils.buildLoadouts.statusWidget.text")),
                        getX() + this.width / 2f,
                        getY() + 10,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
    }

    @Override
    protected List<AbstractWidget> getWidgets() {
        return Collections.unmodifiableList(lineWidgets);
    }

    @Override
    protected int getHeaderHeight() {
        return HEADER_HEIGHT;
    }

    @Override
    protected boolean isScrollBarVisible() {
        return lineWidgets.size() > MAX_LINES_PER_PAGE;
    }

    public void completed(String text) {
        completed(text, List.of());
    }

    public void completed(String text, List<String> warnings) {
        setStatus(text, BuildLoadoutsScreen.COMPLETED_COLOR, warnings);
    }

    public void busy(String text) {
        setStatus(text, BuildLoadoutsScreen.BUSY_COLOR, List.of());
    }

    public void error(String text) {
        setStatus(text, BuildLoadoutsScreen.ERROR_COLOR, List.of());
    }

    public void copyStatus(StatusWidget other) {
        setStatus(other.text, other.color, other.warnings);
    }

    private void setStatus(String text, CustomColor color, List<String> warnings) {
        this.text = text;
        this.color = color;
        this.warnings = warnings;

        scrollOffset = 0;
        int lineWidth = WIDTH - LINE_WIDTH_PADDING * 2;
        populateLines(lineWidth);
        if (isScrollBarVisible()) {
            populateLines(lineWidth - Texture.BUILD_LOADOUTS_SCROLL_SIDE_BAR.width());
        }
    }

    private void populateLines(int lineWidth) {
        lineWidgets = new ArrayList<>();
        addLines(text, color, HorizontalAlignment.CENTER, lineWidth);
        warnings.forEach(warning ->
                addLines("- " + warning, BuildLoadoutsScreen.BUSY_COLOR, HorizontalAlignment.LEFT, lineWidth));
    }

    private void addLines(String message, CustomColor lineColor, HorizontalAlignment alignment, int lineWidth) {
        for (Component line : ComponentUtils.splitComponent(Component.literal(message), lineWidth)) {
            lineWidgets.add(new StatusLineWidget(
                    StyledText.fromComponent(line),
                    lineColor,
                    alignment,
                    getX() + LINE_WIDTH_PADDING,
                    getY()
                            + HEADER_HEIGHT
                            + LINE_HEIGHT_EDGE_PADDING
                            + lineWidgets.size() * (LINE_HEIGHT + LINE_HEIGHT_PADDING),
                    lineWidth,
                    LINE_HEIGHT));
        }
    }
}
