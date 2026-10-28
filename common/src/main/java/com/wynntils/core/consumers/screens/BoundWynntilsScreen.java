/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.consumers.screens;

import com.mojang.blaze3d.platform.Window;
import com.wynntils.mc.extension.GuiGraphicsExtractorExtension;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class BoundWynntilsScreen extends WynntilsScreen {
    private double contentScale = 1.0;

    protected BoundWynntilsScreen(Component component) {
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
        extension.setContentScale(contentScale);

        try {
            doBoundedExtractRenderState(guiGraphics);
        } finally {
            extension.setContentScale(1.0);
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

    public void renderInRealSpace(GuiGraphicsExtractor guiGraphics, Runnable draw) {
        GuiGraphicsExtractorExtension extension = (GuiGraphicsExtractorExtension) guiGraphics;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale((float) (1.0 / contentScale), (float) (1.0 / contentScale));
        extension.setContentScale(1.0);

        draw.run();

        extension.setContentScale(contentScale);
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
