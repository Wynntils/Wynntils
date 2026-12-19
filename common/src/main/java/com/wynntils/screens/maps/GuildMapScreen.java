/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.text.StyledText;
import com.wynntils.features.map.GuildMapFeature;
import com.wynntils.models.territories.TerritoryAttackTimer;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.models.territories.type.GuildResourceValues;
import com.wynntils.models.territories.type.TerritoryCombatStats;
import com.wynntils.models.territories.type.TerritoryUpgrade;
import com.wynntils.models.territories.type.TerritoryUpgradeEstimate;
import com.wynntils.models.territories.type.UpgradeLevelRange;
import com.wynntils.screens.maps.managers.CategoryManagementScreen;
import com.wynntils.screens.maps.managers.ProviderManagementScreen;
import com.wynntils.screens.maps.widgets.MapButton;
import com.wynntils.services.map.type.TerritoryFilterType;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapAreaAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.features.type.MapLocation;
import com.wynntils.services.mapdata.providers.type.AbstractMapDataOverrideProvider;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.KeyboardUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.MapRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.state.ColoredLineBatchRenderState;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.BoundingPolygon;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

public final class GuildMapScreen extends AbstractMapScreen {
    private static final String TERRITORY_AREA_HQ_LABEL_REMOVER_OVERRIDE_PROVIDER_ID =
            "override:territory_area_hq_label_remover";
    private static final TerritoryAreaHqLabelRemoverOverrideProvider TERRITORY_AREA_HQ_LABEL_REMOVER_OVERRIDE_PROVIDER =
            new TerritoryAreaHqLabelRemoverOverrideProvider();

    private static final String TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER_ID =
            "override:territory_resource_generation_colors";
    private static final TerritoryAreaResourceGenerationColorsOverrideProvider
            TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER =
                    new TerritoryAreaResourceGenerationColorsOverrideProvider();

    private static final String TERRITORY_NAME_OVERRIDE_PROVIDER_ID = "override:territory_name";
    private static final TerritoryAreaNameOverrideProvider TERRITORY_NAME_OVERRIDE_PROVIDER =
            new TerritoryAreaNameOverrideProvider();

    private static final List<TerritoryUpgrade> ESTIMATE_DEFENCE_UPGRADES = List.of(
            TerritoryUpgrade.DAMAGE, TerritoryUpgrade.ATTACK, TerritoryUpgrade.HEALTH, TerritoryUpgrade.DEFENCE);
    private static final List<TerritoryUpgrade> ESTIMATE_BONUS_UPGRADES = List.of(
            TerritoryUpgrade.TOWER_AURA,
            TerritoryUpgrade.TOWER_VOLLEY,
            TerritoryUpgrade.STRONGER_MINIONS,
            TerritoryUpgrade.TOWER_MULTI_ATTACKS,
            TerritoryUpgrade.GATHERING_EXPERIENCE,
            TerritoryUpgrade.MOB_EXPERIENCE,
            TerritoryUpgrade.MOB_DAMAGE,
            TerritoryUpgrade.PVP_DAMAGE,
            TerritoryUpgrade.TOME_SEEKING,
            TerritoryUpgrade.EMERALD_SEEKING);

    private boolean resourceMode = false;
    private boolean territoryNameMode = false;
    private boolean territoryDefenseFilterEnabled = false;
    private boolean territoryTreasuryFilterEnabled = false;

    private GuildResourceValues territoryDefenseFilterLevel = GuildResourceValues.VERY_HIGH;
    private GuildResourceValues territoryTreasuryFilterLevel = GuildResourceValues.VERY_HIGH;
    private TerritoryFilterType territoryDefenseFilterType = TerritoryFilterType.DEFAULT;
    private TerritoryFilterType territoryTreasuryFilterType = TerritoryFilterType.DEFAULT;

    private MapButton territoryDefenseFilterButton;
    private MapButton territoryTreasuryFilterButton;

    private GuildMapScreen() {
        super();
        centerMapAroundPlayer();
    }

    private GuildMapScreen(Screen previousScreen) {
        super(previousScreen);
    }

    private GuildMapScreen(float mapCenterX, float mapCenterZ, float zoomLevel) {
        super(mapCenterX, mapCenterZ, zoomLevel);
    }

    public static Screen create() {
        return new GuildMapScreen();
    }

    public static Screen create(Screen previousScreen) {
        return new GuildMapScreen(previousScreen);
    }

    public static Screen create(float mapCenterX, float mapCenterZ, float zoomLevel) {
        return new GuildMapScreen(mapCenterX, mapCenterZ, zoomLevel);
    }

    @Override
    protected void doInit() {
        super.doInit();

        addMapButton(new MapButton(
                Texture.ADD_ICON,
                (b) -> {
                    resourceMode = !resourceMode;

                    if (resourceMode) {
                        Services.MapData.registerOverrideProvider(
                                TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER_ID,
                                TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER);
                    } else {
                        Services.MapData.unregisterOverrideProvider(TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER_ID);
                    }
                },
                List.of(
                        Component.literal("[>] ")
                                .withStyle(ChatFormatting.GOLD)
                                .append(Component.translatable("screens.wynntils.guildMap.toggleResourceColor.name")),
                        Component.translatable("screens.wynntils.guildMap.toggleResourceColor.description")
                                .withStyle(ChatFormatting.GRAY))));

        addMapButton(new MapButton(
                Texture.SIGN_ICON,
                (b) -> {
                    territoryNameMode = !territoryNameMode;

                    if (territoryNameMode) {
                        Services.MapData.registerOverrideProvider(
                                TERRITORY_NAME_OVERRIDE_PROVIDER_ID, TERRITORY_NAME_OVERRIDE_PROVIDER);
                    } else {
                        Services.MapData.unregisterOverrideProvider(TERRITORY_NAME_OVERRIDE_PROVIDER_ID);
                    }
                },
                List.of(
                        Component.literal("[>] ")
                                .withStyle(ChatFormatting.GOLD)
                                .append(Component.translatable("screens.wynntils.guildMap.toggleTerritoryNames.name")),
                        Component.translatable("screens.wynntils.guildMap.toggleTerritoryNames.description")
                                .withStyle(ChatFormatting.GRAY))));

        territoryDefenseFilterButton = new MapButton(
                Texture.DEFENSE_FILTER_ICON,
                (b) -> {
                    // Left and right clicks cycle through the defense levels, middle click resets to OFF
                    if (b == InputConstants.MOUSE_BUTTON_MIDDLE) {
                        territoryDefenseFilterEnabled = false;
                        territoryDefenseFilterType = TerritoryFilterType.DEFAULT;
                        territoryDefenseFilterButton.setTooltip(getCompleteDefenseFilterTooltip());
                        return;
                    }

                    // Holding shift filters higher, ctrl filters lower
                    if (KeyboardUtils.isShiftDown()) {
                        territoryDefenseFilterType = TerritoryFilterType.HIGHER;
                    } else if (KeyboardUtils.isControlDown()) {
                        territoryDefenseFilterType = TerritoryFilterType.LOWER;
                    } else {
                        territoryDefenseFilterType = TerritoryFilterType.DEFAULT;
                    }

                    territoryDefenseFilterEnabled = true;
                    if (b == InputConstants.MOUSE_BUTTON_LEFT) {
                        territoryDefenseFilterLevel = territoryDefenseFilterLevel.getFilterNext(
                                territoryDefenseFilterType != TerritoryFilterType.DEFAULT);
                    } else if (b == InputConstants.MOUSE_BUTTON_RIGHT) {
                        territoryDefenseFilterLevel = territoryDefenseFilterLevel.getFilterPrevious(
                                territoryDefenseFilterType != TerritoryFilterType.DEFAULT);
                    }

                    territoryDefenseFilterButton.setTooltip(getCompleteDefenseFilterTooltip());
                },
                getCompleteDefenseFilterTooltip());
        addMapButton(territoryDefenseFilterButton);

        territoryTreasuryFilterButton = new MapButton(
                Texture.TREASURY,
                (b) -> {
                    // Left and right clicks cycle through the treasury levels, middle click resets to OFF
                    if (b == InputConstants.MOUSE_BUTTON_MIDDLE) {
                        territoryTreasuryFilterEnabled = false;
                        territoryTreasuryFilterType = TerritoryFilterType.DEFAULT;
                        territoryTreasuryFilterButton.setTooltip(getCompleteTreasuryFilterTooltip());
                        return;
                    }

                    // Holding shift filters higher, ctrl filters lower
                    if (KeyboardUtils.isShiftDown()) {
                        territoryTreasuryFilterType = TerritoryFilterType.HIGHER;
                    } else if (KeyboardUtils.isControlDown()) {
                        territoryTreasuryFilterType = TerritoryFilterType.LOWER;
                    } else {
                        territoryTreasuryFilterType = TerritoryFilterType.DEFAULT;
                    }

                    territoryTreasuryFilterEnabled = true;
                    if (b == InputConstants.MOUSE_BUTTON_LEFT) {
                        territoryTreasuryFilterLevel = territoryTreasuryFilterLevel.getFilterNext(
                                territoryTreasuryFilterType != TerritoryFilterType.DEFAULT);
                    } else if (b == InputConstants.MOUSE_BUTTON_RIGHT) {
                        territoryTreasuryFilterLevel = territoryTreasuryFilterLevel.getFilterPrevious(
                                territoryTreasuryFilterType != TerritoryFilterType.DEFAULT);
                    }

                    territoryTreasuryFilterButton.setTooltip(getCompleteTreasuryFilterTooltip());
                },
                getCompleteTreasuryFilterTooltip());
        addMapButton(territoryTreasuryFilterButton);

        addMapButton(new MapButton(
                Texture.MAP,
                (b) -> changeToMainMap(),
                List.of(
                        Component.literal("[>] ")
                                .withStyle(ChatFormatting.BLUE)
                                .append(Component.translatable("screens.wynntils.guildMap.mainMap.name")),
                        Component.translatable("screens.wynntils.guildMap.mainMap.description")
                                .withStyle(ChatFormatting.GRAY))));

        addMapButton(new MapButton(
                Texture.CATEGORY_MANAGER_ICON,
                (b) -> McUtils.setScreen(CategoryManagementScreen.create(this)),
                List.of(
                        Component.literal("[>] ")
                                .append(Component.translatable("screens.wynntils.map.categoryManager.name"))
                                .withStyle(ChatFormatting.AQUA),
                        Component.translatable("screens.wynntils.map.categoryManager.description1")
                                .withStyle(ChatFormatting.GRAY),
                        Component.translatable("screens.wynntils.map.categoryManager.description2")
                                .withStyle(ChatFormatting.GRAY))));

        addMapButton(new MapButton(
                Texture.PROVIDER_MANAGER_ICON,
                (b) -> McUtils.setScreen(ProviderManagementScreen.create(this)),
                List.of(
                        Component.literal("[>] ")
                                .append(Component.translatable("screens.wynntils.map.providerManager.name"))
                                .withStyle(ChatFormatting.RED),
                        Component.translatable("screens.wynntils.map.providerManager.description1")
                                .withStyle(ChatFormatting.GRAY))));

        addMapButton(new MapButton(
                Texture.HELP_ICON,
                (b) -> {},
                List.of(
                        Component.literal("[>] ")
                                .withStyle(ChatFormatting.YELLOW)
                                .append(Component.translatable("screens.wynntils.map.help.name")),
                        Component.literal("- ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.translatable("screens.wynntils.guildMap.help.description1")),
                        Component.literal("- ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.translatable("screens.wynntils.guildMap.help.description2")),
                        Component.literal("- ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.translatable("screens.wynntils.guildMap.help.description3")))));

        if (firstInit) {
            // When outside of the main map, center to the middle of the map
            if (!isPlayerInsideMainArea()) {
                centerMapOnWorld();
            }

            Services.MapData.registerOverrideProvider(
                    TERRITORY_AREA_HQ_LABEL_REMOVER_OVERRIDE_PROVIDER_ID,
                    TERRITORY_AREA_HQ_LABEL_REMOVER_OVERRIDE_PROVIDER);

            firstInit = false;
        }
    }

    @Override
    public void removed() {
        resourceMode = false;
        territoryNameMode = false;

        Services.MapData.unregisterOverrideProvider(TERRITORY_AREA_HQ_LABEL_REMOVER_OVERRIDE_PROVIDER_ID);
        Services.MapData.unregisterOverrideProvider(TERRITORY_RESOURCE_GENERATION_OVERRIDE_PROVIDER_ID);
        Services.MapData.unregisterOverrideProvider(TERRITORY_NAME_OVERRIDE_PROVIDER_ID);
    }

    @Override
    public void doExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        if (holdingMapKey
                && !Managers.Feature.getFeatureInstance(GuildMapFeature.class)
                        .openGuildMapKeybind
                        .getKeyMapping()
                        .isDown()) {
            this.onClose();
            return;
        }

        renderMap(guiGraphics);

        RenderUtils.enableScissor(
                guiGraphics,
                (int) (renderX + renderedBorderXOffset),
                (int) (renderY + renderedBorderYOffset),
                (int) mapWidth,
                (int) mapHeight);

        renderTerritoryAreaPaths(guiGraphics);

        renderMapFeatures(guiGraphics);

        renderHeadquarterIcons(guiGraphics);

        renderAttackTimers(guiGraphics);

        renderCursor(
                guiGraphics,
                1.5f,
                Managers.Feature.getFeatureInstance(GuildMapFeature.class)
                        .pointerColor
                        .get(),
                Managers.Feature.getFeatureInstance(GuildMapFeature.class)
                        .pointerType
                        .get());

        RenderUtils.disableScissor(guiGraphics);

        renderMapBorder(guiGraphics);

        renderCoordinates(guiGraphics);

        renderMapButtons(guiGraphics);

        renderZoomWidgets(guiGraphics);

        renderHoveredTerritoryInfo(guiGraphics);

        if (isPanning) {
            guiGraphics.requestCursor(CursorTypes.RESIZE_ALL);
        } else if (holdingZoomHandle) {
            guiGraphics.requestCursor(CursorTypes.RESIZE_NS);
        } else if ((this.hoveredFeature != null && !(this.hoveredFeature instanceof TerritoryArea))
                || isMouseOverZoomHandle(guiGraphics.mouseX(), guiGraphics.mouseY())) {
            guiGraphics.requestCursor(CursorTypes.POINTING_HAND);
        }

        renderTooltip(guiGraphics);
    }

    private void renderTerritoryAreaPaths(GuiGraphicsExtractor guiGraphics) {
        List<TerritoryArea> territoryAreas = getRenderedMapFeatures()
                .filter(f -> f instanceof TerritoryArea)
                .map(f -> (TerritoryArea) f)
                .toList();

        Map<String, TerritoryArea> territoryAreasByName = territoryAreas.stream()
                .collect(Collectors.toMap(
                        area -> area.getTerritoryInfo().getName(), area -> area, (first, second) -> first));

        // Accumulate every trading-route line into a single batch, submitted once below, instead of
        // one GuiElementRenderState submission per route
        List<ColoredLineBatchRenderState.Segment> segments = new ArrayList<>();

        for (MapFeature feature : territoryAreas) {
            if (feature instanceof TerritoryArea territoryArea) {
                TerritoryInfo territoryInfo = territoryArea.getTerritoryInfo();

                for (String tradingRoute : territoryInfo.getTradingRoutes()) {
                    TerritoryArea destination = territoryAreasByName.get(tradingRoute);

                    if (destination == null) continue;

                    Vector2f firstCentroid = territoryArea.getBoundingPolygon().centroid();
                    Vector2f secondCentroid = destination.getBoundingPolygon().centroid();
                    float firstWorldX =
                            MapRenderer.getRenderX((int) firstCentroid.x(), mapCenterX, centerX, zoomRenderScale);
                    float firstWorldZ =
                            MapRenderer.getRenderZ((int) firstCentroid.y(), mapCenterZ, centerZ, zoomRenderScale);
                    float secondWorldX =
                            MapRenderer.getRenderX((int) secondCentroid.x(), mapCenterX, centerX, zoomRenderScale);
                    float secondWorldZ =
                            MapRenderer.getRenderZ((int) secondCentroid.y(), mapCenterZ, centerZ, zoomRenderScale);
                    segments.add(new ColoredLineBatchRenderState.Segment(
                            firstWorldX,
                            firstWorldZ,
                            secondWorldX,
                            secondWorldZ,
                            1,
                            CommonColors.DARK_GRAY.withAlpha(0.5f)));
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

    private void renderHeadquarterIcons(GuiGraphicsExtractor guiGraphics) {
        List<TerritoryArea> hqTerritoryAreas = getRenderedMapFeatures()
                .filter(f -> f instanceof TerritoryArea)
                .map(f -> (TerritoryArea) f)
                .filter(territoryArea -> territoryArea.getTerritoryInfo().isHeadquarters())
                .toList();

        for (TerritoryArea hqTerritoryArea : hqTerritoryAreas) {
            Vector2f centroid = hqTerritoryArea.getBoundingPolygon().centroid();
            float worldX = MapRenderer.getRenderX((int) centroid.x(), mapCenterX, centerX, zoomRenderScale);
            float worldZ = MapRenderer.getRenderZ((int) centroid.y(), mapCenterZ, centerZ, zoomRenderScale);

            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.GUILD_HEADQUARTERS,
                    worldX - Texture.GUILD_HEADQUARTERS.width() / 2,
                    worldZ - Texture.GUILD_HEADQUARTERS.height() / 2);
        }
    }

    private void renderAttackTimers(GuiGraphicsExtractor guiGraphics) {
        List<Pair<TerritoryArea, Optional<TerritoryAttackTimer>>> attackedTerritories = getRenderedMapFeatures()
                .filter(f -> f instanceof TerritoryArea)
                .map(f -> (TerritoryArea) f)
                .map(territoryArea -> Pair.of(
                        territoryArea,
                        Models.GuildAttackTimer.getAttackTimerForTerritory(
                                territoryArea.getTerritoryInfo().getFriendlyName())))
                .filter(pair -> pair.b().isPresent())
                .toList();

        for (Pair<TerritoryArea, Optional<TerritoryAttackTimer>> pair : attackedTerritories) {
            TerritoryArea territoryArea = pair.a();
            BoundingPolygon boundingPolygon = territoryArea.getBoundingPolygon();

            if (boundingPolygon.axes().size() != 4) {
                WynntilsMod.warn(
                        "TerritoryArea %s has a non-quadrilateral bounding polygon. Skipping attack timer rendering."
                                .formatted(territoryArea.getTerritoryInfo().getName()));
                continue;
            }

            float inWorldX = MapRenderer.getRenderX(
                    (int) boundingPolygon.vertices().get(1).x(), mapCenterX, centerX, zoomRenderScale);
            float inWorldY = MapRenderer.getRenderZ(
                    (int) boundingPolygon.vertices().get(1).y(), mapCenterZ, centerZ, zoomRenderScale);
            float inWorldX2 = MapRenderer.getRenderX(
                    (int) boundingPolygon.vertices().get(3).x(), mapCenterX, centerX, zoomRenderScale);
            float inWorldY2 = MapRenderer.getRenderZ(
                    (int) boundingPolygon.vertices().get(3).y(), mapCenterZ, centerZ, zoomRenderScale);

            // Order the coordinates so that the first coordinate is the top left corner
            if (inWorldX > inWorldX2) {
                float temp = inWorldX;
                inWorldX = inWorldX2;
                inWorldX2 = temp;
            }
            if (inWorldY > inWorldY2) {
                float temp = inWorldY;
                inWorldY = inWorldY2;
                inWorldY2 = temp;
            }

            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(pair.b().get().timerString()),
                            inWorldX,
                            inWorldX2,
                            inWorldY,
                            inWorldY2,
                            0,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.BOTTOM,
                            TextShadow.OUTLINE);
        }
    }

    @Override
    protected Stream<MapFeature> getRenderedMapFeatures() {
        return Stream.concat(
                Services.MapData.getFeaturesForCategory("wynntils:territory")
                        .filter(f -> f instanceof TerritoryArea)
                        .map(f -> (TerritoryArea) f)
                        .filter(this::filterDefense)
                        .filter(this::filterTreasury),
                Services.MapData.getFeaturesForCategory("wynntils:personal:user-marker"));
    }

    @Override
    public boolean doMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        for (GuiEventListener child :
                Stream.concat(children().stream(), mapButtons.stream()).toList()) {
            if (child.isMouseOver(event.x(), event.y())) {
                child.mouseClicked(event, isDoubleClick);
                return true;
            }
        }

        // Manage on shift right click
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT
                && hoveredFeature instanceof TerritoryArea territoryArea) {
            Handlers.Command.queueCommand(
                    "gu territory " + territoryArea.getTerritoryInfo().getName());
        } else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (hoveredFeature instanceof MapLocation mapLocation
                    && Services.UserMarker.isMarkerAtLocation(mapLocation.getLocation())) {
                Services.UserMarker.removeMarkerAtLocation(mapLocation.getLocation());
                return true;
            }
        } else if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE) {
            if (hoveredFeature instanceof TerritoryArea territoryArea) {
                McUtils.playSoundUI(SoundEvents.EXPERIENCE_ORB_PICKUP);

                // If shift is not held down, clear all waypoints to only have the new one
                if (!KeyboardUtils.isShiftDown()) {
                    Services.UserMarker.removeAllUserMarkedFeatures();
                }

                double gameX = (event.x() - centerX) / zoomRenderScale + mapCenterX;
                double gameZ = (event.y() - centerZ) / zoomRenderScale + mapCenterZ;
                Location location = Location.containing(gameX, 0, gameZ);

                Services.UserMarker.addMarkerAtLocation(
                        location, territoryArea.getTerritoryInfo().getName());
                return true;
            } else {
                setCompassToMouseCoords(event.x(), event.y(), !KeyboardUtils.isShiftDown());
            }
            return true;
        }

        return super.doMouseClicked(event, isDoubleClick);
    }

    public void changeToMainMap() {
        McUtils.setScreen(MainMapScreen.create(mapCenterX, mapCenterZ, zoomLevel));
    }

    private void renderHoveredTerritoryInfo(GuiGraphicsExtractor guiGraphics) {
        if (!(hoveredFeature instanceof TerritoryArea territoryArea)) return;

        List<StyledText> tooltipLines = getTerritoryTooltipLines(territoryArea);

        float tooltipHeight = Texture.MAP_INFO_TOOLTIP_TOP.height()
                + getTerritoryTooltipCenterHeight(tooltipLines)
                + Texture.MAP_INFO_NAME_BOX.height();

        int xOffset = (int) (width - SCREEN_SIDE_OFFSET - 250);
        int yOffset = Math.max(0, Math.min((int) (SCREEN_SIDE_OFFSET + 40), (int) (height - tooltipHeight)));

        renderTerritoryTooltip(guiGraphics, xOffset, yOffset, territoryArea.getTerritoryInfo(), tooltipLines);
    }

    private static float getTerritoryTooltipCenterHeight(List<StyledText> tooltipLines) {
        return tooltipLines.size() * 10 + 5;
    }

    private static List<StyledText> getTerritoryTooltipLines(TerritoryArea territoryArea) {
        TerritoryInfo territoryInfo = territoryArea.getTerritoryInfo();
        List<StyledText> lines = new ArrayList<>();

        lines.add(StyledText.fromString(ChatFormatting.LIGHT_PURPLE
                + "%s [%s]".formatted(territoryInfo.getGuild(), territoryInfo.getGuildPrefix())));

        for (GuildResource value : GuildResource.values()) {
            int generation = territoryInfo.getGeneration(value);
            CappedValue storage = territoryInfo.getStorage(value);

            if (generation != 0) {
                lines.add(StyledText.fromString(
                        "%s+%d %s per Hour".formatted(value.getPrettySymbol(), generation, value.getName())));
            }

            if (storage != null) {
                lines.add(StyledText.fromString("%s%d/%d %s stored"
                        .formatted(value.getPrettySymbol(), storage.current(), storage.max(), value.getName())));
            }
        }

        lines.add(StyledText.EMPTY);

        GuildResourceValues treasuryLevel =
                Optional.ofNullable(territoryInfo.getTreasury()).orElse(GuildResourceValues.NONE);
        GuildResourceValues defenceLevel =
                Optional.ofNullable(territoryInfo.getDefences()).orElse(GuildResourceValues.NONE);

        lines.add(StyledText.fromString(ChatFormatting.GRAY
                + "Territory Defences: %s".formatted(defenceLevel.getDefenceColor() + defenceLevel.getAsString())));

        if (territoryInfo.getAcquired() != null) {
            lines.add(StyledText.fromString(ChatFormatting.GRAY + "Time Held: "
                    + territoryInfo.getTimeAcquiredColor()
                    + territoryInfo.getReadableRelativeTimeAcquired()));
        }

        lines.add(StyledText.fromString(ChatFormatting.GRAY + "Fastest Queue Time: " + ChatFormatting.WHITE
                + territoryArea.getQueueTime() + " min"));

        if (territoryInfo.isHeadquarters()) {
            lines.add(StyledText.fromString(ChatFormatting.RED + "Guild Headquarters"));
        }

        if (treasuryLevel != GuildResourceValues.NONE) {
            lines.add(StyledText.EMPTY);
            lines.add(StyledText.fromString(ChatFormatting.LIGHT_PURPLE
                    + "✦ Treasury: %s".formatted(treasuryLevel.getTreasuryColor() + treasuryLevel.getAsString())));
        }

        territoryArea.getDefenseEstimate().ifPresent(estimate -> addDefenseEstimateLines(lines, estimate));

        return lines;
    }

    private static void addDefenseEstimateLines(List<StyledText> lines, TerritoryUpgradeEstimate estimate) {
        addUpgradeLines(lines, estimate, "Predicted Defences:", ESTIMATE_DEFENCE_UPGRADES);
        addUpgradeLines(lines, estimate, "Predicted Bonuses:", ESTIMATE_BONUS_UPGRADES);

        TerritoryCombatStats low = estimate.lowStats();
        TerritoryCombatStats high = estimate.highStats();

        lines.add(StyledText.EMPTY);
        lines.add(StyledText.fromString(ChatFormatting.LIGHT_PURPLE + "Predicted Stats:"));
        lines.add(createStatLine(
                "DMG",
                ChatFormatting.RED,
                formatStat(low.minDamage()) + ChatFormatting.DARK_RED + "-" + ChatFormatting.RED
                        + formatStat(high.maxDamage()) + ChatFormatting.GRAY + " (" + ChatFormatting.AQUA
                        + formatDecimalRange(low.attackSpeed(), high.attackSpeed(), 2)
                        + "x" + ChatFormatting.GRAY + ")"));
        lines.add(createStatLine(
                "HP",
                ChatFormatting.DARK_RED,
                formatStatRange(low.health(), high.health()) + ChatFormatting.GRAY + " (" + ChatFormatting.GOLD
                        + formatDecimalRange(low.defence() * 100.0, high.defence() * 100.0, 1)
                        + "%" + ChatFormatting.GRAY + ")"));
        lines.add(createStatLine("Avg DPS", ChatFormatting.RED, formatStatRange(low.averageDps(), high.averageDps())));
        lines.add(createStatLine(
                "EHP", ChatFormatting.GREEN, formatStatRange(low.effectiveHealth(), high.effectiveHealth())));

        if (!estimate.matchesDefences()) {
            lines.add(StyledText.fromString(ChatFormatting.RED + "Does not match territory defences"));
        } else if (!estimate.isExact()) {
            lines.add(StyledText.fromString(ChatFormatting.DARK_GRAY + "Ranges: exact level is uncertain"));
        }
    }

    private static void addUpgradeLines(
            List<StyledText> lines, TerritoryUpgradeEstimate estimate, String header, List<TerritoryUpgrade> upgrades) {
        List<StyledText> upgradeLines = new ArrayList<>();

        for (TerritoryUpgrade upgrade : upgrades) {
            UpgradeLevelRange level = estimate.getUpgradeLevel(upgrade);
            if (level.isNone()) continue;

            upgradeLines.add(StyledText.fromString(ChatFormatting.LIGHT_PURPLE + "- " + ChatFormatting.GRAY
                    + upgrade.getName() + ChatFormatting.DARK_GRAY + " [Lv. " + level.format() + "]"));
        }

        if (upgradeLines.isEmpty()) return;

        lines.add(StyledText.EMPTY);
        lines.add(StyledText.fromString(ChatFormatting.LIGHT_PURPLE + header));
        lines.addAll(upgradeLines);
    }

    private static StyledText createStatLine(String name, ChatFormatting valueColor, String value) {
        return StyledText.fromString(
                ChatFormatting.LIGHT_PURPLE + "- " + ChatFormatting.GRAY + name + ": " + valueColor + value);
    }

    private static String formatRange(String low, String high) {
        return low.equals(high) ? low : low + "-" + high;
    }

    private static String formatDecimalRange(double low, double high, int decimals) {
        return formatRange(
                String.format(Locale.ROOT, "%." + decimals + "f", low),
                String.format(Locale.ROOT, "%." + decimals + "f", high));
    }

    private static String formatStatRange(double low, double high) {
        return formatRange(formatStat(low), formatStat(high));
    }

    private static String formatStat(double value) {
        return Double.isInfinite(value) ? "∞" : StringUtils.formatAmount(value);
    }

    public boolean isResourceMode() {
        return resourceMode;
    }

    public boolean isTerritoryNameMode() {
        return territoryNameMode;
    }

    private boolean filterDefense(TerritoryArea territoryArea) {
        return !territoryDefenseFilterEnabled
                || filterTerritory(
                        territoryArea,
                        territoryDefenseFilterType,
                        territoryDefenseFilterLevel,
                        area -> area.getTerritoryInfo().getDefences());
    }

    private boolean filterTreasury(TerritoryArea territoryArea) {
        return !territoryTreasuryFilterEnabled
                || filterTerritory(
                        territoryArea,
                        territoryTreasuryFilterType,
                        territoryTreasuryFilterLevel,
                        area -> area.getTerritoryInfo().getTreasury());
    }

    private boolean filterTerritory(
            TerritoryArea territoryArea,
            TerritoryFilterType filterType,
            GuildResourceValues filterLevel,
            Function<TerritoryArea, GuildResourceValues> getter) {
        GuildResourceValues guildResourceValue = getter.apply(territoryArea);
        if (guildResourceValue == null) return false;

        return switch (filterType) {
            case HIGHER -> guildResourceValue.getLevel() >= filterLevel.getLevel();
            case LOWER -> guildResourceValue.getLevel() <= filterLevel.getLevel();
            case DEFAULT -> guildResourceValue.getLevel() == filterLevel.getLevel();
        };
    }

    private static void renderTerritoryTooltip(
            GuiGraphicsExtractor guiGraphics,
            int xOffset,
            int yOffset,
            TerritoryInfo territoryInfo,
            List<StyledText> tooltipLines) {
        final int textureWidth = Texture.MAP_INFO_TOOLTIP_CENTER.width();

        final float centerHeight = getTerritoryTooltipCenterHeight(tooltipLines);

        RenderUtils.drawTexturedRect(guiGraphics, Texture.MAP_INFO_TOOLTIP_TOP, xOffset, yOffset);
        RenderUtils.drawScalingTexturedRect(
                guiGraphics,
                Texture.MAP_INFO_TOOLTIP_CENTER.identifier(),
                xOffset,
                Texture.MAP_INFO_TOOLTIP_TOP.height() + yOffset,
                textureWidth,
                centerHeight,
                textureWidth,
                Texture.MAP_INFO_TOOLTIP_CENTER.height());
        RenderUtils.drawTexturedRect(
                guiGraphics,
                Texture.MAP_INFO_NAME_BOX,
                xOffset,
                Texture.MAP_INFO_TOOLTIP_TOP.height() + centerHeight + yOffset);

        float renderYOffset = 10 + yOffset;

        for (StyledText line : tooltipLines) {
            if (!line.isEmpty()) {
                FontRenderer.getInstance()
                        .renderText(
                                guiGraphics,
                                line,
                                10f + xOffset,
                                renderYOffset,
                                CommonColors.WHITE,
                                HorizontalAlignment.LEFT,
                                VerticalAlignment.TOP,
                                TextShadow.OUTLINE,
                                1.0f);
            }

            renderYOffset += 10;
        }

        // Territory name
        FontRenderer.getInstance()
                .renderAlignedTextInBox(
                        guiGraphics,
                        StyledText.fromString(territoryInfo.getName()),
                        7 + xOffset,
                        textureWidth + xOffset,
                        Texture.MAP_INFO_TOOLTIP_TOP.height() + centerHeight + yOffset,
                        Texture.MAP_INFO_TOOLTIP_TOP.height()
                                + centerHeight
                                + Texture.MAP_INFO_NAME_BOX.height()
                                + yOffset,
                        0,
                        CommonColors.WHITE,
                        HorizontalAlignment.LEFT,
                        VerticalAlignment.MIDDLE,
                        TextShadow.OUTLINE);
    }

    private List<Component> getCompleteDefenseFilterTooltip() {
        Component lastLine = territoryDefenseFilterEnabled
                ? Component.translatable("screens.wynntils.guildMap.cycleFilter.description3")
                        .withStyle(ChatFormatting.GRAY)
                        .append(territoryDefenseFilterLevel.getDefenceColor()
                                + territoryDefenseFilterLevel.getAsString())
                        .append(territoryDefenseFilterType.asComponent())
                : Component.translatable("screens.wynntils.guildMap.cycleFilter.description3")
                        .withStyle(ChatFormatting.GRAY)
                        .append("Off");
        return List.of(
                Component.literal("[>] ")
                        .withStyle(ChatFormatting.BLUE)
                        .append(Component.translatable("screens.wynntils.guildMap.cycleDefenseFilter.name")),
                Component.translatable("screens.wynntils.guildMap.cycleDefenseFilter.description")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("screens.wynntils.guildMap.cycleFilter.description1")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("screens.wynntils.guildMap.cycleFilter.description2")
                        .withStyle(ChatFormatting.GRAY),
                lastLine);
    }

    private List<Component> getCompleteTreasuryFilterTooltip() {
        Component lastLine = territoryTreasuryFilterEnabled
                ? Component.translatable("screens.wynntils.guildMap.cycleFilter.description3")
                        .withStyle(ChatFormatting.GRAY)
                        .append(territoryTreasuryFilterLevel.getTreasuryColor()
                                + territoryTreasuryFilterLevel.getAsString())
                        .append(territoryTreasuryFilterType.asComponent())
                : Component.translatable("screens.wynntils.guildMap.cycleFilter.description3")
                        .withStyle(ChatFormatting.GRAY)
                        .append("Off");
        return List.of(
                Component.literal("[>] ")
                        .withStyle(ChatFormatting.YELLOW)
                        .append(Component.translatable("screens.wynntils.guildMap.cycleTerritoryFilter.name")),
                Component.translatable("screens.wynntils.guildMap.cycleTerritoryFilter.description")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("screens.wynntils.guildMap.cycleFilter.description1")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("screens.wynntils.guildMap.cycleFilter.description2")
                        .withStyle(ChatFormatting.GRAY),
                lastLine);
    }

    private static final class TerritoryAreaHqLabelRemoverOverrideProvider extends AbstractMapDataOverrideProvider {
        @Override
        public MapAttributes getOverrideAttributes(MapFeature mapFeature) {
            if (!(mapFeature instanceof TerritoryArea territoryArea)) return new AbstractMapAreaAttributes() {};
            if (!territoryArea.getTerritoryInfo().isHeadquarters()) {
                return new AbstractMapAreaAttributes() {};
            }

            return new AbstractMapAreaAttributes() {
                @Override
                public Optional<String> getLabel() {
                    return Optional.of("");
                }
            };
        }

        @Override
        public Stream<String> getOverridenFeatureIds() {
            return Stream.empty();
        }

        @Override
        public Stream<String> getOverridenCategoryIds() {
            return Stream.of("wynntils:territory:headquarters");
        }
    }

    private static final class TerritoryAreaResourceGenerationColorsOverrideProvider
            extends AbstractMapDataOverrideProvider {
        @Override
        public MapAttributes getOverrideAttributes(MapFeature mapFeature) {
            // This should never happen, but just in case
            if (!(mapFeature instanceof TerritoryArea territoryArea)) return new AbstractMapAreaAttributes() {};

            return new AbstractMapAreaAttributes() {
                @Override
                public Optional<List<CustomColor>> getFillColors() {
                    return Optional.of(getResourceColors(territoryArea).stream()
                            .map(x -> x.withAlpha(80))
                            .toList());
                }

                @Override
                public Optional<List<CustomColor>> getBorderColors() {
                    return Optional.ofNullable(getResourceColors(territoryArea));
                }

                @Override
                public Optional<CustomColor> getLabelColor() {
                    return getResourceColors(territoryArea).stream().findFirst();
                }
            };
        }

        @Override
        public Stream<String> getOverridenFeatureIds() {
            return Stream.empty();
        }

        @Override
        public Stream<String> getOverridenCategoryIds() {
            return Stream.of("wynntils:territory");
        }

        private static List<CustomColor> getResourceColors(TerritoryArea territoryArea) {
            return territoryArea.getTerritoryInfo().getResourceColors();
        }
    }

    private static final class TerritoryAreaNameOverrideProvider extends AbstractMapDataOverrideProvider {
        @Override
        public MapAttributes getOverrideAttributes(MapFeature mapFeature) {
            if (!(mapFeature instanceof TerritoryArea territoryArea)) return new AbstractMapAreaAttributes() {};

            return new AbstractMapAreaAttributes() {
                @Override
                public Optional<String> getLabel() {
                    if (territoryArea.getTerritoryInfo().isHeadquarters()) return Optional.of("");

                    return Optional.of(Arrays.stream(
                                    territoryArea.getTerritoryInfo().getName().split(" "))
                            .map(s -> s.substring(0, 1))
                            .collect(Collectors.joining()));
                }
            };
        }

        @Override
        public Stream<String> getOverridenFeatureIds() {
            return Stream.empty();
        }

        @Override
        public Stream<String> getOverridenCategoryIds() {
            return Stream.of("wynntils:territory");
        }
    }
}
