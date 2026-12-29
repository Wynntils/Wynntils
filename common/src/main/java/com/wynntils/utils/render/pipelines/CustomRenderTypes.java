/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render.pipelines;

import com.wynntils.utils.render.Texture;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class CustomRenderTypes {
    public static final RenderType RANGE_QUAD = RenderTypes.beaconBeam(Texture.WHITE_PIXEL.identifier(), true);

    public static final RenderType PLAYER_PING_QUAD = RenderTypes.textSeeThrough(Texture.WHITE_PIXEL.identifier());

    public static RenderType playerPingIcon(Identifier texture) {
        return RenderTypes.textSeeThrough(texture);
    }
}
