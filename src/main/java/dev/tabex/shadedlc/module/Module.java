package dev.tabex.shadedlc.module;

import dev.tabex.shadedlc.render.anim.AnimatedValue;
import dev.tabex.shadedlc.module.setting.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    private final String name;
    private final String subtitle;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();

    private boolean enabled;
    private boolean expanded;
    private int keyCode;

    private final AnimatedValue toggleAnim = new AnimatedValue(0f, 14f);
    private final AnimatedValue expandAnim = new AnimatedValue(0f, 14f);

    protected Module(String name, String subtitle, Category category, int defaultKey) {
        this.name = name;
        this.subtitle = subtitle;
        this.category = category;
        this.keyCode = defaultKey;
    }

    public <T extends Setting<?>> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting<?>> settings() {
        return Collections.unmodifiableList(settings);
    }

    public float getSettingsPanelHeight() {
        float h = 8f; // top + bottom inner padding
        for (Setting<?> s : settings) {
            if (!s.isVisible()) continue;
            if (s instanceof Setting.ModeSetting mode) {
                h += 42f; // label + pill row
            } else if (s instanceof Setting.ColorSetting) {
                h += 28f; // label + swatch strip
            } else {
                h += 24f; // boolean, slider, bind row
            }
        }
        return Math.max(24f, h);
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean state) {
        if (this.enabled == state) return;
        this.enabled = state;
        this.toggleAnim.setTarget(state ? 1f : 0f);
        if (state) onEnable(); else onDisable();
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
        this.expandAnim.setTarget(expanded ? 1f : 0f);
    }

    protected void onEnable() {}
    protected void onDisable() {}

    public String name() { return name; }
    public String subtitle() { return subtitle; }
    public Category category() { return category; }
    public boolean isEnabled() { return enabled; }
    public boolean isExpanded() { return expanded; }
    public int keyCode() { return keyCode; }
    public void setKeyCode(int keyCode) { this.keyCode = keyCode; }
    public AnimatedValue toggleAnim() { return toggleAnim; }
    public AnimatedValue expandAnim() { return expandAnim; }
}