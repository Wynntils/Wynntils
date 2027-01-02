/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades.type;

import com.wynntils.services.mapdata.attributes.MapAttributesBuilder;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.mc.type.Location;

public final class PlayerPingLocation extends MapLocationImpl {
    public PlayerPingLocation(String pingTarget, Location location, PlayerPingIcon icon) {
        super(
                MapDataUtils.sanitizeFeatureId(
                        "player-ping-" + pingTarget + "-" + icon.getMapDataId() + "-" + location.hashCode()),
                "wynntils:ping:" + icon.getMapDataId(),
                new MapAttributesBuilder()
                        .setLabel(pingTarget)
                        .setMarkerOptions(new MapMarkerOptionsBuilder()
                                .withHasLabel(!pingTarget.isEmpty())
                                .build())
                        .asLocationAttributes()
                        .build(),
                location);
    }
}
