package dev.tabex.shadedlc.module.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public abstract class Setting<T> {
    public static final int KEY_UNKNOWN = -1;

    private final String name;
    private final String description;
    private final BooleanSupplier visibleWhen;
    private final List<Consumer<T>> listeners = new ArrayList<>();
    private T value;

    protected Setting(String name, String description, T defaultValue, BooleanSupplier visibleWhen) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = description != null ? description : "";
        this.value = defaultValue;
        this.visibleWhen = visibleWhen != null ? visibleWhen : () -> true;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public boolean isVisible() {
        return visibleWhen.getAsBoolean();
    }

    public T get() {
        return value;
    }

    public void set(T newValue) {
        T normalized = normalizeValue(newValue);
        if (Objects.equals(this.value, normalized)) {
            return;
        }
        this.value = normalized;
        for (Consumer<T> listener : listeners) {
            listener.accept(this.value);
        }
    }

    public Setting<T> onChange(Consumer<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
        return this;
    }

    protected T normalizeValue(T candidate) {
        return candidate;
    }

    public static final class BooleanSetting extends Setting<Boolean> {
        public BooleanSetting(String name, String description, boolean defaultValue) {
            super(name, description, defaultValue, null);
        }

        public BooleanSetting(String name, String description, boolean defaultValue, BooleanSupplier visibleWhen) {
            super(name, description, defaultValue, visibleWhen);
        }

        public void toggle() {
            set(!Boolean.TRUE.equals(get()));
        }

        @Override
        protected Boolean normalizeValue(Boolean candidate) {
            return candidate != null ? candidate : Boolean.FALSE;
        }
    }

    public static final class SliderSetting extends Setting<Double> {
        private final double min;
        private final double max;
        private final double step;

        public SliderSetting(String name, String description, double defaultValue, double min, double max, double step) {
            super(name, description, clampAndSnap(defaultValue, min, max, step), null);
            this.min = Math.min(min, max);
            this.max = Math.max(min, max);
            this.step = Math.max(0.0, step);
            set(defaultValue);
        }

        public SliderSetting(
                String name,
                String description,
                double defaultValue,
                double min,
                double max,
                double step,
                BooleanSupplier visibleWhen
        ) {
            super(name, description, clampAndSnap(defaultValue, min, max, step), visibleWhen);
            this.min = Math.min(min, max);
            this.max = Math.max(min, max);
            this.step = Math.max(0.0, step);
            set(defaultValue);
        }

        public double min() {
            return min;
        }

        public double max() {
            return max;
        }

        public double step() {
            return step;
        }

        public int intValue() {
            return (int) Math.round(get());
        }

        public float floatValue() {
            return get().floatValue();
        }

        @Override
        protected Double normalizeValue(Double candidate) {
            double raw = candidate != null ? candidate : min;
            return clampAndSnap(raw, min, max, step);
        }

        private static double clampAndSnap(double val, double minBound, double maxBound, double stepSize) {
            double lo = Math.min(minBound, maxBound);
            double hi = Math.max(minBound, maxBound);
            double clamped = Math.max(lo, Math.min(hi, val));
            if (stepSize <= 0.0) {
                return Math.round(clamped * 10000.0) / 10000.0;
            }
            double snapped = Math.round((clamped - lo) / stepSize) * stepSize + lo;
            double bounded = Math.max(lo, Math.min(hi, snapped));
            return Math.round(bounded * 10000.0) / 10000.0;
        }
    }

    public static final class ModeSetting extends Setting<String> {
        private final List<String> modes;

        public ModeSetting(String name, String description, List<String> modes, String defaultMode) {
            super(name, description, resolveDefault(modes, defaultMode), null);
            this.modes = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(modes, "modes")));
            if (this.modes.isEmpty()) {
                throw new IllegalArgumentException("ModeSetting '" + name + "' must have at least one mode");
            }
        }

        public ModeSetting(
                String name,
                String description,
                List<String> modes,
                String defaultMode,
                BooleanSupplier visibleWhen
        ) {
            super(name, description, resolveDefault(modes, defaultMode), visibleWhen);
            this.modes = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(modes, "modes")));
            if (this.modes.isEmpty()) {
                throw new IllegalArgumentException("ModeSetting '" + name + "' must have at least one mode");
            }
        }

        public List<String> modes() {
            return modes;
        }

        public boolean is(String modeName) {
            return get().equalsIgnoreCase(modeName);
        }

        public void cycle() {
            int idx = modes.indexOf(get());
            set(modes.get((idx + 1) % modes.size()));
        }

        @Override
        protected String normalizeValue(String candidate) {
            if (candidate == null || modes == null || modes.isEmpty()) {
                return get();
            }
            for (String mode : modes) {
                if (mode.equals(candidate)) {
                    return mode;
                }
            }
            for (String mode : modes) {
                if (mode.equalsIgnoreCase(candidate)) {
                    return mode;
                }
            }
            return get();
        }

        private static String resolveDefault(List<String> modes, String defaultMode) {
            if (modes == null || modes.isEmpty()) {
                return defaultMode != null ? defaultMode : "";
            }
            if (defaultMode != null) {
                for (String mode : modes) {
                    if (mode.equals(defaultMode) || mode.equalsIgnoreCase(defaultMode)) {
                        return mode;
                    }
                }
            }
            return modes.get(0);
        }
    }

    public static final class ColorSetting extends Setting<Integer> {
        public ColorSetting(String name, String description, int argb) {
            super(name, description, argb, null);
        }

        public ColorSetting(String name, String description, int argb, BooleanSupplier visibleWhen) {
            super(name, description, argb, visibleWhen);
        }

        public int rgb() {
            return get() & 0x00FFFFFF;
        }

        public int alpha() {
            return (get() >>> 24) & 0xFF;
        }

        public float alphaFloat() {
            return alpha() / 255.0f;
        }
    }

    public static final class BindSetting extends Setting<Integer> {
        private boolean holdMode;

        public BindSetting(String name, String description, int keyCode, boolean holdMode) {
            super(name, description, keyCode, null);
            this.holdMode = holdMode;
        }

        public BindSetting(String name, String description, int keyCode, boolean holdMode, BooleanSupplier visibleWhen) {
            super(name, description, keyCode, visibleWhen);
            this.holdMode = holdMode;
        }

        public boolean isHoldMode() {
            return holdMode;
        }

        public void setHoldMode(boolean holdMode) {
            this.holdMode = holdMode;
        }

        public void clear() {
            set(KEY_UNKNOWN);
        }

        public boolean isBound() {
            return get() != null && get() > KEY_UNKNOWN;
        }

        @Override
        protected Integer normalizeValue(Integer candidate) {
            return candidate != null ? candidate : KEY_UNKNOWN;
        }
    }
}