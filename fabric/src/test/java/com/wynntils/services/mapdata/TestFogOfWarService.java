/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata;

import com.wynntils.models.containers.type.LootChestTier;
import com.wynntils.services.mapdata.features.builtin.FoundChestLocation;
import com.wynntils.services.mapdata.features.builtin.WaypointLocation;
import com.wynntils.services.mapdata.features.impl.MapLocationImpl;
import com.wynntils.services.mapdata.features.type.MapFeature;
import com.wynntils.services.mapdata.fog.DiscoveryRecord;
import com.wynntils.services.mapdata.fog.RevealShape;
import com.wynntils.utils.mc.type.Location;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestFogOfWarService {
    private static final Location LOCATION = new Location(100, 60, -200);
    private static final MapFeature PLACE = new MapLocationImpl("detlas", "wynntils:place:city", null, LOCATION);

    @Test
    public void onlyUnmarkedLocationsInUndiscoveredAreasAreHidden() {
        DiscoveryRecord undiscovered = new DiscoveryRecord();
        DiscoveryRecord discovered = new DiscoveryRecord();
        discovered.reveal(100, -200, 1, RevealShape.CIRCLE);

        Assertions.assertTrue(FogOfWarService.isHidden(PLACE, false, undiscovered));
        Assertions.assertFalse(FogOfWarService.isHidden(PLACE, true, undiscovered));
        Assertions.assertFalse(FogOfWarService.isHidden(PLACE, false, discovered));
    }

    @Test
    public void thePlayersOwnContentIsNeverHidden() {
        DiscoveryRecord undiscovered = new DiscoveryRecord();

        Assertions.assertFalse(
                FogOfWarService.isHidden(new WaypointLocation(LOCATION, "Home", "", null), false, undiscovered));
        Assertions.assertFalse(
                FogOfWarService.isHidden(new FoundChestLocation(LOCATION, LootChestTier.TIER_1), false, undiscovered));
    }
}
