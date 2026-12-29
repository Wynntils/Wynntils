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
import com.wynntils.utils.render.type.HealthTexture;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class HealthTexturedCustomBarOverlay extends CustomBarOverlayBase {
    @Persisted(i18nKey = "overlay.wynntils.healthBar.healthTexture")
    private final Config<HealthTexture> healthTexture = new Config<>(HealthTexture.A);

    public HealthTexturedCustomBarOverlay(int id) {
        super(id, new OverlaySize(81, 21));
    }

    @Override
    public Texture getTexture() {
        return Texture.HEALTH_BAR;
    }

    @Override
    public float getTextureHeight() {
        return healthTexture.get().getHeight();
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor guiGraphics, float renderY, float renderHeight, float progress) {
        RenderUtils.drawProgressBar(
                guiGraphics,
                Texture.HEALTH_BAR,
                getRenderX(),
                renderY,
                getRenderX() + getWidth(),
                renderY + renderHeight,
                0,
                healthTexture.get().getTextureY1(),
                Texture.HEALTH_BAR.width(),
                healthTexture.get().getTextureY2(),
                progress);
    }

    @Override
    protected BarOverlayTemplatePair getActualPreviewTemplate() {
        return new BarOverlayTemplatePair("432/1500", "capped(432; 1500)");
    }
}
