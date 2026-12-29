/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.mapdata.fog;

import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;

public enum FogStyle {
    /** Undiscovered terrain is redrawn as a monotone ink-on-parchment map. */
    PARCHMENT(1f),
    /** Parchment with only a hint of the terrain. */
    FADED_PARCHMENT(0.35f),
    /** Parchment with no terrain at all. */
    BLANK_PARCHMENT(0f),
    /** Undiscovered terrain is dimmed. */
    DARKEN(CommonColors.BLACK.withAlpha(0.5f)),
    /** Undiscovered terrain is covered with black. */
    BLACKOUT(CommonColors.BLACK),
    /** Undiscovered terrain is covered with the colour from the settings, which replaces {@link #color()}. */
    CUSTOM(CustomColor.NONE);

    private static final int PAPER = 0xF0E0BD;

    private final boolean parchment;
    private final CustomColor color;

    FogStyle(float terrainStrength) {
        this.parchment = true;
        this.color = CustomColor.fromInt(PAPER).withAlpha(terrainStrength);
    }

    FogStyle(CustomColor color) {
        this.parchment = false;
        this.color = color;
    }

    public boolean isParchment() {
        return parchment;
    }

    /** The fog colour. For parchment its alpha is not opacity but how strongly the terrain shows through. */
    public CustomColor color() {
        return color;
    }
}
