/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.providers;

import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.event.TerritoriesUpdatedEvent;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.neoforged.bus.api.SubscribeEvent;

public class TerritoryProvider extends BuiltInProvider {
    private final List<MapFeature> apiTerritories = new ArrayList<>();
    private final List<MapFeature> advancementTerritories = new ArrayList<>();
    private boolean usingAdvancements;

    @SubscribeEvent
    public void onTerritoryApiUpdate(TerritoriesUpdatedEvent.Api event) {
        updateTerritories();
    }

    @SubscribeEvent
    public void onTerritoryAdvancementsUpdate(TerritoriesUpdatedEvent.Advancements event) {
        updateTerritories();
    }

    private void updateTerritories() {
        apiTerritories.forEach(this::notifyCallbacks);
        advancementTerritories.forEach(this::notifyCallbacks);
        apiTerritories.clear();
        advancementTerritories.clear();

        for (TerritoryInfo apiInfo : Models.Territory.getApiTerritoryInfos()) {
            int queueTime = Models.Territory.getQueueTime(apiInfo.getName());

            if (apiInfo.hasDetails()) {
                apiTerritories.add(new TerritoryArea(
                        apiInfo.getLocation(), apiInfo, Models.Territory.getUpgradeEstimate(apiInfo), queueTime));
            }

            TerritoryInfo advancementInfo = Models.Territory.getAdvancementTerritoryInfo(apiInfo.getName());
            if (advancementInfo != null) {
                advancementTerritories.add(
                        new TerritoryArea(apiInfo.getLocation(), advancementInfo, Optional.empty(), queueTime));
            }
        }
    }

    @Override
    public Stream<MapFeature> getFeatures() {
        boolean useAdvancements = Models.Territory.useAdvancementTerritories(!advancementTerritories.isEmpty());
        if (useAdvancements != usingAdvancements) {
            // Drop resolved attributes for the old source before it becomes inactive.
            (usingAdvancements ? advancementTerritories : apiTerritories).forEach(this::notifyCallbacks);
            usingAdvancements = useAdvancements;
        }

        return (useAdvancements ? advancementTerritories : apiTerritories).stream();
    }

    @Override
    public String getProviderId() {
        return "territory";
    }

    @Override
    public void reloadData() {
        // This can be called from a download thread
        Managers.TickScheduler.scheduleNextTick(this::updateTerritories);
    }
}
