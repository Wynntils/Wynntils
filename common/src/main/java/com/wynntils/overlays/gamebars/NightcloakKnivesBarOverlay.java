/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.overlays.gamebars;

import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.overlays.OverlayPosition;
import com.wynntils.core.consumers.overlays.OverlaySize;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.bossbar.TrackedBar;
import com.wynntils.handlers.bossbar.type.BossBarProgress;
import com.wynntils.models.abilities.bossbars.NightcloakKnivesBar;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.VerticalAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class NightcloakKnivesBarOverlay extends BaseBarOverlay {
    @Persisted
    private final Config<CustomColor> activatedColor = new Config<>(CommonColors.RED).withShaderColors();

    public NightcloakKnivesBarOverlay() {
        super(
                new OverlayPosition(
                        -30,
                        -150,
                        VerticalAlignment.BOTTOM,
                        HorizontalAlignment.CENTER,
                        OverlayPosition.AnchorSection.BOTTOM_MIDDLE),
                new OverlaySize(81, 21),
                CommonColors.RED);
    }

    @Override
    public BossBarProgress progress() {
        return Models.Ability.nightcloakKnivesBar.getBarProgress();
    }

    @Override
    protected Class<? extends TrackedBar> getTrackedBarClass() {
        return NightcloakKnivesBar.class;
    }

    @Override
    public boolean isVisible() {
        return Models.Ability.nightcloakKnivesBar.isActive();
    }

    @Override
    protected String text() {
        return "Knives: " + Models.Ability.nightcloakKnivesBar.getCurrent();
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor guiGraphics, float renderY, float renderHeight, float progress) {
        Texture universalBarTexture = Texture.UNIVERSAL_BAR;

        RenderUtils.drawColoredProgressBar(
                guiGraphics,
                universalBarTexture,
                Models.Ability.nightcloakKnivesBar.getCurrent() > 0 ? this.activatedColor.get() : this.textColor.get(),
                this.getRenderX(),
                renderY,
                this.getRenderX() + this.getWidth(),
                renderY + renderHeight,
                0,
                barTexture.get().getTextureY1(),
                universalBarTexture.width(),
                barTexture.get().getTextureY2(),
                progress);
    }

    @Override
    protected void extractText(GuiGraphicsExtractor guiGraphics, float renderY, String text) {
        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        StyledText.fromString(text),
                        this.getRenderX(),
                        this.getRenderX() + this.getWidth(),
                        renderY,
                        0,
                        Models.Ability.nightcloakKnivesBar.getCurrent() > 0
                                ? this.activatedColor.get()
                                : this.textColor.get(),
                        this.getRenderHorizontalAlignment(),
                        this.textShadow.get());
    }
}
