/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.overlays.custombars;

import com.wynntils.core.consumers.overlays.OverlaySize;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.ManaTexture;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ManaTexturedCustomBarOverlay extends CustomBarOverlayBase {
    @Persisted(i18nKey = "overlay.wynntils.manaBar.manaTexture")
    private final Config<ManaTexture> manaTexture = new Config<>(ManaTexture.A);

    public ManaTexturedCustomBarOverlay(int id) {
        super(id, new OverlaySize(81, 21));
    }

    @Override
    public Texture getTexture() {
        return Texture.MANA_BAR;
    }

    @Override
    protected float getTextureHeight() {
        return manaTexture.get().getHeight();
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor guiGraphics, float renderY, float renderHeight, float progress) {
        RenderUtils.drawProgressBar(
                guiGraphics,
                Texture.MANA_BAR,
                getRenderX(),
                renderY,
                getRenderX() + getWidth(),
                renderY + renderHeight,
                0,
                manaTexture.get().getTextureY1(),
                Texture.MANA_BAR.width(),
                manaTexture.get().getTextureY2(),
                progress);
    }

    @Override
    protected BarOverlayTemplatePair getActualPreviewTemplate() {
        return new BarOverlayTemplatePair("12/100", "capped(12; 100)");
    }
}
