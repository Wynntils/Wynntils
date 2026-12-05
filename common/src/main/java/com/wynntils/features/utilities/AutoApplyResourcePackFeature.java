/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.utilities;

import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.mc.event.ServerResourcePackEvent;
import com.wynntils.mc.event.WynncraftResourcePackLoadedEvent;
import java.util.UUID;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UTILITIES)
public class AutoApplyResourcePackFeature extends Feature {
    @Persisted
    private final Config<Boolean> deleteOutdatedPacks = new Config<>(false);

    private volatile String newPackHash = null;

    public AutoApplyResourcePackFeature() {
        super(ProfileDefault.ENABLED);
    }

    @Override
    public void onDisable() {
        Services.ResourcePack.setRequestedPreloadHash(null, "");
        newPackHash = null;
    }

    @SubscribeEvent
    public void onResourcePackLoad(ServerResourcePackEvent.Load event) {
        if (!Managers.Connection.onServer()) return;
        UUID packId = event.getId();
        String packHash = event.getHash();

        // Use this resource pack as our preloaded pack
        Services.ResourcePack.setRequestedPreloadHash(packId, packHash);
        newPackHash = packHash;
    }

    @SubscribeEvent
    public void onWynncraftResourcePackLoaded(WynncraftResourcePackLoadedEvent event) {
        if (newPackHash == null || !deleteOutdatedPacks.get()) return;

        if (Services.ResourcePack.deleteOutdatedPacks(newPackHash)) {
            newPackHash = null;
        }
    }
}
