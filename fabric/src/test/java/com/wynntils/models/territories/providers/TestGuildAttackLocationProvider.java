/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.providers;

import com.wynntils.core.WynntilsMod;
import com.wynntils.models.territories.providers.GuildAttackLocationProvider.AttackState;
import com.wynntils.models.territories.providers.GuildAttackLocationProvider.TerritoryAttackLocation;
import com.wynntils.services.mapdata.attributes.resolving.MapAttributesResolver;
import com.wynntils.services.mapdata.attributes.resolving.ResolvedMapAttributes;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.type.Location;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestGuildAttackLocationProvider {
    private static final Location LOCATION = new Location(100, 0, 200);

    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    @Test
    public void countdown_updatesLabelWithoutGrowingCache() {
        GuildAttackLocationProvider provider = new GuildAttackLocationProvider();
        // Works the same way as the cache in MapDataService
        Map<Object, ResolvedMapAttributes> cache = new HashMap<>();
        provider.onChange(cache::remove);

        for (int seconds = 60; seconds > 0; seconds--) {
            String label = "Detlas 00:" + seconds;

            for (int frame = 0; frame < 10; frame++) {
                TerritoryAttackLocation location =
                        provider.updateLocation("Detlas", LOCATION, new AttackState(label, CommonColors.RED, true));
                ResolvedMapAttributes attributes =
                        cache.computeIfAbsent(location, key -> MapAttributesResolver.resolve(location));

                Assertions.assertEquals(label, attributes.label());
            }
        }

        Assertions.assertEquals(1, cache.size());
    }

    @Test
    public void differentTerritories_haveOwnLocations() {
        GuildAttackLocationProvider provider = new GuildAttackLocationProvider();
        AttackState state = new AttackState("test", CommonColors.RED, false);

        Assertions.assertNotSame(
                provider.updateLocation("Detlas", LOCATION, state), provider.updateLocation("Ragni", LOCATION, state));
    }

    @Test
    public void movedTerritory_isReplaced() {
        GuildAttackLocationProvider provider = new GuildAttackLocationProvider();
        AttackState state = new AttackState("test", CommonColors.RED, false);
        Location newLocation = new Location(300, 0, 400);

        provider.updateLocation("Detlas", LOCATION, state);

        Assertions.assertEquals(
                newLocation,
                provider.updateLocation("Detlas", newLocation, state).getLocation());
    }
}
