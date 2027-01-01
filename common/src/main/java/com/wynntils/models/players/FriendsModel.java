/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.players;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.event.ChatMessageEvent;
import com.wynntils.handlers.playerlist.event.PlayerListColumnUpdatedEvent;
import com.wynntils.models.players.event.FriendsEvent;
import com.wynntils.models.players.event.HadesRelationsUpdateEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import com.wynntils.services.hades.event.HadesEvent;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.StyledTextUtils;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

public final class FriendsModel extends Model {
    // \uE008\uE002 is for the first line
    // \uE001  is for the other lines
    private static final String FRIEND_PREFIX_REGEX = "(?:§(?:a|4))?(?:\uE008\uE002|\uE001) ";

    private static final String PLAYER_LIST_COLUMN = "Friends";
    private static final Pattern FRIEND_PLAYER_LIST_REGEX =
            Pattern.compile("\\[(?<server>[A-Z]+\\d{1,3})\\] +(?<username>\\w{1,16})");

    // region Friend Regexes
    /*
    Regexes should be named with this format:
    FRIEND_ACTION_(DETAIL)
    where:
    FRIEND should be the first word
    ACTION should be something like ADD, LIST, etc.
    DETAIL (optional) should be a descriptor if necessary
     */

    private static final Pattern FRIEND_LIST = Pattern.compile(FRIEND_PREFIX_REGEX + ".+'s? friends \\(.+\\): (.*)");
    private static final Pattern FRIEND_LIST_FAIL_1 =
            Pattern.compile(FRIEND_PREFIX_REGEX + "We couldn't find any friends\\.");
    private static final Pattern FRIEND_LIST_FAIL_2 =
            Pattern.compile(FRIEND_PREFIX_REGEX + "Try typing §6/friend add Username§e!");
    private static final Pattern FRIEND_REMOVE_MESSAGE_PATTERN =
            Pattern.compile(FRIEND_PREFIX_REGEX + "(.+) has been removed from your friends!");
    private static final Pattern FRIEND_ADD_MESSAGE_PATTERN =
            Pattern.compile(FRIEND_PREFIX_REGEX + "(.+) has been added to your friends!");

    // Test in FriendsModel_ONLINE_FRIENDS_HEADER
    private static final Pattern ONLINE_FRIENDS_HEADER = Pattern.compile(FRIEND_PREFIX_REGEX + "Online Friends:");
    // Test in FriendsModel_ONLINE_FRIEND
    private static final Pattern ONLINE_FRIEND =
            Pattern.compile(FRIEND_PREFIX_REGEX + "§2 - §a(\\w{1,16})§2 \\[Server: §a([A-Z]+\\d{1,3})§2]");

    // Test in FriendsModel_JOIN_PATTERN
    private static final Pattern JOIN_PATTERN = Pattern.compile(
            "§a(?<username>\\w{1,16})§2 has logged into server §a(?<server>[A-Z]+\\d{1,3})§2 as §aan? (?<class>[A-Z][a-z]+)");
    // Test in FriendsModel_LEAVE_PATTERN
    private static final Pattern LEAVE_PATTERN = Pattern.compile("§a(?<username>\\w{1,16}) left the game\\.");
    // endregion

    private static final int REQUEST_RATELIMIT = 250;

    private boolean useCommands = false;

    @Persisted
    public final Config<Boolean> queryFriendsList = new Config<>(true);

    private ListStatus friendMessageStatus = ListStatus.IDLE;
    private long lastFriendRequest = 0;

    private ListStatus onlineMessageStatus = ListStatus.IDLE;
    private long lastOnlineRequest = 0;

    private Set<String> friends;
    private Map<String, String> onlineFriends = new HashMap<>(); // <username, server>

    public FriendsModel() {
        super(List.of());

        resetData();
        Handlers.PlayerList.registerColumn(PLAYER_LIST_COLUMN);
    }

    @SubscribeEvent
    public void onAuth(HadesEvent.Authenticated event) {
        if (!Models.WorldState.onWorld()) return;

        requestData();
    }

    @SubscribeEvent
    public void onWorldStateChange(WorldStateEvent event) {
        useCommands = false;
        if (event.getNewState() == WorldState.WORLD) {
            requestData();
        } else {
            resetData();
        }
    }

    @SubscribeEvent
    public void onChatReceived(ChatMessageEvent.Match event) {
        StyledText styledText = StyledTextUtils.unwrap(event.getMessage()).stripAlignment();
        String unformatted = styledText.getStringWithoutFormatting();

        Matcher joinMatcher = styledText.getMatcher(JOIN_PATTERN);
        if (joinMatcher.matches()) {
            String username = joinMatcher.group("username");
            String server = joinMatcher.group("server");

            onlineFriends.put(username, server);
            WynntilsMod.postEvent(new FriendsEvent.Joined(username, server));
            return;
        }

        Matcher leaveMatcher = styledText.getMatcher(LEAVE_PATTERN);
        if (leaveMatcher.matches()) {
            String username = leaveMatcher.group("username");

            onlineFriends.remove(username);
            WynntilsMod.postEvent(new FriendsEvent.Left(username));
            return;
        }

        if (tryParseFriendMessages(styledText)) return;

        if (friendMessageStatus == ListStatus.EXPECTING) {
            if (tryParseFriendList(unformatted) || tryParseNoFriendList(styledText)) {
                event.cancelChat();
                friendMessageStatus = ListStatus.IDLE;
                return;
            }

            // Skip first message of two, but still expect more messages
            if (styledText.getMatcher(FRIEND_LIST_FAIL_1).matches()) {
                event.cancelChat();
                return;
            }
        }

        if (onlineMessageStatus == ListStatus.EXPECTING
                && styledText.getMatcher(ONLINE_FRIENDS_HEADER).matches()) {
            // List of online friends is sent in multiple messages
            // When we detect the first message indicating the start of the friends list, we set a flag
            onlineMessageStatus = ListStatus.PROCESSING;
            onlineFriends.clear();
            event.cancelChat();
            return;
        }
        if (onlineMessageStatus == ListStatus.PROCESSING) {
            // If this flag is set, the next messages should be the list of online friends
            // But as soon as the matcher fails, we know we've reached the end of the list
            Matcher onlineFriendMatcher = styledText.getMatcher(ONLINE_FRIEND);
            if (onlineFriendMatcher.matches()) {
                String username = onlineFriendMatcher.group(1);
                String server = onlineFriendMatcher.group(2);

                onlineFriends.put(username, server);
                WynntilsMod.info("Friend " + username + " is online on " + server);
                event.cancelChat();
                return;
            } else {
                onlineMessageStatus = ListStatus.IDLE;
                WynntilsMod.postEvent(new FriendsEvent.OnlineListed());
            }
        }
    }

    @SubscribeEvent
    public void onPlayerListColumnUpdate(PlayerListColumnUpdatedEvent event) {
        if (!PLAYER_LIST_COLUMN.equals(event.getColumn())) return;

        boolean wasUsingCommands = useCommands;
        useCommands = !event.isExhaustive();
        if (useCommands) {
            if (!wasUsingCommands) {
                requestData();
            }
            return;
        }

        Map<String, String> newOnlineFriends = new HashMap<>();
        Matcher matcher = FRIEND_PLAYER_LIST_REGEX.matcher("");
        for (Component row : event.getRows()) {
            matcher.reset(ChatFormatting.stripFormatting(row.getString()).strip());
            if (!matcher.matches()) return;

            newOnlineFriends.put(matcher.group("username"), matcher.group("server"));
        }

        friends = new HashSet<>(newOnlineFriends.keySet());
        onlineFriends = newOnlineFriends;
        WynntilsMod.postEvent(
                new HadesRelationsUpdateEvent.FriendList(friends, HadesRelationsUpdateEvent.ChangeType.RELOAD));
        WynntilsMod.postEvent(new FriendsEvent.OnlineListed());
    }

    private boolean tryParseNoFriendList(StyledText styledText) {
        if (styledText.getMatcher(FRIEND_LIST_FAIL_2).matches()) {
            WynntilsMod.info("Friend list is empty.");
            return true;
        }

        return false;
    }

    private boolean tryParseFriendMessages(StyledText styledText) {
        Matcher matcher = styledText.getMatcher(FRIEND_REMOVE_MESSAGE_PATTERN);
        if (matcher.matches()) {
            String player = matcher.group(1);

            WynntilsMod.info("Player has removed friend: " + player);

            friends.remove(player);
            WynntilsMod.postEvent(new HadesRelationsUpdateEvent.FriendList(
                    Set.of(player), HadesRelationsUpdateEvent.ChangeType.REMOVE));
            WynntilsMod.postEvent(new FriendsEvent.Removed(player));
            return true;
        }

        matcher = styledText.getMatcher(FRIEND_ADD_MESSAGE_PATTERN);
        if (matcher.matches()) {
            String player = matcher.group(1);

            WynntilsMod.info("Player has added friend: " + player);

            friends.add(player);
            WynntilsMod.postEvent(
                    new HadesRelationsUpdateEvent.FriendList(Set.of(player), HadesRelationsUpdateEvent.ChangeType.ADD));
            WynntilsMod.postEvent(new FriendsEvent.Added(player));
            return true;
        }

        return false;
    }

    private boolean tryParseFriendList(String unformatted) {
        Matcher matcher = FRIEND_LIST.matcher(unformatted);
        if (!matcher.matches()) return false;
        String[] friendList =
                matcher.group(1).replaceAll(FRIEND_PREFIX_REGEX, "").split(", ");

        friends = Arrays.stream(friendList).collect(Collectors.toSet());
        WynntilsMod.postEvent(
                new HadesRelationsUpdateEvent.FriendList(friends, HadesRelationsUpdateEvent.ChangeType.RELOAD));
        WynntilsMod.postEvent(new FriendsEvent.Listed());

        WynntilsMod.info("Successfully updated friend list, user has " + friendList.length + " friends.");
        return true;
    }

    private void resetData() {
        friends = new HashSet<>();
        onlineFriends = new HashMap<>();

        WynntilsMod.postEvent(
                new HadesRelationsUpdateEvent.FriendList(friends, HadesRelationsUpdateEvent.ChangeType.RELOAD));
    }

    /**
     * Sends "/friend list" to Wynncraft and waits for the response.
     * (!) Skips if the last request was less than 250ms ago.
     * When the response is received, friends will be updated.
     */
    public void requestData() {
        if (!useCommands) return;
        if (!queryFriendsList.get()) return;
        if (McUtils.player() == null) return;

        if (System.currentTimeMillis() - lastFriendRequest > REQUEST_RATELIMIT) {
            friendMessageStatus = ListStatus.EXPECTING;
            lastFriendRequest = System.currentTimeMillis();
            Handlers.Command.queueCommand("friend list");
        } else {
            WynntilsMod.info("Skipping friend list request because it was requested very recently.");
        }

        if (System.currentTimeMillis() - lastOnlineRequest > REQUEST_RATELIMIT) {
            onlineMessageStatus = ListStatus.EXPECTING;
            lastOnlineRequest = System.currentTimeMillis();
            Handlers.Command.queueCommand("friend online");
        } else {
            WynntilsMod.info("Skipping online friend list request because it was requested very recently.");
        }
    }

    public boolean isFriend(String playerName) {
        return friends.contains(playerName);
    }

    public Set<String> getFriends() {
        return Collections.unmodifiableSet(friends);
    }

    public Map<String, String> getOnlineFriends() {
        return Collections.unmodifiableMap(onlineFriends);
    }

    private enum ListStatus {
        IDLE,
        EXPECTING,
        PROCESSING
    }
}
