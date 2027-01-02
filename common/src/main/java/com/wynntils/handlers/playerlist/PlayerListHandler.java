/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.playerlist;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handler;
import com.wynntils.handlers.playerlist.event.PlayerListColumnUpdatedEvent;
import com.wynntils.mc.event.PlayerInfoEvent.PlayerLogOutEvent;
import com.wynntils.mc.event.PlayerInfoUpdateEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.mc.mixin.accessors.PlayerTabOverlayAccessor;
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

    private final Map<String, PlayerListColumn> columns = new HashMap<>();
    private final List<PlayerInfo> listedPlayers = new ArrayList<>(MAX_PLAYERS);

    private boolean dirty;
    private boolean inWorld;

    public void registerColumn(String title) {
        columns.putIfAbsent(title, new PlayerListColumn(MAX_ROWS - 1));
    }

    @SubscribeEvent
    public void onWorldStateChange(WorldStateEvent event) {
        inWorld = event.getNewState() == WorldState.WORLD;
        for (PlayerListColumn column : columns.values()) {
            column.setPreviousUpdate(null);
            column.setReportedMissing(false);
        }
        dirty = inWorld;
    }

    @SubscribeEvent
    public void onPlayerInfoUpdate(PlayerInfoUpdateEvent event) {
        if (!inWorld || dirty) return;
        for (Action action : TAB_LIST_ACTIONS) {
            if (event.getActions().contains(action)) {
                dirty = true;
                return;
            }
        }
    }

    @SubscribeEvent
    public void onPlayerRemoved(PlayerLogOutEvent event) {
        if (inWorld) {
            dirty = true;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent event) {
        if (!dirty) return;

        ClientPacketListener connection = McUtils.mc().getConnection();
        if (connection == null) return;

        dirty = false;
        // PlayerInfoUpdateEvent runs before vanilla applies the packet. Read the resulting state once per tick.
        if (inWorld) {
            updateColumns(connection.getListedOnlinePlayers());
        }
    }

    void updateColumns(Collection<PlayerInfo> players) {
        listedPlayers.addAll(players);
        listedPlayers.sort(PlayerTabOverlayAccessor.getPlayerComparator());

        // Use the same column boundaries as the vanilla overlay.
        int playerCount = Math.min(listedPlayers.size(), MAX_PLAYERS);
        int columnCount = (playerCount + MAX_ROWS - 1) / MAX_ROWS;
        int rowsPerColumn = columnCount == 0 ? 0 : (playerCount + columnCount - 1) / columnCount;

        for (PlayerListColumn column : columns.values()) {
            column.setSeen(false);
        }

        for (int start = 0; start < playerCount; start += rowsPerColumn) {
            Component title = listedPlayers.get(start).getTabListDisplayName();
            if (title == null) continue;

            String name = ChatFormatting.stripFormatting(title.getString()).strip();
            PlayerListColumn column = columns.get(name);
            if (column == null) continue;

            column.setSeen(true);
            column.setReportedMissing(false);
            column.getOnlineRows().clear();
            boolean hasMemberRows = false;
            int end = Math.min(start + rowsPerColumn, playerCount);
            for (int index = start + 1; index < end; index++) {
                Component row = listedPlayers.get(index).getTabListDisplayName();
                if (row == null) continue;

                Optional<Boolean> onlineStatus = row.visitUnbounded(PlayerListHandler::getOnlineStatus, Style.EMPTY);
                if (onlineStatus.isEmpty()) continue;

                // We record online players to maximize the use of the tab list without using commands.
                // We do not care about offline friends/guild- or party members since we won't interact.
                hasMemberRows = true;
                if (onlineStatus.get()) {
                    column.getOnlineRows().add(row);
                }
            }

            boolean exhaustive = column.getOnlineRows().size() < MAX_ROWS - 1;
            boolean empty = !hasMemberRows;
            PlayerListColumnUpdatedEvent previous = column.getPreviousUpdate();
            if (previous != null
                    && previous.isExhaustive() == exhaustive
                    && previous.isEmpty() == empty
                    && column.getOnlineRows().equals(previous.getRows())) continue;

            column.setPreviousUpdate(new PlayerListColumnUpdatedEvent(name, column.getOnlineRows(), exhaustive, empty));
            WynntilsMod.postEvent(column.getPreviousUpdate());
        }
        listedPlayers.clear();

        for (Map.Entry<String, PlayerListColumn> entry : columns.entrySet()) {
            PlayerListColumn column = entry.getValue();
            if (column.isSeen() || column.isReportedMissing()) continue;

            column.setPreviousUpdate(null);
            column.setReportedMissing(true);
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
}
