/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.extension;

import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.item.ItemAnnotation;

public interface ItemStackExtension {
    ItemAnnotation wynntils$getAnnotation();

    void wynntils$setAnnotation(ItemAnnotation annotation);

    StyledText wynntils$getOriginalName();

    void wynntils$setOriginalName(StyledText name);
}
