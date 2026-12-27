/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.paths;

import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.services.mapdata.features.type.MapPath;
import com.wynntils.services.mapdata.paths.CompiledMapPath.Note;
import com.wynntils.utils.MathUtils;
import com.wynntils.utils.mc.PosUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class MapPathCompiler {
    public static final int SAMPLES_PER_ARROW = 10;

    public static CompiledMapPath compile(MapPath feature, ResolvedMapAttributes attributes) {
        PathPoints raw = new PathPoints(feature.getPath());
        Set<BlockPos> highlights = new HashSet<>();
        feature.getHighlights().forEach(p -> highlights.add(BlockPos.containing(p)));

        Long2ObjectMap<List<ColoredPath>> points = generatePointsByChunk(raw, attributes);
        Long2ObjectMap<Set<BlockPos>> highlightChunks = getHighlights(highlights);
        Long2ObjectMap<List<Note>> notes = getNotes(feature.getNotes());
        LongSet chunks = new LongOpenHashSet(points.keySet());
        chunks.addAll(highlightChunks.keySet());
        chunks.addAll(notes.keySet());

        return new CompiledMapPath(feature, points, highlightChunks, notes, chunks);
    }

    private static List<PathPoints> sample(PathPoints raw, float sampleRate) {
        List<PathPoints> positions = new ArrayList<>();
        PathPoints currentPositions = new PathPoints(new ArrayList<>());
        positions.add(currentPositions);
        for (Vec3 element : raw.points()) {
            if (!currentPositions.points().isEmpty()
                    && currentPositions.points().getLast().distanceTo(element) >= 32) {
                currentPositions = new PathPoints(new ArrayList<>());
                positions.add(currentPositions);
            }

            if (currentPositions.points().isEmpty()
                    || !currentPositions.points().getLast().equals(element)) {
                currentPositions.points().add(element);
            }
        }

        List<PathPoints> result = new ArrayList<>();
        for (PathPoints current : positions) {
            if (current.points().size() < 2) continue;

            PathPoints newResult = new PathPoints(new ArrayList<>());
            float segmentStart = 0f;
            float sampleDistance = 0f;
            Vec3 startSlope = getSlope(current.points(), 0);
            for (int i = 1; i < current.points().size(); i++) {
                Vec3 start = current.points().get(i - 1);
                Vec3 end = current.points().get(i);
                Vec3 endSlope = getSlope(current.points(), i);
                float segmentEnd = (float) (segmentStart + start.distanceTo(end));

                for (; sampleDistance < segmentEnd; sampleDistance += (1f / sampleRate)) {
                    float length = segmentEnd - segmentStart;
                    float progress = (sampleDistance - segmentStart) / length;
                    newResult
                            .points()
                            .add(new Vec3(
                                    interpolate(progress, length, start.x, end.x, startSlope.x, endSlope.x),
                                    interpolate(progress, length, start.y, end.y, startSlope.y, endSlope.y),
                                    interpolate(progress, length, start.z, end.z, startSlope.z, endSlope.z)));
                }

                segmentStart = segmentEnd;
                startSlope = endSlope;
            }

            newResult.points().add(current.points().getLast());
            result.add(newResult);
        }

        return result;
    }

    // The direction towards the next point, or zero for the last point
    private static Vec3 getSlope(List<Vec3> points, int index) {
        if (index == points.size() - 1) return Vec3.ZERO;

        Vec3 position = points.get(index);
        Vec3 next = points.get(index + 1);
        return next.subtract(position).scale(1 / position.distanceTo(next));
    }

    // Interpolates one axis of a segment, the same way as Minecraft's CubicSpline does. That can't be used directly,
    // as it searches all segments from the start of the path for each sample, which is very slow for long paths.
    private static float interpolate(
            float progress, float length, double start, double end, double startSlope, double endSlope) {
        float difference = (float) end - (float) start;
        float startOffset = (float) startSlope * length - difference;
        float endOffset = -(float) endSlope * length + difference;

        return Mth.lerp(progress, (float) start, (float) end)
                + progress * (1f - progress) * Mth.lerp(progress, startOffset, endOffset);
    }

    private static Long2ObjectMap<List<ColoredPath>> generatePointsByChunk(
            PathPoints raw, ResolvedMapAttributes attributes) {
        float sampleRate = SAMPLES_PER_ARROW;

        List<List<Vec3>> sampled =
                sample(raw, sampleRate).stream().map(PathPoints::points).toList();
        List<Vec3> positions = sampled.stream().flatMap(List::stream).toList();

        ColoredPath locationsList = new ColoredPath(new ArrayList<>());

        int color = attributes.pathColor().asInt();
        for (int i = 0; i < positions.size(); i++) {
            locationsList.points().add(new ColoredPosition(positions.get(i), color, i));
        }

        ColoredPath lastLocationList = null;
        Long2ObjectMap<List<ColoredPath>> sampleByChunk = new Long2ObjectOpenHashMap<>();
        ChunkPos lastChunkPos = null;
        for (int i = 0; i < locationsList.points().size(); i++) {
            Vec3 position = locationsList.points().get(i).position();
            ChunkPos currentChunkPos =
                    new ChunkPos(MathUtils.floor(position.x()) >> 4, MathUtils.floor(position.z()) >> 4);
            if (!currentChunkPos.equals(lastChunkPos)) {
                if (lastChunkPos != null
                        && position.distanceTo(locationsList.points().get(i - 1).position()) < 32) {
                    lastLocationList.points().add(locationsList.points().get(i));
                }

                lastChunkPos = currentChunkPos;
                sampleByChunk.putIfAbsent(ChunkPos.pack(currentChunkPos.x(), currentChunkPos.z()), new ArrayList<>());
                lastLocationList = new ColoredPath(new ArrayList<>());
                sampleByChunk
                        .get(ChunkPos.pack(currentChunkPos.x(), currentChunkPos.z()))
                        .add(lastLocationList);
            }

            lastLocationList.points().add(locationsList.points().get(i));
        }

        return sampleByChunk;
    }

    private static Long2ObjectMap<Set<BlockPos>> getHighlights(Set<BlockPos> highlights) {
        Long2ObjectMap<Set<BlockPos>> result = new Long2ObjectOpenHashMap<>();
        for (BlockPos pos : highlights) {
            Set<BlockPos> addTo = result.computeIfAbsent(ChunkPos.pack(pos), (chunk) -> new HashSet<>());
            addTo.add(pos);
        }

        return result;
    }

    private static Long2ObjectMap<List<Note>> getNotes(List<PathNote> notes) {
        Long2ObjectMap<List<Note>> result = new Long2ObjectOpenHashMap<>();
        for (PathNote note : notes) {
            ChunkPos chunk = ChunkPos.containing(PosUtils.newBlockPos(note.position()));
            List<Note> notesChunk = result.computeIfAbsent(chunk.pack(), (chunkPos) -> new ArrayList<>());
            notesChunk.add(new Note(note.position(), note.component()));
        }

        return result;
    }
}
