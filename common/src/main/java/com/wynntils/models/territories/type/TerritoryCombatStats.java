/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.type;

public record TerritoryCombatStats(
        double minDamage,
        double maxDamage,
        double attackSpeed,
        double health,
        double defence,
        double averageDps,
        double effectiveHealth) {
    public static TerritoryCombatStats lowest(TerritoryCombatStats a, TerritoryCombatStats b) {
        return new TerritoryCombatStats(
                Math.min(a.minDamage, b.minDamage),
                Math.min(a.maxDamage, b.maxDamage),
                Math.min(a.attackSpeed, b.attackSpeed),
                Math.min(a.health, b.health),
                Math.min(a.defence, b.defence),
                Math.min(a.averageDps, b.averageDps),
                Math.min(a.effectiveHealth, b.effectiveHealth));
    }

    public static TerritoryCombatStats highest(TerritoryCombatStats a, TerritoryCombatStats b) {
        return new TerritoryCombatStats(
                Math.max(a.minDamage, b.minDamage),
                Math.max(a.maxDamage, b.maxDamage),
                Math.max(a.attackSpeed, b.attackSpeed),
                Math.max(a.health, b.health),
                Math.max(a.defence, b.defence),
                Math.max(a.averageDps, b.averageDps),
                Math.max(a.effectiveHealth, b.effectiveHealth));
    }
}
