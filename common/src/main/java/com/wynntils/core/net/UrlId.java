/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.net;

import java.util.Optional;

/*
URL ids are build up like <TYPE>_<PROVIDER>_<NAME>, where <TYPE> is one of:

1) API -- this is a REST API call entry point, which will need to be done dynamically
2) DATA -- this will download a json file which can be cached locally
3) LINK -- this is a link that will be opened in the user's browser

<PROVIDER> is a moniker for the provider, and <NAME> is a descriptive but short name
of the kind of service, data or link this URL is dealing with.
 */
public enum UrlId {
    API_ATHENA_AUTH_PUBLIC_KEY("apiAthenaAuthPublicKey"),
    API_ATHENA_AUTH_RESPONSE("apiAthenaAuthResponse"),
    API_ATHENA_TELEMETRY_CRASH("apiAthenaTelemetryCrash"),
    API_ATHENA_UPDATE_CHANGELOG_V2("apiAthenaUpdateChangelogV2"),
    API_ATHENA_UPDATE_CHECK("apiAthenaUpdateCheck"),
    API_ATHENA_USER_INFO("apiAthenaUserInfo"),
    API_WIKI_DISCOVERY_QUERY("apiWikiDiscoveryQuery"),
    DATA_ATHENA_GUILD_LIST("dataAthenaGuildList"),
    DATA_ATHENA_ITEM_WEIGHTS("dataAthenaItemWeights"),
    DATA_ATHENA_LEADERBOARD("dataAthenaLeaderboard"),
    DATA_ATHENA_SERVER_LIST("dataAthenaServerList"),
    DATA_ATHENA_TERRITORY_LIST_BASIC("dataAthenaTerritoryListV2"),
    DATA_ATHENA_TERRITORY_LIST_FULL("dataAthenaTerritoryListFull"),
    DATA_STATIC_ABILITIES_V2("dataStaticAbilitiesV2"),
    DATA_STATIC_ASPECTS("dataStaticAspects"),
    DATA_STATIC_CAVE_INFO("dataStaticCaveInfo"),
    DATA_STATIC_CHARMS("dataStaticCharms"),
    DATA_STATIC_COMBAT_LOCATIONS("dataStaticCombatLocations"),
    DATA_STATIC_COMBAT_MAPFEATURES("dataStaticCombatMapFeatures"),
    DATA_STATIC_DESTINATIONS("dataStaticDestinations"),
    DATA_STATIC_GATHERING_NODE_MAPFEATURES("dataStaticGatheringNodeMapFeatures"),
    DATA_STATIC_GATHERING_NODES("dataStaticGatheringNodes"),
    DATA_STATIC_GEAR("dataStaticGear"),
    DATA_STATIC_HINTS("dataStaticHints"),
    DATA_STATIC_IDENTIFICATION_KEYS("dataStaticIdentificationKeys"),
    DATA_STATIC_INGREDIENTS("dataStaticIngredients"),
    DATA_STATIC_ITEM_DISPLAY_MODEL_DATA("dataStaticItemDisplayModelData"),
    DATA_STATIC_ITEM_OBTAIN_V2("dataStaticItemObtainV2"),
    DATA_STATIC_LOOTRUN_TASKS_NAMED_V2("dataStaticLootrunTasksNamedV2"),
    DATA_STATIC_MAPS("dataStaticMaps"),
    DATA_STATIC_MATERIALS("dataStaticMaterials"),
    DATA_STATIC_MATERIAL_CONVERSION("dataStaticMaterialConversion"),
    DATA_STATIC_MODEL_DATA("dataStaticModelData"),
    DATA_STATIC_MOUNT_COLORS("dataStaticMountColors"),
    DATA_STATIC_QUESTS("dataStaticQuests"),
    DATA_STATIC_RECIPES("dataStaticRecipes"),
    DATA_STATIC_PLACE_MAPFEATURES("dataStaticPlaceMapFeatures"),
    DATA_STATIC_PLACES("dataStaticPlaces"),
    DATA_STATIC_SEASKIPPER_DESTINATIONS("dataStaticSeaskipperDestinations"),
    DATA_STATIC_SEASKIPPER_DESTINATION_AREAS("dataStaticSeaskipperDestinationAreas"),
    DATA_STATIC_SERVICES("dataStaticServices"),
    DATA_STATIC_SERVICE_MAPFEATURES("dataStaticServiceMapFeatures"),
    DATA_STATIC_SERVICES_CROWDSOURCED("dataStaticServicesCrowdsourced"),
    DATA_STATIC_SETS("dataStaticSets"),
    DATA_STATIC_SHINY_STATS("dataStaticShinyStats"),
    DATA_STATIC_SPLASHES("dataStaticSplashes"),
    DATA_STATIC_TEXTURE_AND_FINGERPRINT_HASHES("dataStaticTextureAndFingerprintHashesV2"),
    DATA_STATIC_TOMES("dataStaticTomes"),
    DATA_STATIC_TOOLS("dataStaticTools"),
    DATA_STATIC_URLS("dataStaticUrls"),
    DATA_STATIC_WYNNBUILDER("dataStaticWynnbuilder"),
    DATA_STATIC_WYNNBUILDER_CUSTOM_ITEM_FIELDS("dataStaticWynnbuilderCustomItemFields"),
    DATA_WYNNCRAFT_GUILD("dataWynncraftGuild"),
    DATA_WYNNCRAFT_LEADERBOARD("dataWynncraftLeaderboard"),
    DATA_WYNNCRAFT_PLAYER("dataWynncraftPlayer"),
    DATA_WYNNCRAFT_PLAYER_FULL_RESULTS("dataWynncraftPlayerFullResults"),
    DATA_WYNNCRAFT_TERRITORY_LIST("dataWynncraftTerritoryListV3"),
    LINK_WIKI_LOOKUP("linkWikiLookup"),
    LINK_WYNNBUILDER("linkWynnbuilder"),
    LINK_WYNNCRAFT_ITEM_LOOKUP("linkWynncraftItemLookup"),
    LINK_WYNNCRAFT_PLAYER_STATS("linkWynncraftPlayerStats"),
    LINK_WYNNTILS_DISCORD_INVITE("linkWynntilsDiscordInvite"),
    LINK_WYNNTILS_PATREON("linkWynntilsPatreon"),
    LINK_WYNNTILS_REGISTER_ACCOUNT("linkWynntilsRegisterAccount"),
    LINK_WYNNTILS_STATUS("linkWynntilsStatus");

    private final String id;

    UrlId(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static Optional<UrlId> from(String str) {
        for (UrlId urlId : values()) {
            if (urlId.getId().equals(str)) {
                return Optional.of(urlId);
            }
        }

        // We have not found an enum for this key.
        // Don't consider this fatal, the user may have an outdated, or rather, a "too new" version of urls.json for
        // this version of the mod

        return Optional.empty();
    }
}
