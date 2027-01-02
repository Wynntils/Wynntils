/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.hadesinteraction.type;

import com.wynntils.utils.render.Texture;
import java.util.List;

// Slots are ordered clockwise from the top, and their positions are relative to the wheel texture
public enum HadesWheelLayout {
    SIX_SLOTS(
            Texture.HADES_WHEEL_6_SLOTS,
            List.of(
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_1_SELECTED, 95, 18),
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_2_SELECTED, 156, 50),
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_3_SELECTED, 156, 116),
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_4_SELECTED, 95, 155),
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_5_SELECTED, 34, 116),
                    new Slot(Texture.HADES_WHEEL_6_SLOTS_6_SELECTED, 34, 50))),
    SEVEN_SLOTS(
            Texture.HADES_WHEEL_7_SLOTS,
            List.of(
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_1_SELECTED, 95, 15),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_2_SELECTED, 150, 42),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_3_SELECTED, 163, 102),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_4_SELECTED, 125, 149),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_5_SELECTED, 65, 149),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_6_SELECTED, 27, 102),
                    new Slot(Texture.HADES_WHEEL_7_SLOTS_7_SELECTED, 40, 42)));

    private final Texture background;
    private final List<Slot> slots;

    HadesWheelLayout(Texture background, List<Slot> slots) {
        this.background = background;
        this.slots = slots;
    }

    public static HadesWheelLayout fromSlotCount(int slotCount) {
        for (HadesWheelLayout layout : values()) {
            if (layout.slots.size() == slotCount) return layout;
        }

        throw new IllegalArgumentException("No Hades wheel layout has " + slotCount + " slots");
    }

    public Texture background() {
        return background;
    }

    public List<Slot> slots() {
        return slots;
    }

    public record Slot(Texture selectedTexture, int iconX, int iconY) {}
}
