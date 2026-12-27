/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.text.StyledText;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.models.territories.type.GuildResourceValues;
import com.wynntils.utils.DateFormatter;
import com.wynntils.utils.JsonUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.type.PoiLocation;
import com.wynntils.utils.type.CappedValue;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Position;

public class TerritoryInfo {
    private static final DateFormatter DATE_FORMATTER = new DateFormatter(false);

    private static final Pattern NAME_PATTERN = Pattern.compile("(.+) \\[(.+)\\]\\s*");
    private static final Pattern GENERATOR_PATTERN =
            Pattern.compile("(.\\s)?\\+([0-9]*) (Emeralds|Ore|Wood|Fish|Crops) per Hour");
    private static final Pattern STORAGE_PATTERN = Pattern.compile("(.\\s)?([0-9]+)\\/([0-9]+) stored");
    private static final Pattern DEFENSE_PATTERN = Pattern.compile("Territory Defences: (.+)");
    private static final Pattern TREASURY_PATTERN = Pattern.compile("✦ Treasury: (.+)");

    private final String name;
    private final TerritoryLocation location;
    private final Instant acquired;
    private final boolean hasDetails;
    private GuildInfo guildInfo = GuildInfo.NONE;

    private final HashMap<GuildResource, CappedValue> storage = new HashMap<>();
    private final HashMap<GuildResource, Integer> generators = new HashMap<>();
    private final HashMap<GuildResource, Integer> baseGenerators = new HashMap<>();
    private final List<String> tradingRoutes = new ArrayList<>();

    private GuildResourceValues treasury;
    private GuildResourceValues defences;

    private final boolean headquarters;
    private final List<CustomColor> resourceColors = new ArrayList<>();

    /**
     * This constructor is for territory info parsed and generated from the Wynncraft advancement values.
     * Not all data a TerritoryInfo has is available from the advancement values.
     *
     * Example of lore parsed here:
     * <p>
     * Celestial Tigers [TGR]
     * <p>
     * +12150 Emeralds per Hour   ---> represents a generator
     * 222/10000 stored           ---> represents a storage
     * Ⓑ 6/500 stored
     * Ⓒ 3/500 stored
     * Ⓚ +28800 Fish per Hour
     * Ⓚ 447/500 stored
     * Ⓙ 3/500 stored
     * <p>
     * ✦ Treasury: High          ---> represents the treasury value (High)
     * Territory Defences: Low   ---> represents the territory defence (Low)
     * <p>
     * Trading Routes:
     * - Tree Island              ---> represents a trading route
     * - Pirate Town
     * - Volcano Upper
     *
     * @param raw the input achievement description without colors
     * @param colored the input achievement description with colors
     */
    public TerritoryInfo(String name, String[] raw, StyledText[] colored, boolean headquarters) {
        this.name = name;
        this.location = null;
        this.acquired = null;
        this.hasDetails = true;
        this.headquarters = headquarters;

        for (int i = 0; i < raw.length; i++) {
            String unformatted = raw[i];
            StyledText formatted = colored[i];

            // initial trading route parsing
            if (unformatted.startsWith("-")) {
                tradingRoutes.add(unformatted.substring(2));
                continue;
            }

            // name parsing
            Matcher nameMatcher = NAME_PATTERN.matcher(unformatted);
            if (nameMatcher.matches()) {
                guildInfo = new GuildInfo(nameMatcher.group(1), nameMatcher.group(2), Optional.empty());
                continue;
            }

            // treasury parsing
            Matcher treasureMatcher = TREASURY_PATTERN.matcher(unformatted);
            if (treasureMatcher.matches()) {
                treasury = GuildResourceValues.fromString(treasureMatcher.group(1));
                continue;
            }

            // defence parsing
            Matcher defenseMatcher = DEFENSE_PATTERN.matcher(unformatted);
            if (defenseMatcher.matches()) {
                defences = GuildResourceValues.fromString(defenseMatcher.group(1));
                continue;
            }

            // finding the resource type
            GuildResource resource = null;
            for (GuildResource type : GuildResource.values()) {
                if (!formatted.contains(type.getColor().toString())) continue;

                resource = type;
                break;
            }

            if (resource == null) continue;

            // generator
            if (unformatted.contains("per Hour")) {
                Matcher m = GENERATOR_PATTERN.matcher(unformatted);
                if (!m.matches()) continue;

                generators.put(resource, Integer.parseInt(m.group(2)));
                continue;
            }

            // storage
            Matcher m = STORAGE_PATTERN.matcher(unformatted);
            if (!m.matches()) continue;

            storage.put(resource, new CappedValue(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))));
        }

        generateResourceColors(generators);
    }

    /**
     * This constructor is for territory info parsed and generated from the Wynncraft API.
     * All data is available from the API.
     */
    private TerritoryInfo(
            String name,
            TerritoryLocation location,
            GuildInfo guildInfo,
            Instant acquired,
            boolean hasDetails,
            boolean headquarters,
            GuildResourceValues defences,
            GuildResourceValues treasury,
            List<String> tradingRoutes,
            Map<GuildResource, CappedValue> storage,
            Map<GuildResource, Integer> generators,
            Map<GuildResource, Integer> baseGenerators) {
        this.name = name;
        this.location = location;
        this.guildInfo = guildInfo;
        this.acquired = acquired;
        this.hasDetails = hasDetails;
        this.headquarters = headquarters;
        this.defences = defences;
        this.treasury = treasury;
        this.tradingRoutes.addAll(tradingRoutes);
        this.storage.putAll(storage);
        this.generators.putAll(generators);
        this.baseGenerators.putAll(baseGenerators);

        generateResourceColors(this.generators);
    }

    public TerritoryLocation getLocation() {
        return location;
    }

    public boolean hasDetails() {
        return hasDetails;
    }

    public GuildInfo getGuildInfo() {
        return guildInfo;
    }

    public String getName() {
        return name;
    }

    public String getFriendlyName() {
        return name.replace('’', '\'');
    }

    public int getStartX() {
        return location.startX();
    }

    public int getStartZ() {
        return location.startZ();
    }

    public int getEndX() {
        return location.endX();
    }

    public int getEndZ() {
        return location.endZ();
    }

    public String getGuild() {
        return guildInfo.name();
    }

    public String getGuildPrefix() {
        return guildInfo.prefix();
    }

    public Instant getAcquired() {
        return acquired;
    }

    public PoiLocation getCenterLocation() {
        int xMiddle = (this.getStartX() + this.getEndX()) / 2;
        int zMiddle = (this.getStartZ() + this.getEndZ()) / 2;
        return new PoiLocation(xMiddle, 0, zMiddle);
    }

    public boolean insideArea(Position position) {
        return position.x() >= this.getStartX()
                && position.x() <= this.getEndX()
                && position.z() >= this.getStartZ()
                && position.z() <= this.getEndZ();
    }

    public Map<GuildResource, Integer> getGenerators() {
        return generators;
    }

    public Map<GuildResource, CappedValue> getStorage() {
        return storage;
    }

    public List<String> getTradingRoutes() {
        return tradingRoutes;
    }

    public Integer getGeneration(GuildResource resource) {
        return generators.getOrDefault(resource, 0);
    }

    public int getBaseGeneration(GuildResource resource) {
        return baseGenerators.getOrDefault(resource, 0);
    }

    public CappedValue getStorage(GuildResource resource) {
        return storage.get(resource);
    }

    public GuildResourceValues getTreasury() {
        return treasury;
    }

    public GuildResourceValues getDefences() {
        return defences;
    }

    public List<CustomColor> getResourceColors() {
        return resourceColors;
    }

    public boolean isHeadquarters() {
        return headquarters;
    }

    private void generateResourceColors(Map<GuildResource, Integer> generators) {
        List<CustomColor> resourceColors = new ArrayList<>();

        for (Map.Entry<GuildResource, Integer> generator : generators.entrySet()) {
            switch (generator.getKey()) { // We do not care about emeralds since they are produced everywhere
                case ORE -> resourceColors.add(CustomColor.fromHSV(0, 0.3f, 1f, 1));
                case FISH -> resourceColors.add(CustomColor.fromHSV(0.5f, 0.6f, 0.9f, 1));
                case WOOD -> resourceColors.add(CustomColor.fromHSV(1 / 3f, 0.6f, 0.9f, 1));
                case CROP -> resourceColors.add(CustomColor.fromHSV(1 / 6f, 0.6f, 0.9f, 1));
            }
        }

        // Very rarely a territory can have no resources causing the guild map
        // to crash if using resource mode
        if (resourceColors.isEmpty()) {
            resourceColors.add(CommonColors.WHITE);
        }

        this.resourceColors.addAll(resourceColors);
    }

    private long getTimeHeldInMillis() {
        if (acquired != null) {
            return System.currentTimeMillis() - acquired.toEpochMilli();
        } else {
            return 0;
        }
    }

    public boolean isOnCooldown() {
        return getTimeHeldInMillis() < 10 * 60 * 1000;
    }

    public String getReadableRelativeTimeAcquired() {
        long difference = getTimeHeldInMillis();
        return DATE_FORMATTER.format(difference);
    }

    public ChatFormatting getTimeAcquiredColor() {
        // 0 - 1 hours > Green
        // 1 hour - 1 day > Yellow
        // 1 day - > Red

        long difference = getTimeHeldInMillis();
        if (difference < 60 * 60 * 1000) {
            return ChatFormatting.GREEN;
        } else if (difference < 24 * 60 * 60 * 1000) {
            return ChatFormatting.YELLOW;
        } else {
            return ChatFormatting.RED;
        }
    }

    public static class TerritoryDeserializer implements JsonDeserializer<TerritoryInfo> {
        @Override
        public TerritoryInfo deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject territory = json.getAsJsonObject();

            int startX = Integer.MAX_VALUE - 1;
            int startZ = Integer.MAX_VALUE - 1;
            int endX = Integer.MAX_VALUE;
            int endZ = Integer.MAX_VALUE;
            if (territory.has("location")) {
                JsonObject location = territory.getAsJsonObject("location");

                JsonArray start = location.getAsJsonArray("start");
                startX = start.get(0).getAsInt();
                startZ = start.get(1).getAsInt();

                JsonArray end = location.getAsJsonArray("end");
                endX = end.get(0).getAsInt();
                endZ = end.get(1).getAsInt();

                // Sometimes the start and end coordinates are swapped, so we need to check for that
                if (startX > endX) {
                    int temp = startX;
                    startX = endX;
                    endX = temp;
                }

                if (startZ > endZ) {
                    int temp = startZ;
                    startZ = endZ;
                    endZ = temp;
                }
            }

            TerritoryLocation territoryLocation = new TerritoryLocation(startX, startZ, endX, endZ);

            String territoryName = territory.get("name").getAsString();

            GuildInfo guild;
            JsonElement guildJson = territory.get("guild");
            if (guildJson == null
                    || guildJson.isJsonNull()
                    || !guildJson.isJsonObject()
                    || guildJson.getAsJsonObject().get("name").isJsonNull()
                    || guildJson.getAsJsonObject().get("prefix").isJsonNull()) {
                guild = GuildInfo.NONE;
            } else {
                JsonObject guildObject = guildJson.getAsJsonObject();
                String guildName = guildObject.get("name").getAsString();
                String guildPrefix = guildObject.get("prefix").getAsString();
                Optional<CustomColor> guildColor =
                        guildObject.has("color") && !guildObject.get("color").isJsonNull()
                                ? Optional.of(CustomColor.fromHexString(
                                        guildObject.get("color").getAsString()))
                                : Optional.empty();

                guild = new GuildInfo(guildName, guildPrefix, guildColor);
            }

            Instant acquired;
            JsonElement acquiredJson = territory.get("acquired");
            if (acquiredJson == null || acquiredJson.isJsonNull()) {
                acquired = null;
            } else {
                acquired = Instant.parse(acquiredJson.getAsString());
            }

            // Parse the optional info depending on which endpoint we're calling
            boolean hq = JsonUtils.getNullableJsonBoolean(territory, "hq");
            String defencesStr = JsonUtils.getNullableJsonString(territory, "defences");
            String treasuryStr = JsonUtils.getNullableJsonString(territory, "treasury");
            JsonArray routesArray = JsonUtils.getNullableJsonArray(territory, "links");
            JsonArray resourcesArray = JsonUtils.getNullableJsonArray(territory, "resources");

            boolean hasDetails = territory.has("defences")
                    || territory.has("treasury")
                    || territory.has("links")
                    || territory.has("resources");
            GuildResourceValues defences =
                    defencesStr == null ? GuildResourceValues.NONE : GuildResourceValues.valueOf(defencesStr);
            GuildResourceValues treasury =
                    treasuryStr == null ? GuildResourceValues.NONE : GuildResourceValues.valueOf(treasuryStr);

            List<String> routes = new ArrayList<>();
            for (JsonElement routeElement : routesArray) {
                routes.add(routeElement.getAsString());
            }

            Map<GuildResource, CappedValue> storage = new HashMap<>();
            Map<GuildResource, Integer> generators = new HashMap<>();
            Map<GuildResource, Integer> baseGenerators = new HashMap<>();

            for (JsonElement resourceElement : resourcesArray) {
                JsonObject resourceObject = resourceElement.getAsJsonObject();

                GuildResource resourceType;
                try {
                    resourceType =
                            GuildResource.valueOf(resourceObject.get("type").getAsString());
                } catch (IllegalArgumentException e) {
                    WynntilsMod.warn("Unknown resource type "
                            + resourceObject.get("type").getAsString() + " for territory " + territoryName);
                    continue;
                }

                int generation = JsonUtils.getNullableJsonInt(resourceObject, "generation");
                int stored = JsonUtils.getNullableJsonInt(resourceObject, "stored");
                int limit = JsonUtils.getNullableJsonInt(resourceObject, "limit");

                if (generation > 0) {
                    generators.put(resourceType, generation);
                    baseGenerators.put(resourceType, JsonUtils.getNullableJsonInt(resourceObject, "baseGeneration"));
                }
                storage.put(resourceType, new CappedValue(stored, limit));
            }

            return new TerritoryInfo(
                    territoryName,
                    territoryLocation,
                    guild,
                    acquired,
                    hasDetails,
                    hq,
                    defences,
                    treasury,
                    routes,
                    storage,
                    generators,
                    baseGenerators);
        }
    }

    public record GuildInfo(String name, String prefix, Optional<CustomColor> color) {
        public static final GuildInfo NONE = new GuildInfo("No owner", "None", Optional.empty());
    }

    public record TerritoryLocation(int startX, int startZ, int endX, int endZ) {}
}
