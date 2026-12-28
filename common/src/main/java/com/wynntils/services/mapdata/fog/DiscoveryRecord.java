/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.util.Base64;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The set of discovery cells (chunks) one character has been near.
 * The backing set is concurrent because storage serialises it on a background thread while the game thread reveals.
 */
public final class DiscoveryRecord {
    private final Set<Long> chunks = ConcurrentHashMap.newKeySet();

    public int discoveredChunkCount() {
        return chunks.size();
    }

    /** @return whether any new chunk was discovered */
    public boolean reveal(double worldX, double worldZ, int radiusChunks, RevealShape shape) {
        int chunkX = toChunk(worldX);
        int chunkZ = toChunk(worldZ);
        boolean changed = false;
        for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                if (!shape.contains(dx, dz, radiusChunks)) continue;
                changed |= chunks.add(chunkKey(chunkX + dx, chunkZ + dz));
            }
        }
        return changed;
    }

    /** Reveals every chunk that overlaps the world-space box (inclusive corners). */
    public void revealArea(double x1, double z1, double x2, double z2) {
        for (int x = toChunk(x1); x <= toChunk(x2); x++) {
            for (int z = toChunk(z1); z <= toChunk(z2); z++) {
                chunks.add(chunkKey(x, z));
            }
        }
    }

    /** @return the chunks that were not already discovered */
    public Set<Long> reveal(Collection<Long> chunkKeys) {
        Set<Long> added = new HashSet<>();
        for (Long chunk : chunkKeys) {
            if (chunks.add(chunk)) {
                added.add(chunk);
            }
        }
        return added;
    }

    public void clear() {
        chunks.clear();
    }

    public boolean isDiscovered(double worldX, double worldZ) {
        return isDiscoveredChunk(toChunk(worldX), toChunk(worldZ));
    }

    public boolean isDiscoveredChunk(int chunkX, int chunkZ) {
        return chunks.contains(chunkKey(chunkX, chunkZ));
    }

    public static int toChunk(double world) {
        return (int) Math.floor(world) >> 4;
    }

    // Same packing as ChunkPos.asLong, without triggering Minecraft's registry bootstrap
    public static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    public static int chunkX(long chunkKey) {
        return (int) chunkKey;
    }

    public static int chunkZ(long chunkKey) {
        return (int) (chunkKey >> 32);
    }

    /**
     * Stores the chunks as one bitmap per area of 32 x 32 chunks, keyed by the area's position. Listing every chunk
     * would take about 2 MB for a fully discovered map.
     */
    public static final class DiscoveryRecordSerializer
            implements JsonSerializer<DiscoveryRecord>, JsonDeserializer<DiscoveryRecord> {
        private static final int AREA_BITS = 5;
        private static final int AREA_SIZE = 1 << AREA_BITS;
        private static final int AREA_MASK = AREA_SIZE - 1;

        @Override
        public JsonElement serialize(DiscoveryRecord record, Type type, JsonSerializationContext context) {
            Map<String, BitSet> areas = new TreeMap<>();
            for (long chunk : record.chunks) {
                int chunkX = chunkX(chunk);
                int chunkZ = chunkZ(chunk);
                areas.computeIfAbsent((chunkX >> AREA_BITS) + "," + (chunkZ >> AREA_BITS), _ -> new BitSet())
                        .set((chunkZ & AREA_MASK) * AREA_SIZE + (chunkX & AREA_MASK));
            }

            JsonObject json = new JsonObject();
            areas.forEach(
                    (area, bitmap) -> json.addProperty(area, Base64.getEncoder().encodeToString(bitmap.toByteArray())));
            return json;
        }

        @Override
        public DiscoveryRecord deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
            DiscoveryRecord record = new DiscoveryRecord();
            json.getAsJsonObject().asMap().forEach((area, bitmap) -> {
                String[] position = area.split(",");
                int firstChunkX = Integer.parseInt(position[0]) << AREA_BITS;
                int firstChunkZ = Integer.parseInt(position[1]) << AREA_BITS;
                BitSet.valueOf(Base64.getDecoder().decode(bitmap.getAsString())).stream()
                        .forEach(bit -> record.chunks.add(
                                chunkKey(firstChunkX + (bit & AREA_MASK), firstChunkZ + (bit >> AREA_BITS))));
            });
            return record;
        }
    }
}
