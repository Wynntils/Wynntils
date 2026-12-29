/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.components;

import com.wynntils.services.athena.CompatibilityService;
import com.wynntils.services.athena.UpdateService;
import com.wynntils.services.athena.WynntilsAccountService;
import com.wynntils.services.chat.ChatTabService;
import com.wynntils.services.cosmetics.CosmeticsService;
import com.wynntils.services.custommodel.CustomModelService;
import com.wynntils.services.destination.DestinationService;
import com.wynntils.services.discord.DiscordService;
import com.wynntils.services.favorites.FavoritesService;
import com.wynntils.services.hades.HadesService;
import com.wynntils.services.hint.HintService;
import com.wynntils.services.itemfilter.ItemFilterService;
import com.wynntils.services.itemrecord.ItemRecordService;
import com.wynntils.services.itemweight.ItemWeightService;
import com.wynntils.services.leaderboard.LeaderboardService;
import com.wynntils.services.loadout.LoadoutService;
import com.wynntils.services.map.MapService;
import com.wynntils.services.mapdata.FogOfWarService;
import com.wynntils.services.mapdata.MapDataService;
import com.wynntils.services.mapdata.MapPathsService;
import com.wynntils.services.mapdata.WaypointsService;
import com.wynntils.services.ping.PingService;
import com.wynntils.services.resourcepack.ResourcePackService;
import com.wynntils.services.secrets.SecretsService;
import com.wynntils.services.splashes.SplashService;
import com.wynntils.services.statistics.StatisticsService;
import com.wynntils.services.stopwatch.StopwatchService;
import com.wynntils.services.usermarker.UserMarkerService;
import com.wynntils.services.wiki.WikiService;
import com.wynntils.services.wynnbuilder.WynnBuilderService;

public final class Services {
    public static final ChatTabService ChatTab = new ChatTabService();
    public static final CompatibilityService Compatibility = new CompatibilityService();
    public static final CosmeticsService Cosmetics = new CosmeticsService();
    public static final CustomModelService CustomModel = new CustomModelService();
    public static final DestinationService Destination = new DestinationService();
    public static final DiscordService Discord = new DiscordService();
    public static final FavoritesService Favorites = new FavoritesService();
    public static final FogOfWarService FogOfWar = new FogOfWarService();
    public static final HadesService Hades = new HadesService();
    public static final HintService Hint = new HintService();
    public static final ItemFilterService ItemFilter = new ItemFilterService();
    public static final ItemRecordService ItemRecord = new ItemRecordService();
    public static final ItemWeightService ItemWeight = new ItemWeightService();
    public static final LeaderboardService Leaderboard = new LeaderboardService();
    public static final LoadoutService loadout = new LoadoutService();
    public static final MapDataService MapData = new MapDataService();
    public static final MapPathsService MapPaths = new MapPathsService();
    public static final MapService Map = new MapService();
    public static final PingService Ping = new PingService();
    public static final ResourcePackService ResourcePack = new ResourcePackService();
    public static final SecretsService Secrets = new SecretsService();
    public static final SplashService Splash = new SplashService();
    public static final StatisticsService Statistics = new StatisticsService();
    public static final StopwatchService Stopwatch = new StopwatchService();
    public static final UpdateService Update = new UpdateService();
    public static final UserMarkerService UserMarker = new UserMarkerService();
    public static final WaypointsService Waypoints = new WaypointsService();
    public static final WikiService Wiki = new WikiService();
    public static final WynnBuilderService WynnBuilder = new WynnBuilderService();
    public static final WynntilsAccountService WynntilsAccount = new WynntilsAccountService();
}
