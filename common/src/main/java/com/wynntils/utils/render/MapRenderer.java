/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.wynntils.services.map.MapTexture;
import com.wynntils.services.mapdata.fog.FogOverlay;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.pipelines.CustomGuiPipelines;
import com.wynntils.utils.render.state.ColoredLineBatchRenderState;
import com.wynntils.utils.render.type.PointerType;
import com.wynntils.utils.type.BoundingBox;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix3x2f;

public final class MapRenderer {
    // The possible zoom levels range between [1, ZOOM_LEVELS] (inclusive).
    // Levels can be thought of as a percentage of the zoom,
    // with 1 being the minimum zoom, and ZOOM_LEVELS being the maximum zoom.
    public static final int ZOOM_LEVELS = 100;

    // This value should be the nearest step to the default zoom, 1.0f.
    public static final float DEFAULT_ZOOM_LEVEL = 60;

    // The minimum and maximum zoom values. This is the range of the zoom.
    // The minimum zoom is where the map is at its smallest, and the maximum zoom is where the map is at its largest.
    // The ratio is 20:1 when the zoom is at it's minimum, 1:10 when the zoom is at it's maximum.
    // The zoom is adjusted by GUI scale, to make sure these ratios are consistent across all GUI scales.
    private static final float MIN_ZOOM = 0.2f;
    private static final float MAX_ZOOM = 10f;

    // These don't have significance, they are just used to calculate the zoom,
    // and are cached for performance.
    private static final double MIN_ZOOM_LOG = Math.log(MIN_ZOOM);
    private static final double MAX_ZOOM_LOG = Math.log(MAX_ZOOM);

    private static final float CHUNK_LINE_WIDTH = 1.0f;

    // Zoom is calculated using exponential interpolation between MIN_ZOOM and MAX_ZOOM.
    // The result is that the zoom increases uniformly for all levels, no matter the current zoom.
    // To achieve this, we need to exponentially increase the zoom value for each step.
    // - Taking the log of the zoom value, and then linearly interpolating between the log values.
    // - This means that the zoom values for each level become exponentially larger.
    // - Steps are 1-based (1 to ZOOM_LEVELS), so we subtract 1 from the level to get the correct zoom value,
    //   to ensure that the real zoom values are in the range [MIN_ZOOM, MAX_ZOOM] (including the boundaries).
    public static float getZoomRenderScaleFromLevel(float zoomLevel) {
        double guiScale = McUtils.guiScale();
        double logGuiScale = Math.log(guiScale);

        // log(MIN_ZOOM / guiScale) = log(MIN_ZOOM) - log(guiScale)
        double logMinZoomGuiScale = MIN_ZOOM_LOG - logGuiScale;
        // log(MAX_ZOOM / guiScale) = log(MAX_ZOOM) - log(guiScale)
        double logMaxZoomGuiScale = MAX_ZOOM_LOG - logGuiScale;

        return (float) Math.exp(
                logMinZoomGuiScale + (logMaxZoomGuiScale - logMinZoomGuiScale) * (zoomLevel - 1) / (ZOOM_LEVELS - 1));
    }

    public static void renderMapTile(
            GuiGraphicsExtractor guiGraphics,
            MapTexture map,
            float mapCenterX,
            float mapCenterZ,
            float centerX,
            float centerZ,
            float zoomRenderScale,
            BoundingBox view) {
        TextureHandle tile = McUtils.mc().getTextureManager().getTexture(map.identifier());
        renderTileQuad(
                guiGraphics,
                map,
                GuiPipeline.TEXTURED,
                TextureSetup.singleTexture(tile.textureView(), tile.sampler()),
                CommonColors.WHITE,
                0,
                mapCenterX,
                mapCenterZ,
                centerX,
                centerZ,
                zoomRenderScale,
                view);
    }

    public static void renderFogOverlay(
            GuiGraphicsExtractor guiGraphics,
            MapTexture map,
            FogOverlay fog,
            float mapCenterX,
            float mapCenterZ,
            float centerX,
            float centerZ,
            float zoomRenderScale,
            BoundingBox view) {
        renderTileQuad(
                guiGraphics,
                map,
                fogPipeline(fog),
                fogTextureSetup(fog, map),
                fog.color(),
                fog.paddingBlocks(),
                mapCenterX,
                mapCenterZ,
                centerX,
                centerZ,
                zoomRenderScale,
                view);
    }

    private static GuiPipeline fogPipeline(FogOverlay fog) {
        return fog.style().isParchment()
                ? CustomGuiPipelines.FOG_PARCHMENT_PIPELINE
                : CustomGuiPipelines.FOG_MASK_PIPELINE;
    }

    private static TextureSetup fogTextureSetup(FogOverlay fog, MapTexture map) {
        TextureHandle mask = McUtils.mc().getTextureManager().getTexture(fog.mask());
        if (!fog.style().isParchment()) {
            return TextureSetup.singleTexture(mask.textureView(), mask.sampler());
        }

        TextureHandle tile = McUtils.mc().getTextureManager().getTexture(map.identifier());
        return TextureSetup.doubleTexture(mask.textureView(), mask.sampler(), tile.textureView(), tile.sampler());
    }

    private static void renderTileQuad(
            GuiGraphicsExtractor guiGraphics,
            MapTexture map,
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            CustomColor color,
            int texturePadding,
            float mapCenterX,
            float mapCenterZ,
            float centerX,
            float centerZ,
            float zoomRenderScale,
            BoundingBox view) {
        float x1 = map.getX1();
        float z1 = map.getZ1();
        float x2 = map.getX2() + 1f;
        float z2 = map.getZ2() + 1f;

        float vx1 = Math.max(view.x1(), x1);
        float vz1 = Math.max(view.z1(), z1);
        float vx2 = Math.min(view.x2(), x2);
        float vz2 = Math.min(view.z2(), z2);

        if (vx1 >= vx2 || vz1 >= vz2) return;

        float sx1 = centerX + (vx1 - mapCenterX) * zoomRenderScale;
        float sy1 = centerZ + (vz1 - mapCenterZ) * zoomRenderScale;
        float sx2 = centerX + (vx2 - mapCenterX) * zoomRenderScale;
        float sy2 = centerZ + (vz2 - mapCenterZ) * zoomRenderScale;

        float u1 = (vx1 - x1) + texturePadding;
        float v1 = (vz1 - z1) + texturePadding;
        float u2 = (vx2 - x1) + texturePadding;
        float v2 = (vz2 - z1) + texturePadding;

        RenderUtils.drawTexturedRect(
                guiGraphics,
                pipeline,
                textureSetup,
                color,
                sx1,
                sy1,
                sx2 - sx1,
                sy2 - sy1,
                u1,
                v1,
                u2 - u1,
                v2 - v1,
                map.getTextureWidth() + 2 * texturePadding,
                map.getTextureHeight() + 2 * texturePadding);
    }

    public static void renderCursor(
            GuiGraphicsExtractor guiGraphics,
            float renderX,
            float renderY,
            float pointerScale,
            CustomColor pointerColor,
            PointerType pointerType,
            boolean followPlayerRotation) {
        float rotationAngle;
        if (followPlayerRotation) {
            rotationAngle = McUtils.player().getYRot()
                    - McUtils.mc().gameRenderer.mainCamera().yRot();
        } else {
            rotationAngle = 180 + McUtils.player().getYRot();
        }

        guiGraphics.pose().pushMatrix();
        RenderUtils.rotatePose(guiGraphics.pose(), renderX, renderY, rotationAngle);

        float renderedWidth = pointerType.width * pointerScale;
        float renderedHeight = pointerType.height * pointerScale;

        RenderUtils.drawTexturedRect(
                guiGraphics,
                Texture.MAP_POINTERS.identifier(),
                pointerColor,
                renderX - renderedWidth / 2f,
                renderY - renderedHeight / 2f,
                renderedWidth,
                renderedHeight,
                0,
                pointerType.textureY,
                pointerType.width,
                pointerType.height,
                Texture.MAP_POINTERS.width(),
                Texture.MAP_POINTERS.height());

        guiGraphics.pose().popMatrix();
    }

    public static void renderChunks(
            GuiGraphicsExtractor guiGraphics,
            BoundingBox renderedWorldBoundingBox,
            Set<Long> mappedChunks,
            float mapCenterX,
            float centerX,
            float mapCenterZ,
            float centerZ,
            float zoomRenderScale) {
        ChunkPos topLeft = ChunkPos.containing(
                new BlockPos((int) renderedWorldBoundingBox.x1(), 0, (int) renderedWorldBoundingBox.z1()));
        ChunkPos bottomRight = ChunkPos.containing(
                new BlockPos((int) renderedWorldBoundingBox.x2(), 0, (int) renderedWorldBoundingBox.z2()));

        // Accumulate every grid line into a single batch, submitted once below, instead of one
        // GuiElementRenderState submission per line (which is O(visible chunks) submissions/frame
        // and was the dominant rendering cost under the 1.21.6+ GUI render state model).
        List<ColoredLineBatchRenderState.Segment> segments = new ArrayList<>();

        // Render the chunk grid, with a 1px border around each chunk.
        for (int x = topLeft.x(); x <= bottomRight.x(); x++) {
            for (int z = topLeft.z(); z <= bottomRight.z(); z++) {
                ChunkPos chunkPos = new ChunkPos(x, z);

                float worldX1 = chunkPos.getMinBlockX() - 1;
                float worldX2 = chunkPos.getMaxBlockX() + 1;
                float worldZ1 = chunkPos.getMinBlockZ() - 1;
                float worldZ2 = chunkPos.getMaxBlockZ() + 1;

                float x1 = getRenderX((int) worldX1, mapCenterX, centerX, zoomRenderScale);
                float x2 = getRenderX((int) worldX2, mapCenterX, centerX, zoomRenderScale);
                float z1 = getRenderZ((int) worldZ1, mapCenterZ, centerZ, zoomRenderScale);
                float z2 = getRenderZ((int) worldZ2, mapCenterZ, centerZ, zoomRenderScale);

                CustomColor renderColor =
                        mappedChunks.contains(chunkPos.pack()) ? CommonColors.GREEN : CommonColors.RED;

                CustomColor topRenderColor =
                        mappedChunks.contains(new ChunkPos(x, z - 1).pack()) ? CommonColors.GREEN : renderColor;
                CustomColor leftRenderColor =
                        mappedChunks.contains(new ChunkPos(x - 1, z).pack()) ? CommonColors.GREEN : renderColor;

                // Render the top and left borders of the chunk
                segments.add(new ColoredLineBatchRenderState.Segment(x1, z1, x2, z1, CHUNK_LINE_WIDTH, topRenderColor));
                segments.add(
                        new ColoredLineBatchRenderState.Segment(x1, z1, x1, z2, CHUNK_LINE_WIDTH, leftRenderColor));

                // Render the right border, if the chunk is the rightmost chunk
                if (x == bottomRight.x()) {
                    // Check if the chunk on the right is mapped, if it is, render with the correct color
                    CustomColor rightRenderColor =
                            mappedChunks.contains(new ChunkPos(x + 1, z).pack()) ? CommonColors.GREEN : renderColor;

                    segments.add(new ColoredLineBatchRenderState.Segment(
                            x2, z1, x2, z2, CHUNK_LINE_WIDTH, rightRenderColor));
                }

                // Render the bottom border, if the chunk is the bottommost chunk
                if (z == bottomRight.z()) {
                    // Check if the chunk on the top is mapped, if it is, render with the correct color
                    CustomColor bottomRenderColor =
                            mappedChunks.contains(new ChunkPos(x, z + 1).pack()) ? CommonColors.GREEN : renderColor;

                    segments.add(new ColoredLineBatchRenderState.Segment(
                            x1, z2, x2, z2, CHUNK_LINE_WIDTH, bottomRenderColor));
                }
            }
        }

        if (segments.isEmpty()) return;

        guiGraphics.guiRenderState.addGuiElement(new ColoredLineBatchRenderState(
                GuiPipeline.DEFAULT,
                TextureSetup.noTexture(),
                new Matrix3x2f(guiGraphics.pose()),
                segments,
                guiGraphics.scissorStack.peek()));
    }

    public static float getRenderX(int worldX, float mapCenterX, float centerX, float currentZoom) {
        double distanceX = worldX - mapCenterX;
        return (float) (centerX + distanceX * currentZoom);
    }

    public static float getRenderZ(int worldZ, float mapCenterZ, float centerZ, float currentZoom) {
        double distanceZ = worldZ - mapCenterZ;
        return (float) (centerZ + distanceZ * currentZoom);
    }
}
