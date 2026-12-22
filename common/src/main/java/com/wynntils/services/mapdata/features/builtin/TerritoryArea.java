/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.features.builtin;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryInfo.TerritoryLocation;
import com.wynntils.models.territories.type.TerritoryUpgradeEstimate;
import com.wynntils.services.mapdata.attributes.impl.AbstractMapAreaAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAreaAttributes;
import com.wynntils.services.mapdata.features.type.MapArea;
import com.wynntils.utils.MapDataUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.Location;
import com.wynntils.utils.type.BoundingPolygon;
import java.util.List;
import java.util.Optional;

public class TerritoryArea implements MapArea {
    private final TerritoryInfo territoryInfo;
    private final Optional<TerritoryUpgradeEstimate> defenseEstimate;
    private final int queueTime;

    private final List<Location> polygonArea;
    private final BoundingPolygon boundingPolygon;

    public TerritoryArea(
            TerritoryLocation bounds,
            TerritoryInfo territoryInfo,
            Optional<TerritoryUpgradeEstimate> defenseEstimate,
            int queueTime) {
        this.territoryInfo = territoryInfo;
        this.defenseEstimate = defenseEstimate;
        this.queueTime = queueTime;

        this.polygonArea = createPolygonArea(bounds);
        this.boundingPolygon = BoundingPolygon.fromLocations(polygonArea);
    }

    public static List<Location> createPolygonArea(TerritoryLocation bounds) {
        // Polygon vertices, with the last vertex connecting to the first,
        // in a counterclockwise orientation
        // The provided coordinates are not trusted to be in a specific order,
        // so we must order them ourselves
        int startX = Math.max(bounds.startX(), bounds.endX());
        int startZ = Math.max(bounds.startZ(), bounds.endZ());
        int endX = Math.min(bounds.startX(), bounds.endX());
        int endZ = Math.min(bounds.startZ(), bounds.endZ());

        return List.of(
                new Location(startX, 0, startZ),
                new Location(endX, 0, startZ),
                new Location(endX, 0, endZ),
                new Location(startX, 0, endZ));
    }

    @Override
    public List<Location> getPolygonArea() {
        return polygonArea;
    }

    @Override
    public BoundingPolygon getBoundingPolygon() {
        return boundingPolygon;
    }

    @Override
    public String getFeatureId() {
        return MapDataUtils.sanitizeFeatureId(territoryInfo.getName());
    }

    @Override
    public String getCategoryId() {
        return territoryInfo.isHeadquarters() ? "wynntils:territory:headquarters" : "wynntils:territory";
    }

    @Override
    public Optional<MapAreaAttributes> getAttributes() {
        return Optional.of(new AbstractMapAreaAttributes() {
            private final CustomColor guildColor = territoryInfo.getGuildInfo() == TerritoryInfo.GuildInfo.NONE
                    ? CommonColors.WHITE
                    : territoryInfo
                            .getGuildInfo()
                            .color()
                            .orElseGet(() -> Models.Guild.getColor(territoryInfo.getGuild()));

            @Override
            public Optional<String> getLabel() {
                return Optional.of(territoryInfo.getGuildPrefix());
            }

            @Override
            public Optional<String> getDescription() {
                return Optional.of(territoryInfo.getName());
            }

            @Override
            public Optional<CustomColor> getLabelColor() {
                return Optional.of(guildColor);
            }

            @Override
            public Optional<List<CustomColor>> getFillColors() {
                return Optional.of(List.of(guildColor.withAlpha(80)));
            }

            @Override
            public Optional<List<CustomColor>> getBorderColors() {
                return Optional.of(List.of(guildColor));
            }
        });
    }

    @Override
    public List<String> getTags() {
        return List.of();
    }

    public TerritoryInfo getTerritoryInfo() {
        return territoryInfo;
    }

    public Optional<TerritoryUpgradeEstimate> getDefenseEstimate() {
        return defenseEstimate;
    }

    public int getQueueTime() {
        return queueTime;
    }
}
