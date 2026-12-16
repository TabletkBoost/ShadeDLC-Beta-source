package dev.tabex.shadedlc.module.impl;

import dev.tabex.shadedlc.module.Category;
import dev.tabex.shadedlc.module.Module;
import dev.tabex.shadedlc.render.world.ShadeWorldVisuals3D;
import dev.tabex.shadedlc.render.world.ShadeWorldVisuals3D.EspStyle;
import dev.tabex.shadedlc.module.setting.Setting;
import dev.tabex.shadedlc.theme.ShadePalette;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public final class TargetEspModule extends Module {
    private final Setting.ModeSetting mode = addSetting(
            new Setting.ModeSetting("Style", "Visual style around active target", List.of("ShaderRing", "PngBillboard"), "ShaderRing")
    );
    private final Setting.ColorSetting color = addSetting(
            new Setting.ColorSetting("Accent", "Target ESP tint color", ShadePalette.ACCENT_START)
    );
    private final Setting.BooleanSetting showCosmetics = addSetting(
            new Setting.BooleanSetting("Highlight", "Soft pulse emphasis", true)
    );

    public TargetEspModule() {
        super("TargetESP", "Clean 3D indicator on combat target", Category.VISUALS, GLFW.GLFW_KEY_UNKNOWN);
    }

    public void render(
            ShadeWorldVisuals3D visuals,
            double tx, double feetY, double height, double tz,
            double camX, double camY, double camZ,
            float timeSec
    ) {
        if (!isEnabled()) return;
        EspStyle style = "PngBillboard".equals(mode.get()) ? EspStyle.PNG_BILLBOARD : EspStyle.SHADER_RING;
        int col = showCosmetics.get() ? color.get() : ShadePalette.TEXT_PRIMARY;
        visuals.renderTargetEsp(style, tx, feetY, height, tz, camX, camY, camZ, timeSec, col);
    }
}