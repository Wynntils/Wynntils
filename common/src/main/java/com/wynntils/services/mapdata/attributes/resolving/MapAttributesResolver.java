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
    // Everything that can provide attributes for the feature, in the order they should be checked.
    // This is only collected once, as doing it separately for each attribute is very slow.
    private final List<MapAttributes> attributeSources;

    private MapAttributesResolver(MapFeature feature, String includedProviderId) {
        this.attributeSources = collectAttributeSources(feature, includedProviderId);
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

    private static List<MapAttributes> collectAttributeSources(MapFeature feature, String includedProviderId) {
        List<MapAttributes> sources = new ArrayList<>();

        // Check if there is a override provider for this feature or category
        Services.MapData.getOverrideAttributesForFeature(feature).ifPresent(sources::add);

        // Check if the feature has its own attributes
        Optional<MapAttributes> featureAttributes = feature.getAttributes();
        featureAttributes.ifPresent(sources::add);

        // Then try the category, and all of its parents. Multiple providers might provide
        // MapAttributes to the same category, so keep all of them (in the arbitrary order
        // that Services.MapData gave them to us).
        Services.MapData.getCategoryHierarchy(feature.getCategoryId(), includedProviderId)
                .map(MapCategory::getAttributes)
                .flatMap(Optional::stream)
                .forEach(sources::add);

        // Otherwise use the fallback default values
        sources.add(feature instanceof MapArea ? DefaultMapAttributes.AREA_INSTANCE : DefaultMapAttributes.INSTANCE);

        return sources;
    }

    private <T> T getAttribute(Function<MapAttributes, Optional<T>> attributeGetter) {
        for (MapAttributes source : attributeSources) {
            Optional<T> attribute = attributeGetter.apply(source);
            if (attribute.isPresent()) {
                return attribute.get();
            }
        }

        throw new IllegalStateException("The default map attributes are missing an attribute");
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
        // A source might have the attribute, but not the value we're looking for
        return getAttribute(source -> attributeGetter.apply(source).flatMap(valueGetter));
    }
}
