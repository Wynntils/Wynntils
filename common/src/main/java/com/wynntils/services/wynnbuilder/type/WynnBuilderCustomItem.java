/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import com.wynntils.models.items.items.game.CraftedGearItem;

// WynnBuilder only treats custom items like crafted ones when equipping them if they have the crafted tier
public record WynnBuilderCustomItem(CraftedGearItem item, boolean craftedTier) {}
