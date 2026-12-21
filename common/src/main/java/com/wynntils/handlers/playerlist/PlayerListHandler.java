/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.playerlist;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handler;
import com.wynntils.handlers.playerlist.event.PlayerListColumnUpdatedEvent;
import com.wynntils.mc.event.PlayerInfoEvent.PlayerLogOutEvent;
import com.wynntils.mc.event.PlayerInfoUpdateEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.neoforged.bus.api.SubscribeEvent;

public final class PlayerListHandler extends Handler {
    private static final int MAX_ROWS = 20;
    private static final int MAX_PLAYERS = 80;
    private static final TextColor OFFLINE_COLOR = TextColor.fromLegacyFormat(ChatFormatting.GRAY);
    private static final Optional<Boolean> ONLINE_ROW = Optional.of(true);
    private static final Optional<Boolean> OFFLINE_ROW = Optional.of(false);
    private static final EnumSet<Action> TAB_LIST_ACTIONS = EnumSet.of(
            Action.ADD_PLAYER,
            Action.UPDATE_LISTED,
            Action.UPDATE_LIST_ORDER,
            Action.UPDATE_GAME_MODE,
            Action.UPDATE_DISPLAY_NAME);

    private final Map<String, Column> columns = new HashMap<>();
    private final List<PlayerInfo> listedPlayers = new ArrayList<>(MAX_PLAYERS);

    private ClientPacketListener connection;
    private boolean dirty;
    private boolean inWorld;

    public void registerColumn(String title) {
        columns.putIfAbsent(title, new Column());
    }

    @SubscribeEvent
    public void onWorldStateChange(WorldStateEvent event) {
        inWorld = event.getNewState() == WorldState.WORLD;
        for (Column column : columns.values()) {
            column.previousUpdate = null;
            column.reportedMissing = false;
        }
        dirty = dirty || inWorld;
    }

    @SubscribeEvent
    public void onPlayerInfoUpdate(PlayerInfoUpdateEvent event) {
        if (dirty) return;
        for (Action action : TAB_LIST_ACTIONS) {
            if (event.getActions().contains(action)) {
                dirty = true;
                return;
            }
        }
    }

    @SubscribeEvent
    public void onPlayerRemoved(PlayerLogOutEvent event) {
        dirty = true;
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        ClientPacketListener currentConnection = McUtils.mc().getConnection();
        if (currentConnection != connection) {
            connection = currentConnection;
            dirty = true;
        }
        if (!dirty || connection == null) return;

        dirty = false;
        // PlayerInfoUpdateEvent runs before vanilla applies the packet. Read the resulting state once per tick.
        if (inWorld) updateColumns(connection.getListedOnlinePlayers());
    }

    void updateColumns(Collection<PlayerInfo> players) {
        listedPlayers.addAll(players);
        listedPlayers.sort(PlayerTabOverlay.PLAYER_COMPARATOR);

        // Use the same column boundaries as the vanilla overlay.
        int playerCount = Math.min(listedPlayers.size(), MAX_PLAYERS);
        int columnCount = (playerCount + MAX_ROWS - 1) / MAX_ROWS;
        int rowsPerColumn = columnCount == 0 ? 0 : (playerCount + columnCount - 1) / columnCount;

        for (Column column : columns.values()) {
            column.seen = false;
        }
        for (int start = 0; start < playerCount; start += rowsPerColumn) {
            Component title = listedPlayers.get(start).getTabListDisplayName();
            if (title == null) continue;

            String name = ChatFormatting.stripFormatting(title.getString()).strip();
            Column column = columns.get(name);
            if (column == null) continue;

            column.seen = true;
            column.reportedMissing = false;
            column.onlineRows.clear();
            boolean hasMemberRows = false;
            int end = Math.min(start + rowsPerColumn, playerCount);
            for (int index = start + 1; index < end; index++) {
                Component row = listedPlayers.get(index).getTabListDisplayName();
                if (row == null) continue;

                Optional<Boolean> onlineStatus = row.visit(PlayerListHandler::getOnlineStatus, Style.EMPTY);
                if (onlineStatus.isEmpty()) continue;

                // We record online players to maximize the use of the tab list without using commands.
                // We do not care about offline friends/guild- or party members since we won't interact.
                hasMemberRows = true;
                if (onlineStatus.get()) column.onlineRows.add(row);
            }

            boolean exhaustive = column.onlineRows.size() < MAX_ROWS - 1;
            boolean empty = !hasMemberRows;
            PlayerListColumnUpdatedEvent previous = column.previousUpdate;
            if (previous != null
                    && previous.isExhaustive() == exhaustive
                    && previous.isEmpty() == empty
                    && column.onlineRows.equals(previous.getRows())) continue;

            column.previousUpdate = new PlayerListColumnUpdatedEvent(name, column.onlineRows, exhaustive, empty);
            WynntilsMod.postEvent(column.previousUpdate);
        }
        listedPlayers.clear();

        for (Map.Entry<String, Column> entry : columns.entrySet()) {
            Column column = entry.getValue();
            if (column.seen || column.reportedMissing) continue;

            column.previousUpdate = null;
            column.reportedMissing = true;
            WynntilsMod.postEvent(new PlayerListColumnUpdatedEvent.Missing(entry.getKey()));
        }
    }

    private static Optional<Boolean> getOnlineStatus(Style style, String text) {
        String plainText = text.indexOf('§') < 0 ? text : ChatFormatting.stripFormatting(text);
        if (plainText.isBlank()) return Optional.empty();

        return OFFLINE_COLOR.equals(style.getColor()) || text.stripLeading().startsWith(ChatFormatting.GRAY.toString())
                ? OFFLINE_ROW
                : ONLINE_ROW;
    }

    private static final class Column {
        private final List<Component> onlineRows = new ArrayList<>(MAX_ROWS - 1);
        private PlayerListColumnUpdatedEvent previousUpdate;
        private boolean seen;
        private boolean reportedMissing;
    }
}
