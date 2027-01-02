/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.extension;

import net.minecraft.client.gui.navigation.ScreenRectangle;

public interface GuiGraphicsExtractorExtension {
    void wynntils$setContentScale(double contentScale);

    ScreenRectangle wynntils$contentToRealSpace(ScreenRectangle rectangle);
}
