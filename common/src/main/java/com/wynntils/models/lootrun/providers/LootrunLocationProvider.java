/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.lootrun.providers;

import com.google.common.base.CaseFormat;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.features.combat.CustomLootrunBeaconsFeature;
import com.wynntils.models.lootrun.beacons.LootrunBeaconKind;
import com.wynntils.models.lootrun.type.TaskLocation;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapLocationAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.builtin.BuiltInProvider;
import com.wynntils.services.mapdata.providers.builtin.MapIconsProvider;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.colors.CustomColor;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public class LootrunLocationProvider extends BuiltInProvider {
    @Override
    public String getProviderId() {
        return "lootrun-locations";
    }

    @Override
    public void reloadData() {
        // This built-in provider does not load any external data, so no explicit reload is needed.
    }

    @Override
    public Stream<MapFeature> getFeatures() {
        // FIXME: Feature-Model dependency
        if (!Models.Lootrun.getState().isRunning()
                || !Managers.Feature.getFeatureInstance(CustomLootrunBeaconsFeature.class)
                        .isEnabled()) return Stream.empty();

        return reuseFeatures(getBeaconStates(), LootrunLocation::new);
    }

    private static Stream<BeaconState> getBeaconStates() {
        return Models.LootrunBeacon.getBeacons().entrySet().stream()
                .map(entry -> new BeaconState(entry.getValue().taskLocation(), entry.getKey()));
    }

    private record BeaconState(TaskLocation taskLocation, LootrunBeaconKind beaconKind) {}

    public static final class LootrunLocation extends MapLocationImpl {
        private final TaskLocation taskLocation;
        private final LootrunBeaconKind beaconKind;

        private LootrunLocation(BeaconState state) {
            super(
                    MapDataUtils.sanitizeFeatureId(
                            "lootrun-location-" + state.taskLocation().name()),
                    "wynntils:lootrun:"
                            + CaseFormat.UPPER_UNDERSCORE.to(
                                    CaseFormat.LOWER_HYPHEN, state.beaconKind().name()),
                    null,
                    state.taskLocation().location());
            this.taskLocation = state.taskLocation();
            this.beaconKind = state.beaconKind();
        }

        @Override
        public Optional<MapLocationAttributes> getAttributes() {
            return Optional.of(new AbstractMapLocationAttributes() {
                @Override
                public Optional<String> getLabel() {
                    return Optional.of(taskLocation.name() + " ("
                            + StringUtils.capitalizeFirst(beaconKind.name().toLowerCase(Locale.ROOT)) + ")");
                }

                @Override
                public Optional<CustomColor> getLabelColor() {
                    return Optional.of(beaconKind.getDisplayColor());
                }

                @Override
                public Optional<String> getIconId() {
                    return Optional.of(MapIconsProvider.getIconIdFromTexture(
                            taskLocation.taskType().getTexture()));
                }

                @Override
                public Optional<MapMarkerOptions> getMarkerOptions() {
                    return Optional.of(new MapMarkerOptionsBuilder().withBeaconColor(beaconKind.getDisplayColor()));
                }
            });
        }
    }
}
