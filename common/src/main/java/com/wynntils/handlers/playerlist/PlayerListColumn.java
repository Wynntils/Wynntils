/*
 * Copyright © Wynntils 2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.playerlist;

import com.wynntils.handlers.playerlist.event.PlayerListColumnUpdatedEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

final class PlayerListColumn {
    private final List<Component> onlineRows;
    private PlayerListColumnUpdatedEvent previousUpdate;
    private boolean seen;
    private boolean reportedMissing;

    PlayerListColumn(int memberCapacity) {
        onlineRows = new ArrayList<>(memberCapacity);
    }

    public boolean isSeen() {
        return seen;
    }

    public void setSeen(boolean seen) {
        this.seen = seen;
    }

    public boolean isReportedMissing() {
        return reportedMissing;
    }

    public void setReportedMissing(boolean reportedMissing) {
        this.reportedMissing = reportedMissing;
    }

    public List<Component> getOnlineRows() {
        return onlineRows;
    }

    public PlayerListColumnUpdatedEvent getPreviousUpdate() {
        return previousUpdate;
    }

    public void setPreviousUpdate(PlayerListColumnUpdatedEvent previousUpdate) {
        this.previousUpdate = previousUpdate;
    }
}
