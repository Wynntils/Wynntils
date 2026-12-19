/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render.state;

import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.pipelines.MinimapStencilPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

public record MaskedGuiRenderState(
        int x0,
        int y0,
        int x1,
        int y1,
        Matrix3x2f pose,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds,
        GuiRenderState contents)
        implements PictureInPictureRenderState {
    /** Draw masked content with the returned extractor. Resume using the parent to draw outside the mask. */
    public static GuiGraphicsExtractor createMask(
            GuiGraphicsExtractor parent, Texture mask, float x, float y, float width, float height) {
        int left = Mth.floor(x);
        int top = Mth.floor(y);
        int right = Mth.ceil(x + width);
        int bottom = Mth.ceil(y + height);
        GuiRenderState contents = new GuiRenderState();
        GuiGraphicsExtractor graphics =
                new GuiGraphicsExtractor(McUtils.mc(), contents, parent.mouseX(), parent.mouseY());
        graphics.pose().translate(-left, -top);
        RenderUtils.drawTexturedRect(
                graphics,
                MinimapStencilPipeline.MASK,
                mask.identifier(),
                CommonColors.WHITE,
                x,
                y,
                width,
                height,
                0,
                0,
                mask.width(),
                mask.height(),
                mask.width(),
                mask.height());
        graphics.nextStratum();
        Matrix3x2f pose = new Matrix3x2f(parent.pose());
        ScreenRectangle scissor = parent.scissorStack.peek();
        ScreenRectangle bounds = PictureInPictureRenderState.getBounds(left, top, right, bottom, pose, scissor);
        if (bounds != null && right > left && bottom > top) {
            parent.guiRenderState.addPicturesInPictureState(
                    new MaskedGuiRenderState(left, top, right, bottom, pose, scissor, bounds, contents));
        }
        return graphics;
    }

    @Override
    public float scale() {
        return 1f;
    }
}
