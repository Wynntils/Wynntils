/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.combat;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.mc.event.ExtractRenderStateEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.models.spells.event.SpellEvent;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.RenderElementType;
import java.util.Optional;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.COMBAT)
public class SpellCastVignetteFeature extends Feature {
    private static final int SHOW_VIGNETTE_TICKS = 40;

    @Persisted
    private final Config<Boolean> renderVignette = new Config<>(true);

    @Persisted
    private final Config<Integer> vignetteFadeTime = new Config<>(12);

    @Persisted
    private final Config<Float> vignetteIntensity = new Config<>(0.75f);

    @Persisted
    private final Config<Float> maxIntensityPercent = new Config<>(100f);

    @Persisted
    private final Config<CustomColor> vignetteColor = new Config<>(new CustomColor(0, 71, 201));

    private int vignetteTimer;
    private float intensity;

    public SpellCastVignetteFeature() {
        super(ProfileDefault.onlyDefault());
    }

    @SubscribeEvent
    public void onSpellCast(SpellEvent.Cast event) {
        Optional<CappedValue> manaOpt = Models.CharacterStats.getMana();
        if (manaOpt.isEmpty()) {
            WynntilsMod.warn("Mana is empty, cannot calculate relative cost of spell cast");
            return;
        }

        // If the spell costs no mana, don't show the vignette
        if (event.getManaCost() == 0) return;

        // Make sure the current mana is never 0 so the whole screen won't be covered in solid blue
        int currentMana = Math.max(1, manaOpt.get().current());

        // An relativeCost of 1.0 means we just used all mana we have left
        float relativeCost = Math.min((float) event.getManaCost() / currentMana, maxIntensityPercent.get() / 100);
        intensity = vignetteIntensity.get() * relativeCost;
        vignetteTimer = SHOW_VIGNETTE_TICKS;
    }

    @SubscribeEvent
    public void onSpellFailed(SpellEvent.Failed event) {
        intensity = 0f;
        vignetteTimer = 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        if (vignetteTimer <= 0) return;

        vignetteTimer--;
    }

    @SubscribeEvent
    public void onExtractRenderStatePost(ExtractRenderStateEvent.Post event) {
        if (event.getType() != RenderElementType.GUI_POST) return;
        if (!renderVignette.get() || intensity <= 0f) return;

        int shownTicks = SHOW_VIGNETTE_TICKS - vignetteTimer;
        int fade = vignetteFadeTime.get() - shownTicks;
        if (fade > 0) {
            float alpha = intensity * ((float) fade / vignetteFadeTime.get());
            RenderUtils.renderVignetteOverlay(event.getGuiGraphics(), vignetteColor.get(), alpha);
        }
    }
}
