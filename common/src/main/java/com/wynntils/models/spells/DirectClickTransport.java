/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.spells;

interface DirectClickTransport {
    void sendDirectRightClickInput();

    void sendLeftClickInput(boolean weaponSwing);
}
