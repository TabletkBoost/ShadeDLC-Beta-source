package dev.tabex.shadedlc.mixin.client;

import dev.tabex.shadedlc.ShadeDlcClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow
    private float currentProgress;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void shadedlc$replaceVanillaLoadingOverlay(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {
        if (ShadeDlcClient.renderCustomLoadingOverlay(graphics, this.currentProgress)) {
            ci.cancel();
        }
    }

    @Inject(method = "isReadyToFadeOut", at = @At("HEAD"), cancellable = true)
    private void shadedlc$waitForCustomLoading(CallbackInfoReturnable<Boolean> cir) {
        if (ShadeDlcClient.shouldHoldVanillaLoadingOverlay()) {
            cir.setReturnValue(false);
        }
    }
}
