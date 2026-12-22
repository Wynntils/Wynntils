/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.attributes;

import com.wynntils.services.mapdata.attributes.impl.MapMarkerOptionsImpl;
import com.wynntils.services.mapdata.attributes.impl.MapVisibilityImpl;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapDecoration;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.attributes.type.MapVisibility;
import com.wynntils.services.mapdata.paths.PathCategoriesProvider;
import com.wynntils.services.mapdata.type.MapAreaBorderStyle;
import com.wynntils.services.mapdata.type.MapIcon;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.type.TextShadow;
import java.util.List;
import java.util.Optional;

/**
 * These are the fallback attributes used by FullFeatureAttribute if no other attributes
 * are defined. These are guaranteed to be non-empty.
 */
public final class DefaultMapAttributes implements MapAttributes {
    public static final MapVisibilityImpl ICON_ALWAYS = new MapVisibilityImpl(0f, 100f, 6f);
    public static final MapVisibilityImpl ICON_NEVER = new MapVisibilityImpl(100f, 0f, 6f);
    public static final MapVisibilityImpl LABEL_ALWAYS = new MapVisibilityImpl(0f, 100f, 3f);
    public static final MapVisibilityImpl LABEL_NEVER = new MapVisibilityImpl(100f, 0f, 3f);

    public static final MapMarkerOptionsImpl DEFAULT_MARKER_OPTIONS =
            new MapMarkerOptionsImpl(0f, 15000f, 3f, CommonColors.RED, true, true, true, MapAreaBorderStyle.LAYERS, 2f);

    // Areas can be large and numerous, so their borders are only drawn nearby by default
    public static final MapMarkerOptionsImpl DEFAULT_AREA_MARKER_OPTIONS =
            new MapMarkerOptionsImpl(0f, 500f, 3f, CommonColors.RED, true, true, true, MapAreaBorderStyle.LAYERS, 2f);

    public static final DefaultMapAttributes INSTANCE = new DefaultMapAttributes(DEFAULT_MARKER_OPTIONS);
    public static final DefaultMapAttributes AREA_INSTANCE = new DefaultMapAttributes(DEFAULT_AREA_MARKER_OPTIONS);

    private final MapMarkerOptions markerOptions;

    private DefaultMapAttributes(MapMarkerOptions markerOptions) {
        this.markerOptions = markerOptions;
    }

    @Override
    public Optional<Integer> getPriority() {
        return Optional.of(500);
    }

    @Override
    public Optional<Integer> getLevel() {
        return Optional.of(0);
    }

    @Override
    public Optional<String> getLabel() {
        return Optional.of("");
    }

    @Override
    public Optional<String> getDescription() {
        return Optional.of("");
    }

    @Override
    public Optional<MapVisibility> getLabelVisibility() {
        return Optional.of(LABEL_ALWAYS);
    }

    @Override
    public Optional<CustomColor> getLabelColor() {
        return Optional.of(CommonColors.WHITE);
    }

    @Override
    public Optional<TextShadow> getLabelShadow() {
        return Optional.of(TextShadow.OUTLINE);
    }

    @Override
    public Optional<String> getIconId() {
        return Optional.of(MapIcon.NO_ICON_ID);
    }

    @Override
    public Optional<MapVisibility> getIconVisibility() {
        return Optional.of(ICON_ALWAYS);
    }

    @Override
    public Optional<CustomColor> getIconColor() {
        return Optional.of(CommonColors.WHITE);
    }

    @Override
    public Optional<MapDecoration> getIconDecoration() {
        return Optional.of(MapDecoration.NONE);
    }

    @Override
    public Optional<Boolean> getHasMarker() {
        return Optional.of(false);
    }

    @Override
    public Optional<MapMarkerOptions> getMarkerOptions() {
        return Optional.of(markerOptions);
    }

    @Override
    public Optional<List<CustomColor>> getFillColors() {
        return Optional.of(List.of(CommonColors.WHITE));
    }

    @Override
    public Optional<List<CustomColor>> getBorderColors() {
        return Optional.of(List.of(CommonColors.WHITE));
    }

    @Override
    public Optional<Float> getBorderWidth() {
        return Optional.of(1.0f);
    }

    @Override
    public Optional<String> getPathIconId() {
        return Optional.of(PathCategoriesProvider.ARROW_ICON);
    }

    @Override
    public Optional<CustomColor> getPathFillColor() {
        return Optional.of(CommonColors.LIGHT_BLUE);
    }

    @Override
    public Optional<CustomColor> getPathBorderColor() {
        return Optional.of(CommonColors.BLACK);
    }

    @Override
    public Optional<Float> getPathBorderWidth() {
        return Optional.of(1f);
    }

    @Override
    public Optional<Float> getPathWidth() {
        return Optional.of(4f);
    }

    @Override
    public Optional<CustomColor> getPathColor() {
        return Optional.of(CommonColors.LIGHT_BLUE);
    }

    @Override
    public Optional<Boolean> getHasPath() {
        return Optional.of(true);
    }
}
