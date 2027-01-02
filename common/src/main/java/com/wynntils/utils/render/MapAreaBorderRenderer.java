/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.wynntils.services.mapdata.features.type.MapArea;
import com.wynntils.services.mapdata.type.MapAreaBorderStyle;
import com.wynntils.utils.MathUtils;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import java.util.List;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the borders of map areas in the world.
 * Must be called while gizmos are being collected, for example from {@link com.wynntils.mc.event.SubmitCustomGeometryEvent}.
 */
public final class MapAreaBorderRenderer {
    private static final int BOX_BOTTOM_Y = 0;
    private static final int BOX_TOP_Y = 256;

    private static final int LAYER_SPACING = 4;
    private static final int LAYERS_PER_DIRECTION = 20;

    public static void renderBorder(
            MapArea mapArea, Vec3 cameraPosition, MapAreaBorderStyle style, CustomColor color, float lineWidth) {
        List<Location> vertices = mapArea.getPolygonArea();
        int colorInt = color.asInt();

        switch (style) {
            case BOX -> renderBox(vertices, colorInt, lineWidth);
            case LAYERS -> renderLayers(vertices, cameraPosition.y(), colorInt, lineWidth);
        }
    }

    private static void renderBox(List<Location> vertices, int color, float lineWidth) {
        renderOutline(vertices, BOX_BOTTOM_Y, color, lineWidth);
        renderOutline(vertices, BOX_TOP_Y, color, lineWidth);

        for (Location vertex : vertices) {
            Gizmos.line(atHeight(vertex, BOX_BOTTOM_Y), atHeight(vertex, BOX_TOP_Y), color, lineWidth);
        }
    }

    private static void renderLayers(List<Location> vertices, double cameraY, int color, float lineWidth) {
        // Layers are aligned to the world, so they do not move with the camera
        int centerLayer = MathUtils.floor(cameraY / LAYER_SPACING);

        for (int layer = centerLayer - LAYERS_PER_DIRECTION; layer <= centerLayer + LAYERS_PER_DIRECTION; layer++) {
            renderOutline(vertices, layer * LAYER_SPACING, color, lineWidth);
        }
    }

    private static void renderOutline(List<Location> vertices, int y, int color, float lineWidth) {
        for (int i = 0; i < vertices.size(); i++) {
            Location start = vertices.get(i);
            Location end = vertices.get((i + 1) % vertices.size());
            Gizmos.line(atHeight(start, y), atHeight(end, y), color, lineWidth);
        }
    }

    private static Vec3 atHeight(Location vertex, int y) {
        return new Vec3(vertex.x(), y, vertex.z());
    }
}
