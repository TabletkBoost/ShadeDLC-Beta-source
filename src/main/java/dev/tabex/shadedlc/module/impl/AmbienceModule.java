package dev.tabex.shadedlc.module.impl;

import dev.tabex.shadedlc.module.Category;
import dev.tabex.shadedlc.module.Module;
import dev.tabex.shadedlc.render.world.ShadeWorldVisuals3D;
import dev.tabex.shadedlc.module.setting.Setting;
import dev.tabex.shadedlc.theme.ShadePalette;
import org.lwjgl.glfw.GLFW;

public final class AmbienceModule extends Module {
    private final Setting.SliderSetting density = addSetting(
            new Setting.SliderSetting("Motes", "Ambient floating particles around camera", 36.0, 8.0, 96.0, 4.0)
    );
    private final Setting.SliderSetting radius = addSetting(
            new Setting.SliderSetting("Range", "Ambient volume radius", 12.0, 4.0, 24.0, 1.0)
    );
    private final Setting.ColorSetting tint = addSetting(
            new Setting.ColorSetting("Tint", "Ambient mote color", ShadePalette.PARTICLE_TINT)
    );

    public AmbienceModule() {
        super("Ambience", "Calm atmospheric particles in world", Category.AMBIENCE, GLFW.GLFW_KEY_UNKNOWN);
        setEnabled(true);
    }

    public void render(ShadeWorldVisuals3D visuals, double camX, double camY, double camZ, float timeSec) {
        if (!isEnabled()) return;
        visuals.renderAmbience(camX, camY, camZ, density.get().intValue(), radius.get(), timeSec, tint.get());
    }
}