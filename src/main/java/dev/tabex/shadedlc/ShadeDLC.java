package dev.tabex.shadedlc;

import dev.tabex.shadedlc.event.EventBus;
import dev.tabex.shadedlc.module.Module;
import dev.tabex.shadedlc.module.ModuleManager;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.world.ShadeWorldVisuals3D;
import dev.tabex.shadedlc.ui.boot.ShadeWindowBootController;
import dev.tabex.shadedlc.ui.clickgui.ShadeClickGui;
import dev.tabex.shadedlc.ui.hud.WatermarkHud;
import java.util.List;

public final class ShadeDLC {
    public static final String CLIENT_NAME = "Shade";
    public static final String EDITION_BADGE = "DLC";

    private final EventBus eventBus = new EventBus();
    private final ModuleManager moduleManager;
    private final ShadeWindowBootController bootController = new ShadeWindowBootController();
    private final WatermarkHud watermarkHud = new WatermarkHud();
    private final ShadeClickGui clickGui;
    private ShadeWorldVisuals3D worldVisuals;

    private float uptimeSeconds = 0.0f;

    public ShadeDLC() {
        this.moduleManager = new ModuleManager(eventBus);
        List<Module> moduleList = moduleManager.modules();
        this.clickGui = new ShadeClickGui(moduleList);
    }

    public void initRenderPipeline(GlassRenderEngine.ShaderCommandBackend backend) {
        this.worldVisuals = new ShadeWorldVisuals3D(backend);
    }

    public void onFrame(
            GlassRenderEngine gfx,
            ShadeFontRenderer fontShade,
            ShadeFontRenderer fontMono,
            float logicalW,
            float logicalH,
            int fbW,
            int fbH,
            float deltaTimeSec,
            int fps,
            int pingMs
    ) {
        float dt = Math.max(0.0f, Math.min(deltaTimeSec, 0.1f));
        uptimeSeconds += dt;

        if (bootController.isBlockingWindow()) {
            bootController.renderFrame(gfx, fontShade, fontMono, logicalW, logicalH, fbW, fbH);
            return;
        }

        watermarkHud.render(gfx, fontShade, fps, pingMs);

        if (clickGui.isOpen()) {
            clickGui.render(gfx, fontShade, (int) logicalW, (int) logicalH, 0.0, 0.0, dt);
        }
    }

    public EventBus eventBus() { return eventBus; }
    public ModuleManager moduleManager() { return moduleManager; }
    public ShadeWindowBootController bootController() { return bootController; }
    public WatermarkHud watermarkHud() { return watermarkHud; }
    public ShadeClickGui clickGui() { return clickGui; }
    public ShadeWorldVisuals3D worldVisuals() { return worldVisuals; }
    public float uptimeSeconds() { return uptimeSeconds; }
}