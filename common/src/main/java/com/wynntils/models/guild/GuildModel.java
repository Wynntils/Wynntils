/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.guild;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.net.ApiResponse;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.net.UrlId;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.container.scriptedquery.QueryBuilder;
import com.wynntils.handlers.container.scriptedquery.QueryStep;
import com.wynntils.handlers.container.type.ContainerContent;
import com.wynntils.handlers.playerlist.event.PlayerListColumnUpdatedEvent;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.models.character.CharacterModel;
import com.wynntils.models.containers.containers.GuildDiplomacyContainer;
import com.wynntils.models.containers.containers.GuildManagementContainer;
import com.wynntils.models.guild.event.GuildEvent;
import com.wynntils.models.guild.label.GuildSeasonLeaderboardLabelParser;
import com.wynntils.models.guild.profile.GuildProfile;
import com.wynntils.models.guild.type.DiplomacyInfo;
import com.wynntils.models.guild.type.GuildInfo;
import com.wynntils.models.guild.type.GuildMemberInfo;
import com.wynntils.models.guild.type.GuildRank;
import com.wynntils.models.players.event.HadesRelationsUpdateEvent;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.screens.guildlog.GuildLogHolder;
import com.wynntils.services.hades.event.HadesEvent;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.StyledTextUtils;
import com.wynntils.utils.type.CappedValue;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;

public final class GuildModel extends Model {
    private static final Gson GUILD_PROFILE_GSON = new GsonBuilder()
            .registerTypeHierarchyAdapter(GuildProfile.class, new GuildProfile.GuildProfileDeserializer())
            .registerTypeHierarchyAdapter(GuildInfo.class, new GuildInfo.GuildDeserializer())
            .create();

    private static final String PLAYER_LIST_COLUMN = "Guild";
    private static final Pattern GUILD_PLAYER_LIST_REGEX =
            Pattern.compile("(?:\\[[A-Z]+\\d{1,3}\\] +)?(?<username>\\w{1,16})");

    // Test in GuildModel_GUILD_NAME_MATCHER
    private static final Pattern GUILD_NAME_MATCHER =
            Pattern.compile("^§[3a](§l)?(?<name>[a-zA-Z\\s]+?)(§b)? \\[[a-zA-Z]{3,4}\\]$");

    // Test in GuildModel_GUILD_RANK_MATCHER
    private static final Pattern GUILD_RANK_MATCHER =
            Pattern.compile("^§7Rank: §f(Recruit|Recruiter|Captain|Strategist|Chief|Owner)$");

    // Test in GuildModel_MSG_LEFT_GUILD
    private static final Pattern MSG_LEFT_GUILD = Pattern.compile("^§3You have left §b[a-zA-Z\\s]+§3!$");

    // Test in GuildModel_MSG_JOINED_GUILD
    private static final Pattern MSG_JOINED_GUILD = Pattern.compile("^§3You have joined §b([a-zA-Z\\s]+)§3!$");

    // Test in GuildModel_MEMBER_LEFT
    private static final Pattern MEMBER_LEFT = Pattern.compile("§b(\uE006\uE002|\uE001) (.+) has left the guild");

    // Test in GuildModel_MEMBER_JOIN
    private static final Pattern MEMBER_JOIN =
            Pattern.compile("§b(\uE006\uE002|\uE001) (.+) has joined the guild, say hello!");

    private static final Pattern MEMBER_KICKED =
            Pattern.compile("§b(\uE006\uE002|\uE001) .+ has kicked (.+) from the guild");

    // Test in GuildModel_MSG_RANK_CHANGED
    private static final Pattern MSG_RANK_CHANGED = Pattern.compile(
            "§b(\uE006\uE002|\uE001) [\\w]{1,16} has set ([\\w]{1,16}) guild rank from §3(?: )?(?:Recruit|Recruiter|Captain|Strategist|Chief|Owner)§b to §3(?: )?(Recruit|Recruiter|Captain|Strategist|Chief|Owner)$");

    // Test in GuildModel_MSG_OBJECTIVE_COMPLETED
    private static final Pattern MSG_OBJECTIVE_COMPLETED =
            Pattern.compile("^§3\\[INFO\\]§b (?<player>[\\w]{1,16}) has finished their weekly objective\\.$");

    // Test in GuildModel_MSG_NEW_OBJECTIVES
    private static final Pattern MSG_NEW_OBJECTIVES =
            Pattern.compile("^§3\\[INFO\\]§b New Weekly Guild Objectives are being assigned\\.$");

    // Test in GuildModel_MSG_TRIBUTE_SCHEDULED
    private static final Pattern MSG_TRIBUTE_SCHEDULED = Pattern.compile(
            "^§3\\[INFO\\]§b (?<sender>[\\w\\s]+) scheduled (?<resource>[ⒿⓀⒸⒷ]?) ?(?<amount>\\d+) (Ore|Wood|Fish|Crops?|Emeralds?) per hour to (?<recipient>[a-zA-Z\\s]+)$");

    // Test in GuildModel_MSG_TRIBUTE_STOPPED
    private static final Pattern MSG_TRIBUTE_STOPPED = Pattern.compile(
            "^§3\\[INFO\\]§b (?<sender>[\\w\\s]+) stopped scheduling (?<resource>Emeralds|Fish|Ore|Wood|Crops) to (?<recipient>[a-zA-Z\\s]+)$");

    // Test in GuildModel_MSG_ALLIANCE_FORMED
    private static final Pattern MSG_ALLIANCE_FORMED =
            Pattern.compile("^§3\\[INFO\\]§b (?<actor>[\\w\\s]+) formed an alliance with (?<guild>[a-zA-Z\\s]+)$");

    // Test in GuildModel_MSG_ALLIANCE_REVOKED
    private static final Pattern MSG_ALLIANCE_REVOKED =
            Pattern.compile("^§3\\[INFO\\]§b (?<actor>[\\w\\s]+) revoked the alliance with (?<guild>[a-zA-Z\\s]+)$");

    // Test in GuildModel_LEVEL_MATCHER
    private static final Pattern LEVEL_MATCHER = Pattern.compile("^§b§l[a-zA-Z\\s]+§3§l \\[Lv\\. (?<level>\\d+)\\]$");

    // Test in GuildModel_LEVEL_PROGRESS_MATCHER
    private static final Pattern LEVEL_PROGRESS_MATCHER =
            Pattern.compile("^§f(?<current>[\\d\\,]+)§7/(?<required>[\\d\\,]+) XP$");

    // Test in GuildModel_OBJECTIVES_COMPLETED_PATTERN
    private static final Pattern OBJECTIVES_COMPLETED_PATTERN =
            Pattern.compile("^§6Current Guild Goal: §f(?<completed>\\d+)§7/(?<goal>\\d+)$");

    // Test in GuildModel_OBJECTIVE_STREAK_PATTERN
    private static final Pattern OBJECTIVE_STREAK_PATTERN = Pattern.compile("^§a- §7Streak: §f(?<streak>\\d+)$");

    // Test in GuildModel_TRIBUTE_PATTERN
    private static final Pattern TRIBUTE_PATTERN = Pattern.compile(
            "^§[abef6](?<symbol>[ⒷⒸⓀⒿ]?) ?(?<amount>[+-]\\d+) (Ore|Wood|Fish|Crops?|Emeralds?) per Hour$");

    // Test in GuildModel_ALLIED_GUILD_PATTERN
    private static final Pattern ALLIED_GUILD_PATTERN =
            Pattern.compile("§a- §7(?<name>[a-zA-Z\\s]+) \\[[a-zA-Z]{3,4}\\]");

    private static final int MEMBERS_SLOT = 0;
    private static final int OBJECTIVES_SLOT = 13;
    private static final int DIPLOMACY_MENU_SLOT = 26;
    private static final List<Integer> DIPLOMACY_SLOTS = List.of(2, 3, 4, 5, 6, 7, 8);

    private static final List<Integer> OBJECTIVE_GOALS = List.of(5, 15, 30);

    @Persisted
    public final Config<Boolean> requestGuildMembers = new Config<>(true);

    @Persisted
    public final Config<Boolean> queryGuildInfoMenu = new Config<>(true);

    @Persisted
    public final Config<Boolean> queryGuildDiplomacyMenu = new Config<>(true);

    private Map<String, GuildProfile> guildProfileMap = new HashMap<>();
    private final Map<String, DiplomacyInfo> guildDiplomacyMap = new HashMap<>();

    private String guildName = "";
    private GuildRank guildRank;
    private int guildLevel = -1;
    // [username, online]
    private Map<String, Boolean> guildMembers = new TreeMap<>();
    private CappedValue guildLevelProgress = CappedValue.EMPTY;
    private CappedValue objectivesCompletedProgress = CappedValue.EMPTY;
    private int objectiveStreak = 0;

    private static final int REQUEST_RATELIMIT = 300000;
    private long lastGuildRequest = 0;

    public GuildModel() {
        super(List.of());

        Handlers.Label.registerParser(new GuildSeasonLeaderboardLabelParser());

        Handlers.WrappedScreen.registerWrappedScreen(new GuildLogHolder());
        Handlers.PlayerList.registerColumn(PLAYER_LIST_COLUMN);
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        registry.registerDownload(UrlId.DATA_ATHENA_GUILD_LIST).handleJsonArray(this::handleGuildList);
    }

    @SubscribeEvent
    public void onChatMessage(ChatMessageEvent.Match e) {
        StyledText message = e.getMessage();

        if (message.matches(MSG_LEFT_GUILD)) {
            leaveGuild();
            WynntilsMod.info("User left guild");
            return;
        }

        Matcher joinedGuildMatcher = message.getMatcher(MSG_JOINED_GUILD);
        if (joinedGuildMatcher.matches()) {
            guildName = joinedGuildMatcher.group(1);
            guildRank = GuildRank.RECRUIT;
            WynntilsMod.info("User joined guild " + guildName + " as a " + guildRank);
            WynntilsMod.postEvent(new GuildEvent.Joined(guildName));
            requestGuildMembers();
            return;
        }

        StyledText unwrapped = StyledTextUtils.unwrap(message).stripAlignment();

        Matcher memberLeftMatcher = unwrapped.getMatcher(MEMBER_LEFT);
        if (memberLeftMatcher.matches()) {
            String playerName = memberLeftMatcher.group(2);
            WynntilsMod.info("Player " + playerName + " left guild");
            guildMembers.remove(playerName);
            WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                    Set.of(playerName), HadesRelationsUpdateEvent.ChangeType.REMOVE));
            return;
        }

        Matcher memberJoinedMatcher = unwrapped.getMatcher(MEMBER_JOIN);
        if (memberJoinedMatcher.matches()) {
            String playerName = memberJoinedMatcher.group(2);
            WynntilsMod.info("Player " + playerName + " joined guild");
            guildMembers.put(playerName, true);
            WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                    Set.of(playerName), HadesRelationsUpdateEvent.ChangeType.ADD));
            return;
        }

        Matcher memberKickedMatcher = unwrapped.getMatcher(MEMBER_KICKED);
        if (memberKickedMatcher.matches()) {
            String playerName = memberKickedMatcher.group(2);

            if (playerName.equals(McUtils.playerName())) {
                leaveGuild();
                WynntilsMod.info("User kicked from guild");
                return;
            }

            WynntilsMod.info("Player " + playerName + " kicked from guild");
            guildMembers.remove(playerName);
            WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                    Set.of(playerName), HadesRelationsUpdateEvent.ChangeType.REMOVE));
            return;
        }

        Matcher rankChangedMatcher = message.getMatcher(MSG_RANK_CHANGED);
        if (rankChangedMatcher.matches()) {
            if (!rankChangedMatcher.group(2).equals(McUtils.playerName())) return;
            guildRank = GuildRank.valueOf(rankChangedMatcher.group(4).toUpperCase(Locale.ROOT));
            WynntilsMod.info("User's guild rank changed to " + guildRank);
            return;
        }

        // FIXME: All below patterns likely need updating
        // Handle completed objective
        Matcher objectiveCompletedMatcher = message.getMatcher(MSG_OBJECTIVE_COMPLETED);
        if (objectiveCompletedMatcher.matches()) {
            int currentGoal = objectivesCompletedProgress.max();
            int completed = objectivesCompletedProgress.current() + 1;
            // Get next goal
            for (int goal : OBJECTIVE_GOALS) {
                if (completed >= currentGoal) {
                    currentGoal = goal;
                } else {
                    break;
                }
            }
            objectivesCompletedProgress = new CappedValue(completed, currentGoal);

            // Update streak
            if (objectiveCompletedMatcher.group("player").equals(McUtils.playerName())) {
                objectiveStreak++;
            }
            return;
        }

        if (message.matches(MSG_NEW_OBJECTIVES)) {
            objectivesCompletedProgress = new CappedValue(0, OBJECTIVE_GOALS.getFirst());
            return;
        }

        Matcher tributeScheduledMatcher = message.getMatcher(MSG_TRIBUTE_SCHEDULED);
        if (tributeScheduledMatcher.matches()) {
            String recipient = tributeScheduledMatcher.group("recipient");
            GuildResource resource = GuildResource.fromSymbol(tributeScheduledMatcher.group("resource"));
            int amount = Integer.parseInt(tributeScheduledMatcher.group("amount"));
            if (recipient.equals(guildName)) {
                guildDiplomacyMap.get(tributeScheduledMatcher.group("sender")).storeReceivedTribute(resource, amount);
            } else {
                guildDiplomacyMap.get(recipient).storeSentTribute(resource, amount);
            }
            return;
        }

        Matcher tributeStoppedMatcher = message.getMatcher(MSG_TRIBUTE_STOPPED);
        if (tributeStoppedMatcher.matches()) {
            String recipient = tributeStoppedMatcher.group("recipient");
            GuildResource resource = GuildResource.fromName(tributeStoppedMatcher.group("resource"));
            if (recipient.equals(guildName)) {
                guildDiplomacyMap.get(tributeStoppedMatcher.group("sender")).removeReceivedTribute(resource);
            } else {
                guildDiplomacyMap.get(recipient).removeSentTribute(resource);
            }
            return;
        }

        Matcher allianceFormedMatcher = message.getMatcher(MSG_ALLIANCE_FORMED);
        if (allianceFormedMatcher.matches()) {
            String guild = allianceFormedMatcher.group("guild");
            if (guild.equals(guildName)) {
                guild = allianceFormedMatcher.group("actor");
            }
            guildDiplomacyMap.put(guild, new DiplomacyInfo(guild));
            return;
        }

        Matcher allianceRevokedMatcher = message.getMatcher(MSG_ALLIANCE_REVOKED);
        if (allianceRevokedMatcher.matches()) {
            String guild = allianceRevokedMatcher.group("guild");
            if (guild.equals(guildName)) {
                guild = allianceRevokedMatcher.group("actor");
            }
            guildDiplomacyMap.remove(guild);
            return;
        }
    }

    @SubscribeEvent
    public void onContainerSetContent(ContainerSetContentEvent.Pre event) {
        if (!(Models.Container.getCurrentContainer() instanceof GuildDiplomacyContainer)) return;

        parseDiplomacyContent(event.getItems());
    }

    @SubscribeEvent
    public void onAuth(HadesEvent.Authenticated event) {
        if (!Models.WorldState.onWorld()) return;

        requestGuildMembers();
    }

    @SubscribeEvent
    public void onPlayerListColumnUpdated(PlayerListColumnUpdatedEvent event) {
        if (!PLAYER_LIST_COLUMN.equals(event.getColumn())) return;

        if (!event.isExhaustive()) {
            requestGuildMembers();
            return;
        }

        Map<String, Boolean> newMembers = new TreeMap<>();
        Matcher matcher = GUILD_PLAYER_LIST_REGEX.matcher("");
        for (Component row : event.getRows()) {
            matcher.reset(ChatFormatting.stripFormatting(row.getString()).strip());
            if (!matcher.matches()) return;

            newMembers.put(matcher.group("username"), true);
        }

        guildMembers = newMembers;
        WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                Set.copyOf(guildMembers.keySet()), HadesRelationsUpdateEvent.ChangeType.RELOAD));
    }

    public void parseGuildInfoFromGuildMenu(ItemStack guildInfoItem) {
        List<StyledText> lore = LoreUtils.getLore(guildInfoItem);

        for (StyledText line : lore) {
            Matcher guildNameMatcher = line.getMatcher(GUILD_NAME_MATCHER);
            if (guildNameMatcher.matches()) {
                guildName = guildNameMatcher.group("name");
                continue;
            }

            Matcher rankMatcher = line.getMatcher(GUILD_RANK_MATCHER);
            if (rankMatcher.matches()) {
                guildRank = GuildRank.valueOf(rankMatcher.group(1).toUpperCase(Locale.ROOT));
                break;
            }
        }

        WynntilsMod.info("Successfully parsed guild name and rank, " + guildRank + " of " + guildName);

        requestGuildMembers();
    }

    public void addGuildContainerQuerySteps(QueryBuilder builder) {
        builder.conditionalThen(
                        // Upon execution the guild name has already been parsed
                        container -> !guildName.isEmpty(),
                        QueryStep.clickOnSlot(CharacterModel.GUILD_MENU_SLOT)
                                .expectContainer(GuildManagementContainer.class)
                                .processIncomingContainer(this::parseGuildContainer))
                .conditionalThen(
                        container -> !guildName.isEmpty() && queryGuildDiplomacyMenu.get(),
                        // We always check diplomacy in case its changed while we weren't looking (ex. in /class or
                        // switching accounts)
                        QueryStep.clickOnSlot(DIPLOMACY_MENU_SLOT)
                                .expectContainer(GuildDiplomacyContainer.class)
                                .processIncomingContainer(content -> this.parseDiplomacyContent(content.items())));
    }

    private void parseGuildContainer(ContainerContent container) {
        ItemStack membersItem = container.items().get(MEMBERS_SLOT);
        ItemStack objectivesItem = container.items().get(OBJECTIVES_SLOT);
        ItemStack diplomacyItem = container.items().get(DIPLOMACY_MENU_SLOT);

        Matcher levelMatcher = StyledText.fromComponent(membersItem.getHoverName())
                .getNormalized()
                .getMatcher(LEVEL_MATCHER);
        if (!levelMatcher.matches()) {
            WynntilsMod.warn("Could not parse guild level from item: " + LoreUtils.getLore(membersItem));
            return;
        }
        guildLevel = Integer.parseInt(levelMatcher.group("level"));

        Matcher levelProgressMatcher = LoreUtils.matchLoreLine(membersItem, 0, LEVEL_PROGRESS_MATCHER);
        if (!levelMatcher.matches()) {
            WynntilsMod.warn("Could not parse guild level progress from item: " + LoreUtils.getLore(membersItem));
            return;
        }
        long current = Long.parseLong(levelProgressMatcher.group("current").replace(",", ""));
        long required = Long.parseLong(levelProgressMatcher.group("required").replace(",", ""));
        guildLevelProgress = new CappedValue((int) (((double) current / required) * 100d), 100);

        for (StyledText line : LoreUtils.getLore(objectivesItem)) {
            Matcher objectivesCompletedMatcher = line.getMatcher(OBJECTIVES_COMPLETED_PATTERN);
            if (objectivesCompletedMatcher.matches()) {
                objectivesCompletedProgress = new CappedValue(
                        Integer.parseInt(objectivesCompletedMatcher.group("completed")),
                        Integer.parseInt(objectivesCompletedMatcher.group("goal")));
                continue;
            }

            Matcher objectiveStreakMatcher = line.getMatcher(OBJECTIVE_STREAK_PATTERN);
            if (objectiveStreakMatcher.matches()) {
                objectiveStreak = Integer.parseInt(objectiveStreakMatcher.group("streak"));
                break;
            }
        }

        for (StyledText line : LoreUtils.getLore(diplomacyItem)) {
            Matcher alliedGuildMatcher = line.getMatcher(ALLIED_GUILD_PATTERN);
            if (alliedGuildMatcher.matches()) {
                String alliedGuildName = alliedGuildMatcher.group("name");
                guildDiplomacyMap.put(alliedGuildName, new DiplomacyInfo(alliedGuildName));
            }
        }

        WynntilsMod.info("Successfully parsed guild info for guild " + guildName);
    }

    private void parseDiplomacyContent(List<ItemStack> items) {
        guildDiplomacyMap.clear();

        for (int slot : DIPLOMACY_SLOTS) {
            ItemStack diplomacyItem = items.get(slot);
            if (diplomacyItem.isEmpty()) {
                continue;
            }

            Matcher alliedGuildNameMatcher = StyledText.fromComponent(diplomacyItem.getHoverName())
                    .getNormalized()
                    .getMatcher(GUILD_NAME_MATCHER);
            if (!alliedGuildNameMatcher.matches()) {
                WynntilsMod.warn("Could not parse allied guild from item: " + LoreUtils.getLore(diplomacyItem));
                continue;
            }

            String alliedGuildName = alliedGuildNameMatcher.group("name");
            DiplomacyInfo diplomacyInfo = guildDiplomacyMap.computeIfAbsent(alliedGuildName, DiplomacyInfo::new);

            for (StyledText line : LoreUtils.getLore(diplomacyItem)) {
                Matcher tributeMatcher = line.getMatcher(TRIBUTE_PATTERN);
                if (tributeMatcher.matches()) {
                    GuildResource resource = GuildResource.fromSymbol(tributeMatcher.group("symbol"));
                    int amount = Integer.parseInt(tributeMatcher.group("amount"));
                    if (amount > 0) {
                        diplomacyInfo.storeReceivedTribute(resource, amount);
                    } else {
                        diplomacyInfo.storeSentTribute(resource, Math.abs(amount));
                    }
                }
            }
        }

        WynntilsMod.info("Successfully parsed tributes for guild " + guildName);
    }

    public Set<String> getGuildMembers() {
        return Collections.unmodifiableSet(guildMembers.keySet());
    }

    /**
     * Returns all online members in the local player's guild except themselves.
     *
     * @return all online members in the local player's guild except themselves
     */
    public Set<String> getOnlineGuildMembers() {
        return guildMembers.entrySet().stream()
                .filter(entry -> entry.getValue() && !Models.Player.isLocalPlayer(entry.getKey()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    public boolean isGuildMember(String username) {
        return guildMembers.containsKey(username);
    }

    public void requestGuildMembers() {
        if (requestGuildMembers.get() && guildName != null && !guildName.isEmpty()) {
            if (System.currentTimeMillis() - lastGuildRequest > REQUEST_RATELIMIT || guildMembers.isEmpty()) {
                String requestedGuildName = guildName;
                CompletableFuture<GuildInfo> completableFuture = getGuild(requestedGuildName);

                completableFuture.whenComplete((guild, throwable) -> {
                    if (throwable != null) {
                        WynntilsMod.error(
                                "Failed to retrieve players guild (" + requestedGuildName + ") info", throwable);
                        return;
                    }

                    if (guild == null) {
                        WynntilsMod.error("Failed to retrieve players guild (" + requestedGuildName + ") info");
                        return;
                    }

                    Map<String, Boolean> updatedGuildMembers = guild.guildMembers().stream()
                            .collect(Collectors.toMap(
                                    GuildMemberInfo::username,
                                    GuildMemberInfo::online,
                                    (existing, replacement) -> existing,
                                    TreeMap::new));

                    McUtils.mc().execute(() -> {
                        if (!requestedGuildName.equals(guildName)) return;

                        guildMembers = updatedGuildMembers;
                        lastGuildRequest = System.currentTimeMillis();
                        WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                                Set.copyOf(guildMembers.keySet()), HadesRelationsUpdateEvent.ChangeType.RELOAD));
                    });
                });
            } else {
                WynntilsMod.info("Skipping guild member list update request because it was requested recently.");
                WynntilsMod.postEvent(new HadesRelationsUpdateEvent.GuildMemberList(
                        Set.copyOf(guildMembers.keySet()), HadesRelationsUpdateEvent.ChangeType.RELOAD));
            }
        }
    }

    private void leaveGuild() {
        WynntilsMod.postEvent(new GuildEvent.Left(guildName));
        guildName = "";
        guildRank = null;
        guildLevel = -1;
        guildMembers = new TreeMap<>();
        guildLevelProgress = CappedValue.EMPTY;
        objectivesCompletedProgress = CappedValue.EMPTY;
        objectiveStreak = 0;
        WynntilsMod.postEvent(
                new HadesRelationsUpdateEvent.GuildMemberList(Set.of(), HadesRelationsUpdateEvent.ChangeType.RELOAD));
    }

    public String getGuildName() {
        return guildName;
    }

    public GuildRank getGuildRank() {
        return guildRank;
    }

    public boolean isInGuild() {
        return !guildName.isEmpty();
    }

    public int getGuildLevel() {
        return guildLevel;
    }

    public void setGuildLevel(int guildLevel) {
        this.guildLevel = guildLevel;
    }

    public CappedValue getGuildLevelProgress() {
        return guildLevelProgress;
    }

    public void setGuildLevelProgress(CappedValue guildLevelProgress) {
        this.guildLevelProgress = guildLevelProgress;
    }

    public CappedValue getObjectivesCompletedProgress() {
        return objectivesCompletedProgress;
    }

    public int getObjectiveStreak() {
        return objectiveStreak;
    }

    public Optional<GuildProfile> getGuildProfile(String name) {
        return Optional.ofNullable(guildProfileMap.get(name));
    }

    public Set<String> getAllGuilds() {
        return guildProfileMap.keySet();
    }

    public int getReceivedTributesForResource(GuildResource resource) {
        return guildDiplomacyMap.values().stream()
                .map(DiplomacyInfo::getReceivedTributes)
                .mapToInt(tributes -> tributes.getOrDefault(resource, 0))
                .sum();
    }

    public int getSentTributesForResource(GuildResource resource) {
        return guildDiplomacyMap.values().stream()
                .map(DiplomacyInfo::getSentTributes)
                .mapToInt(tributes -> tributes.getOrDefault(resource, 0))
                .sum();
    }

    public boolean isAllied(String guildName) {
        return guildDiplomacyMap.containsKey(guildName);
    }

    public String getGuildNameFromString(String input) {
        // Check for exact guild name
        if (guildProfileMap.containsKey(input)) {
            return input;
        }

        // Check for case insensitive name
        for (String key : guildProfileMap.keySet()) {
            if (key.equalsIgnoreCase(input)) {
                return key;
            }
        }

        // Check for prefix
        for (GuildProfile profile : guildProfileMap.values()) {
            if (profile.prefix().equals(input)) {
                return profile.name();
            }
        }

        // Check for case insensitive prefix
        for (GuildProfile profile : guildProfileMap.values()) {
            if (profile.prefix().equalsIgnoreCase(input)) {
                return profile.name();
            }
        }

        return input;
    }

    public CompletableFuture<GuildInfo> getGuild(String inputName) {
        CompletableFuture<GuildInfo> future = new CompletableFuture<>();

        String guildToSearch = getGuildNameFromString(inputName);

        ApiResponse apiResponse = Managers.Net.callApi(UrlId.DATA_WYNNCRAFT_GUILD, Map.of("name", guildToSearch));
        apiResponse.handleJsonObject(
                json -> {
                    Type type = new TypeToken<GuildInfo>() {}.getType();

                    future.complete(GUILD_PROFILE_GSON.fromJson(json, type));
                },
                onError -> future.complete(null));

        return future;
    }

    public CustomColor getColor(String guildName) {
        return getGuildProfile(guildName).map(GuildProfile::color).orElse(CustomColor.colorForStringHash(guildName));
    }

    private void handleGuildList(JsonArray json) {
        Type type = new TypeToken<List<GuildProfile>>() {}.getType();
        List<GuildProfile> guildProfiles = GUILD_PROFILE_GSON.fromJson(json, type);

        Map<String, GuildProfile> profileMap = guildProfiles.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(GuildProfile::name, guildProfile -> guildProfile));

        guildProfileMap = profileMap;
    }
}
