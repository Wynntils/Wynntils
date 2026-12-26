/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Service;
import com.wynntils.core.components.Services;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.features.map.MapFogOfWarFeature;
import com.wynntils.services.hades.providers.PlayerProvider;
import com.wynntils.services.map.MapTexture;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.services.mapdata.features.builtin.FoundChestLocation;
import com.wynntils.services.mapdata.features.builtin.WaypointLocation;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.features.type.MapLocation;
import com.wynntils.services.mapdata.fog.DiscoveryRecord;
import com.wynntils.services.mapdata.fog.FogMasks;
import com.wynntils.services.mapdata.fog.FogOverlay;
import com.wynntils.services.mapdata.fog.FogStyle;
import com.wynntils.utils.MathUtils;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.BoundingBox;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks which chunks have been discovered. The settings live on {@link MapFogOfWarFeature}. */
public final class FogOfWarService extends Service {
    private static final int MIN_REVEAL_RADIUS = 1;
    private static final int MAX_REVEAL_RADIUS = 8;
    private static final int MAX_COMMAND_REVEAL_RADIUS = 64;
    private static final String NO_CHARACTER_ID = "-";
    private static final String GLOBAL_RECORD_ID = "global";
    // Shown while no character is selected in per-character mode: everything fogged, never written to
    private static final DiscoveryRecord NOTHING_DISCOVERED = new DiscoveryRecord();

    // Keyed by character id. Concrete map type so Gson deserialises into one that is safe to serialise on the
    // storage thread while the game thread adds to it
    @Persisted
    private final Storage<ConcurrentHashMap<String, DiscoveryRecord>> discoveryRecords =
            new Storage<>(new ConcurrentHashMap<>());

    private final FogMasks fogMasks = new FogMasks();

    private DiscoveryRecord currentRecord;

    public FogOfWarService() {
        super(List.of());
    }

    /** Discovers the chunks around the player, if they are somewhere the map covers. */
    public void discoverAroundPlayer() {
        Optional<DiscoveryRecord> record = writableRecord();
        if (record.isEmpty() || !Models.WorldState.onWorld() || Models.Housing.isOnHousing()) return;

        double x = McUtils.player().getX();
        double z = McUtils.player().getZ();
        BoundingBox playerBlock = new BoundingBox((float) x, (float) z, (float) x + 1, (float) z + 1);
        if (Services.Map.getMapsForBoundingBox(playerBlock).isEmpty()) return;

        int radius = MathUtils.clamp(feature().revealRadius.get(), MIN_REVEAL_RADIUS, MAX_REVEAL_RADIUS);
        if (!record.get().reveal(x, z, radius, feature().revealShape.get())) return;

        recordChanged();
    }

    /**
     * Reveals every chunk of every map tile for the current record.
     * @return whether there was a record to reveal into
     */
    public boolean revealAll() {
        Optional<DiscoveryRecord> record = writableRecord();
        if (record.isEmpty()) return false;

        for (MapTexture map : Services.Map.getMaps()) {
            record.get().revealArea(map.getX1(), map.getZ1(), map.getX2(), map.getZ2());
        }
        recordChanged();
        return true;
    }

    /**
     * Reveals the configured shape around the player with the given radius in chunks.
     * @return whether there was a record to reveal into
     */
    public boolean revealAround(int radiusChunks) {
        Optional<DiscoveryRecord> record = writableRecord();
        if (record.isEmpty()) return false;

        int radius = MathUtils.clamp(radiusChunks, MIN_REVEAL_RADIUS, MAX_COMMAND_REVEAL_RADIUS);
        record.get()
                .reveal(
                        McUtils.player().getX(),
                        McUtils.player().getZ(),
                        radius,
                        feature().revealShape.get());
        recordChanged();
        return true;
    }

    /** @return whether there was a record to reset */
    public boolean resetCurrentRecord() {
        Optional<DiscoveryRecord> record = writableRecord();
        if (record.isEmpty()) return false;

        record.get().clear();
        recordChanged();
        return true;
    }

    /** What to draw over a tile, or empty when fog should not be drawn. */
    public Optional<FogOverlay> fogOverlay(MapTexture map) {
        FogStyle style = feature().fogStyle.get();
        return activeRecord()
                .map(record ->
                        new FogOverlay(style, fogMasks.maskFor(map, record), FogMasks.PADDING_BLOCKS, fogColor(style)));
    }

    public CustomColor fogColor(FogStyle style) {
        return style == FogStyle.CUSTOM ? feature().customFogColor.get() : style.color();
    }

    /** Whether a feature is withheld because its location is not discovered. Areas and paths never are. */
    public boolean isHidden(MapFeature mapFeature, ResolvedMapAttributes attributes) {
        if (!feature().hideUndiscoveredContent.get()) return false;

        return activeRecord()
                .map(record -> isHidden(mapFeature, attributes.hasMarker(), record))
                .orElse(false);
    }

    static boolean isHidden(MapFeature mapFeature, boolean isMarked, DiscoveryRecord record) {
        return mapFeature instanceof MapLocation location
                && !isMarked
                && !isPlayerContent(location)
                && !record.isDiscovered(
                        location.getLocation().x(), location.getLocation().z());
    }

    /** Things the player placed or found themselves, and other players. */
    private static boolean isPlayerContent(MapLocation location) {
        return location instanceof WaypointLocation
                || location instanceof FoundChestLocation
                || location instanceof PlayerProvider.RemotePlayerLocation;
    }

    /** Frees the mask textures and forgets the current record; both are rebuilt from storage when next needed. */
    public void release() {
        fogMasks.release();
        currentRecord = null;
    }

    /** The record fog is drawn from; empty only while the feature is disabled. */
    private Optional<DiscoveryRecord> activeRecord() {
        if (!feature().isEnabled()) return Optional.empty();

        String recordId = recordId();
        bind(
                recordId == null
                        ? NOTHING_DISCOVERED
                        : discoveryRecords.get().computeIfAbsent(recordId, _ -> new DiscoveryRecord()));
        return Optional.of(currentRecord);
    }

    /** The record that may be revealed into; empty while there is nothing to attribute discoveries to. */
    private Optional<DiscoveryRecord> writableRecord() {
        return activeRecord().filter(record -> record != NOTHING_DISCOVERED);
    }

    /** Storage key for the current record, or null while per-character fog has no character to attribute to. */
    private String recordId() {
        if (!feature().perCharacter.get()) return GLOBAL_RECORD_ID;
        if (!Models.Character.hasCharacter()) return null;

        // The id is still the placeholder between selecting a character and the character info scan
        String characterId = Models.Character.getId();
        return characterId.equals(NO_CHARACTER_ID) ? null : characterId;
    }

    private void bind(DiscoveryRecord record) {
        if (record == currentRecord) return;

        currentRecord = record;
        fogMasks.invalidate();
    }

    private void recordChanged() {
        discoveryRecords.touched();
        fogMasks.invalidate();
    }

    private static MapFogOfWarFeature feature() {
        return Managers.Feature.getFeatureInstance(MapFogOfWarFeature.class);
    }
}
