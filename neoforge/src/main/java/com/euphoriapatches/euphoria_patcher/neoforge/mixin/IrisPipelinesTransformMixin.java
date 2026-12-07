package com.euphoriapatches.euphoria_patcher.neoforge.mixin;

import com.euphoriapatches.euphoria_patcher.integration.shadertransform.ModernShaderTransformBackend;
import com.euphoriapatches.euphoria_patcher.logging.EuphoriaLogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.euphoriapatches.euphoria_patcher.neoforge.mixin.EuphoriaMixinPlugin.IRIS_PIPELINES_CLASS;

// Gives modded RenderPipelines that Iris doesn't know the shader pack program of the matching vanilla pipeline
@Pseudo
@Mixin(targets = IRIS_PIPELINES_CLASS, remap = false)
public class IrisPipelinesTransformMixin {

    @Unique
    private static boolean euphoriaPatcher$failed;

    @Inject(method = "getPipeline", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void euphoriaPatcher$transformPipeline(@Coerce Object irisPipeline, @Coerce Object pipeline, CallbackInfoReturnable<Object> cir) {
        euphoriaPatcher$transform(irisPipeline, pipeline, cir);
    }

    @Inject(method = {
            // RenderPipeline moved package on 26.3 and moved back on 26.4
            "getPipeline(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;",
            "getPipeline(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;"}, at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void euphoriaPatcher$transformPhasePipeline(@Coerce Object irisPipeline, @Coerce Object pipeline, @Coerce Object phase, CallbackInfoReturnable<Object> cir) {
        euphoriaPatcher$transform(irisPipeline, pipeline, cir);
    }

    @Unique
    private static void euphoriaPatcher$transform(Object irisPipeline, Object pipeline, CallbackInfoReturnable<Object> cir) {
        if (euphoriaPatcher$failed || cir.getReturnValue() != null) {
            return;
        }
        try {
            Object shaderKey = ModernShaderTransformBackend.resolveKey(irisPipeline, pipeline);
            if (shaderKey != null) {
                cir.setReturnValue(shaderKey);
            }
        } catch (Throwable t) {
            euphoriaPatcher$failed = true;
            try {
                EuphoriaLogger.debugLog("[IrisPipelinesTransformMixin] Shader transforming disabled after an error: " + t);
            } catch (Throwable ignored) {
            }
        }
    }
}
