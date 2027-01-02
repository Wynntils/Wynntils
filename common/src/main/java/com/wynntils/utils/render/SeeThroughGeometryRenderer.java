/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.TranslucentSubmit;
import net.minecraft.client.renderer.rendertype.RenderType;

// Vanilla draws translucent custom geometry in the order-independent transparency pass when improved transparency is
// enabled, which crashes for see-through render types as they have no pipelines for it. This draws it together with
// see-through name tags instead.
public final class SeeThroughGeometryRenderer extends RenderTypeFeatureRenderer<SeeThroughGeometryRenderer.Submit> {
    public static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("Wynntils See Through Geometry");

    public static void submit(
            SubmitNodeCollector submitNodeCollector,
            PoseStack poseStack,
            RenderType renderType,
            float distanceToCamera,
            SubmitNodeCollector.CustomGeometryRenderer geometryRenderer) {
        ((SubmitNodeStorage) submitNodeCollector)
                .seeThrough()
                .submit(new Submit(
                        poseStack.last().copy(), renderType, distanceToCamera * distanceToCamera, geometryRenderer));
    }

    @Override
    protected void buildGroup(FeatureFrameContext context, List<Submit> submits) {
        for (Submit submit : submits) {
            submit.geometryRenderer().render(submit.pose(), getVertexBuilder(submit.renderType()));
        }
    }

    public record Submit(
            PoseStack.Pose pose,
            RenderType renderType,
            float distanceToCameraSq,
            SubmitNodeCollector.CustomGeometryRenderer geometryRenderer)
            implements TranslucentSubmit {
        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }
}
