package dev.tabex.shadedlc.render.pipeline;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderTarget;
import dev.tabex.shadedlc.ui.clickgui.ShadeClickScreen;

/**
 * Owns a copy of the main color target immediately after Minecraft's native
 * GUI blur pass. The copy avoids sampling from the active render attachment.
 *
 * <p>The view is intentionally exposed as a renderer resource only; the
 * glass-panel pipeline will bind it in a later pass.</p>
 */
public final class GlassBackdropCapture {
    private static GpuTexture texture;
    private static GpuTextureView view;
    private static int width;
    private static int height;

    private GlassBackdropCapture() {}

    public static void capture() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || !(client.gui.screen() instanceof ShadeClickScreen)) {
            return;
        }

        RenderTarget target = client.gameRenderer.mainRenderTarget();
        GpuTexture source = target.getColorTexture();
        int nextWidth = Math.max(1, target.width);
        int nextHeight = Math.max(1, target.height);

        if (texture == null || width != nextWidth || height != nextHeight
                || texture.getFormat() != source.getFormat()) {
            release();
            texture = RenderSystem.getDevice().createTexture(
                    "ShadeDLC blurred GUI backdrop",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    source.getFormat(),
                    nextWidth,
                    nextHeight,
                    1,
                    1
            );
            view = RenderSystem.getDevice().createTextureView(texture);
            width = nextWidth;
            height = nextHeight;
        }

        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                source,
                texture,
                0,
                0,
                0,
                0,
                0,
                nextWidth,
                nextHeight
        );
    }

    public static GpuTextureView view() {
        return view;
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }

    public static void release() {
        if (view != null) {
            view.close();
            view = null;
        }
        if (texture != null) {
            texture.close();
            texture = null;
        }
        width = 0;
        height = 0;
    }
}
