/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.features.builtin;

import com.google.common.base.Suppliers;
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
import java.util.function.Supplier;

public class TerritoryArea implements MapArea {
    private final State state;
    private TerritoryInfo territoryInfo;
    private Supplier<Optional<TerritoryUpgradeEstimate>> defenseEstimate;
    private int queueTime;

    private final List<Location> polygonArea;
    private final BoundingPolygon boundingPolygon;

    public TerritoryArea(State state) {
        this.state = state;
        this.polygonArea = createPolygonArea(state.bounds());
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

    // Include everything that affects geometry, attributes and guild map overrides.
    public record State(
            String name,
            boolean advancement,
            TerritoryLocation bounds,
            boolean headquarters,
            TerritoryInfo.GuildInfo guild,
            CustomColor guildColor,
            List<CustomColor> resourceColors) {
        public static State of(TerritoryInfo info, TerritoryLocation bounds, boolean advancement) {
            CustomColor color = info.getGuildInfo() == TerritoryInfo.GuildInfo.NONE
                    ? CommonColors.WHITE
                    : info.getGuildInfo().color().orElseGet(() -> Models.Guild.getColor(info.getGuild()));
            return new State(
                    info.getName(),
                    advancement,
                    bounds,
                    info.isHeadquarters(),
                    info.getGuildInfo(),
                    color,
                    List.copyOf(info.getResourceColors()));
        }
    }

    public State getState() {
        return state;
    }

    public void update(TerritoryInfo info, int queueTime) {
        this.territoryInfo = info;
        this.queueTime = queueTime;
        // Only the guild map tooltip needs this estimate. Cache it until the next update.
        this.defenseEstimate = state.advancement()
                ? Optional::empty
                : Suppliers.memoize(() -> Models.Territory.getUpgradeEstimate(info));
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
        return MapDataUtils.sanitizeFeatureId(state.name());
    }

    @Override
    public String getCategoryId() {
        return state.headquarters() ? "wynntils:territory:headquarters" : "wynntils:territory";
    }

    @Override
    public Optional<MapAreaAttributes> getAttributes() {
        return Optional.of(new AbstractMapAreaAttributes() {
            @Override
            public Optional<String> getLabel() {
                return Optional.of(state.guild().prefix());
            }

            @Override
            public Optional<String> getDescription() {
                return Optional.of(state.name());
            }

            @Override
            public Optional<CustomColor> getLabelColor() {
                return Optional.of(state.guildColor());
            }

            @Override
            public Optional<List<CustomColor>> getFillColors() {
                return Optional.of(List.of(state.guildColor().withAlpha(80)));
            }

            @Override
            public Optional<List<CustomColor>> getBorderColors() {
                return Optional.of(List.of(state.guildColor()));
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
        return defenseEstimate.get();
    }

    public int getQueueTime() {
        return queueTime;
    }
}
