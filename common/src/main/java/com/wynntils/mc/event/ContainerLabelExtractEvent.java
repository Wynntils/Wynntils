/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public abstract class ContainerLabelExtractEvent extends Event implements ICancellableEvent {
    private final AbstractContainerScreen<?> screen;
    private final GuiGraphicsExtractor guiGraphics;
    private final float x;
    private final float y;

    private int color;

    protected ContainerLabelExtractEvent(
            AbstractContainerScreen<?> screen, GuiGraphicsExtractor guiGraphics, float x, float y, int color) {
        this.screen = screen;
        this.guiGraphics = guiGraphics;
        this.x = x;
        this.y = y;

        this.color = color;
    }

    public AbstractContainerScreen<?> getScreen() {
        return screen;
    }

    public GuiGraphicsExtractor getGuiGraphics() {
        return guiGraphics;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public static class ContainerLabel extends ContainerLabelExtractEvent {
        private Component containerLabel;

        public ContainerLabel(
                AbstractContainerScreen<?> screen,
                GuiGraphicsExtractor guiGraphics,
                int color,
                float x,
                float y,
                Component containerLabel) {
            super(screen, guiGraphics, x, y, color);
            this.containerLabel = containerLabel;
        }

        public Component getContainerLabel() {
            return containerLabel;
        }

        public void setContainerLabel(Component containerLabel) {
            this.containerLabel = containerLabel;
        }
    }

    public static class InventoryLabel extends ContainerLabelExtractEvent {
        private Component inventoryLabel;

        public InventoryLabel(
                AbstractContainerScreen<?> screen,
                GuiGraphicsExtractor guiGraphics,
                int color,
                float x,
                float y,
                Component inventoryLabel) {
            super(screen, guiGraphics, x, y, color);
            this.inventoryLabel = inventoryLabel;
        }

        public Component getInventoryLabel() {
            return inventoryLabel;
        }

        public void setInventoryLabel(Component inventoryLabel) {
            this.inventoryLabel = inventoryLabel;
        }
    }
}
