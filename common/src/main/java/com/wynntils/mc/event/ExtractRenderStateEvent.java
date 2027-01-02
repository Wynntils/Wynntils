/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import com.mojang.blaze3d.platform.Window;
import com.wynntils.utils.type.RenderElementType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public abstract class ExtractRenderStateEvent extends Event {
    private final GuiGraphicsExtractor guiGraphics;
    private final Window window;
    private final RenderElementType type;

    protected ExtractRenderStateEvent(GuiGraphicsExtractor guiGraphics, Window window, RenderElementType type) {
        this.guiGraphics = guiGraphics;
        this.window = window;
        this.type = type;
    }

    public RenderElementType getType() {
        return type;
    }

    public GuiGraphicsExtractor getGuiGraphics() {
        return guiGraphics;
    }

    public Window getWindow() {
        return window;
    }

    public static class Pre extends ExtractRenderStateEvent implements ICancellableEvent {
        public Pre(GuiGraphicsExtractor guiGraphics, Window window, RenderElementType type) {
            super(guiGraphics, window, type);
        }
    }

    public static class Post extends ExtractRenderStateEvent {
        public Post(GuiGraphicsExtractor guiGraphics, Window window, RenderElementType type) {
            super(guiGraphics, window, type);
        }
    }
}
