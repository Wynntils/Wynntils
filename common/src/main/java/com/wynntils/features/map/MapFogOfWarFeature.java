/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.map;

import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.features.ExternalConfigurationScreen;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.screens.maps.FogStyleScreen;
import com.wynntils.services.mapdata.fog.FogStyle;
import com.wynntils.services.mapdata.fog.RevealShape;
import com.wynntils.utils.colors.CustomColor;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.SubscribeEvent;

/** Sub-feature of {@link MainMapFeature}; the main map and the minimap both read it. */
@ConfigCategory(Category.MAP)
public class MapFogOfWarFeature extends Feature implements ExternalConfigurationScreen {
    private static final int SAMPLE_INTERVAL_TICKS = 20;

    @Persisted
    public final Config<FogStyle> fogStyle = new Config<>(FogStyle.BLACKOUT);

    @Persisted
    public final Config<CustomColor> customFogColor = new Config<>(new CustomColor(38, 44, 64, 230));

    @Persisted
    public final Config<Boolean> fogMinimap = new Config<>(true);

    @Persisted
    public final Config<Boolean> perCharacter = new Config<>(true);

    @Persisted
    public final Config<Integer> revealRadius = new Config<>(3);

    @Persisted
    public final Config<RevealShape> revealShape = new Config<>(RevealShape.CIRCLE);

    @Persisted
    public final Config<Boolean> revealRegions = new Config<>(true);

    @Persisted
    public final Config<Boolean> animateRegionReveal = new Config<>(true);

    @Persisted
    public final Config<Boolean> hideUndiscoveredContent = new Config<>(true);

    private int ticksUntilSample = 0;

    public MapFogOfWarFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.NEW_PLAYER)
                .build());
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        if (--ticksUntilSample > 0) return;
        ticksUntilSample = SAMPLE_INTERVAL_TICKS;

        Services.FogOfWar.discoverAroundPlayer();
    }

    @Override
    public void onDisable() {
        Services.FogOfWar.release();
    }

    @Override
    public Screen getExternalConfigurationScreen(Screen previousScreen) {
        return FogStyleScreen.create(previousScreen);
    }
}
