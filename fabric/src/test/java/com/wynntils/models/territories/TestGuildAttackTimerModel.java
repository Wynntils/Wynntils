/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories;

import com.wynntils.core.WynntilsMod;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestGuildAttackTimerModel {
    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    @Test
    public void completeScoreboardNameOnlyMatchesEquallyNamedTerritory() {
        // "Almuj" is a complete territory name, so it must not match "Almuj Slums"
        Assertions.assertTrue(GuildAttackTimerModel.matchesChatTimer("Almuj", "Almuj", true));
        Assertions.assertFalse(GuildAttackTimerModel.matchesChatTimer("Almuj Slums", "Almuj", true));
    }

    @Test
    public void truncatedScoreboardNameStillMatchesLongerTerritory() {
        Assertions.assertTrue(GuildAttackTimerModel.matchesChatTimer("Almuj Slums", "Almuj Sl", false));
        Assertions.assertTrue(GuildAttackTimerModel.matchesChatTimer("Almuj Slums", "Almuj Slums", false));
        Assertions.assertFalse(GuildAttackTimerModel.matchesChatTimer("Almuj", "Almuj Slums", false));
    }
}
