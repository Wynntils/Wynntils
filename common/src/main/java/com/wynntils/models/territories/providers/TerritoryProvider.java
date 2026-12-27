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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.neoforged.bus.api.SubscribeEvent;

public class TerritoryProvider extends BuiltInProvider {
    private List<MapFeature> apiTerritories = List.of();
    private List<MapFeature> advancementTerritories = List.of();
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
        // Both sources share the provider's reuse cache, so refresh them in a single pass.
        Map<TerritoryArea.State, TerritoryInfo> territories = new LinkedHashMap<>();
        for (TerritoryInfo apiInfo : Models.Territory.getApiTerritoryInfos()) {
            if (apiInfo.hasDetails()) {
                territories.put(TerritoryArea.State.of(apiInfo, apiInfo.getLocation(), false), apiInfo);
            }

            TerritoryInfo advancementInfo = Models.Territory.getAdvancementTerritoryInfo(apiInfo.getName());
            if (advancementInfo != null) {
                territories.put(TerritoryArea.State.of(advancementInfo, apiInfo.getLocation(), true), advancementInfo);
            }
        }

        List<MapFeature> nextApi = new ArrayList<>();
        List<MapFeature> nextAdvancements = new ArrayList<>();
        reuseFeatures(territories.keySet().stream(), TerritoryArea::new).forEach(feature -> {
            TerritoryArea area = (TerritoryArea) feature;
            TerritoryArea.State state = area.getState();
            // Live values must refresh even when the resolved map attributes can be reused.
            area.update(territories.get(state), Models.Territory.getQueueTime(state.name()));
            (state.advancement() ? nextAdvancements : nextApi).add(area);
        });
        apiTerritories = nextApi;
        advancementTerritories = nextAdvancements;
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
