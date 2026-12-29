/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.mc.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class PlayerNameDisplaySubmitEvent extends EntityNameDisplaySubmitEvent {
    public PlayerNameDisplaySubmitEvent(
            AvatarRenderState avatarRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState) {
        super(avatarRenderState, poseStack, submitNodeCollector, cameraRenderState);
    }
}
