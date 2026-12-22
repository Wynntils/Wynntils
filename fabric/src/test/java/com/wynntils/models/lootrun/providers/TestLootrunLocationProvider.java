/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.lootrun.providers;

import com.wynntils.core.WynntilsMod;
import com.wynntils.models.lootrun.beacons.LootrunBeaconKind;
import com.wynntils.models.lootrun.type.LootrunTaskType;
import com.wynntils.models.lootrun.type.TaskLocation;
import com.wynntils.utils.mc.type.Location;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestLootrunLocationProvider {
    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    private static TaskLocation task() {
        return new TaskLocation("Test", new Location(1, 2, 3), LootrunTaskType.values()[0]);
    }

    @Test
    public void sameBeacon_isReused() {
        LootrunLocationProvider provider = new LootrunLocationProvider();
        LootrunBeaconKind kind = LootrunBeaconKind.values()[0];

        Assertions.assertSame(provider.getLocation(task(), kind), provider.getLocation(task(), kind));
        Assertions.assertNotSame(
                provider.getLocation(task(), kind), provider.getLocation(task(), LootrunBeaconKind.values()[1]));
    }
}
