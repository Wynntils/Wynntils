/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.neoforged.bus.api.Event;

/**
 * This event is fired when a tooltip is about to be rendered, when calculating the position of the tooltip.
 * You can use this event to change the positioner of the tooltip.
 */
public abstract class TooltipExtractEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;

    protected TooltipExtractEvent(GuiGraphicsExtractor guiGraphics) {
        this.guiGraphics = guiGraphics;
    }

    public GuiGraphicsExtractor getGuiGraphics() {
        return guiGraphics;
    }

    public static class Pre extends TooltipExtractEvent {
        private final List<ClientTooltipComponent> tooltips;
        private final int linesBeforeExtraSpace;

        public Pre(GuiGraphicsExtractor guiGraphics, List<ClientTooltipComponent> tooltips, int linesBeforeExtraSpace) {
            super(guiGraphics);
            this.tooltips = tooltips;
            this.linesBeforeExtraSpace = linesBeforeExtraSpace;
        }

        public List<ClientTooltipComponent> getTooltips() {
            return tooltips;
        }

        public int getLinesBeforeExtraSpace() {
            return linesBeforeExtraSpace;
        }
    }

    public static class Position extends TooltipExtractEvent {
        private ClientTooltipPositioner positioner;

        public Position(GuiGraphicsExtractor guiGraphics) {
            super(guiGraphics);
        }

        public ClientTooltipPositioner getPositioner() {
            return positioner;
        }

        public void setPositioner(ClientTooltipPositioner positioner) {
            this.positioner = positioner;
        }
    }

    public static class Post extends TooltipExtractEvent {
        public Post(GuiGraphicsExtractor guiGraphics) {
            super(guiGraphics);
        }
    }
}
