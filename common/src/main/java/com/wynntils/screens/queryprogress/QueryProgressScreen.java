/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.queryprogress;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.consumers.screens.WynntilsScreen;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public final class QueryProgressScreen extends WynntilsScreen {
    private static final CustomColor HIGHLIGHT_COLOR = CustomColor.fromHexString("#f9e1a0");
    private static final int POPUP_WIDTH = 220;
    private static final int PADDING = 12;
    private static final int CONTENT_WIDTH = POPUP_WIDTH - 2 * PADDING;
    private static final int TITLE_HEIGHT = 18;
    private static final int BAR_HEIGHT = Texture.PROGRESS_BAR_BACKGROUND.height();
    private static final int BAR_BORDER = 4;
    private static final int STATUS_HEIGHT = 20;
    private static final int POPUP_HEIGHT =
            PADDING + TITLE_HEIGHT + BAR_HEIGHT + PADDING / 2 + STATUS_HEIGHT + PADDING / 2;
    private static final int MAX_IDLE_TICKS = 20;

    private final int totalSteps;
    private final Consumer<QueryProgressScreen> onStart;

    private Component status;
    private boolean started = false;
    private boolean finished = false;
    private int completedSteps = 0;
    private int idleTicks = 0;

    private QueryProgressScreen(
            Component title, Component status, int totalSteps, Consumer<QueryProgressScreen> onStart) {
        super(title);
        this.status = status;
        this.totalSteps = totalSteps;
        this.onStart = onStart;
    }

    public static Screen create(
            Component title, Component status, int totalSteps, Consumer<QueryProgressScreen> onStart) {
        return new QueryProgressScreen(title, status, totalSteps, onStart);
    }

    public void setStatus(String newStatus) {
        status = Component.literal(newStatus);
    }

    public void completeStep(Runnable nextStep) {
        // Some queries also complete when they are cancelled
        if (finished) return;

        completedSteps++;
        nextStep.run();
    }

    public void fail(String error) {
        if (finished) return;

        finish();
        McUtils.sendErrorToClient(error);
    }

    public void finish() {
        finished = true;

        if (McUtils.screen() == this) {
            McUtils.setScreen(null);
        }
    }

    @Override
    public void onClose() {
        // Between two steps the next query is only scheduled, so it cannot be cancelled yet
        if (started && !Handlers.ContainerQuery.isRunningQuery()) return;

        finish();
        if (started) {
            Handlers.ContainerQuery.endAllQueries();
        }

        McUtils.sendErrorToClient(
                I18n.get("screens.wynntils.queryProgress.cancelled", getTitle().getString()));
    }

    @Override
    public void tick() {
        super.tick();

        if (Handlers.ContainerQuery.isRunningQuery()) {
            idleTicks = 0;
            return;
        }

        if (!started) {
            started = true;
            onStart.accept(this);
            return;
        }

        idleTicks++;
        if (idleTicks > MAX_IDLE_TICKS) {
            WynntilsMod.warn("Closing the query progress screen as no query is running");
            fail(I18n.get("screens.wynntils.queryProgress.stopped", getTitle().getString()));
        }
    }

    @Override
    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        int popupX = (this.width - POPUP_WIDTH) / 2;
        int popupY = (this.height - POPUP_HEIGHT) / 2;
        int barX = popupX + PADDING;
        int barY = popupY + PADDING + TITLE_HEIGHT;

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.GUIDE_WIDGET_BACKGROUND, popupX, popupY, POPUP_WIDTH, POPUP_HEIGHT);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(getTitle().copy().withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)),
                        this.width / 2f,
                        popupY + PADDING,
                        HIGHLIGHT_COLOR,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.PROGRESS_BAR_BACKGROUND, barX, barY, CONTENT_WIDTH, BAR_HEIGHT);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.PROGRESS_BAR,
                barX + BAR_BORDER,
                barY + BAR_BORDER,
                (CONTENT_WIDTH - 2 * BAR_BORDER) * getProgress(),
                Texture.PROGRESS_BAR.height());

        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        StyledText.fromComponent(status.copy().withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)),
                        popupX + PADDING,
                        popupX + POPUP_WIDTH - PADDING,
                        barY + BAR_HEIGHT + PADDING / 2f,
                        CONTENT_WIDTH,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        TextShadow.NORMAL);
    }

    private float getProgress() {
        if (!started) return 0f;

        return (completedSteps + Handlers.ContainerQuery.getProgress()) / totalSteps;
    }
}
