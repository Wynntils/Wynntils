/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.attributes.resolving;

import com.wynntils.core.components.Services;
import com.wynntils.services.mapdata.attributes.DefaultMapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.attributes.type.MapVisibility;
import com.wynntils.services.mapdata.features.type.MapArea;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.type.MapCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * This will create a special type of MapAttributes that are a record with fixed values,
 * which are guaranteed to exist. It does this by extending the lookup for the
 * attribute first to the category hierarchy for the given feature, and
 * finally by going to the default value for each attribute.
 */
public final class MapAttributesResolver {
    private final List<MapAttributes> sources = new ArrayList<>();

    private MapAttributesResolver(MapFeature<?> feature, String includedProviderId) {
        // Look up providers once per feature, in precedence order, for all attributes and nested options.
        Services.MapData.getOverrideAttributesForFeature(feature).ifPresent(sources::add);
        feature.getAttributes().ifPresent(sources::add);
        for (String id = feature.getCategoryId(); id != null; id = getParentCategoryId(id)) {
            Services.MapData.getCategoryDefinitions(id, includedProviderId)
                    .map(MapCategory::getAttributes)
                    .flatMap(Optional::stream)
                    .forEachOrdered(sources::add);
        }
        sources.add(feature instanceof MapArea ? DefaultMapAttributes.AREA_INSTANCE : DefaultMapAttributes.INSTANCE);
    }

    public static ResolvedMapAttributes resolve(MapFeature feature) {
        return resolve(feature, null);
    }

    public static ResolvedMapAttributes resolve(MapFeature feature, String includedProviderId) {
        MapAttributesResolver resolver = new MapAttributesResolver(feature, includedProviderId);

        return new ResolvedMapAttributes(
                resolver.getAttribute(MapAttributes::getPriority),
                resolver.getAttribute(MapAttributes::getLevel),
                resolver.getAttribute(MapAttributes::getLabel),
                resolver.getAttribute(MapAttributes::getDescription),
                resolver.getResolvedMapVisibility(MapAttributes::getLabelVisibility),
                resolver.getAttribute(MapAttributes::getLabelColor),
                resolver.getAttribute(MapAttributes::getLabelShadow),
                resolver.getAttribute(MapAttributes::getIconId),
                resolver.getResolvedMapVisibility(MapAttributes::getIconVisibility),
                resolver.getAttribute(MapAttributes::getIconColor),
                resolver.getAttribute(MapAttributes::getIconDecoration),
                resolver.getAttribute(MapAttributes::getHasMarker),
                resolver.getResolvedMarkerOptions(MapAttributes::getMarkerOptions),
                resolver.getAttribute(MapAttributes::getFillColors),
                resolver.getAttribute(MapAttributes::getBorderColors),
                resolver.getAttribute(MapAttributes::getBorderWidth),
                resolver.getAttribute(MapAttributes::getPathIconId),
                resolver.getAttribute(MapAttributes::getPathFillColor),
                resolver.getAttribute(MapAttributes::getPathBorderColor),
                resolver.getAttribute(MapAttributes::getPathBorderWidth),
                resolver.getAttribute(MapAttributes::getPathWidth),
                resolver.getAttribute(MapAttributes::getPathColor),
                resolver.getAttribute(MapAttributes::getHasPath));
    }

    private <T> T getAttribute(Function<MapAttributes, Optional<T>> attributeGetter) {
        for (MapAttributes source : sources) {
            Optional<T> value = attributeGetter.apply(source);
            if (value.isPresent()) return value.get();
        }

        throw new IllegalStateException("Missing default map attribute");
    }

    private ResolvedMarkerOptions getResolvedMarkerOptions(
            Function<MapAttributes, Optional<MapMarkerOptions>> attributeGetter) {
        return new ResolvedMarkerOptions(
                getInheritedValue(MapMarkerOptions::getMinDistance, attributeGetter),
                getInheritedValue(MapMarkerOptions::getMaxDistance, attributeGetter),
                getInheritedValue(MapMarkerOptions::getFade, attributeGetter),
                getInheritedValue(MapMarkerOptions::getBeaconColor, attributeGetter),
                getInheritedValue(MapMarkerOptions::getHasLabel, attributeGetter),
                getInheritedValue(MapMarkerOptions::getHasDistanceLabel, attributeGetter),
                getInheritedValue(MapMarkerOptions::getHasIcon, attributeGetter),
                getInheritedValue(MapMarkerOptions::getBorderStyle, attributeGetter),
                getInheritedValue(MapMarkerOptions::getLineWidth, attributeGetter));
    }

    private ResolvedMapVisibility getResolvedMapVisibility(
            Function<MapAttributes, Optional<MapVisibility>> attributeGetter) {
        return new ResolvedMapVisibility(
                getInheritedValue(MapVisibility::getMin, attributeGetter),
                getInheritedValue(MapVisibility::getMax, attributeGetter),
                getInheritedValue(MapVisibility::getFade, attributeGetter));
    }

    private <F, T> T getInheritedValue(
            Function<F, Optional<T>> valueGetter, Function<MapAttributes, Optional<F>> attributeGetter) {
        return getAttribute(source -> attributeGetter.apply(source).flatMap(valueGetter));
    }

    private String getParentCategoryId(String categoryId) {
        int index = categoryId.lastIndexOf(':');
        if (index == -1) return null;
        return categoryId.substring(0, index);
    }
}
