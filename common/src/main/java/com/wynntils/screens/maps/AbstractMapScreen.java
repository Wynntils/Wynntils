/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps;

import com.google.common.collect.Lists;
import com.google.common.collect.Streams;
import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.WynntilsScreen;
import com.wynntils.core.text.StyledText;
import com.wynntils.features.debug.MappingProgressFeature;
import com.wynntils.features.map.MainMapFeature;
import com.wynntils.features.tooltips.TooltipFittingFeature;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.maps.widgets.MapButton;
import com.wynntils.services.map.MapTexture;
import com.wynntils.services.mapdata.MapFeatureRenderer;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.utils.MathUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.KeyboardUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.MapRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.PointerType;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.BoundingBox;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Vector2f;
import org.joml.Vector2i;
import org.lwjgl.sdl.SDLScancode;

public abstract class AbstractMapScreen extends WynntilsScreen {
    protected List<MapButton> mapButtons = new ArrayList<>();

    protected static final float SCREEN_SIDE_OFFSET = 10;
    private static final int INFO_TOOLTIP_RIGHT_OFFSET = 50;
    private static final int INFO_TOOLTIP_TOP_OFFSET = 40;
    private static final int INFO_TOOLTIP_SCREEN_PADDING = 5;
    private static final int INFO_TOOLTIP_MIN_WIDTH = 200;
    private static final int INFO_TOOLTIP_TEXT_PADDING = 10;
    private static final int INFO_TOOLTIP_NAME_PADDING = 7;
    private static final int INFO_TOOLTIP_LINE_HEIGHT = 10;
    protected static final int MAP_CENTER_X = -360;
    protected static final int MAP_CENTER_Z = -3000;
    private static final float BORDER_OFFSET = 6;
    private static final int MAX_X = 1650;
    private static final int MAX_Z = -150;
    private static final int MIN_X = -2400;
    private static final int MIN_Z = -6600;
    private static final int CENTER_ZOOM_LEVEL = 20;

    protected boolean holdingMapKey = false;
    protected boolean firstInit = true;
    protected boolean shouldCenterMap = true;
    protected boolean isPanning = false;

    protected float renderWidth;
    protected float renderHeight;
    protected float renderX;
    protected float renderY;

    protected float renderedBorderXOffset;
    protected float renderedBorderYOffset;

    protected float mapWidth;
    protected float mapHeight;
    protected float centerX;
    protected float centerZ;

    protected float mapCenterX;
    protected float mapCenterZ;

    protected boolean holdingZoomHandle = false;
    protected float zoomHandleRenderX;
    private float zoomHandleRenderY;

    // Zooming updates zoomLevel, but we also cache zoomRenderScale for rendering
    protected float zoomLevel = MapRenderer.DEFAULT_ZOOM_LEVEL;
    protected float zoomRenderScale = MapRenderer.getZoomRenderScaleFromLevel(zoomLevel);
    protected BoundingBox mapBoundingBox = BoundingBox.EMPTY;

    protected final Optional<Screen> previousScreen;

    protected MapFeature hoveredFeature = null;

    protected AbstractMapScreen() {
        super(Component.literal("Map"));
        centerMapAroundPlayer();
        this.previousScreen = Optional.empty();
    }

    protected AbstractMapScreen(Screen previousScreen) {
        super(Component.literal("Map"));
        centerMapAroundPlayer();
        this.previousScreen = Optional.ofNullable(previousScreen);
    }

    protected AbstractMapScreen(float mapCenterX, float mapCenterZ) {
        super(Component.literal("Map"));
        updateMapCenter(mapCenterX, mapCenterZ);
        this.previousScreen = Optional.empty();
    }

    protected AbstractMapScreen(float mapCenterX, float mapCenterZ, float zoomLevel) {
        super(Component.literal("Map"));
        updateMapCenter(mapCenterX, mapCenterZ);
        setZoomLevel(zoomLevel);
        this.previousScreen = Optional.empty();

        // Overwrite so map is not centered
        shouldCenterMap = false;
    }

    @Override
    protected void doInit() {
        rememberKeyHolds();

        renderWidth = this.width - SCREEN_SIDE_OFFSET * 2f;
        renderHeight = this.height - SCREEN_SIDE_OFFSET * 2f;
        renderX = SCREEN_SIDE_OFFSET;
        renderY = SCREEN_SIDE_OFFSET;

        float borderScaleX = (float) this.width / Texture.FULLSCREEN_MAP_BORDER.width();
        float borderScaleY = (float) this.height / Texture.FULLSCREEN_MAP_BORDER.height();

        renderedBorderXOffset = BORDER_OFFSET * borderScaleX;
        renderedBorderYOffset = BORDER_OFFSET * borderScaleY;

        mapWidth = renderWidth - renderedBorderXOffset * 2f;
        mapHeight = renderHeight - renderedBorderYOffset * 2f;
        centerX = renderX + renderedBorderXOffset + mapWidth / 2f;
        centerZ = renderY + renderedBorderYOffset + mapHeight / 2f;

        zoomHandleRenderX = this.renderWidth - renderedBorderXOffset - 15;

        mapBoundingBox =
                BoundingBox.centered(mapCenterX, mapCenterZ, width / zoomRenderScale, height / zoomRenderScale);

        mapButtons = new ArrayList<>();

        if (!shouldRenderMapControls()) return;

        // region Zoom slider & buttons
        this.addRenderableWidget(Button.builder(Component.literal("-"), (button -> {
                    int adjustment = KeyboardUtils.isShiftDown() ? 1 : 5;
                    setZoomLevel(zoomLevel - adjustment);
                }))
                .pos((int) (this.renderWidth - renderedBorderXOffset - 16), (int)
                        (this.renderHeight - renderedBorderYOffset - 16))
                .size(14, 14)
                .tooltip(Tooltip.create(Component.translatable("screens.wynntils.map.zoomDecrement")))
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("+"), (button -> {
                    int adjustment = KeyboardUtils.isShiftDown() ? 1 : 5;
                    setZoomLevel(zoomLevel + adjustment);
                }))
                .pos((int) (this.renderWidth - renderedBorderXOffset - 16), (int)
                        (this.renderHeight - renderedBorderYOffset - 16 - 100))
                .size(14, 14)
                .tooltip(Tooltip.create(Component.translatable("screens.wynntils.map.zoomIncrement")))
                .build());
        // endregion
    }

    /**
     * Whether this screen currently shows the map, and with it the map controls.
     * Subclasses that can hide the map return false in that state, so that the zoom buttons are not
     * added as widgets: they would otherwise be rendered and clickable on top of the other content.
     */
    protected boolean shouldRenderMapControls() {
        return true;
    }

    protected void renderTooltip(GuiGraphicsExtractor guiGraphics) {
        List<GuiEventListener> widgets =
                Streams.concat(children.stream(), mapButtons.stream()).toList();
        for (GuiEventListener child : widgets) {
            if (child instanceof TooltipProvider tooltipProvider
                    && child.isMouseOver(guiGraphics.mouseX(), guiGraphics.mouseY())) {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(tooltipProvider.getTooltipLines(), Component::getVisualOrderText),
                        guiGraphics.mouseX(),
                        guiGraphics.mouseY());
                return;
            }
        }
    }

    protected void renderMapBorder(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawScalingTexturedRect(
                guiGraphics, Texture.FULLSCREEN_MAP_BORDER, renderX, renderY, renderWidth, renderHeight);
    }

    protected void renderMapFeatures(GuiGraphicsExtractor guiGraphics) {
        hoveredFeature = null;

        final float featureScale = Managers.Feature.getFeatureInstance(MainMapFeature.class)
                .mapFeatureScale
                .get();

        Stream<Pair<MapFeature, ResolvedMapAttributes>> mapFeatures = getRenderedMapFeatures()
                .filter(feature -> feature.isVisible(mapBoundingBox))
                .map(feature -> Pair.of(feature, Services.MapData.resolveMapAttributes(feature)))
                .filter(pair -> !hasFogOfWar() || !Services.FogOfWar.isHidden(pair.a(), pair.b()))
                .sorted(Comparator.comparing(pair -> pair.b().priority()));

        Vector2f mapCenter = new Vector2f(mapCenterX, mapCenterZ);
        Vector2f screenCenter = new Vector2f(centerX, centerZ);
        Vector2i mousePos = new Vector2i(guiGraphics.mouseX(), guiGraphics.mouseY());

        // Fullscreen map is always oriented north
        Vector2f rotationVector = new Vector2f(1f, 0f);

        List<Pair<MapFeature, ResolvedMapAttributes>> renderedFeatures =
                mapFeatures.collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

        // Find the hovered feature that is "on top" of all other features
        for (int i = renderedFeatures.size() - 1; i >= 0; i--) {
            Pair<MapFeature, ResolvedMapAttributes> renderedFeature = renderedFeatures.get(i);
            MapFeature feature = renderedFeature.a();
            ResolvedMapAttributes attributes = renderedFeature.b();

            if (MapFeatureRenderer.isHovered(
                    feature,
                    attributes,
                    mapCenter,
                    screenCenter,
                    rotationVector,
                    mousePos,
                    zoomRenderScale,
                    zoomLevel,
                    featureScale)) {
                hoveredFeature = feature;
                break;
            }
        }

        // Re-sort the features, based on priority, but secondarily based on hover state
        Comparator<Pair<MapFeature, ResolvedMapAttributes>> hoverComparator =
                Comparator.comparing(pair -> pair.b().priority());
        hoverComparator = hoverComparator.thenComparing(pair -> pair.a() == hoveredFeature);
        renderedFeatures.sort(hoverComparator);

        for (Pair<MapFeature, ResolvedMapAttributes> renderedFeature : renderedFeatures) {
            MapFeature feature = renderedFeature.a();
            ResolvedMapAttributes attributes = renderedFeature.b();

            MapFeatureRenderer.renderMapFeature(
                    guiGraphics,
                    feature,
                    attributes,
                    mapCenter,
                    screenCenter,
                    rotationVector,
                    zoomLevel,
                    zoomRenderScale,
                    featureScale,
                    feature == hoveredFeature,
                    true);
        }
    }

    protected abstract Stream<MapFeature> getRenderedMapFeatures();

    protected boolean hasFogOfWar() {
        return true;
    }

    protected void setCompassToMouseCoords(double mouseX, double mouseY, boolean removeAll) {
        if (removeAll) {
            Services.UserMarker.removeAllUserMarkedFeatures();
        }

        double gameX = (mouseX - centerX) / zoomRenderScale + mapCenterX;
        double gameZ = (mouseY - centerZ) / zoomRenderScale + mapCenterZ;
        Location compassLocation = Location.containing(gameX, 0, gameZ);
        Services.UserMarker.addMarkerAtLocation(compassLocation);

        McUtils.playSoundUI(SoundEvents.EXPERIENCE_ORB_PICKUP);
    }

    @Override
    public boolean doMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        for (MapButton mapButton : mapButtons) {
            if (mapButton.isMouseOver(event.x(), event.y())) {
                return mapButton.mouseClicked(event, isDoubleClick);
            }
        }

        if (!holdingZoomHandle && isMouseOverZoomHandle(event.x(), event.y())) {
            holdingZoomHandle = true;
            return true;
        }

        return super.doMouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (holdingZoomHandle) {
            updateZoomLevel(event.y());
            return true;
        }

        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
                && event.x() >= renderX
                && event.x() <= renderX + renderWidth
                && event.y() >= renderY
                && event.y() <= renderY + renderHeight) {
            isPanning = true;
            updateMapCenter(
                    (float) (mapCenterX - dragX / zoomRenderScale), (float) (mapCenterZ - dragY / zoomRenderScale));
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        isPanning = false;
        holdingZoomHandle = false;

        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        adjustZoomLevel((float) (2f * deltaY));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (event.key() == InputConstants.KEY_EQUALS || event.key() == InputConstants.KEY_ADD) {
            // Take steps of 2 to make it easier to zoom in and out
            adjustZoomLevel(2);
            return true;
        }
        // InputConstants does not have a mapping for SDL_SCANCODE_KP_MINUS
        if (event.key() == InputConstants.KEY_MINUS || event.key() == SDLScancode.SDL_SCANCODE_KP_MINUS) {
            // Take steps of 2 to make it easier to zoom in and out
            adjustZoomLevel(-2);
            return true;
        }

        // Pass along key press to move
        InputConstants.Key key = InputConstants.getKey(event);
        KeyMapping.set(key, true);

        return false;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        // Pass along key press to move
        InputConstants.Key key = InputConstants.getKey(event);
        KeyMapping.set(key, false);

        return false;
    }

    @Override
    public void onClose() {
        if (previousScreen.isEmpty()) {
            super.onClose();
        } else {
            McUtils.setScreen(previousScreen.get());
        }
    }

    protected boolean keyPressedParent(KeyEvent event) {
        return super.keyPressed(event);
    }

    protected void renderCoordinates(GuiGraphicsExtractor guiGraphics) {
        int gameX = (int) ((guiGraphics.mouseX() - centerX) / zoomRenderScale + mapCenterX);
        int gameZ = (int) ((guiGraphics.mouseY() - centerZ) / zoomRenderScale + mapCenterZ);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromString(gameX + ", " + gameZ),
                        this.centerX,
                        this.renderHeight - this.renderedBorderYOffset - 40,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);
    }

    protected void renderZoomText(GuiGraphicsExtractor guiGraphics) {
        if (!KeyboardUtils.isShiftDown()) return;

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromString("Zoom " + Math.round(zoomLevel)),
                        renderX + renderedBorderXOffset + mapWidth - 50,
                        this.renderHeight - this.renderedBorderYOffset - 9,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.TOP,
                        TextShadow.OUTLINE);
    }

    protected void renderZoomWidgets(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawScalingTexturedRect(
                guiGraphics,
                Texture.ZOOM_BAR,
                zoomHandleRenderX + 4,
                renderHeight - renderedBorderYOffset - 2 - 100,
                4,
                86);

        zoomHandleRenderY = renderHeight
                - renderedBorderYOffset
                - 2
                - 100
                + MathUtils.map(zoomLevel, MapRenderer.ZOOM_LEVELS, 0, 0, 87 - Texture.ZOOM_HANDLE.height());

        RenderUtils.drawTexturedRect(guiGraphics, Texture.ZOOM_HANDLE, zoomHandleRenderX, zoomHandleRenderY);

        for (Renderable renderable : this.renderables) {
            renderable.extractRenderState(guiGraphics);
        }
    }

    protected void addMapButton(MapButton mapButton) {
        mapButtons.add(mapButton);

        int totalButtonsWidth = mapButtons.size() * Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width();
        int buttonBackgroundX = (int) (centerX - (totalButtonsWidth / 2f));

        for (MapButton button : mapButtons) {
            int backgrounCenterX = buttonBackgroundX + (Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width() / 2);
            int backgroundCenterY = (int) (this.renderHeight
                    - this.renderedBorderYOffset
                    - (Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.height() / 2f));

            button.setX(
                    backgrounCenterX - ((button.getWidth() + 1) / 2)); // +1 so textures with odd width get rounded up
            button.setY(backgroundCenterY - (button.getHeight() / 2));

            buttonBackgroundX += Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width();
        }
    }

    protected void renderMapButtons(GuiGraphicsExtractor guiGraphics) {
        int buttonBackgroundX;
        int buttonBackgroundY =
                (int) (this.renderHeight - this.renderedBorderYOffset - Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.height());

        if (mapButtons.size() % 2 == 0) {
            buttonBackgroundX = (int) (centerX - Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width());
            buttonBackgroundX -= (((mapButtons.size() / 2) - 1) * Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width());
        } else {
            buttonBackgroundX = (int) (centerX - Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width() / 2f);
            buttonBackgroundX -= ((mapButtons.size() / 2) * Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width());
        }

        for (int i = 0; i < mapButtons.size(); i++) {
            if (i == 0) {
                RenderUtils.drawTexturedRect(
                        guiGraphics,
                        Texture.MAP_BUTTONS_BACKGROUND_LEFT,
                        buttonBackgroundX - Texture.MAP_BUTTONS_BACKGROUND_LEFT.width(),
                        buttonBackgroundY);
            } else if (i == mapButtons.size() - 1) {
                RenderUtils.drawTexturedRect(
                        guiGraphics,
                        Texture.MAP_BUTTONS_BACKGROUND_RIGHT,
                        buttonBackgroundX + Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width(),
                        buttonBackgroundY);
            }

            RenderUtils.drawTexturedRect(
                    guiGraphics, Texture.MAP_BUTTONS_BACKGROUND_MIDDLE, buttonBackgroundX, buttonBackgroundY);

            mapButtons.get(i).extractRenderState(guiGraphics);

            buttonBackgroundX += Texture.MAP_BUTTONS_BACKGROUND_MIDDLE.width();
        }
    }

    protected void renderCursor(
            GuiGraphicsExtractor guiGraphics, float pointerScale, CustomColor pointerColor, PointerType pointerType) {
        if (McUtils.player() == null) return;

        double pX = McUtils.player().getX();
        double pZ = McUtils.player().getZ();

        double distanceX = pX - mapCenterX;
        double distanceZ = pZ - mapCenterZ;

        float cursorX = (float) (centerX + distanceX * zoomRenderScale);
        float cursorZ = (float) (centerZ + distanceZ * zoomRenderScale);

        MapRenderer.renderCursor(guiGraphics, cursorX, cursorZ, pointerScale, pointerColor, pointerType, false);
    }

    protected void renderMap(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.enableScissor(
                guiGraphics,
                (int) (renderX + renderedBorderXOffset),
                (int) (renderY + renderedBorderYOffset),
                (int) mapWidth,
                (int) mapHeight);

        // Background black void color
        RenderUtils.drawRect(
                guiGraphics,
                CommonColors.BLACK,
                renderX + renderedBorderXOffset,
                renderY + renderedBorderYOffset,
                mapWidth,
                mapHeight);

        BoundingBox view =
                BoundingBox.centered(mapCenterX, mapCenterZ, mapWidth / zoomRenderScale, mapHeight / zoomRenderScale);

        for (MapTexture map : Services.Map.getMapsForBoundingBox(view)) {
            MapRenderer.renderMapTile(
                    guiGraphics, map, mapCenterX, mapCenterZ, centerX, centerZ, zoomRenderScale, view);
            if (!hasFogOfWar()) continue;

            Services.FogOfWar.fogOverlay(map)
                    .ifPresent(fog -> MapRenderer.renderFogOverlay(
                            guiGraphics, map, fog, mapCenterX, mapCenterZ, centerX, centerZ, zoomRenderScale, view));
        }

        RenderUtils.disableScissor(guiGraphics);
    }

    protected void renderChunkBorders(GuiGraphicsExtractor guiGraphics) {
        BoundingBox textureBoundingBox =
                BoundingBox.centered(mapCenterX, mapCenterZ, width / zoomRenderScale, height / zoomRenderScale);

        // If the user is holding shift, only render close-by pois
        float pX = (float) McUtils.player().getX();
        float pZ = (float) McUtils.player().getZ();

        BoundingBox chunkBoundingBox = KeyboardUtils.isShiftDown()
                ? textureBoundingBox
                : BoundingBox.centered(
                        pX,
                        pZ,
                        McUtils.options().renderDistance().get() * 16,
                        McUtils.options().renderDistance().get() * 16);

        Set<Long> mappedChunks = Managers.Feature.getFeatureInstance(MappingProgressFeature.class)
                .getMappedChunks();

        MapRenderer.renderChunks(
                guiGraphics, chunkBoundingBox, mappedChunks, mapCenterX, centerX, mapCenterZ, centerZ, zoomRenderScale);
    }

    protected void centerMapAroundPlayer() {
        if (McUtils.player() == null) {
            centerMapOnWorld();
            return;
        }

        updateMapCenter(
                (float) McUtils.player().getX(), (float) McUtils.player().getZ());
    }

    protected void centerMapOnWorld() {
        if (!shouldCenterMap) return;

        updateMapCenter(MAP_CENTER_X, MAP_CENTER_Z);
        setZoomLevel(CENTER_ZOOM_LEVEL);
    }

    protected boolean isPlayerInsideMainArea() {
        if (McUtils.player() == null) return false;

        return MathUtils.isInside(
                (int) McUtils.player().getX(), (int) McUtils.player().getZ(), MIN_X, MAX_X, MIN_Z, MAX_Z);
    }

    protected boolean isMouseOverZoomHandle(double mouseX, double mouseY) {
        return MathUtils.isInside(
                (int) mouseX,
                (int) mouseY,
                (int) zoomHandleRenderX,
                (int) (zoomHandleRenderX + Texture.ZOOM_HANDLE.width()),
                (int) zoomHandleRenderY,
                (int) (zoomHandleRenderY + Texture.ZOOM_HANDLE.height()));
    }

    protected void renderInfoTooltip(GuiGraphicsExtractor guiGraphics, StyledText name, List<StyledText> lines) {
        Font font = FontRenderer.getInstance().getFont();

        int tooltipWidth =
                Math.max(INFO_TOOLTIP_MIN_WIDTH, font.width(name.getComponent()) + 2 * INFO_TOOLTIP_NAME_PADDING);
        for (StyledText line : lines) {
            tooltipWidth = Math.max(tooltipWidth, font.width(line.getComponent()) + 2 * INFO_TOOLTIP_TEXT_PADDING);
        }

        // The bottom slice of the texture is the name box
        int nameBoxHeight = Texture.MAP_INFO_TOOLTIP.bottom();
        int tooltipHeight =
                Texture.MAP_INFO_TOOLTIP.top() + lines.size() * INFO_TOOLTIP_LINE_HEIGHT + 5 + nameBoxHeight;

        float tooltipRight = width - SCREEN_SIDE_OFFSET - INFO_TOOLTIP_RIGHT_OFFSET;
        float scale = getInfoTooltipScale(
                tooltipWidth,
                tooltipHeight,
                tooltipRight - INFO_TOOLTIP_SCREEN_PADDING,
                height - 2 * INFO_TOOLTIP_SCREEN_PADDING);

        float tooltipX = tooltipRight - tooltipWidth * scale;
        float tooltipY = Math.min(
                SCREEN_SIDE_OFFSET + INFO_TOOLTIP_TOP_OFFSET,
                height - INFO_TOOLTIP_SCREEN_PADDING - tooltipHeight * scale);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((int) tooltipX, (int) tooltipY);
        guiGraphics.pose().scale(scale, scale);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.MAP_INFO_TOOLTIP, 0, 0, tooltipWidth, tooltipHeight);

        float lineY = Texture.MAP_INFO_TOOLTIP.top();

        for (StyledText line : lines) {
            if (!line.isEmpty()) {
                FontRenderer.getInstance()
                        .renderText(
                                guiGraphics,
                                line,
                                INFO_TOOLTIP_TEXT_PADDING,
                                lineY,
                                CommonColors.WHITE,
                                HorizontalAlignment.LEFT,
                                VerticalAlignment.TOP,
                                TextShadow.OUTLINE,
                                1.0f);
            }

            lineY += INFO_TOOLTIP_LINE_HEIGHT;
        }

        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        name,
                        INFO_TOOLTIP_NAME_PADDING,
                        tooltipWidth,
                        tooltipHeight - nameBoxHeight,
                        tooltipHeight,
                        0,
                        CommonColors.WHITE,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.MIDDLE,
                        TextShadow.OUTLINE);

        guiGraphics.pose().popMatrix();
    }

    private static float getInfoTooltipScale(
            int tooltipWidth, int tooltipHeight, float availableWidth, float availableHeight) {
        TooltipFittingFeature tooltipFitting = Managers.Feature.getFeatureInstance(TooltipFittingFeature.class);
        float preferredScale = tooltipFitting.isEnabled() ? tooltipFitting.universalScale.get() : 1f;

        return Math.min(preferredScale, Math.min(availableWidth / tooltipWidth, availableHeight / tooltipHeight));
    }

    protected void updateZoomLevel(double mouseY) {
        int scrollAreaStartY = (int) (this.renderHeight - renderedBorderYOffset - 2 - 100);

        int newZoom = Math.round(MathUtils.map(
                (float) mouseY,
                scrollAreaStartY,
                scrollAreaStartY + 87 - Texture.ZOOM_HANDLE.height(),
                MapRenderer.ZOOM_LEVELS,
                0));

        setZoomLevel(newZoom);
    }

    protected void setZoomLevel(float zoomLevel) {
        this.zoomLevel = MathUtils.clamp(zoomLevel, 1, MapRenderer.ZOOM_LEVELS);
        // Recalculate the cached zoom render scale
        this.zoomRenderScale = MapRenderer.getZoomRenderScaleFromLevel(this.zoomLevel);
        this.mapBoundingBox =
                BoundingBox.centered(mapCenterX, mapCenterZ, width / zoomRenderScale, height / zoomRenderScale);
    }

    private void adjustZoomLevel(float delta) {
        setZoomLevel(zoomLevel + delta);
    }

    protected void updateMapCenter(float newX, float newZ) {
        this.mapCenterX = newX;
        this.mapCenterZ = newZ;

        this.mapBoundingBox =
                BoundingBox.centered(mapCenterX, mapCenterZ, width / zoomRenderScale, height / zoomRenderScale);
    }

    public void setHoldingMapKey(boolean holdingMapKey) {
        this.holdingMapKey = holdingMapKey;
    }
}
