/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import com.wynntils.utils.MathUtils;
import java.util.Set;

/**
 * Fog clearing in a growing circle over chunks that are already recorded as discovered. The clock starts when the
 * animation is first drawn, so it is not missed while no map is showing.
 */
public final class RevealAnimation {
    private static final int CHUNK_SIZE = 16;
    // Narrower than this and single chunks become visible in the edge of the circle
    private static final float EDGE_WIDTH = 32;
    private static final long NOT_STARTED = -1;
    private static final float MILLIS_PER_ROOT_BLOCK = 150;
    private static final float MIN_DURATION_MILLIS = 1500;
    private static final float MAX_DURATION_MILLIS = 4000;

    private final Set<Long> chunks;
    private final int centerChunkX;
    private final int centerChunkZ;
    private final float nearest;
    private final float farthest;
    private final float duration;

    private long startTime = NOT_STARTED;

    /** @param chunks the newly discovered chunks; must not be empty */
    public RevealAnimation(long centerChunk, Set<Long> chunks) {
        this.chunks = chunks;
        this.centerChunkX = DiscoveryRecord.chunkX(centerChunk);
        this.centerChunkZ = DiscoveryRecord.chunkZ(centerChunk);

        float nearest = Float.MAX_VALUE;
        float farthest = 0;
        for (long chunk : chunks) {
            float distance = distance(DiscoveryRecord.chunkX(chunk), DiscoveryRecord.chunkZ(chunk));
            nearest = Math.min(nearest, distance);
            farthest = Math.max(farthest, distance);
        }
        this.nearest = nearest;
        this.farthest = farthest;
        this.duration = MathUtils.clamp(
                MILLIS_PER_ROOT_BLOCK * (float) Math.sqrt(farthest), MIN_DURATION_MILLIS, MAX_DURATION_MILLIS);
    }

    public boolean contains(int chunkX, int chunkZ) {
        return chunks.contains(DiscoveryRecord.chunkKey(chunkX, chunkZ));
    }

    /** Whether any of its chunks are in the given range of chunks (inclusive corners). */
    public boolean touches(int chunkX1, int chunkZ1, int chunkX2, int chunkZ2) {
        return chunks.stream().anyMatch(chunk -> {
            int x = DiscoveryRecord.chunkX(chunk);
            int z = DiscoveryRecord.chunkZ(chunk);
            return x >= chunkX1 && x <= chunkX2 && z >= chunkZ1 && z <= chunkZ2;
        });
    }

    public void start(long now) {
        if (startTime == NOT_STARTED) {
            startTime = now;
        }
    }

    public boolean isFinished(long now) {
        return startTime != NOT_STARTED && now - startTime >= duration;
    }

    /** How clear one of its chunks is, from 0 (fogged) to 1 (clear). */
    public float visibility(int chunkX, int chunkZ, long now) {
        if (startTime == NOT_STARTED) return 0;

        float time = MathUtils.clamp((now - startTime) / duration, 0f, 1f);
        float easedTime = (float) Math.sin(Math.PI / 2 * time);
        float front = nearest - EDGE_WIDTH / 2 + (farthest - nearest + EDGE_WIDTH) * easedTime;
        return MathUtils.clamp((front - distance(chunkX, chunkZ)) / EDGE_WIDTH + 0.5f, 0f, 1f);
    }

    private float distance(int chunkX, int chunkZ) {
        return (float) Math.hypot(chunkX - centerChunkX, chunkZ - centerChunkZ) * CHUNK_SIZE;
    }
}
