/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.mod.event.WynntilsInitEvent;
import com.wynntils.core.net.Download;
import com.wynntils.core.net.UrlId;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.AdvancementUpdateEvent;
import com.wynntils.models.items.items.gui.TerritoryItem;
import com.wynntils.models.territories.event.TerritoriesUpdatedEvent;
import com.wynntils.models.territories.providers.TerritoryProvider;
import com.wynntils.models.territories.type.TerritoryConnectionType;
import com.wynntils.models.territories.type.TerritoryUpgradeEstimate;
import com.wynntils.screens.territorymanagement.TerritoryManagementHolder;
import com.wynntils.screens.territorymanagement.mapdata.ManageTerritoryProvider;
import com.wynntils.utils.TaskUtils;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.core.Position;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.neoforged.bus.api.SubscribeEvent;

public final class TerritoryModel extends Model {
    private static final int IN_GUILD_TERRITORY_UPDATE_MS = 15000;
    private static final int NO_GUILD_TERRITORY_UPDATE_MS = 300000;
    private static final Gson TERRITORY_INFO_GSON = new GsonBuilder()
            .registerTypeHierarchyAdapter(TerritoryInfo.class, new TerritoryInfo.TerritoryDeserializer())
            .create();

    private static final TerritoryProvider TERRITORY_PROVIDER = new TerritoryProvider();
    private static final ManageTerritoryProvider MANAGE_TERRITORY_PROVIDER = new ManageTerritoryProvider();

    @Persisted
    public final Config<TerritorySource> territorySource = new Config<>(TerritorySource.API);

    // This is the info gathered from the advancement from Wynncraft
    private final Map<String, TerritoryInfo> advancementInfo = new ConcurrentHashMap<>();

    // This is the territory infos as downloaded from Athena
    private Map<String, TerritoryInfo> territoryInfoMap = new HashMap<>();

    private ScheduledFuture<?> scheduledFuture;
    private final ScheduledExecutorService timerExecutor =
            TaskUtils.createSingleThreadScheduledExecutor("Wynntils-territory-%d");
    private long lastGuildUpdate = 0;

    // Use Athena by default for territories, but after 3 failures switch to the API
    private static final int WYNNCRAFT_FALLBACK_THRESHOLD = 3;
    // After 20 failures from the API (roughly same time for advancements menu to update), switch to advancements to at
    // least have something more up-to-date
    private static final int ADVANCEMENT_FALLBACK_THRESHOLD = 20;
    private int consecutiveFailures;

    private final TerritoryNetwork territoryNetwork = new TerritoryNetwork();
    private final TerritoryUpgradeEstimator upgradeEstimator = new TerritoryUpgradeEstimator(territoryNetwork);

    public TerritoryModel() {
        super(List.of());

        Handlers.WrappedScreen.registerWrappedScreen(new TerritoryManagementHolder());
    }

    @Override
    public void reloadData() {
        if (scheduledFuture != null && !scheduledFuture.isCancelled()) {
            scheduledFuture.cancel(false);
        }

        scheduledFuture = timerExecutor.scheduleWithFixedDelay(
                this::updateTerritoryInfoMap, 0, IN_GUILD_TERRITORY_UPDATE_MS, TimeUnit.MILLISECONDS);
    }

    @SubscribeEvent
    public void onModInitFinished(WynntilsInitEvent.ModInitFinished event) {
        Services.MapData.registerBuiltInProvider(TERRITORY_PROVIDER, this, true);
        Services.MapData.registerBuiltInProvider(MANAGE_TERRITORY_PROVIDER, this, true);
    }

    public Optional<TerritoryUpgradeEstimate> getUpgradeEstimate(TerritoryInfo territoryInfo) {
        return upgradeEstimator.getEstimate(territoryInfo);
    }

    public int getQueueTime(String territoryName) {
        return territoryNetwork.getQueueTime(territoryName);
    }

    public Collection<TerritoryInfo> getApiTerritoryInfos() {
        return territoryInfoMap.values();
    }

    public TerritoryInfo getApiTerritoryInfo(String name) {
        return territoryInfoMap.get(name);
    }

    /**
     * Get the territory info from a short name. This is used when the territory name is cut off, like scoreboards.
     *
     * @param shortName           The short name of the territory
     * @param excludedTerritories Territories to exclude from the search
     * @return The territory info, or null if not found
     */
    public TerritoryInfo getApiTerritoryInfoFromShortName(String shortName, Collection<String> excludedTerritories) {
        return territoryInfoMap.values().stream()
                .filter(info -> excludedTerritories.stream().noneMatch(ex -> ex.equals(info.getName())))
                .filter(info -> info.getName().startsWith(shortName))
                .min(Comparator.comparing(TerritoryInfo::getName))
                .orElse(null);
    }

    public Stream<String> getTerritoryNames() {
        return territoryInfoMap.keySet().stream();
    }

    public TerritoryInfo getAdvancementTerritoryInfo(String name) {
        return advancementInfo.get(name);
    }

    public boolean useAdvancementTerritories(boolean hasAdvancementTerritories) {
        return territorySource.get() == TerritorySource.ADVANCEMENT
                || (consecutiveFailures >= ADVANCEMENT_FALLBACK_THRESHOLD && hasAdvancementTerritories);
    }

    public TerritoryInfo getTerritoryInfoForManagement(String name) {
        TerritoryInfo apiInfo = getApiTerritoryInfo(name);
        if (apiInfo == null || (apiInfo.hasDetails() && consecutiveFailures < ADVANCEMENT_FALLBACK_THRESHOLD)) {
            return apiInfo;
        }

        return advancementInfo.getOrDefault(name, apiInfo);
    }

    public TerritoryInfo getApiTerritoryInfoForPosition(Position position) {
        return territoryInfoMap.values().stream()
                .filter(info -> info.insideArea(position))
                .findFirst()
                .orElse(null);
    }

    @SubscribeEvent
    public void onAdvancementUpdate(AdvancementUpdateEvent event) {
        Map<String, TerritoryInfo> tempMap = new HashMap<>();

        for (ClientboundUpdateAdvancementsPacket.PositionedAdvancement added : event.getAdded()) {
            Advancement advancement = added.advancement().value();

            if (advancement.display().isEmpty()) continue;

            DisplayInfo displayInfo = advancement.display().get();
            String territoryName = StyledText.fromComponent(displayInfo.title())
                    .replaceAll("\\[", "")
                    .replaceAll("\\]", "")
                    .trim()
                    .getStringWithoutFormatting();

            // Do not parse same thing twice
            if (tempMap.containsKey(territoryName)) continue;

            // ignore empty display texts they are used to generate the "lines"
            if (territoryName.isEmpty()) continue;

            // headquarters frame is challenge
            boolean headquarters = displayInfo.type() == AdvancementType.CHALLENGE;

            // description is a raw string with \n, so we have to split
            StyledText description = StyledText.fromComponent(displayInfo.description());
            StyledText[] colored = description.split("\n");
            String[] raw = description.getStringWithoutFormatting().split("\n");

            TerritoryInfo container = new TerritoryInfo(territoryName, raw, colored, headquarters);
            tempMap.put(territoryName, container);
        }

        advancementInfo.putAll(tempMap);
        territoryNetwork.invalidate();
        WynntilsMod.postEvent(new TerritoriesUpdatedEvent.Advancements());
    }

    public Map<TerritoryItem, TerritoryConnectionType> getTerritoryConnections(List<TerritoryItem> territoryItems) {
        TerritoryItem hqTerritory = territoryItems.stream()
                .filter(TerritoryItem::isHeadquarters)
                .findFirst()
                .orElse(null);

        // If there is no headquarters, there is no connected territories
        if (hqTerritory == null) {
            return territoryItems.stream()
                    .collect(Collectors.toMap(item -> item, item -> TerritoryConnectionType.UNCONNECTED));
        }

        // Start a BFS from the headquarters
        Set<TerritoryItem> hqConnectedTerritories = new HashSet<>();
        Set<TerritoryItem> connectedTerritories = new HashSet<>();
        connectedTerritories.add(hqTerritory);

        Deque<TerritoryItem> queue = new LinkedList<>();
        queue.add(hqTerritory);

        while (!queue.isEmpty()) {
            TerritoryItem current = queue.poll();

            TerritoryInfo currentTerritoryInfo = getTerritoryInfoForManagement(current.getName());
            for (TerritoryItem territoryItem : territoryItems) {
                if (connectedTerritories.contains(territoryItem)) continue;

                TerritoryInfo territoryInfo = getTerritoryInfoForManagement(territoryItem.getName());

                // Note: Wynn is bugged, and sometimes forgets to add the bi-directional trading routes to both
                // territories
                if ((territoryInfo != null && territoryInfo.getTradingRoutes().contains(current.getName()))
                        || (currentTerritoryInfo != null
                                && currentTerritoryInfo.getTradingRoutes().contains(territoryItem.getName()))) {
                    connectedTerritories.add(territoryItem);
                    queue.add(territoryItem);

                    if (territoryItem.isHeadquarters() || current.isHeadquarters()) {
                        hqConnectedTerritories.add(territoryItem);
                    }
                }
            }
        }

        return territoryItems.stream().collect(Collectors.toMap(item -> item, item -> {
            if (item.isHeadquarters()) return TerritoryConnectionType.HEADQUARTERS;
            if (hqConnectedTerritories.contains(item)) return TerritoryConnectionType.HEADQUARTERS_CONNECTION;

            return connectedTerritories.contains(item)
                    ? TerritoryConnectionType.CONNECTED
                    : TerritoryConnectionType.UNCONNECTED;
        }));
    }

    private void updateTerritoryInfoMap() {
        boolean locationsOnly = territorySource.get() == TerritorySource.ADVANCEMENT;
        if (locationsOnly && !territoryInfoMap.isEmpty()) return;

        // Guildless players need fewer updates.
        if (!Models.Guild.isInGuild() && System.currentTimeMillis() - lastGuildUpdate < NO_GUILD_TERRITORY_UPDATE_MS) {
            return;
        }

        UrlId lookupUrl = UrlId.DATA_ATHENA_TERRITORY_LIST_FULL;
        if (locationsOnly) {
            lookupUrl = UrlId.DATA_ATHENA_TERRITORY_LIST_BASIC;
        }
        if (consecutiveFailures >= WYNNCRAFT_FALLBACK_THRESHOLD) {
            lookupUrl = UrlId.DATA_WYNNCRAFT_TERRITORY_LIST;
        }

        Map<String, String> arguments = lookupUrl == UrlId.DATA_ATHENA_TERRITORY_LIST_FULL
                ? Map.of("show", "resources,links,defences,treasury")
                : Map.of();
        Download dl = Managers.Net.download(lookupUrl, arguments);
        dl.handleJsonObject(
                json -> {
                    Map<String, TerritoryInfo> tempMap = new HashMap<>();
                    for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                        JsonObject territory = entry.getValue().getAsJsonObject();
                        territory.addProperty("name", entry.getKey());

                        TerritoryInfo info = TERRITORY_INFO_GSON.fromJson(territory, TerritoryInfo.class);
                        if (!locationsOnly && !info.hasDetails()) {
                            WynntilsMod.warn("Missing API details for territory " + entry.getKey());
                            continue;
                        }
                        tempMap.put(entry.getKey(), info);
                    }
                    if (tempMap.isEmpty()) {
                        WynntilsMod.warn("Territory download returned no usable entries.");
                        consecutiveFailures++;
                        return;
                    }

                    territoryInfoMap = Map.copyOf(tempMap);

                    lastGuildUpdate = System.currentTimeMillis();
                    consecutiveFailures = 0;

                    // The network and the estimator are only used from the main thread
                    Managers.TickScheduler.scheduleNextTick(() -> {
                        territoryNetwork.invalidate();
                        upgradeEstimator.onApiTerritoriesUpdated();

                        WynntilsMod.postEvent(new TerritoriesUpdatedEvent.Api());
                    });
                },
                onError -> {
                    WynntilsMod.warn("Failed to update territory data.");

                    consecutiveFailures++;
                    if (consecutiveFailures == WYNNCRAFT_FALLBACK_THRESHOLD) {
                        WynntilsMod.warn(
                                "Reached maximum errors for Athena territory lookup, switching to Wynncraft API.");
                    }
                });
    }

    public enum TerritorySource {
        API,
        ADVANCEMENT
    }
}
