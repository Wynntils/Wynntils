/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.guides.powder;

import com.wynntils.screens.guides.widgets.GuideButton;
import com.wynntils.utils.MathUtils;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.type.HorizontalAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class PowderGuideButton extends GuideButton {
    private final GuidePowderItemStack powderItemStack;

    public PowderGuideButton(int x, int y, GuidePowderItemStack itemStack) {
        super(x, y, itemStack);

        this.powderItemStack = itemStack;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics) {
        CustomColor color = getColor();
        extractBaseItem(guiGraphics, color);

        extractTextOverlay(
                guiGraphics,
                MathUtils.toRoman(powderItemStack.getTier()),
                4,
                16,
                10,
                color,
                HorizontalAlignment.CENTER);

        extractFavoriteIcon(guiGraphics);

        if (isHovered) {
            extractTooltip(guiGraphics);
        }
    }

    @Override
    protected CustomColor getColor() {
        return powderItemStack.getElement().getColor();
    }
}
