package dev.tabex.shadedlc.mixin.client;

import dev.tabex.shadedlc.render.pipeline.GlassBackdropCapture;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the already-blurred main target at the native GUI blur boundary.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "processBlurEffect", at = @At("RETURN"))
    private void shadedlc$captureBlurredBackdrop(CallbackInfo ci) {
        GlassBackdropCapture.capture();
    }
}
