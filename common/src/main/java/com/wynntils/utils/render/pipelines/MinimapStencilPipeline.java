/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render.pipelines;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.StencilTest;
import com.mojang.renderpearl.api.pipeline.StencilTest.Op;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiPipeline;

public final class MinimapStencilPipeline extends RenderPipeline {
    private static final Map<RenderPipeline, RenderPipeline> TESTED = new WeakHashMap<>();
    private static final StencilTest.PerFace WRITE =
            new StencilTest.PerFace(Op.KEEP, Op.REPLACE, Op.KEEP, CompareOp.ALWAYS_PASS, (byte) 1, (byte) 1, (byte) 1);
    private static final StencilTest.PerFace TEST =
            new StencilTest.PerFace(Op.KEEP, Op.KEEP, Op.KEEP, CompareOp.EQUAL, (byte) 1, (byte) 0, (byte) 1);
    public static final GuiPipeline MASK =
            GuiPipeline.of(() -> new MinimapStencilPipeline(GuiPipeline.TEXTURED.pipeline(), WRITE));

    public static RenderPipeline tested(RenderPipeline pipeline) {
        return TESTED.computeIfAbsent(pipeline, source -> new MinimapStencilPipeline(source, TEST));
    }

    private MinimapStencilPipeline(RenderPipeline source, StencilTest.PerFace face) {
        super(
                source.getLocation().withSuffix(face == WRITE ? "_mask_write" : "_mask_test"),
                source.getShaders(),
                source.getShaderDefines(),
                source.getBindGroupLayouts(),
                face == WRITE
                        ? new ColorTargetState[] {new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE)}
                        : source.getColorTargetStates().stream()
                                .map(MinimapStencilPipeline::offscreenColorTarget)
                                .toArray(ColorTargetState[]::new),
                new DepthStencilState(new StencilTest(face, face)),
                source.getPolygonMode(),
                source.isCull(),
                source.getVertexFormatBindings().toArray(VertexFormat[]::new),
                source.getPrimitiveTopology(),
                source.pushConstantSize());
    }

    private static ColorTargetState offscreenColorTarget(ColorTargetState state) {
        // Accumulate opacity for the final premultiplied blit. A translucent polygon must retain
        // the opacity of the map below it.
        if (state.blendFunction()
                .filter(CustomBlendFunction.SEMI_TRANSPARENT_BLEND_FUNCTION::equals)
                .isPresent()) {
            return new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), state.writeMask());
        }
        return state;
    }
}
