package dev.tabex.shadedlc.module.impl;

import dev.tabex.shadedlc.module.Category;
import dev.tabex.shadedlc.module.Module;
import dev.tabex.shadedlc.render.world.ShadeWorldVisuals3D;
import dev.tabex.shadedlc.module.setting.Setting;
import dev.tabex.shadedlc.theme.ShadePalette;
import org.lwjgl.glfw.GLFW;

public final class CosmeticsModule extends Module {
    private final Setting.SliderSetting orbs = addSetting(
            new Setting.SliderSetting("Orbs", "Orbiting 3D accents around player", 3.0, 1.0, 8.0, 1.0)
    );
    private final Setting.SliderSetting radius = addSetting(
            new Setting.SliderSetting("Radius", "Orbit radius in blocks", 0.85, 0.40, 1.60, 0.05)
    );
    private final Setting.ColorSetting tint = addSetting(
            new Setting.ColorSetting("Color", "Cosmetic glow color", ShadePalette.ACCENT_END)
    );

    public CosmeticsModule() {
        super("Cosmetics", "Subtle orbiting 3D player accents", Category.VISUALS, GLFW.GLFW_KEY_UNKNOWN);
        setEnabled(true);
    }

    public void render(
            ShadeWorldVisuals3D visuals,
            double px, double py, double pz,
            double camX, double camY, double camZ,
            float timeSec
    ) {
        if (!isEnabled()) return;
        visuals.renderCosmetics(px, py, pz, camX, camY, camZ, orbs.get().intValue(), radius.get(), timeSec, tint.get());
    }
}