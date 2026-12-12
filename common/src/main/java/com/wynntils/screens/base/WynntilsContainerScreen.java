/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.base;

import com.wynntils.core.WynntilsMod;
import com.wynntils.utils.mc.McUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class WynntilsContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected WynntilsContainerScreen(T abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
    }

    protected WynntilsContainerScreen(
            T abstractContainerMenu, Inventory inventory, Component component, int imageWidth, int imageHeight) {
        super(abstractContainerMenu, inventory, component, imageWidth, imageHeight);
    }

    private void failure(String method, Throwable e) {
        WynntilsMod.error("Failure in " + this.getClass().getSimpleName() + "." + method + "()", e);
        McUtils.sendErrorToClient("Wynntils: Failure in " + this.getClass().getSimpleName() + " during " + method
                + ". Screen forcefully closed.");
        McUtils.setScreen(null);
    }

    @Override
    public final void init() {
        try {
            doInit();
        } catch (Throwable t) {
            failure("init", t);
        }
    }

    protected void doInit() {
        super.init();
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        try {
            doExtractRenderState(guiGraphics);
        } catch (Throwable t) {
            failure("extractRenderState", t);
        }
    }

    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
    }
}
