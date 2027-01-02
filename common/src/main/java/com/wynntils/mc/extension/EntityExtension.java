/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.extension;

import com.wynntils.utils.colors.CustomColor;

public interface EntityExtension {
    CustomColor wynntils$getGlowColor();

    void wynntils$setGlowColor(CustomColor color);

    default int getGlowColorInt() {
        return wynntils$getGlowColor().asInt();
    }

    boolean wynntils$isRendered();

    void wynntils$setRendered(boolean rendered);
}
