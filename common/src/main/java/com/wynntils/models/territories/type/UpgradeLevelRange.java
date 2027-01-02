/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.territories.type;

public record UpgradeLevelRange(int min, int max) {
    public static final UpgradeLevelRange NONE = new UpgradeLevelRange(0, 0);

    public UpgradeLevelRange {
        if (min > max) {
            throw new IllegalArgumentException("min (" + min + ") cannot be greater than max (" + max + ")");
        }
    }

    public static UpgradeLevelRange exact(int level) {
        return new UpgradeLevelRange(level, level);
    }

    public boolean isExact() {
        return min == max;
    }

    public boolean isNone() {
        return max == 0;
    }

    public UpgradeLevelRange include(int level) {
        return new UpgradeLevelRange(Math.min(min, level), Math.max(max, level));
    }

    public String format() {
        return isExact() ? String.valueOf(min) : min + " to " + max;
    }
}
