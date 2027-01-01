/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import java.util.List;

public record WynnBuilderAbility(int id, String name, List<Integer> parents) {}
