package com.github.synnerz.devonian.mixin.accessor;

import com.mojang.renderpearl.backend.opengl.GlDevice;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GlDevice.class)
public interface GlDeviceAccessor {
//    @Accessor("pipelineCache")
//    Map<RenderPipeline, GlRenderPipeline> dv_getPipelineCache();
//
//    @Accessor("shaderCache")
//    Map<GlDevice.ShaderCompilationKey, GlShaderModule> dv_getShaderCache();
}
