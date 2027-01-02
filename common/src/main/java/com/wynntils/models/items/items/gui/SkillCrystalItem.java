/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.items.items.gui;

import com.wynntils.models.items.properties.CountedItemProperty;

public class SkillCrystalItem extends GuiItem implements CountedItemProperty {
    private final int count;
    private final boolean canReset;

    public SkillCrystalItem(int count, boolean canReset) {
        this.count = count;
        this.canReset = canReset;
    }

    @Override
    public int getCount() {
        return count;
    }

    @Override
    public boolean hasCount() {
        return count != 0;
    }

    public boolean canReset() {
        return canReset;
    }

    @Override
    public String toString() {
        return "SkillCrystalItem{" + "count=" + count + ", canReset=" + canReset + '}';
    }
}
