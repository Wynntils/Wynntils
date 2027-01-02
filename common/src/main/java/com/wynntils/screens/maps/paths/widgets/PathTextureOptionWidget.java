/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.paths.widgets;

import com.wynntils.screens.maps.managers.type.OptionCategory;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.IconOptionWidget;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import net.minecraft.network.chat.Component;

public final class PathTextureOptionWidget extends IconOptionWidget {
    public PathTextureOptionWidget() {
        this(
                Component.translatable("screens.wynntils.map.paths.texture"),
                Component.translatable("screens.wynntils.map.paths.texture.description"));
    }

    public PathTextureOptionWidget(Component label, Component description) {
        super(label, description, OptionCategory.PATH, MapAttributes::getPathIconId);
    }

    @Override
    protected Component getNoneText() {
        return Component.translatable("screens.wynntils.map.paths.lineTexture");
    }
}
