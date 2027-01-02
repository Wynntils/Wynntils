/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.consumers.screens;

import com.mojang.blaze3d.platform.Window;
import com.wynntils.mc.extension.GuiGraphicsExtractorExtension;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A {@link WynntilsScreen} for screens that can be too large to fit in the window at certain GUI scales.
 * If the design size does not fit at the current GUI scale, the content is scaled down to the largest whole
 * GUI scale where it does. Rendering and mouse input are both converted to the scaled content space.
 *
 * <p>Tooltips drawn directly should go through {@link #extractInRealSpace}, so they keep their normal size and
 * position instead of being scaled down with the content.
 */
public abstract class BoundedWynntilsScreen extends WynntilsScreen {
    private double contentScale = 1.0;

    protected BoundedWynntilsScreen(Component component) {
        super(component);
    }

    protected abstract int getDesignWidth();

    protected abstract int getDesignHeight();

    @Override
    protected void doInit() {
        updateContentScale();

        super.doInit();
    }

    @Override
    public final void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        GuiGraphicsExtractorExtension extension = (GuiGraphicsExtractorExtension) guiGraphics;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale((float) contentScale, (float) contentScale);
        extension.wynntils$setContentScale(contentScale);

        try {
            doBoundedExtractRenderState(guiGraphics);
        } finally {
            extension.wynntils$setContentScale(1.0);
            guiGraphics.pose().popMatrix();
        }
    }

    public void doBoundedExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.doExtractRenderState(guiGraphics);
    }

    @Override
    public final boolean doMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        return doBoundedMouseClicked(toContentSpace(event), isDoubleClick);
    }

    public boolean doBoundedMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        return super.doMouseClicked(event, isDoubleClick);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX / contentScale, mouseY / contentScale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(toContentSpace(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(toContentSpace(event), dragX / contentScale, dragY / contentScale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        return super.mouseScrolled(mouseX / contentScale, mouseY / contentScale, deltaX, deltaY);
    }

    public void extractInRealSpace(GuiGraphicsExtractor guiGraphics, Runnable draw) {
        GuiGraphicsExtractorExtension extension = (GuiGraphicsExtractorExtension) guiGraphics;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale((float) (1.0 / contentScale), (float) (1.0 / contentScale));
        extension.wynntils$setContentScale(1.0);

        draw.run();

        extension.wynntils$setContentScale(contentScale);
        guiGraphics.pose().popMatrix();
    }

    private void updateContentScale() {
        Window window = McUtils.window();
        int guiScale = window.getGuiScale();

        // Only use whole GUI scales, as fractional ones make text and textures look uneven
        int fittingScale = Math.min(window.getWidth() / getDesignWidth(), window.getHeight() / getDesignHeight());
        int effectiveScale = Math.clamp(fittingScale, 1, guiScale);

        contentScale = (double) effectiveScale / guiScale;

        this.width = (int) Math.ceil(window.getWidth() / (double) effectiveScale);
        this.height = (int) Math.ceil(window.getHeight() / (double) effectiveScale);
    }

    private MouseButtonEvent toContentSpace(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / contentScale, event.y() / contentScale, event.buttonInfo());
    }
}
