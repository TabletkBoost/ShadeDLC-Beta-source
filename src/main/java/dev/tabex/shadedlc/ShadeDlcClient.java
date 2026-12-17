
package dev.tabex.shadedlc;

import dev.tabex.shadedlc.event.EventBus;
import dev.tabex.shadedlc.render.font.LwjglMetricFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.hand.HandRenderSettings;
import dev.tabex.shadedlc.render.pipeline.Blaze3DCommandBackend;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.pipeline.GlassBackdropCapture;
import dev.tabex.shadedlc.ui.clickgui.ShadeClickScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Method;

public final class ShadeDlcClient implements ClientModInitializer {

    private static final Identifier HUD_ID =
            Identifier.fromNamespaceAndPath("shadedlc", "shade_overlay");

    private static final KeyMapping OPEN_GUI = new KeyMapping(
            "key.shadedlc.open_gui",
            InputConstants.Type.KEYBOARD,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyMapping.Category.MISC
    );

    private static ShadeDLC shade;
    private static Blaze3DCommandBackend backend;
    private static GlassRenderEngine glassEngine;

    private static ShadeFontRenderer fontShade;
    private static ShadeFontRenderer fontMono;

    private long ticks;
    private long lastTickNanos = System.nanoTime();
    private long lastFrameNanos = System.nanoTime();

    private static boolean windowBootTriggered;
    private static boolean shaderResourceProbeDone;
    private boolean keyDownLogged;
    private boolean hudRenderLogged;
    private static long lastBootFrameNanos = System.nanoTime();

    @Override
    public void onInitializeClient() {
        shade = new ShadeDLC();

        backend = new Blaze3DCommandBackend();
        glassEngine = new GlassRenderEngine(backend);

        fontShade = new LwjglMetricFontRenderer(backend, null);
        fontMono = new LwjglMetricFontRenderer(backend, null);

        shade.initRenderPipeline(backend);

        KeyMappingHelper.registerKeyMapping(OPEN_GUI);

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> GlassBackdropCapture.release());

        HudElementRegistry.addLast(
                HUD_ID,
                this::renderHud
        );
    }

    private void onClientTick(Minecraft client) {
        ticks++;

        if (!shaderResourceProbeDone) {
            Identifier vertexShader = Identifier.fromNamespaceAndPath(
                    "shadedlc", "shaders/core/sdf_shape.vsh"
            );
            Identifier fragmentShader = Identifier.fromNamespaceAndPath(
                    "shadedlc", "shaders/core/sdf_shape.fsh"
            );
            System.out.println("[ShadeDLC] Runtime shader resource probe: "
                    + vertexShader + "="
                    + client.getResourceManager().getResource(vertexShader).isPresent()
                    + ", " + fragmentShader + "="
                    + client.getResourceManager().getResource(fragmentShader).isPresent());

            String[] uiShaderNames = {
                    "kawase_downsample.frag",
                    "kawase_quad.vert",
                    "kawase_upsample.frag",
                    "sdf_glass_rect.frag",
                    "sdf_glass_rect.vert"
            };
            StringBuilder uiProbe = new StringBuilder("[ShadeDLC] UI shader resources:");
            for (String shaderName : uiShaderNames) {
                Identifier shaderId = Identifier.fromNamespaceAndPath(
                        "shadedlc", "shaders/ui/" + shaderName
                );
                uiProbe.append(' ').append(shaderName).append('=')
                        .append(client.getResourceManager().getResource(shaderId).isPresent());
            }
            System.out.println(uiProbe);
            shaderResourceProbeDone = true;
        }

        long now = System.nanoTime();

        float dt = Math.max(
                0.0f,
                Math.min(
                        (now - lastTickNanos) / 1_000_000_000.0f,
                        0.1f
                )
        );

        lastTickNanos = now;

        shade.eventBus().post(
                new EventBus.TickEvent(ticks, dt)
        );

        if (OPEN_GUI.isDown() && !keyDownLogged) {
            keyDownLogged = true;
            System.out.println("[ShadeDLC] Right Shift mapping reports isDown=true");
        } else if (!OPEN_GUI.isDown()) {
            keyDownLogged = false;
        }

        while (OPEN_GUI.consumeClick()) {
            boolean closing = client.gui.screen() instanceof ShadeClickScreen;
            System.out.println("[ShadeDLC] ClickGUI key consumed; closing=" + closing
                    + ", screenBefore=" + (client.gui.screen() == null
                    ? "null" : client.gui.screen().getClass().getName()));
            if (closing) {
                client.gui.setScreen(null);
                System.out.println("[ShadeDLC] ClickGUI close requested");
            } else {
                client.gui.setScreen(new ShadeClickScreen(
                        shade.clickGui(),
                        backend,
                        fontShade
                ));
                System.out.println("[ShadeDLC] ClickGUI screen requested; screenAfter="
                        + (client.gui.screen() == null
                        ? "null" : client.gui.screen().getClass().getName()));
            }
        }
    }

    private void renderHud(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {
        Minecraft client = Minecraft.getInstance();

        long now = System.nanoTime();

        float dt = Math.max(
                0.0f,
                Math.min(
                        (now - lastFrameNanos) / 1_000_000_000.0f,
                        0.1f
                )
        );

        lastFrameNanos = now;

        if (client.getWindow() == null) {
            return;
        }

        int framebufferWidth = Math.max(
                1,
                client.getWindow().getWidth()
        );

        int framebufferHeight = Math.max(
                1,
                client.getWindow().getHeight()
        );

        float logicalWidth = Math.max(
                1.0f,
                graphics.guiWidth()
        );

        float logicalHeight = Math.max(
                1.0f,
                graphics.guiHeight()
        );

        int fps = readFps(client);
        int pingMs = readPing(client);

        if (!hudRenderLogged) {
            hudRenderLogged = true;
            System.out.println("[ShadeDLC] HUD callback active: "
                    + logicalWidth + "x" + logicalHeight
                    + ", fps=" + fps + ", ping=" + pingMs
                    + ", screen=" + (client.gui.screen() == null
                    ? "none" : client.gui.screen().getClass().getSimpleName()));
        }

        backend.beginFrame(graphics);

        try {
            shade.onFrame(
                    glassEngine,
                    fontShade,
                    fontMono,
                    logicalWidth,
                    logicalHeight,
                    framebufferWidth,
                    framebufferHeight,
                    dt,
                    fps,
                    pingMs
            );
        } finally {
            backend.flush();
        }
    }

    private static void beginCustomLoadingOverlay() {
        if (windowBootTriggered || shade == null || glassEngine == null
                || fontShade == null || fontMono == null) {
            return;
        }

        windowBootTriggered = true;
        lastBootFrameNanos = System.nanoTime();
        shade.bootController().onWindowShown(
                glassEngine,
                fontShade,
                fontMono,
                () -> { }
        );
    }

    /** Keeps vanilla LoadingOverlay alive until Shade's replacement has completed. */
    public static boolean shouldHoldVanillaLoadingOverlay() {
        // Diagnostic build: let vanilla finish loading before probing the active resource manager.
        return false;
    }

    /**
     * Renders Shade's startup overlay in place of Minecraft's vanilla resource-loading overlay.
     * Returns true while the custom overlay owns this frame.
     */
    public static boolean renderCustomLoadingOverlay(
            GuiGraphicsExtractor graphics,
            float vanillaProgress
    ) {
        // Diagnostic build: bypass the custom SDF overlay while checking resource lookup.
        return false;
    }

    private static int readFps(Minecraft client) {
        for (String methodName :
                new String[]{"getFps", "getCurrentFps"}) {
            try {
                Method method = client.getClass()
                        .getMethod(methodName);

                Object result = method.invoke(client);

                if (result instanceof Integer value) {
                    return Math.max(0, value);
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }

        return 0;
    }

    private static int readPing(Minecraft client) {
        try {
            if (client.player == null) {
                return 0;
            }
            Object connection = client.getClass().getMethod("getConnection").invoke(client);
            if (connection == null) {
                return 0;
            }
            Object info = connection.getClass()
                    .getMethod("getPlayerInfo", java.util.UUID.class)
                    .invoke(connection, client.player.getUUID());
            if (info == null) {
                return 0;
            }
            Object latency = info.getClass().getMethod("getLatency").invoke(info);
            return latency instanceof Integer value ? Math.max(0, value) : 0;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return 0;
        }
    }

    public static ShadeDLC shade() {
        return shade;
    }

    public static Blaze3DCommandBackend backend() {
        return backend;
    }

    public static GlassRenderEngine glassEngine() {
        return glassEngine;
    }

    /** Renderer-facing hand settings; safe to query before client initialization. */
    public static HandRenderSettings handRenderSettings() {
        return shade == null
                ? HandRenderSettings.defaults()
                : shade.clickGui().handRenderSettings();
    }
}
