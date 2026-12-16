package dev.tabex.shadedlc.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class EventBus {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface Subscribe {
        int priority() default 0;
    }

    public static abstract class CancellableEvent {
        private boolean cancelled = false;

        public boolean isCancelled() {
            return cancelled;
        }

        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }

    private record ListenerEntry(Object owner, Method method, int priority, Class<?> eventType) {}

    private final Map<Class<?>, List<ListenerEntry>> listeners = new ConcurrentHashMap<>();

    public void register(Object owner) {
        if (owner == null) return;
        for (Method method : owner.getClass().getDeclaredMethods()) {
            Subscribe sub = method.getAnnotation(Subscribe.class);
            if (sub == null || method.getParameterCount() != 1) continue;
            method.setAccessible(true);
            Class<?> eventType = method.getParameterTypes()[0];
            List<ListenerEntry> list = listeners.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>());
            list.add(new ListenerEntry(owner, method, sub.priority(), eventType));
            list.sort(Comparator.comparingInt(ListenerEntry::priority).reversed());
        }
    }

    public void unregister(Object owner) {
        if (owner == null) return;
        listeners.values().forEach(list -> list.removeIf(entry -> entry.owner() == owner));
    }

    public <T> T post(T event) {
        if (event == null) return null;
        List<ListenerEntry> list = listeners.get(event.getClass());
        if (list == null || list.isEmpty()) return event;
        for (ListenerEntry entry : list) {
            try {
                entry.method().invoke(entry.owner(), event);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("Event dispatch failed for " + event.getClass().getName(), ex);
            }
        }
        return event;
    }

    public record TickEvent(long tickCount, float deltaTimeSec) {}

    public record KeyInputEvent(int keyCode, int scanCode, int action, int modifiers) {}

    public record Render2DEvent(
            float deltaTimeSec,
            float logicalWidth,
            float logicalHeight,
            int fbWidth,
            int fbHeight,
            double mouseX,
            double mouseY,
            int fps,
            int pingMs
    ) {}

    public record Render3DEvent(
            float deltaTimeSec,
            float timeSec,
            double camX,
            double camY,
            double camZ,
            float yawDeg,
            float pitchDeg,
            float fovDeg,
            float aspect
    ) {}
}