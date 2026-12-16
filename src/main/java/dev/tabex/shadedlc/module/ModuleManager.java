package dev.tabex.shadedlc.module;

import dev.tabex.shadedlc.event.EventBus;
import dev.tabex.shadedlc.module.impl.AmbienceModule;
import dev.tabex.shadedlc.module.impl.CosmeticsModule;
import dev.tabex.shadedlc.module.impl.TargetEspModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final TargetEspModule targetEsp;
    private final CosmeticsModule cosmetics;
    private final AmbienceModule ambience;

    public ModuleManager(EventBus eventBus) {
        this.targetEsp = new TargetEspModule();
        this.cosmetics = new CosmeticsModule();
        this.ambience = new AmbienceModule();

        modules.add(targetEsp);
        modules.add(cosmetics);
        modules.add(ambience);

        eventBus.register(this);
    }

    @EventBus.Subscribe
    public void onKeyInput(EventBus.KeyInputEvent event) {
        if (event.action() != GLFW.GLFW_PRESS) return;
        for (Module mod : modules) {
            if (mod.keyCode() > GLFW.GLFW_KEY_UNKNOWN && mod.keyCode() == event.keyCode()) {
                mod.toggle();
            }
        }
    }

    public List<Module> modules() {
        return Collections.unmodifiableList(modules);
    }

    public TargetEspModule targetEsp() { return targetEsp; }
    public CosmeticsModule cosmetics() { return cosmetics; }
    public AmbienceModule ambience() { return ambience; }
}