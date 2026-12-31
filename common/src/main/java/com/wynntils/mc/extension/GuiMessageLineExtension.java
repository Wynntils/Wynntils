/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.extension;

import com.wynntils.utils.type.Pair;
import java.time.LocalDateTime;
import java.util.Optional;
import net.minecraft.network.chat.Component;

public interface GuiMessageLineExtension {
    LocalDateTime wynntils$getCreated();

    void wynntils$setCreated(LocalDateTime date);

    Optional<Pair<Component, Integer>> wynntils$getTimestamp();

    void wynntils$setTimestamp(Component component);
}
