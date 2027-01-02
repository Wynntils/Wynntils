/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers.type;

import com.wynntils.services.mapdata.type.MapFeatureType;
import com.wynntils.utils.EnumUtils;

public enum OverrideType {
    MAP_LOCATION_OVERRIDE(MapFeatureType.LOCATION),
    MAP_PATH_OVERRIDE(MapFeatureType.PATH),
    MAP_AREA_OVERRIDE(MapFeatureType.AREA);

    private final MapFeatureType featureType;

    OverrideType(MapFeatureType featureType) {
        this.featureType = featureType;
    }

    public MapFeatureType getFeatureType() {
        return featureType;
    }

    public String getDisplayName() {
        return EnumUtils.toNiceString(name());
    }
}
