/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.extension;

import com.wynntils.models.items.FakeItemStack;

public interface ItemStackTemplateExtension {
    FakeItemStack wynntils$getFakeItemStack();

    void wynntils$setFakeItemStack(FakeItemStack fakeItemStack);
}
