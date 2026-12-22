/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.attributes.resolving;

import com.wynntils.services.mapdata.attributes.merge.MapAttributesMerger;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapDecoration;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.attributes.type.MapVisibility;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.type.TextShadow;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

// This is a special class of MapAttributes. It is used to combine multiple MapAttributes into one, provided
// by override providers. The order of priority as to which MapAttributes are used is determined by the original
// order of the MapAttributes passed to the constructor.
public final class OverrideMapAttributes implements MapAttributes {
    private final List<MapAttributes> attributes;

    private OverrideMapAttributes(List<MapAttributes> attributes) {
        this.attributes = attributes;
    }

    public static Optional<MapAttributes> from(List<MapAttributes> attributes) {
        return attributes == null || attributes.isEmpty()
                ? Optional.empty()
                : Optional.of(new OverrideMapAttributes(attributes));
    }

    // Overrides only contain the values that differ from the inherited ones. This means that attributes made up of
    // multiple values (visibilities and marker options) can be spread over multiple overrides, for example on a
    // parent and a child category, so those need to be combined instead of using this method.
    public <T> Optional<T> resolveAttribute(Function<MapAttributes, Optional<T>> valueGetter) {
        for (MapAttributes attribute : attributes) {
            Optional<T> value = valueGetter.apply(attribute);
            if (value.isPresent()) {
                return value;
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<Integer> getPriority() {
        return resolveAttribute(MapAttributes::getPriority);
    }

    @Override
    public Optional<Integer> getLevel() {
        return resolveAttribute(MapAttributes::getLevel);
    }

    @Override
    public Optional<String> getLabel() {
        return resolveAttribute(MapAttributes::getLabel);
    }

    @Override
    public Optional<String> getDescription() {
        return resolveAttribute(MapAttributes::getDescription);
    }

    @Override
    public Optional<MapVisibility> getLabelVisibility() {
        return Optional.ofNullable(
                MapAttributesMerger.mergeVisibilities(attributes, MapAttributes::getLabelVisibility));
    }

    @Override
    public Optional<CustomColor> getLabelColor() {
        return resolveAttribute(MapAttributes::getLabelColor);
    }

    @Override
    public Optional<TextShadow> getLabelShadow() {
        return resolveAttribute(MapAttributes::getLabelShadow);
    }

    @Override
    public Optional<String> getIconId() {
        return resolveAttribute(MapAttributes::getIconId);
    }

    @Override
    public Optional<MapVisibility> getIconVisibility() {
        return Optional.ofNullable(MapAttributesMerger.mergeVisibilities(attributes, MapAttributes::getIconVisibility));
    }

    @Override
    public Optional<CustomColor> getIconColor() {
        return resolveAttribute(MapAttributes::getIconColor);
    }

    @Override
    public Optional<MapDecoration> getIconDecoration() {
        return resolveAttribute(MapAttributes::getIconDecoration);
    }

    @Override
    public Optional<Boolean> getHasMarker() {
        return resolveAttribute(MapAttributes::getHasMarker);
    }

    @Override
    public Optional<MapMarkerOptions> getMarkerOptions() {
        return Optional.ofNullable(MapAttributesMerger.mergeMarkerOptions(attributes));
    }

    @Override
    public Optional<List<CustomColor>> getFillColors() {
        return resolveAttribute(MapAttributes::getFillColors);
    }

    @Override
    public Optional<List<CustomColor>> getBorderColors() {
        return resolveAttribute(MapAttributes::getBorderColors);
    }

    @Override
    public Optional<Float> getBorderWidth() {
        return resolveAttribute(MapAttributes::getBorderWidth);
    }

    @Override
    public Optional<String> getPathIconId() {
        return resolveAttribute(MapAttributes::getPathIconId);
    }

    @Override
    public Optional<CustomColor> getPathFillColor() {
        return resolveAttribute(MapAttributes::getPathFillColor);
    }

    @Override
    public Optional<CustomColor> getPathBorderColor() {
        return resolveAttribute(MapAttributes::getPathBorderColor);
    }

    @Override
    public Optional<Float> getPathBorderWidth() {
        return resolveAttribute(MapAttributes::getPathBorderWidth);
    }

    @Override
    public Optional<Float> getPathWidth() {
        return resolveAttribute(MapAttributes::getPathWidth);
    }

    @Override
    public Optional<CustomColor> getPathColor() {
        return resolveAttribute(MapAttributes::getPathColor);
    }

    @Override
    public Optional<Boolean> getHasPath() {
        return resolveAttribute(MapAttributes::getHasPath);
    }
}
