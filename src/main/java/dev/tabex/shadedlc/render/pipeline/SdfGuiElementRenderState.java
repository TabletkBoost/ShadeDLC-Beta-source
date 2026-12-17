package dev.tabex.shadedlc.render.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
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

/** A deferred GUI quad shaded by the procedural SDF pipeline. */
public record SdfGuiElementRenderState(
        Matrix3x2fc pose,
        int x0, int y0, int x1, int y1,
        int colorTopLeft, int colorBottomLeft,
        int colorBottomRight, int colorTopRight,
        float radiusRatio,
        float strokeRatio,
        boolean glass,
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

    private static final RenderPipeline PLAIN_PIPELINE = RenderPipeline.builder()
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

    private static final RenderPipeline GLASS_PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("shadedlc", "pipeline/sdf_glass_shape"))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(SHADER)
            .withFragmentShader(Identifier.fromNamespaceAndPath("shadedlc", "core/sdf_glass_shape"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .build();

    public static SdfGuiElementRenderState create(
            Matrix3x2fc pose,
            int x0, int y0, int x1, int y1,
            int leftColor, int rightColor,
            float radius, float strokeWidth,
            @Nullable ScreenRectangle scissorArea
    ) {
        return createInternal(pose, x0, y0, x1, y1, leftColor, rightColor,
                radius, strokeWidth, false, scissorArea);
    }

    public static SdfGuiElementRenderState createGlass(
            Matrix3x2fc pose,
            int x0, int y0, int x1, int y1,
            int leftColor, int rightColor,
            float radius, float strokeWidth,
            @Nullable ScreenRectangle scissorArea
    ) {
        return createInternal(pose, x0, y0, x1, y1, leftColor, rightColor,
                radius, strokeWidth, true, scissorArea);
    }

    private static SdfGuiElementRenderState createInternal(
            Matrix3x2fc pose,
            int x0, int y0, int x1, int y1,
            int leftColor, int rightColor,
            float radius, float strokeWidth,
            boolean glass,
            @Nullable ScreenRectangle scissorArea
    ) {
        int width = Math.max(1, x1 - x0);
        int height = Math.max(1, y1 - y0);
        float minDimension = Math.min(width, height);

        // Store shape dimensions as ratios. The fragment shader converts them
        // back to framebuffer pixels, so GUI scale and pose transforms are handled.
        float radiusRatio = radius < 0.0F
                ? -1.0F
                : Math.max(0.0F, Math.min(0.5F, radius / minDimension));
        float strokeRatio = Math.max(0.0F, strokeWidth / minDimension);

        ScreenRectangle rectangle = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0)
                .transformMaxBounds(pose);
        ScreenRectangle clipped = scissorArea == null
                ? rectangle
                : scissorArea.intersection(rectangle);

        return new SdfGuiElementRenderState(
                pose, x0, y0, x1, y1,
                leftColor, leftColor, rightColor, rightColor,
                radiusRatio, strokeRatio, glass, scissorArea, clipped
        );
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        vertex(consumer, x0, y0, 0.0F, 0.0F, colorTopLeft);
        vertex(consumer, x0, y1, 0.0F, 1.0F, colorBottomLeft);
        vertex(consumer, x1, y1, 1.0F, 1.0F, colorBottomRight);
        vertex(consumer, x1, y0, 1.0F, 0.0F, colorTopRight);
    }

    private void vertex(VertexConsumer consumer, int x, int y, float u, float v, int color) {
        consumer.addVertexWith2DPose(pose, x, y)
                .setUv(u, v)
                .setUv3(radiusRatio, strokeRatio)
                .setColor(color);
    }

    @Override
    public RenderPipeline pipeline() {
        return glass && GlassBackdropCapture.view() != null ? GLASS_PIPELINE : PLAIN_PIPELINE;
    }

    @Override
    public TextureSetup textureSetup() {
        GpuTextureView backdrop = glass ? GlassBackdropCapture.view() : null;
        if (backdrop == null) {
            return TextureSetup.noTexture();
        }
        return TextureSetup.singleTexture(
                backdrop,
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
        );
    }
}
