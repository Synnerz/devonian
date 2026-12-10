package com.github.synnerz.devonian.utils.render

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.renderpearl.api.pipeline.BlendFunction
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.pipeline.RenderPipelines

object Render3DPipelines {
    // mc checks for "transparency" by the existence of a blend function
    // val BLEND_REPLACE = ColorTargetState(BlendFunction(BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE, BlendFactor.ZERO))
    val BLEND_REPLACE = ColorTargetState.DEFAULT
    val BLEND_TRANSPARENT = ColorTargetState(BlendFunction.TRANSLUCENT)

    // self roll our own snippets for now
    val LINES_SNIPPET = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader("core/rendertype_lines")
        .withFragmentShader("core/rendertype_lines")
        .withCull(false)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
        .withPrimitiveTopology(PrimitiveTopology.LINES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .buildSnippet()

    val DEBUG_FILLED_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withFragmentShader("core/position_color")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withCull(false)
        .withVertexShader("core/position_color")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .buildSnippet()

    val BEACON_BEAM_SNIPPET = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader("core/rendertype_beacon_beam")
        .withFragmentShader("core/rendertype_beacon_beam")
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.BLOCK)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .buildSnippet()

    val WORLD_TEXT_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withVertexShader("core/text")
        .withFragmentShader("core/text")
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withBindGroupLayout(BindGroupLayouts.FOG)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .buildSnippet()

    val LINES_OPAQUE = RenderPipeline.builder(LINES_SNIPPET)
        .withLocation("devonian/lines_opaque")
        .withCull(false)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
        .build()//.also { RenderPipelines.register(it) }

    val LINES_OPAQUE_ESP = RenderPipeline.builder(LINES_SNIPPET)
        .withLocation("devonian/lines_opaque_esp")
        .withCull(false)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, true))
        .build()//.also { RenderPipelines.register(it) }

    val LINES_TRANSLUCENT = RenderPipeline.builder(LINES_SNIPPET)
        .withLocation("devonian/lines_transparent")
        .withCull(false)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build()//.also { RenderPipelines.register(it) }

    val LINES_TRANSLUCENT_ESP = RenderPipeline.builder(LINES_SNIPPET)
        .withLocation("devonian/lines_transparent_esp")
        .withCull(false)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .build()//.also { RenderPipelines.register(it) }

    val TRIANGLES_OPAQUE = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/triangles_opaque")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .build()//.also { RenderPipelines.register(it) }

    val TRIANGLES_OPAQUE_ESP = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/triangles_opaque_esp")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, true))
        .build()//.also { RenderPipelines.register(it) }

    val TRIANGLES_TRANSLUCENT = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/triangles_translucent")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, false))
        .build()//.also { RenderPipelines.register(it) }

    val TRIANGLES_TRANSLUCENT_ESP = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/triangles_translucent_esp")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, false))
        .build()//.also { RenderPipelines.register(it) }

    val QUADS_OPAQUE = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/quads_opaque")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .build()//.also { RenderPipelines.register(it) }

    val QUADS_OPAQUE_ESP = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/quads_opaque_esp")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, true))
        .build()//.also { RenderPipelines.register(it) }

    val QUADS_TRANSLUCENT = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/quads_translucent")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, false))
        .build()//.also { RenderPipelines.register(it) }

    val QUADS_TRANSLUCENT_ESP = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation("devonian/quads_translucent_esp")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, false))
        .build()//.also { RenderPipelines.register(it) }

    val BEACON_BEAM_OPAQUE = RenderPipeline.builder(BEACON_BEAM_SNIPPET)
        .withLocation("devonian/beacon_beam_opaque")
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .build()//.also { RenderPipelines.register(it) }

    val BEACON_BEAM_OPAQUE_ESP = RenderPipeline.builder(BEACON_BEAM_SNIPPET)
        .withLocation("devonian/beacon_beam_opaque_esp")
        .withCull(true)
        .withColorTargetState(BLEND_REPLACE)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, true))
        .build()//.also { RenderPipelines.register(it) }

    val BEACON_BEAM_TRANSLUCENT = RenderPipeline.builder(BEACON_BEAM_SNIPPET)
        .withLocation("devonian/beacon_beam_translucent")
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, false))
        .build()//.also { RenderPipelines.register(it) }

    val BEACON_BEAM_TRANSLUCENT_ESP = RenderPipeline.builder(BEACON_BEAM_SNIPPET)
        .withLocation("devonian/beacon_beam_translucent_esp")
        .withCull(true)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, false))
        .build()//.also { RenderPipelines.register(it) }

    val TEXT = RenderPipeline.builder(WORLD_TEXT_SNIPPET)
        .withLocation("devonian/text")
        .withVertexShader("core/text")
        .withFragmentShader("core/text")
        .withCull(false)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN, true))
        .build()//.also { RenderPipelines.register(it) }

    val TEXT_ESP = RenderPipeline.builder(WORLD_TEXT_SNIPPET)
        .withLocation("devonian/text_esp")
        .withVertexShader("core/text")
        .withFragmentShader("core/text")
        .withCull(false)
        .withColorTargetState(BLEND_TRANSPARENT)
        .withDepthStencilState(DepthStencilState(CompareOp.NOT_EQUAL, true))
        .build()//.also { RenderPipelines.register(it) }
}