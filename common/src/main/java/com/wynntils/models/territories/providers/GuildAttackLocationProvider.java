/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.providers;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryAttackTimer;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.providers.builtin.MapIconsProvider;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.render.Texture;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class GuildAttackLocationProvider extends BuiltInProvider {
    // Resolved attributes are cached for each feature instance. Creating new instances on every call would add
    // new entries to that cache each time, so there is a single instance for each territory, which is kept even
    // after the attack is over.
    private final Map<String, TerritoryAttackLocation> attackLocations = new ConcurrentHashMap<>();

    @Override
    public Stream<MapFeature> getFeatures() {
        Map<String, TerritoryAttackTimer> attackedTerritories = Models.GuildAttackTimer.getUpcomingTimers()
                .collect(Collectors.toMap(TerritoryAttackTimer::territoryName, timer -> timer));
        if (attackedTerritories.isEmpty()) return Stream.empty();

        String minAttackTimerTerritory = attackedTerritories.keySet().stream()
                .min(Comparator.naturalOrder())
                .orElse(null);

        return Models.Territory.getApiTerritoryInfos().stream()
                .filter(territoryInfo -> attackedTerritories.containsKey(territoryInfo.getName()))
                .map(territoryInfo -> {
                    String territoryName = territoryInfo.getName();
                    TerritoryAttackTimer attackTimer = attackedTerritories.get(territoryName);
                    AttackState state = new AttackState(
                            attackTimer.asString(),
                            attackTimer
                                    .defense()
                                    .map(defense -> CustomColor.fromChatFormatting(defense.getDefenceColor()))
                                    .orElse(CommonColors.WHITE),
                            territoryName.equals(minAttackTimerTerritory));

                    return updateLocation(
                            territoryName, territoryInfo.getCenterLocation().asLocation(), state);
                });
    }

    TerritoryAttackLocation updateLocation(String territoryName, Location location, AttackState state) {
        TerritoryAttackLocation attackLocation = attackLocations.get(territoryName);

        if (attackLocation == null || !attackLocation.getLocation().equals(location)) {
            if (attackLocation != null) {
                notifyCallbacks(attackLocation);
            }

            attackLocation = new TerritoryAttackLocation(territoryName, location, state);
            attackLocations.put(territoryName, attackLocation);
        } else if (!attackLocation.state.equals(state)) {
            // The attributes changed, for example because the timer is counting down
            attackLocation.state = state;
            notifyCallbacks(attackLocation);
        }

        return attackLocation;
    }

    @Override
    public String getProviderId() {
        return "guild-attacks";
    }

    @Override
    public void reloadData() {
        // This built-in provider does not load any external data, so no explicit reload is needed.
    }

    record AttackState(String label, CustomColor color, boolean isFirst) {}

    public static class TerritoryAttackLocation extends MapLocationImpl {
        private volatile AttackState state;

        private TerritoryAttackLocation(String territoryName, Location location, AttackState state) {
            super(
                    MapDataUtils.sanitizeFeatureId("territory-attack-" + territoryName),
                    "wynntils:territory:attack",
                    null,
                    location);
            this.state = state;
        }

        @Override
        public Optional<MapLocationAttributes> getAttributes() {
            AttackState currentState = state;

            return Optional.of(new AbstractMapLocationAttributes() {
                @Override
                public Optional<String> getLabel() {
                    return Optional.of(currentState.label());
                }

                @Override
                public Optional<CustomColor> getLabelColor() {
                    return Optional.of(currentState.color());
                }

                @Override
                public Optional<MapMarkerOptions> getMarkerOptions() {
                    return Optional.of(new MapMarkerOptionsBuilder().withBeaconColor(currentState.color()));
                }

                @Override
                public Optional<String> getIconId() {
                    return Optional.of(MapIconsProvider.getIconIdFromTexture(
                            currentState.isFirst() ? Texture.STAR : Texture.WALL));
                }
            });
        }
    }
}
