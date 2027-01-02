/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.wynntils.utils.render.pipelines.MinimapStencilPipeline;
import com.wynntils.utils.render.state.MaskedGuiRenderState;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class MaskedGuiRenderer extends PictureInPictureRenderer<MaskedGuiRenderState> {
    // AMD GPUs do not support D24_UNORM_S8_UINT on Vulkan, which silently breaks the stencil test
    private static final GpuFormat DEPTH_STENCIL_FORMAT = GpuFormat.D32_FLOAT_S8_UINT;
    private static final RenderPassLayout LAYOUT =
            RenderPassLayout.simple("Masked GUI", GpuFormat.RGBA8_UNORM, DEPTH_STENCIL_FORMAT);
    private final Projection projection = new Projection();
    private final ProjectionMatrixBuffer projectionBuffer = new ProjectionMatrixBuffer("Masked GUI projection");
    private final StagedVertexBuffer vertices = new StagedVertexBuffer(() -> "Masked GUI vertices", 65536);
    private TextureTarget target;

    @Override
    public void prepare(
            MaskedGuiRenderState state, GuiRenderState gui, FeatureRenderDispatcher dispatcher, int guiScale) {
        int width = state.x1() - state.x0();
        int height = state.y1() - state.y0();
        if (target == null) {
            target = new TextureTarget(
                    getTextureLabel(),
                    width * guiScale,
                    height * guiScale,
                    GpuFormat.RGBA8_UNORM,
                    DEPTH_STENCIL_FORMAT);
        } else if (target.width != width * guiScale || target.height != height * guiScale) {
            target.resize(width * guiScale, height * guiScale);
        }

        List<Batch> batches = buildBatches(state.contents());
        vertices.upload();

        for (Batch batch : batches) {
            vertices.requestIndexCount(batch.draw());
        }

        RenderSystem.resizeAllAutoStorageIndexBuffers();
        projection.setupOrtho(1000f, 11000f, width, height, true);
        GpuBufferSlice matrix = projectionBuffer.getBuffer(projection);
        GpuBufferSlice transform =
                RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f().translation(0, 0, -11000f));

        RenderPassDescriptor.Builder descriptor = RenderPassDescriptor.builder(() -> "Masked GUI", LAYOUT);
        descriptor.withAttachment(target.getColorTextureView(), new Vector4f(0f, 0f, 0f, 0f));
        descriptor.withAttachmentDontStore(target.getDepthTextureView(), 1f, (byte) 0);

        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(descriptor.build())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("Projection", matrix);
            pass.setUniform("DynamicTransforms", transform);

            for (Batch batch : batches) {
                StagedVertexBuffer.ExecuteInfo mesh = vertices.getExecuteInfo(batch.draw());
                if (mesh == null) continue;

                RenderPipeline pipeline = batch.pipeline() == MinimapStencilPipeline.MASK.pipeline()
                        ? batch.pipeline()
                        : MinimapStencilPipeline.tested(batch.pipeline());
                pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
                TextureSetup tex = batch.texture();
                if (tex.texure0() != null) {
                    pass.setUniform("Sampler0", tex.texure0(), tex.sampler0());
                }
                if (tex.texure1() != null) {
                    pass.setUniform("Sampler1", tex.texure1(), tex.sampler1());
                }
                if (tex.texure2() != null) {
                    pass.setUniform("Sampler2", tex.texure2(), tex.sampler2());
                }
                if (batch.scissor() == null) {
                    pass.disableScissor();
                } else {
                    ScreenRectangle clip = batch.scissor().intersection(new ScreenRectangle(0, 0, width, height));
                    if (clip == null) continue;

                    pass.enableScissor(
                            clip.left() * guiScale,
                            (height - clip.bottom()) * guiScale,
                            clip.width() * guiScale,
                            clip.height() * guiScale);
                }

                pass.setVertexBuffer(0, mesh.vertexBuffer().slice());
                pass.setIndexBuffer(mesh.indexBuffer(), mesh.indexType());
                pass.drawIndexed(mesh.indexCount(), 1, mesh.firstIndex(), mesh.baseVertex(), 0);
            }
        } finally {
            vertices.endDraw();
            vertices.endFrame();
        }

        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        gui.addBlitToCurrentLayer(new BlitRenderState(
                GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                TextureSetup.singleTexture(target.getColorTextureView(), sampler),
                state.pose(),
                state.x0(),
                state.y0(),
                state.x1(),
                state.y1(),
                0,
                1,
                1,
                0,
                -1,
                state.scissorArea(),
                state.bounds()));
    }

    private List<Batch> buildBatches(GuiRenderState contents) {
        contents.forEachText(text -> text.ensurePrepared().visit(new Font.GlyphVisitor() {
            @Override
            public void acceptRenderable(TextRenderable glyph) {
                contents.addGlyphToCurrentLayer(new GlyphRenderState(text.pose, glyph, text.scissor));
            }
        }));

        List<Batch> batches = new ArrayList<>();
        contents.forEachElement(
                element -> {
                    RenderPipeline pipeline = element.pipeline().pipeline();
                    Batch batch = batches.isEmpty() ? null : batches.getLast();
                    if (batch == null
                            || batch.pipeline() != pipeline
                            || !batch.texture().equals(element.textureSetup())
                            || !Objects.equals(batch.scissor(), element.scissorArea())) {
                        StagedVertexBuffer.Draw draw = vertices.appendDraw(
                                pipeline.getVertexFormatBinding(0), pipeline.getPrimitiveTopology());
                        batch = new Batch(draw, pipeline, element.textureSetup(), element.scissorArea());
                        batches.add(batch);
                    }
                    element.buildVertices(vertices.getVertexBuilder(batch.draw()));
                },
                GuiRenderState.TraverseRange.ALL);

        return batches;
    }

    @Override
    public Class<MaskedGuiRenderState> getRenderStateClass() {
        return MaskedGuiRenderState.class;
    }

    @Override
    protected String getTextureLabel() {
        return "Masked GUI";
    }

    @Override
    protected void renderToTexture(MaskedGuiRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        // prepare() submits the 2D elements directly to the stencil pass.
    }

    @Override
    public void close() {
        if (target != null) {
            target.destroyBuffers();
        }

        vertices.close();
        projectionBuffer.close();

        super.close();
    }

    private record Batch(
            StagedVertexBuffer.Draw draw, RenderPipeline pipeline, TextureSetup texture, ScreenRectangle scissor) {}
}
