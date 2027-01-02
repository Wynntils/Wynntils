/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.type.GuildResourceValues;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class TerritoryNetwork {
    private static final int DEFAULT_QUEUE_TIME = 2;
    private static final int EXTERNAL_CONNECTION_DEPTH = 3;
    private static final int UNLIMITED_DEPTH = Integer.MAX_VALUE;

    private Map<String, Set<String>> connections;
    private Map<String, String> headquarters;

    private final Map<String, Map<String, Integer>> headquartersDistances = new HashMap<>();
    private Map<String, Integer> queueTimes;

    void invalidate() {
        connections = null;
        headquarters = null;
        headquartersDistances.clear();
        queueTimes = null;
    }

    static boolean hasOwner(TerritoryInfo territoryInfo) {
        return territoryInfo.getGuildInfo() != TerritoryInfo.GuildInfo.NONE;
    }

    double getTreasuryBonus(TerritoryInfo territoryInfo) {
        GuildResourceValues treasury = territoryInfo.getTreasury();
        if (treasury == null || treasury.getLevel() <= 1) return 0.0;

        double treasuryValue = switch (treasury) {
            case NONE, VERY_LOW -> 0.0;
            case LOW -> 0.1;
            case MEDIUM -> 0.2;
            case HIGH -> 0.25;
            case VERY_HIGH -> 0.3;
        };

        double distanceModifier = switch (getHeadquartersDistance(territoryInfo)) {
            case 0, 1, 2 -> 1.0;
            case 3 -> 0.85;
            case 4 -> 0.7;
            case 5 -> 0.55;
            default -> 0.4;
        };

        return treasuryValue * distanceModifier;
    }

    int getOwnedConnectionCount(TerritoryInfo territoryInfo) {
        if (!hasOwner(territoryInfo)) return 0;

        buildGraph();

        int count = 0;
        for (String connection : connections.getOrDefault(territoryInfo.getName(), Set.of())) {
            if (isOwnedBy(connection, territoryInfo.getGuild())) {
                count++;
            }
        }

        return count;
    }

    int getOwnedExternalConnectionCount(TerritoryInfo territoryInfo) {
        if (!hasOwner(territoryInfo)) return 0;

        buildGraph();

        int count = 0;
        Map<String, Integer> nearby = getDistances(territoryInfo.getName(), 0, EXTERNAL_CONNECTION_DEPTH);
        for (String name : nearby.keySet()) {
            if (name.equals(territoryInfo.getName())) continue;

            if (isOwnedBy(name, territoryInfo.getGuild())) {
                count++;
            }
        }

        return count;
    }

    int getQueueTime(String territoryName) {
        buildGraph();

        if (queueTimes == null) {
            String guildHeadquarters = headquarters.get(Models.Guild.getGuildName());
            queueTimes = guildHeadquarters == null ? Map.of() : getDistances(guildHeadquarters, 1, UNLIMITED_DEPTH);
        }

        return queueTimes.getOrDefault(territoryName, DEFAULT_QUEUE_TIME);
    }

    private int getHeadquartersDistance(TerritoryInfo territoryInfo) {
        if (!hasOwner(territoryInfo)) return Integer.MAX_VALUE;

        buildGraph();

        String guildHeadquarters = headquarters.get(territoryInfo.getGuild());
        if (guildHeadquarters == null) return Integer.MAX_VALUE;

        Map<String, Integer> distances = headquartersDistances.computeIfAbsent(
                territoryInfo.getGuild(), guild -> getDistances(guildHeadquarters, 0, UNLIMITED_DEPTH));
        return distances.getOrDefault(territoryInfo.getName(), Integer.MAX_VALUE);
    }

    private boolean isOwnedBy(String territoryName, String guildName) {
        TerritoryInfo territoryInfo = Models.Territory.getTerritoryInfoForManagement(territoryName);
        return territoryInfo != null && guildName.equals(territoryInfo.getGuild());
    }

    private Map<String, Integer> getDistances(String start, int startDistance, int maxDepth) {
        Map<String, Integer> distances = new HashMap<>();
        Deque<String> queue = new ArrayDeque<>();

        distances.put(start, startDistance);
        queue.add(start);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            int distance = distances.get(current);
            if (distance - startDistance >= maxDepth) continue;

            for (String connection : connections.getOrDefault(current, Set.of())) {
                if (distances.containsKey(connection)) continue;

                distances.put(connection, distance + 1);
                queue.add(connection);
            }
        }

        return distances;
    }

    private void buildGraph() {
        if (connections != null) return;

        Map<String, Set<String>> newConnections = new HashMap<>();
        Map<String, String> newHeadquarters = new HashMap<>();

        for (String name : Models.Territory.getTerritoryNames().toList()) {
            TerritoryInfo territoryInfo = Models.Territory.getTerritoryInfoForManagement(name);
            if (territoryInfo == null) continue;

            if (territoryInfo.isHeadquarters() && hasOwner(territoryInfo)) {
                newHeadquarters.put(territoryInfo.getGuild(), name);
            }

            // Wynn is bugged, and sometimes forgets to add the bi-directional trading routes to both territories
            for (String route : territoryInfo.getTradingRoutes()) {
                newConnections.computeIfAbsent(name, _ -> new HashSet<>()).add(route);
                newConnections.computeIfAbsent(route, _ -> new HashSet<>()).add(name);
            }
        }

        connections = newConnections;
        headquarters = newHeadquarters;
    }
}
