/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public abstract class SlotWidgetExtractEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;
    private final Slot slot;
    private final int itemX;
    private final int itemY;

    protected SlotWidgetExtractEvent(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
        this.guiGraphics = guiGraphics;
        this.slot = slot;
        this.itemX = itemX;
        this.itemY = itemY;
    }

    public GuiGraphicsExtractor getGuiGraphics() {
        return guiGraphics;
    }

    public Slot getSlot() {
        return slot;
    }

    public int itemX() {
        return itemX;
    }

    public int itemY() {
        return itemY;
    }

    public static class Pre extends SlotWidgetExtractEvent implements ICancellableEvent {
        public Pre(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }

    public static class CountPre extends SlotWidgetExtractEvent {
        public CountPre(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }

    public static class Post extends SlotWidgetExtractEvent {
        public Post(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }
}
