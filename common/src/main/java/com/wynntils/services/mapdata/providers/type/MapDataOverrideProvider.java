/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.providers.type;

import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.type.MapDataProvidedType;
import com.wynntils.services.mapdata.type.MapFeatureType;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

public interface MapDataOverrideProvider {
    /**
     * Get the attributes that are overriden by this provider.
     *
     * @param mapFeature The map feature to get the attributes for.
     * @return The attributes that are overriden by this provider.
     */
    MapAttributes getOverrideAttributes(MapFeature mapFeature);

    /**
     * The list of feature ids that are overriden by this provider.
     *
     * @return The feature ids that are overriden by this provider.
     */
    Stream<String> getOverridenFeatureIds();

    /**
     * The list of category ids that are overriden by this provider.
     *
     * @return The category ids that are overriden by this provider.
     */
    Stream<String> getOverridenCategoryIds();

    /**
     * The type of features this provider overrides. Features of other types are not affected,
     * even if their id or category id matches.
     *
     * @return The type of features, or empty if this provider overrides every type.
     */
    default Optional<MapFeatureType> getOverridenFeatureType() {
        return Optional.empty();
    }

    void onChange(Consumer<MapDataProvidedType> callback);
}
