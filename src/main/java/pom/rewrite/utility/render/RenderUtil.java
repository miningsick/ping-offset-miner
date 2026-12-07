package pom.rewrite.utility.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import io.wispforest.owo.ui.core.Color;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.OptionalDouble;

public class RenderUtil {
    public static final RenderUtil instance = new RenderUtil();

    private record LineState(VoxelShape shape, BlockPos pos, Color color, float width) { }
    private LineState renderState;
    private record HighlightState(VoxelShape shape, BlockPos pos, Color color) { }
    private HighlightState highlightState;
    private final StagedVertexBuffer stagedBuffer = new StagedVertexBuffer(() -> "pom buffer", RenderType.SMALL_BUFFER_SIZE);

    void renderOutline(LevelRenderContext context, VoxelShape shape, BlockPos pos, Color color, double lineWidth, RenderPipeline pipeline) {
        this.renderState = new LineState(shape, pos, color, (float) lineWidth);

        VertexFormat formatBinding = pipeline.getVertexFormatBinding(0);
        assert formatBinding != null;

        PrimitiveTopology primitive = pipeline.getPrimitiveTopology();
        StagedVertexBuffer.Draw draw = stagedBuffer.appendDraw(
                formatBinding,
                primitive,
                primitive == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null);

        this.render(context, draw);

        stagedBuffer.upload();

        StagedVertexBuffer.ExecuteInfo info = stagedBuffer.getExecuteInfo(draw);

        if (info != null) {
            draw(Minecraft.getInstance(), info, pipeline);
        }

        stagedBuffer.endFrame();
    }

    public void renderHighlight(LevelRenderContext context, VoxelShape shape, BlockPos pos, Color color, RenderPipeline pipeline) {
        this.highlightState = new HighlightState(shape, pos, color);
        VertexFormat formatBinding = pipeline.getVertexFormatBinding(0);
        assert formatBinding != null;

        PrimitiveTopology primitive = pipeline.getPrimitiveTopology();
        StagedVertexBuffer.Draw draw = stagedBuffer.appendDraw(
                formatBinding,
                primitive,
                primitive == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null
        );

        this.renderBox(context, draw);

        stagedBuffer.upload();

        StagedVertexBuffer.ExecuteInfo info = stagedBuffer.getExecuteInfo(draw);

        if (info != null) {
            draw(Minecraft.getInstance(), info, pipeline);
        }

        stagedBuffer.endFrame();
    }

    void renderBox(LevelRenderContext context, StagedVertexBuffer.Draw draw) {
        BlockPos pos = this.highlightState.pos;
        Color color = this.highlightState.color;

        Vec3 camera = context.levelState().cameraRenderState.pos;

        float originX = (float) (pos.getX() - camera.x);
        float originY = (float) (pos.getY() - camera.y);
        float originZ = (float) (pos.getZ() - camera.z);

        PoseStack matrices = context.poseStack();
        matrices.pushPose();
        matrices.translate(originX, originY, originZ);

        final var builder = stagedBuffer.getVertexBuilder(draw);

        this.highlightState.shape.forAllBoxes((minX,  minY, minZ, maxX, maxY, maxZ) -> renderFilledBox(
                matrices.last().pose(),
                builder,
                (float) minX, (float) minY, (float) minZ,
                (float) maxX, (float) maxY, (float) maxZ,
                color.red(), color.green(),  color.blue(),color.alpha()
        ));

        matrices.popPose();
    }

    void render(LevelRenderContext context, StagedVertexBuffer.Draw draw) {
        BlockPos pos = this.renderState.pos;

        Vec3 camera = context.levelState().cameraRenderState.pos;

        float originX = (float) (pos.getX() - camera.x);
        float originY = (float) (pos.getY() - camera.y);
        float originZ = (float) (pos.getZ() - camera.z);

        PoseStack matrices = context.poseStack();
        matrices.pushPose();
        matrices.translate(originX, originY, originZ);

        final var builder = stagedBuffer.getVertexBuilder(draw);

        this.renderState.shape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> {
           Vector3f start = new Vector3f((float) minX, (float) minY, (float) minZ);
           Vector3f end = new Vector3f((float) maxX, (float) maxY, (float) maxZ);
            renderLine(builder, matrices.last().pose(), start, end, this.renderState.color, (float) (this.renderState.width / 100));

        });
        matrices.popPose();
    }

    private void draw(Minecraft client, StagedVertexBuffer.ExecuteInfo info, RenderPipeline pipeline) {
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy());

        RenderTarget mainTarget = client.gameRenderer.mainRenderTarget();
        GpuTextureView colorTexture = mainTarget.getColorTextureView();

        assert colorTexture != null;

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass renderPass = encoder.createRenderPass(() ->
                        "ping-offset-miner overlay",
                        colorTexture,
                        Optional.empty(),
                        mainTarget.getDepthTextureView(),
                        OptionalDouble.empty()
                )) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));

            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);

            renderPass.setVertexBuffer(0, info.vertexBuffer().slice());
            renderPass.setIndexBuffer(info.indexBuffer(), info.indexType());

            renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        }
        encoder.submit();
    }

    public void close() {
        stagedBuffer.close();
    }

    private void renderLine(VertexConsumer buffer, Matrix4f matrix, Vector3f start, Vector3f end, Color color, float width) {

        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();

        Vector3f lineDir = new Vector3f(end).sub(start).normalize();

        Vector3f toCamera = new Vector3f(0, 0, 1).rotate(camera.rotation());

        Vector3f side = new Vector3f(lineDir).cross(toCamera);

        if (side.lengthSquared() < 0.001f) {
            Vector3f cameraUp = new Vector3f(0, 1, 0).rotate(camera.rotation());
            side = new Vector3f(lineDir).cross(cameraUp);
        }

        side.normalize().mul(width / 2f);

        float r = color.red();
        float g = color.green();
        float b = color.blue();
        float a = color.alpha();

        buffer.addVertex(matrix, start.x() + side.x(), start.y() + side.y(), start.z() + side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, start.x() - side.x(), start.y() - side.y(), start.z() - side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, end.x() - side.x(), end.y() - side.y(), end.z() - side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, end.x() + side.x(), end.y() + side.y(), end.z() + side.z()).setColor(r, g, b, a);

        buffer.addVertex(matrix, end.x() + side.x(), end.y() + side.y(), end.z() + side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, end.x() - side.x(), end.y() - side.y(), end.z() - side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, start.x() - side.x(), start.y() - side.y(), start.z() - side.z()).setColor(r, g, b, a);
        buffer.addVertex(matrix, start.x() + side.x(), start.y() + side.y(), start.z() + side.z()).setColor(r, g, b, a);
    }
    private void renderFilledBox(Matrix4fc positionMatrix, VertexConsumer buffer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float red, float green, float blue, float alpha) {
        // Front Face
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);

        // Back face
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);

        // Left face
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);

        // Right face
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);

        // Top face
        buffer.addVertex(positionMatrix, minX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, maxY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, maxY, minZ).setColor(red, green, blue, alpha);

        // Bottom face
        buffer.addVertex(positionMatrix, minX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, minZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, maxX, minY, maxZ).setColor(red, green, blue, alpha);
        buffer.addVertex(positionMatrix, minX, minY, maxZ).setColor(red, green, blue, alpha);
    }
}