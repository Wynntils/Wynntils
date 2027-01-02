/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.providers;

import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapAreaAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAreaAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import com.wynntils.services.mapdata.features.impl.MapAreaImpl;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import java.util.List;
import java.util.Optional;

/**
 * The area of a territory with an upcoming attack. This only exists to mark the territory in the world,
 * and is not meant to be rendered on maps, as {@link TerritoryArea} already covers the same area.
 */
public class TerritoryAttackArea extends MapAreaImpl {
    private final String territoryName;
    private final CustomColor attackColor;

    public TerritoryAttackArea(String territoryName, List<Location> polygonArea, CustomColor attackColor) {
        super(
                MapDataUtils.sanitizeFeatureId("territory-attack-area-" + territoryName),
                "wynntils:territory:attack:area",
                null,
                polygonArea);
        this.territoryName = territoryName;
        this.attackColor = attackColor;
    }

    @Override
    public Optional<MapAreaAttributes> getAttributes() {
        return Optional.of(new AbstractMapAreaAttributes() {
            @Override
            public Optional<String> getLabel() {
                return Optional.of(territoryName);
            }

            @Override
            public Optional<MapMarkerOptions> getMarkerOptions() {
                return Optional.of(new MapMarkerOptionsBuilder().withBeaconColor(attackColor));
            }
        });
    }
}
