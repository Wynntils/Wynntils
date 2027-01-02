/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.spells;

import com.wynntils.models.spells.type.CombatClickType;

@FunctionalInterface
interface ClickSender {
    void send(CombatClickType click, boolean usesRightClick, boolean isArcher, boolean weaponSwing);
}
