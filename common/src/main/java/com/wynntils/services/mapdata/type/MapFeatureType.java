/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.type;

import com.wynntils.core.persisted.config.NullableConfig;
import com.wynntils.services.mapdata.features.type.MapArea;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.features.type.MapLocation;
import com.wynntils.services.mapdata.features.type.MapPath;

// This is nullable, as overrides without a type apply to every type of feature
public enum MapFeatureType implements NullableConfig {
    LOCATION(MapLocation.class),
    PATH(MapPath.class),
    AREA(MapArea.class);

    private final Class<? extends MapFeature> featureClass;

    MapFeatureType(Class<? extends MapFeature> featureClass) {
        this.featureClass = featureClass;
    }

    public boolean matches(MapFeature feature) {
        return featureClass.isInstance(feature);
    }
}
