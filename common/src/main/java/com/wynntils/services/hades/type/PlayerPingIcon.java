/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.hades.type;

import com.google.common.base.CaseFormat;
import com.wynntils.hades.protocol.enums.PlayerPingType;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.Texture;

public enum PlayerPingIcon {
    FOCUS(Texture.HADES_WHEEL_FOCUS_ICON, "#bfbfbf"),
    NEED_HELP(Texture.HADES_WHEEL_NEED_HELP_ICON, "#33b33b"),
    WAIT_HERE(Texture.HADES_WHEEL_WAIT_HERE_ICON, "#00bdbf"),
    ATTACK_HERE(Texture.HADES_WHEEL_ATTACK_HERE_ICON, "#d6401e"),
    LOOK_HERE(Texture.HADES_WHEEL_LOOK_HERE_ICON, "#f2d349"),
    GROUP_UP(Texture.HADES_WHEEL_GROUP_UP_ICON, "#3399cc");

    private final Texture texture;
    private final CustomColor color;

    PlayerPingIcon(Texture texture, String color) {
        this.texture = texture;
        this.color = CustomColor.fromHexString(color);
    }

    public static PlayerPingIcon fromPingType(PlayerPingType pingType) {
        return switch (pingType) {
            case FOCUS -> FOCUS;
            case NEED_HELP -> NEED_HELP;
            case WAIT_HERE -> WAIT_HERE;
            case ATTACK_HERE -> ATTACK_HERE;
            case LOOK_HERE -> LOOK_HERE;
            case GROUP_UP -> GROUP_UP;
        };
    }

    public Texture getTexture() {
        return texture;
    }

    public CustomColor getColor() {
        return color;
    }

    public String getMapDataId() {
        return CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.LOWER_HYPHEN, name());
    }
}
