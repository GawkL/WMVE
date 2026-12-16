package ru.tempelstudio.WMVE.custom.Render;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import ru.tempelstudio.WMVE.WMVE;

public final class WMVERenderPipelines {
    public static final RenderPipeline DOUBLE_SIDED_TRANSLUCENT_PARTICLE =
            RenderPipelines.register(
                    RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                            .withLocation(
                                    Identifier.fromNamespaceAndPath(
                                            WMVE.MOD_ID,
                                            "pipeline/double_sided_translucent_particle"
                                    )
                            )
                            .withColorTargetState(
                                    new ColorTargetState(BlendFunction.TRANSLUCENT)
                            )
                            .withDepthStencilState(
                                    new DepthStencilState(CompareOp.ALWAYS_PASS, false)
                            )
                            .withCull(false)
                            .build()
            );
}
