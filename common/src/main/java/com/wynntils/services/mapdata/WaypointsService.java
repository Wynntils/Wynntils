/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.google.gson.JsonSyntaxException;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Service;
import com.wynntils.core.components.Services;
import com.wynntils.core.mod.event.WynntilsInitEvent;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.features.map.MainMapFeature;
import com.wynntils.models.containers.LootChestModel;
import com.wynntils.services.map.pois.CustomPoi;
import com.wynntils.services.mapdata.attributes.DefaultMapAttributes;
import com.wynntils.services.mapdata.attributes.MapAttributesBuilder;
import com.wynntils.services.mapdata.attributes.impl.MapLocationAttributesImpl;
import com.wynntils.services.mapdata.attributes.impl.MapVisibilityImpl;
import com.wynntils.services.mapdata.attributes.type.MapVisibility;
import com.wynntils.services.mapdata.features.builtin.WaypointLocation;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.impl.MapIconImpl;
import com.wynntils.services.mapdata.providers.builtin.MapIconsProvider;
import com.wynntils.services.mapdata.providers.builtin.WaypointsProvider;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.type.Location;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

public class WaypointsService extends Service {
    private static final WaypointsProvider WAYPOINTS_PROVIDER = new WaypointsProvider();

    @Persisted
    private final Storage<List<WaypointLocation>> waypoints = new Storage<>(new ArrayList<>());

    @Persisted
    private final Storage<List<MapIconImpl>> customIcons = new Storage<>(new ArrayList<>());

    private List<MapIconImpl> loadedCustomIcons = List.of();

    public WaypointsService() {
        super(List.of());
    }

    @SubscribeEvent
    public void onModInitFinished(WynntilsInitEvent.ModInitFinished event) {
        Services.MapData.registerBuiltInProvider(WAYPOINTS_PROVIDER, this, true);
    }

    @Override
    public void onStorageLoad(Storage<?> storage) {
        if (storage == waypoints) {
            WAYPOINTS_PROVIDER.updateWaypoints(waypoints.get());
        }

        if (storage == customIcons) {
            // Icons with a bad or too large texture are deserialized as null
            customIcons.get().removeIf(Objects::isNull);
            WAYPOINTS_PROVIDER.updateIcons(customIcons.get());

            closeReplacedIcons(loadedCustomIcons, customIcons.get());
            loadedCustomIcons = List.copyOf(customIcons.get());
        }
    }

    public List<WaypointLocation> getWaypoints() {
        return Collections.unmodifiableList(waypoints.get());
    }

    public List<MapIconImpl> getCustomIcons() {
        return Collections.unmodifiableList(customIcons.get());
    }

    public Set<String> getCategories() {
        return getWaypoints().stream().map(MapLocationImpl::getCategoryId).collect(Collectors.toUnmodifiableSet());
    }

    public void addCustomIcon(MapIconImpl iconToAdd) {
        customIcons.get().add(iconToAdd);
        customIcons.touched();
        WAYPOINTS_PROVIDER.updateIcons(customIcons.get());
        loadedCustomIcons = List.copyOf(customIcons.get());
    }

    public void removeCustomIcon(MapIconImpl iconToRemove) {
        if (!customIcons.get().remove(iconToRemove)) return;

        customIcons.touched();
        WAYPOINTS_PROVIDER.updateIcons(customIcons.get());
        loadedCustomIcons = List.copyOf(customIcons.get());
        iconToRemove.close();
    }

    public void addWaypoint(WaypointLocation waypoint) {
        waypoints.get().add(waypoint);
        waypoints.touched();
        WAYPOINTS_PROVIDER.updateWaypoints(waypoints.get());
    }

    public void addWaypointAtIndex(WaypointLocation waypoint, int index) {
        waypoints.get().add(index, waypoint);
        waypoints.touched();
        WAYPOINTS_PROVIDER.updateWaypoints(waypoints.get());
    }

    public void reorderWaypoints(WaypointLocation waypointA, WaypointLocation waypointB) {
        Collections.swap(
                waypoints.get(),
                waypoints.get().indexOf(waypointA),
                waypoints.get().indexOf(waypointB));

        waypoints.touched();
    }

    public void removeWaypoint(WaypointLocation waypoint) {
        waypoints.get().remove(waypoint);
        waypoints.touched();
        WAYPOINTS_PROVIDER.updateWaypoints(waypoints.get());
    }

    public int importWaypoints() {
        String clipboard = McUtils.mc().keyboardHandler.getClipboard();

        WaypointLocation[] newWaypoints;
        try {
            newWaypoints = Managers.Json.GSON.fromJson(clipboard, WaypointLocation[].class);
        } catch (JsonSyntaxException e) {
            McUtils.sendErrorToClient(I18n.get("service.wynntils.waypoint.importError"));
            return -1;
        }

        if (newWaypoints == null) {
            McUtils.sendErrorToClient(I18n.get("service.wynntils.waypoint.importError"));
            return -1;
        }

        // Only add waypoints that don't already exist
        List<WaypointLocation> waypointsToAdd = Stream.of(newWaypoints)
                .filter(newWaypoint -> waypoints.get().stream()
                        .noneMatch(existingWaypoint ->
                                existingWaypoint.getFeatureId().equals(newWaypoint.getFeatureId())))
                .toList();

        waypoints.get().addAll(waypointsToAdd);
        waypoints.touched();
        WAYPOINTS_PROVIDER.updateWaypoints(waypoints.get());

        McUtils.sendMessageToClient(
                Component.translatable("service.wynntils.waypoint.importSuccess", waypointsToAdd.size())
                        .withStyle(ChatFormatting.GREEN));

        return waypointsToAdd.size();
    }

    // region Poi Migration
    public void startPoiMigration() {
        // The feature instance is not guaranteed to be present, so we have to check
        MainMapFeature featureInstance = Managers.Feature.getFeatureInstance(MainMapFeature.class);
        if (featureInstance == null) return;

        Config<List<CustomPoi>> customPois = featureInstance.customPois;
        if (customPois.get().isEmpty()) return;

        // Try to migrate custom pois to the new mapdata system
        // This is done on storage load, as configs are loaded before storages
        List<CustomPoi> migratedPois = new ArrayList<>();
        for (CustomPoi customPoi : customPois.get()) {
            if (migrateToMapdata(customPoi)) {
                migratedPois.add(customPoi);
            }
        }

        WynntilsMod.info("MapData Migration: Custom Pois: " + customPois.get().size());
        WynntilsMod.info("MapData Migration: User waypoints: " + migratedPois.size());

        customPois.get().removeAll(migratedPois);
        customPois.touched();
    }

    // This feature ports old custom poi data to the new mapdata system
    // This is a one-time migration, but can't be removed in the foreseeable future,
    // so we can keep upfixing old configs
    private boolean migrateToMapdata(CustomPoi customPoi) {
        boolean isLootChest = LootChestModel.isCustomPoiLootChest(customPoi);
        if (isLootChest) return false;

        // This must be a user waypoint, let's migrate it
        Location location = new Location(customPoi.getLocation());
        String label = customPoi.getName();
        String subcategory = ""; // Subcategories did not use to exist

        MapLocationAttributesImpl attributes = new MapAttributesBuilder()
                .setLabel(label)
                .setIcon(MapIconsProvider.getIconIdFromTexture(customPoi.getIcon()))
                .setIconColor(customPoi.getColor())
                .setIconVisibility(new MapVisibilityImpl(
                        switch (customPoi.getVisibility()) {
                            case DEFAULT -> MapVisibility.builder().withMin(30f);
                            case ALWAYS -> DefaultMapAttributes.ICON_ALWAYS;
                            case HIDDEN -> DefaultMapAttributes.ICON_NEVER;
                        }))
                .asLocationAttributes()
                .build();

        WaypointLocation waypointLocation = new WaypointLocation(location, label, subcategory, attributes);
        Services.Waypoints.addWaypoint(waypointLocation);

        return true;
    }

    private static void closeReplacedIcons(List<MapIconImpl> oldIcons, List<MapIconImpl> newIcons) {
        Set<MapIconImpl> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        kept.addAll(newIcons);

        // updateIcons() has already removed them from the provider and the icon cache
        oldIcons.stream().filter(icon -> !kept.contains(icon)).forEach(MapIconImpl::close);
    }

    // endregion
}
