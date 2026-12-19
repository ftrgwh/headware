package com.headware.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

final class HeadwareRenderType {
    private HeadwareRenderType() {
    }

    static RenderType create() {
        RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withLocation("pipeline/headware_ears")
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(
                        new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
                .build();
        return RenderType.create("headware_ears",
                RenderSetup.nonOitBuilder(pipeline).sortOnUpload().createRenderSetup());
    }
}
