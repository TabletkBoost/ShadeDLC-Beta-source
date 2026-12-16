package dev.tabex.shadedlc.render.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

import org.jspecify.annotations.Nullable;

/**
 * One deferred, shader-backed quad for a procedural SDF shape.
 *
 * UV0 carries normalized local coordinates. UV3 carries the corner radius
 * (negative values select a circle) and is deliberately kept as two floats,
 * rather than packed into the normalized normal attribute.
 */
public record SdfGuiElementRenderState(
        Matrix3x2fc pose,
        int x0,
        int y0,
        int x1,
        int y1,
        int colorTopLeft,
        int colorBottomLeft,
        int colorBottomRight,
        int colorTopRight,
        float radius,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {

    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .addAttribute("UV0", GpuFormat.RG32_FLOAT)
            .addAttribute("UV3", GpuFormat.RG32_FLOAT)
            .build();

    private static final Identifier SHADER =
            Identifier.fromNamespaceAndPath("shadedlc", "core/sdf_shape");

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("shadedlc", "pipeline/sdf_shape"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(SHADER)
            .withFragmentShader(SHADER)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .build();

    public static SdfGuiElementRenderState create(
            Matrix3x2fc pose,
            int x0,
            int y0,
            int x1,
            int y1,
            int leftColor,
            int rightColor,
            float radius,
            @Nullable ScreenRectangle scissorArea
    ) {
        ScreenRectangle rectangle = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0)
                .transformMaxBounds(pose);
        ScreenRectangle clipped = scissorArea == null
                ? rectangle
                : scissorArea.intersection(rectangle);

        return new SdfGuiElementRenderState(
                pose,
                x0, y0, x1, y1,
                leftColor, leftColor, rightColor, rightColor,
                radius,
                scissorArea,
                clipped
        );
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        consumer.addVertexWith2DPose(this.pose, this.x0, this.y0)
                .setUv(0.0F, 0.0F)
                .setUv3(this.radius, 0.0F)
                .setColor(this.colorTopLeft);
        consumer.addVertexWith2DPose(this.pose, this.x0, this.y1)
                .setUv(0.0F, 1.0F)
                .setUv3(this.radius, 0.0F)
                .setColor(this.colorBottomLeft);
        consumer.addVertexWith2DPose(this.pose, this.x1, this.y1)
                .setUv(1.0F, 1.0F)
                .setUv3(this.radius, 0.0F)
                .setColor(this.colorBottomRight);
        consumer.addVertexWith2DPose(this.pose, this.x1, this.y0)
                .setUv(1.0F, 0.0F)
                .setUv3(this.radius, 0.0F)
                .setColor(this.colorTopRight);
    }

    @Override
    public RenderPipeline pipeline() {
        return PIPELINE;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }
}
