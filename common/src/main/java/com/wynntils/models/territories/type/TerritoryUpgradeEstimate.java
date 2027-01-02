/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.type;

import java.util.Collection;
import java.util.Map;

// When more than one set of upgrades fits, the levels are ranges and the stats are the lowest and highest of them
public record TerritoryUpgradeEstimate(
        Map<TerritoryUpgrade, UpgradeLevelRange> upgradeLevels,
        TerritoryCombatStats lowStats,
        TerritoryCombatStats highStats,
        GuildResourceValues predictedDefences,
        boolean matchesDefences) {
    public TerritoryUpgradeEstimate {
        upgradeLevels = Map.copyOf(upgradeLevels);
    }

    public UpgradeLevelRange getUpgradeLevel(TerritoryUpgrade upgrade) {
        return upgradeLevels.getOrDefault(upgrade, UpgradeLevelRange.NONE);
    }

    public boolean isExact(Collection<TerritoryUpgrade> upgrades) {
        return upgrades.stream().map(this::getUpgradeLevel).allMatch(UpgradeLevelRange::isExact);
    }
}
