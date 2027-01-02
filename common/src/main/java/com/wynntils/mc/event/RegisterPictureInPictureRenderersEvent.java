/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import java.util.List;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.neoforged.bus.api.Event;

public class RegisterPictureInPictureRenderersEvent extends Event {
    private final List<PictureInPictureRenderer<?>> renderers;

    public RegisterPictureInPictureRenderersEvent(List<PictureInPictureRenderer<?>> renderers) {
        this.renderers = renderers;
    }

    public void register(PictureInPictureRenderer<?> renderer) {
        renderers.add(renderer);
    }
}
