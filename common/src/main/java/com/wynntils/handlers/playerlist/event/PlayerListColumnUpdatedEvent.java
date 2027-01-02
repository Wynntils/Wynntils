/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.playerlist.event;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;

public final class PlayerListColumnUpdatedEvent extends Event {
    private final String column;
    private final List<Component> rows;
    private final boolean exhaustive;
    private final boolean empty;

    public PlayerListColumnUpdatedEvent(String column, List<Component> rows, boolean exhaustive, boolean empty) {
        this.column = column;
        this.rows = List.copyOf(rows);
        this.exhaustive = exhaustive;
        this.empty = empty;
    }

    public String getColumn() {
        return column;
    }

    public List<Component> getRows() {
        return rows;
    }

    /**
     * Whether the online roster fits in the column's available rows.
     */
    public boolean isExhaustive() {
        return exhaustive;
    }

    /**
     * Whether the column has no member rows. Offline rows can make the column nonempty without adding online members.
     */
    public boolean isEmpty() {
        return empty;
    }

    public static final class Missing extends Event {
        private final String column;

        public Missing(String column) {
            this.column = column;
        }

        public String getColumn() {
            return column;
        }
    }
}
