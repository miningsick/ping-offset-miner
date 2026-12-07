package pom.rewrite.utility.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

import static pom.rewrite.PingOffsetMinerClient.MOD_ID;

public class CustomPipelines {
    private static final DepthStencilState TEST_DEPTH =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1.0F, 1.0F);
    private static final DepthStencilState IGNORE_DEPTH =
            new DepthStencilState(CompareOp.ALWAYS_PASS, false);

    private static final RenderPipeline HIGHLIGHT_DEPTH = create("debug_filled_box_depth", TEST_DEPTH, true);
    private static final RenderPipeline HIGHLIGHT_NO_DEPTH = create("debug_filled_box_no_depth", IGNORE_DEPTH, false);
    private static final RenderPipeline OUTLINE_DEPTH = create("debug_lines_render_depth", TEST_DEPTH, false);
    private static final RenderPipeline OUTLINE_NO_DEPTH = create("debug_lines_render_no_depth", IGNORE_DEPTH, false);

    private static RenderPipeline create(String name, DepthStencilState depth, boolean cull) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/" + name))
                .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(depth)
                .withCull(cull)
                .build();
    }

    public static RenderPipeline getHighlight(boolean depth) {
        return depth ? HIGHLIGHT_DEPTH : HIGHLIGHT_NO_DEPTH;
    }

    public static RenderPipeline getOutline(boolean depth) {
        return depth ? OUTLINE_DEPTH : OUTLINE_NO_DEPTH;
    }
}
