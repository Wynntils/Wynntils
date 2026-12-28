/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestMapRegions {
    // 20 x 10 chunks: a C-shaped region on the left, a square one on the right, sea everywhere else
    private static final MapRegions REGIONS = new MapRegions(new MapRegions.Profile(
            new MapRegions.Area(-160, -160, 159, -1),
            List.of(
                    region("C", -160, -160, -80, -160, -80, -128, -128, -128, -128, -64, -80, -64, -80, -32, -160, -32),
                    region("Square", 96, -128, 160, -128, 160, -64, 96, -64))));

    @Test
    public void onlyTheRegionItselfCountsAsEntered() {
        Assertions.assertTrue(REGIONS.revealAreaAt(-10, -10).isPresent());
        Assertions.assertTrue(REGIONS.revealAreaAt(6, -8).isPresent());
        Assertions.assertTrue(REGIONS.revealAreaAt(-7, -6).isEmpty()); // the gap in the C
        Assertions.assertTrue(REGIONS.revealAreaAt(0, -5).isEmpty()); // sea
        Assertions.assertTrue(REGIONS.revealAreaAt(50, 50).isEmpty()); // off the main map
    }

    @Test
    public void everyChunkOfTheMainMapIsRevealedByExactlyOneRegion() {
        Set<Long> revealed = new HashSet<>();
        int total = 0;
        for (RevealArea area : List.of(
                REGIONS.revealAreaAt(-10, -10).orElseThrow(),
                REGIONS.revealAreaAt(6, -8).orElseThrow())) {
            revealed.addAll(area.chunks());
            total += area.chunks().size();
        }

        Assertions.assertEquals(200, total);
        Assertions.assertEquals(200, revealed.size());
    }

    @Test
    public void seaIsRevealedWithTheNearestRegion() {
        RevealArea square = REGIONS.revealAreaAt(6, -8).orElseThrow();

        Assertions.assertTrue(square.chunks().contains(DiscoveryRecord.chunkKey(4, -7)));
        Assertions.assertFalse(square.chunks().contains(DiscoveryRecord.chunkKey(-4, -10)));
    }

    @Test
    public void theCenterIsInsideTheRegionEvenWhenTheAverageIsNot() {
        long center = REGIONS.revealAreaAt(-10, -10).orElseThrow().centerChunk();

        Assertions.assertTrue(REGIONS.revealAreaAt(DiscoveryRecord.chunkX(center), DiscoveryRecord.chunkZ(center))
                .isPresent());
    }

    @Test
    public void separateMapsLeaveOutTheirOverlapWithTheMainMap() {
        RevealArea area = REGIONS.separateMapArea(-160, -192, -1, -129); // 10 x 4 chunks, half on the main map

        Assertions.assertEquals(20, area.chunks().size());
        Assertions.assertTrue(area.chunks().stream()
                .noneMatch(chunk -> REGIONS.isInMainMap(DiscoveryRecord.chunkX(chunk), DiscoveryRecord.chunkZ(chunk))));
    }

    private static MapRegions.Region region(String name, int... coordinates) {
        List<MapRegions.Point> points = new ArrayList<>();
        for (int i = 0; i < coordinates.length; i += 2) {
            points.add(new MapRegions.Point(coordinates[i], coordinates[i + 1]));
        }
        return new MapRegions.Region(name, points);
    }
}
