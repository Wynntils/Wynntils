/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.google.gson.JsonObject;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.services.mapdata.attributes.MapAttributesBuilder;
import com.wynntils.services.mapdata.attributes.MapMarkerOptionsBuilder;
import com.wynntils.services.mapdata.attributes.impl.MapAttributesImpl;
import com.wynntils.services.mapdata.attributes.impl.MapVisibilityImpl;
import com.wynntils.services.mapdata.attributes.resolving.MapAttributesResolver;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.features.impl.MapAreaImpl;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.providers.json.JsonOverrideProvider;
import com.wynntils.services.mapdata.providers.type.MapDataOverrideProvider;
import com.wynntils.services.mapdata.type.MapFeatureType;
import com.wynntils.utils.mc.type.Location;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestMapOverrideTypes {
    private static final String CATEGORY = "test:overrides";
    private static final MapFeature LOCATION =
            new MapLocationImpl("test-location", CATEGORY, null, new Location(0, 0, 0));
    private static final MapFeature AREA = new MapAreaImpl(
            "test-area",
            CATEGORY,
            null,
            List.of(new Location(10, 0, 10), new Location(0, 0, 10), new Location(0, 0, 0), new Location(10, 0, 0)));

    private static Map<String, MapDataOverrideProvider> overrideProviders;

    @BeforeAll
    @SuppressWarnings("unchecked")
    public static void setup() throws ReflectiveOperationException {
        WynntilsMod.setupTestEnv();

        // Registering overrides the normal way needs a running client
        Field field = MapDataService.class.getDeclaredField("overrideProviders");
        field.setAccessible(true);
        overrideProviders = (Map<String, MapDataOverrideProvider>) field.get(Services.MapData);
    }

    @AfterEach
    public void cleanup() {
        overrideProviders.clear();
    }

    private static JsonOverrideProvider override(String id, String label, MapFeatureType type) {
        MapAttributesImpl attributes = new MapAttributesBuilder()
                .setLabel(label)
                .asLocationAttributes()
                .build();
        return new JsonOverrideProvider(id, attributes, Set.of(), Set.of(CATEGORY), type);
    }

    private static String label(MapFeature feature) {
        return MapAttributesResolver.resolve(feature).label();
    }

    @Test
    public void typedOverrides_onlyApplyToTheirType() {
        overrideProviders.put("area", override("area", "area label", MapFeatureType.AREA));
        overrideProviders.put("location", override("location", "location label", MapFeatureType.LOCATION));

        Assertions.assertEquals("area label", label(AREA));
        Assertions.assertEquals("location label", label(LOCATION));
    }

    @Test
    public void untypedOverride_appliesToEveryType() {
        overrideProviders.put("custom", override("custom", "shared label", null));

        Assertions.assertEquals("shared label", label(AREA));
        Assertions.assertEquals("shared label", label(LOCATION));
    }

    @Test
    public void oldOverride_getsTypeFromId() {
        Assertions.assertEquals(
                Optional.of(MapFeatureType.LOCATION),
                override("map_location_override:" + CATEGORY, "", null).getOverridenFeatureType());
        Assertions.assertEquals(
                Optional.of(MapFeatureType.PATH),
                override("map_path_override:" + CATEGORY, "", null).getOverridenFeatureType());
        Assertions.assertEquals(
                Optional.of(MapFeatureType.AREA),
                override("map_area_override:" + CATEGORY, "", null).getOverridenFeatureType());
    }

    @Test
    public void json_typeSurvivesSavingAndLoading() {
        JsonOverrideProvider typed = reload(override("typed", "", MapFeatureType.AREA));
        JsonOverrideProvider untyped = reload(override("untyped", "", null));

        Assertions.assertEquals(Optional.of(MapFeatureType.AREA), typed.getOverridenFeatureType());
        Assertions.assertEquals(Optional.empty(), untyped.getOverridenFeatureType());
    }

    @Test
    public void json_missingTypeStillLoads() {
        JsonObject json = Managers.Json.GSON
                .toJsonTree(override("map_area_override:" + CATEGORY, "", MapFeatureType.AREA))
                .getAsJsonObject();
        json.remove("featureType");

        Assertions.assertEquals(
                Optional.of(MapFeatureType.AREA),
                Managers.Json.GSON.fromJson(json, JsonOverrideProvider.class).getOverridenFeatureType());
    }

    @Test
    public void categoryAttributes_onlyIncludeSelectedType() {
        overrideProviders.put("area", override("area", "area label", MapFeatureType.AREA));

        Assertions.assertEquals(
                Optional.of("area label"),
                Services.MapData.getOwnAttributesForCategory(CATEGORY, MapFeatureType.AREA)
                        .flatMap(MapAttributes::getLabel));
        Assertions.assertEquals(
                Optional.empty(),
                Services.MapData.getOwnAttributesForCategory(CATEGORY, MapFeatureType.LOCATION)
                        .flatMap(MapAttributes::getLabel));
        Assertions.assertEquals(
                Optional.of("area label"),
                Services.MapData.getInheritedAttributesForCategory(CATEGORY + ":child", MapFeatureType.AREA)
                        .flatMap(MapAttributes::getLabel));
        Assertions.assertEquals(
                Optional.empty(),
                Services.MapData.getInheritedAttributesForCategory(CATEGORY + ":child", MapFeatureType.LOCATION)
                        .flatMap(MapAttributes::getLabel));
    }

    @Test
    public void parentAndChildOverrides_areCombined() {
        MapAttributesImpl child = new MapAttributesBuilder()
                .setMarkerOptions(
                        new MapMarkerOptionsBuilder().withMaxDistance(300f).build())
                .setLabelVisibility(new MapVisibilityImpl(20f, null, null))
                .setIconVisibility(new MapVisibilityImpl(30f, null, null))
                .asLocationAttributes()
                .build();
        MapAttributesImpl parent = new MapAttributesBuilder()
                .setMarkerOptions(new MapMarkerOptionsBuilder()
                        .withMaxDistance(900f)
                        .withHasLabel(false)
                        .build())
                .setLabelVisibility(new MapVisibilityImpl(40f, 60f, null))
                .setIconVisibility(new MapVisibilityImpl(40f, 70f, null))
                .asLocationAttributes()
                .build();
        overrideProviders.put(
                "child", new JsonOverrideProvider("child", child, Set.of(), Set.of(CATEGORY), MapFeatureType.LOCATION));
        overrideProviders.put(
                "parent",
                new JsonOverrideProvider("parent", parent, Set.of(), Set.of("test"), MapFeatureType.LOCATION));

        ResolvedMapAttributes attributes = MapAttributesResolver.resolve(LOCATION);

        Assertions.assertEquals(300f, attributes.markerOptions().maxDistance());
        Assertions.assertFalse(attributes.markerOptions().hasLabel());
        Assertions.assertEquals(20f, attributes.labelVisibility().min());
        Assertions.assertEquals(60f, attributes.labelVisibility().max());
        Assertions.assertEquals(30f, attributes.iconVisibility().min());
        Assertions.assertEquals(70f, attributes.iconVisibility().max());
    }

    private static JsonOverrideProvider reload(JsonOverrideProvider provider) {
        return Managers.Json.GSON.fromJson(Managers.Json.GSON.toJson(provider), JsonOverrideProvider.class);
    }
}
