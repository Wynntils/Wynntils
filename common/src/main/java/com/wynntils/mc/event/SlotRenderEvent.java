/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public abstract class SlotRenderEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;
    private final Slot slot;
    private final int itemX;
    private final int itemY;

    protected SlotRenderEvent(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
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

    public static class Pre extends SlotRenderEvent implements ICancellableEvent {
        public Pre(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }

    public static class CountPre extends SlotRenderEvent {
        public CountPre(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }

    public static class Post extends SlotRenderEvent {
        public Post(GuiGraphicsExtractor guiGraphics, Slot slot, int itemX, int itemY) {
            super(guiGraphics, slot, itemX, itemY);
        }
    }
}
