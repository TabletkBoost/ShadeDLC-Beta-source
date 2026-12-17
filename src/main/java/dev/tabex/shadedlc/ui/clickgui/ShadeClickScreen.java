package dev.tabex.shadedlc.ui.clickgui;

import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.pipeline.Blaze3DCommandBackend;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.pipeline.GlassBackdropCapture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Input-owning Minecraft screen for the custom deferred Shade ClickGUI.
 * The world remains visible behind the translucent interface.
 */
public final class ShadeClickScreen extends Screen {

    private final ShadeClickGui clickGui;
    private final Blaze3DCommandBackend backend;
    private final GlassRenderEngine renderer;
    private final ShadeFontRenderer fonts;
    private long lastFrameNanos = System.nanoTime();
    private boolean firstRenderLogged;

    public ShadeClickScreen(
            ShadeClickGui clickGui,
            Blaze3DCommandBackend backend,
            ShadeFontRenderer fonts
    ) {
        super(Component.literal("ShadeDLC"));
        this.clickGui = clickGui;
        this.backend = backend;
        this.renderer = new GlassRenderEngine(backend);
        this.fonts = fonts;
        this.clickGui.setOpen(true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        // Allocate and seed the stable texture before GuiRenderer prepares its draw list.
        // GameRendererMixin refreshes the same texture after the native blur barrier.
        GlassBackdropCapture.capture();

        // Match vanilla 26.3 menu-screen extraction: request the native blur
        // barrier first, then add the standard subtle menu darkening layer.
        // The blur strength follows the user's Video Settings option.
        // This is full-background blur, not per-panel Dual Kawase yet.
        extractBlurredBackground(graphics);
        extractMenuBackground(graphics);
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (!firstRenderLogged) {
            firstRenderLogged = true;
            System.out.println("[ShadeDLC] ClickGUI first render: "
                    + width + "x" + height
                    + ", backend=" + backend.getClass().getSimpleName()
                    + ", fonts=" + (fonts == null ? "null" : fonts.getClass().getSimpleName()));
        }

        long now = System.nanoTime();
        float dt = Math.max(0.0f, Math.min(
                (now - lastFrameNanos) / 1_000_000_000.0f,
                0.1f
        ));
        lastFrameNanos = now;

        backend.beginFrame(graphics);
        try {
            clickGui.render(
                    renderer,
                    fonts,
                    width,
                    height,
                    mouseX,
                    mouseY,
                    dt
            );
        } finally {
            backend.flush();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int button = toGuiButton(event.button());
        if (button >= 0 && clickGui.mouseClicked(
                event.x(), event.y(), button, width, height, fonts
        )) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = toGuiButton(event.button());
        if (button >= 0) {
            clickGui.mouseReleased(event.x(), event.y(), button);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        int button = toGuiButton(event.button());
        if (button >= 0) {
            clickGui.mouseDragged(event.x(), event.y(), button);
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double scrollX,
            double scrollY
    ) {
        if (scrollY != 0.0
                && clickGui.mouseScrolled(mouseX, mouseY, scrollY, width, height)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Give focused GUI controls (search and keybind capture) first chance
        // to consume Escape before treating it as a screen-close request.
        if (clickGui.keyPressed(event.key())) {
            return true;
        }
        if (event.isEscape()) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (clickGui.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void removed() {
        GlassBackdropCapture.release();
        super.removed();
    }

    @Override
    public void onClose() {
        clickGui.setOpen(false);
        super.onClose();
    }

    private static int toGuiButton(int button) {
        return switch (button) {
            case 0, 1, 2 -> button;
            default -> -1;
        };
    }
}
