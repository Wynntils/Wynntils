/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.providers;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryAttackTimer;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.providers.builtin.MapIconsProvider;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.render.Texture;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GuildAttackLocationProvider extends BuiltInProvider {
    @Override
    public Stream<MapFeature> getFeatures() {
        return reuseFeatures(getAttackStates(), AttackState::createFeature);
    }

    private static Stream<AttackState> getAttackStates() {
        Map<String, TerritoryAttackTimer> attackedTerritories = Models.GuildAttackTimer.getUpcomingTimers()
                .collect(Collectors.toMap(TerritoryAttackTimer::territoryName, timer -> timer));
        if (attackedTerritories.isEmpty()) return Stream.empty();

        String minAttackTimerTerritory = Collections.min(attackedTerritories.keySet());

        return Models.Territory.getApiTerritoryInfos().stream()
                .filter(territoryInfo -> attackedTerritories.containsKey(territoryInfo.getName()))
                .flatMap(territoryInfo -> createAttackStates(
                        territoryInfo,
                        attackedTerritories.get(territoryInfo.getName()),
                        territoryInfo.getName().equals(minAttackTimerTerritory)));
    }

    private static Stream<AttackState> createAttackStates(
            TerritoryInfo territoryInfo, TerritoryAttackTimer attackTimer, boolean isFirst) {
        CustomColor attackColor = getAttackColor(attackTimer);

        return Stream.of(
                new LocationState(
                        territoryInfo.getName(),
                        territoryInfo.getCenterLocation().asLocation(),
                        attackTimer.asString(),
                        attackColor,
                        isFirst),
                new AreaState(
                        territoryInfo.getName(),
                        TerritoryArea.createPolygonArea(territoryInfo.getLocation()),
                        attackColor));
    }

    private static CustomColor getAttackColor(TerritoryAttackTimer attackTimer) {
        return attackTimer
                .defense()
                .map(defense -> CustomColor.fromChatFormatting(defense.getDefenceColor()))
                .orElse(CommonColors.WHITE);
    }

    @Override
    public String getProviderId() {
        return "guild-attacks";
    }

    @Override
    public void reloadData() {
        // This built-in provider does not load any external data, so no explicit reload is needed.
    }

    private sealed interface AttackState {
        MapFeature createFeature();
    }

    private record LocationState(
            String territoryName, Location location, String label, CustomColor color, boolean isFirst)
            implements AttackState {
        @Override
        public MapFeature createFeature() {
            return new TerritoryAttackLocation(this);
        }
    }

    private record AreaState(String territoryName, List<Location> polygonArea, CustomColor color)
            implements AttackState {
        @Override
        public MapFeature createFeature() {
            return new TerritoryAttackArea(territoryName, polygonArea, color);
        }
    }

    private static final class TerritoryAttackLocation extends MapLocationImpl {
        private final LocationState state;

        private TerritoryAttackLocation(LocationState state) {
            super(
                    MapDataUtils.sanitizeFeatureId("territory-attack-" + state.territoryName()),
                    "wynntils:territory:attack",
                    null,
                    state.location());
            this.state = state;
        }

        @Override
        public Optional<MapLocationAttributes> getAttributes() {
            return Optional.of(new AbstractMapLocationAttributes() {
                @Override
                public Optional<String> getLabel() {
                    return Optional.of(state.label());
                }

                @Override
                public Optional<CustomColor> getLabelColor() {
                    return Optional.of(state.color());
                }

                @Override
                public Optional<MapMarkerOptions> getMarkerOptions() {
                    return Optional.of(new MapMarkerOptionsBuilder().withBeaconColor(state.color()));
                }

                @Override
                public Optional<String> getIconId() {
                    return Optional.of(
                            MapIconsProvider.getIconIdFromTexture(state.isFirst() ? Texture.STAR : Texture.WALL));
                }
            });
        }
    }
}
