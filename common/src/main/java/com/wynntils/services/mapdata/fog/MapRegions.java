/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * The named regions of the main map. Everything in the main map that no region covers (the sea, islets, outer
 * mountains) belongs to the surroundings of the nearest region and is discovered with it.
 */
public final class MapRegions {
    public static final MapRegions EMPTY = new MapRegions(new Profile(new Area(0, 0, -1, -1), List.of()));

    private static final int CHUNK_SIZE = 16;
    private static final int NO_REGION = -1;

    private final int firstChunkX;
    private final int firstChunkZ;
    private final int width;
    private final int height;
    // Region index per chunk of the main map, row by row
    private final int[] regionByChunk;
    private final List<RevealArea> revealAreas = new ArrayList<>();

    public MapRegions(Profile profile) {
        firstChunkX = DiscoveryRecord.toChunk(profile.area().x1());
        firstChunkZ = DiscoveryRecord.toChunk(profile.area().z1());
        width = DiscoveryRecord.toChunk(profile.area().x2()) - firstChunkX + 1;
        height = DiscoveryRecord.toChunk(profile.area().z2()) - firstChunkZ + 1;

        regionByChunk = new int[width * height];
        Arrays.fill(regionByChunk, NO_REGION);
        for (int region = 0; region < profile.regions().size(); region++) {
            fillRegion(region, profile.regions().get(region).points());
        }

        buildRevealAreas(profile.regions().size());
    }

    public boolean isEmpty() {
        return revealAreas.isEmpty();
    }

    public boolean isInMainMap(int chunkX, int chunkZ) {
        return chunkX >= firstChunkX
                && chunkX < firstChunkX + width
                && chunkZ >= firstChunkZ
                && chunkZ < firstChunkZ + height;
    }

    /** What entering this chunk discovers: its region with surroundings, or nothing when no region covers it. */
    public Optional<RevealArea> revealAreaAt(int chunkX, int chunkZ) {
        if (!isInMainMap(chunkX, chunkZ)) return Optional.empty();

        int region = regionByChunk[(chunkZ - firstChunkZ) * width + chunkX - firstChunkX];
        return region == NO_REGION ? Optional.empty() : Optional.of(revealAreas.get(region));
    }

    /** All of a map away from the main map. A few overlap the main map's edge, which is left to its regions. */
    public RevealArea separateMapArea(int x1, int z1, int x2, int z2) {
        List<Long> chunks = new ArrayList<>();
        for (int chunkZ = DiscoveryRecord.toChunk(z1); chunkZ <= DiscoveryRecord.toChunk(z2); chunkZ++) {
            for (int chunkX = DiscoveryRecord.toChunk(x1); chunkX <= DiscoveryRecord.toChunk(x2); chunkX++) {
                if (!isInMainMap(chunkX, chunkZ)) {
                    chunks.add(DiscoveryRecord.chunkKey(chunkX, chunkZ));
                }
            }
        }
        long center = DiscoveryRecord.chunkKey(
                DiscoveryRecord.toChunk((x1 + x2) / 2), DiscoveryRecord.toChunk((z1 + z2) / 2));
        return new RevealArea(center, chunks);
    }

    private void fillRegion(int region, List<Point> points) {
        for (int index = 0; index < regionByChunk.length; index++) {
            if (regionByChunk[index] != NO_REGION) continue;

            double x = (firstChunkX + index % width + 0.5) * CHUNK_SIZE;
            double z = (firstChunkZ + index / width + 0.5) * CHUNK_SIZE;
            if (isInside(points, x, z)) {
                regionByChunk[index] = region;
            }
        }
    }

    // BoundingPolygon only supports convex shapes, which regions are not
    private static boolean isInside(List<Point> points, double x, double z) {
        boolean inside = false;
        Point previous = points.getLast();
        for (Point point : points) {
            boolean crossesRow = point.z() > z != previous.z() > z;
            if (crossesRow
                    && x
                            < (double) (previous.x() - point.x()) * (z - point.z()) / (previous.z() - point.z())
                                    + point.x()) {
                inside = !inside;
            }
            previous = point;
        }
        return inside;
    }

    private void buildRevealAreas(int regionCount) {
        int[] nearestRegion = findNearestRegions();
        for (int region = 0; region < regionCount; region++) {
            List<Long> ownChunks = new ArrayList<>();
            List<Long> chunks = new ArrayList<>();
            for (int index = 0; index < regionByChunk.length; index++) {
                if (nearestRegion[index] != region) continue;

                long chunk = DiscoveryRecord.chunkKey(firstChunkX + index % width, firstChunkZ + index / width);
                chunks.add(chunk);
                if (regionByChunk[index] == region) {
                    ownChunks.add(chunk);
                }
            }
            revealAreas.add(new RevealArea(ownChunks.isEmpty() ? 0 : findCenter(ownChunks), List.copyOf(chunks)));
        }
    }

    /** Spreads outwards from every region at once, so each chunk is reached first from the region nearest to it. */
    private int[] findNearestRegions() {
        record Step(int distanceSquared, int index, int source) {}

        PriorityQueue<Step> steps = new PriorityQueue<>(
                Comparator.comparingInt(Step::distanceSquared).thenComparingInt(Step::source));
        for (int index = 0; index < regionByChunk.length; index++) {
            if (regionByChunk[index] != NO_REGION) {
                steps.add(new Step(0, index, index));
            }
        }

        int[] nearest = new int[regionByChunk.length];
        Arrays.fill(nearest, NO_REGION);
        while (!steps.isEmpty()) {
            Step step = steps.poll();
            if (nearest[step.index()] != NO_REGION) continue;
            nearest[step.index()] = regionByChunk[step.source()];

            int x = step.index() % width;
            int z = step.index() / width;
            for (int nextZ = Math.max(z - 1, 0); nextZ <= Math.min(z + 1, height - 1); nextZ++) {
                for (int nextX = Math.max(x - 1, 0); nextX <= Math.min(x + 1, width - 1); nextX++) {
                    int next = nextZ * width + nextX;
                    if (nearest[next] != NO_REGION) continue;

                    int distanceX = nextX - step.source() % width;
                    int distanceZ = nextZ - step.source() / width;
                    steps.add(new Step(distanceX * distanceX + distanceZ * distanceZ, next, step.source()));
                }
            }
        }
        return nearest;
    }

    /** The chunk closest to the average position, which itself can lie outside a bent region. */
    private static long findCenter(List<Long> chunks) {
        double averageX =
                chunks.stream().mapToInt(DiscoveryRecord::chunkX).average().orElseThrow();
        double averageZ =
                chunks.stream().mapToInt(DiscoveryRecord::chunkZ).average().orElseThrow();
        return chunks.stream()
                .min(Comparator.comparingDouble(chunk ->
                        Math.hypot(DiscoveryRecord.chunkX(chunk) - averageX, DiscoveryRecord.chunkZ(chunk) - averageZ)))
                .orElseThrow();
    }

    /** The contents of map_regions.json. The area is the main map, with inclusive corners as in maps.json. */
    public record Profile(Area area, List<Region> regions) {}

    public record Area(int x1, int z1, int x2, int z2) {}

    public record Region(String name, List<Point> points) {}

    public record Point(int x, int z) {}
}
