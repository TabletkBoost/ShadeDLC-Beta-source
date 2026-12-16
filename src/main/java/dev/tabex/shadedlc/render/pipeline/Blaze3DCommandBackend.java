
package dev.tabex.shadedlc.render.pipeline;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Blaze3DCommandBackend
        implements GlassRenderEngine.ShaderCommandBackend {

    private record Command(
            GlassRenderEngine.PassType pass,
            float x, float y, float w, float h,
            float radius,
            float strokeWidth,
            int colorPrimary,
            int colorSecondary,
            int strokeColor,
            float extraParam
    ) {}

    private final List<Command> commands = new ArrayList<>(512);

    private GuiGraphicsExtractor graphics;
    private int scissorDepth;

    public void beginFrame(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
        this.commands.clear();
        this.scissorDepth = 0;
    }

    @Override
    public void execute2DCommand(
            GlassRenderEngine.PassType pass,
            float x, float y, float w, float h,
            float radius,
            float strokeWidth,
            int colorPrimary,
            int colorSecondary,
            int strokeColor,
            float extraParam
    ) {
        if (graphics == null) {
            return;
        }

        commands.add(new Command(
                pass, x, y, w, h,
                radius, strokeWidth,
                colorPrimary, colorSecondary,
                strokeColor, extraParam
        ));
    }

    public void flush() {
        if (graphics == null) {
            return;
        }

        try {
            for (Command command : commands) {
                execute(command);
            }
        } finally {
            while (scissorDepth > 0) {
                graphics.disableScissor();
                scissorDepth--;
            }

            commands.clear();
            graphics = null;
        }
    }

    public void clear() {
        commands.clear();
        graphics = null;
        scissorDepth = 0;
    }

    private void execute(Command command) {
        switch (command.pass()) {
            case SDF_ROUNDED_RECT ->
                    drawRect(command);

            case SDF_GRADIENT_RECT ->
                    drawGradient(command);

            case SDF_CIRCLE ->
                    drawCircle(command);

            case SCISSOR_PUSH -> {
                graphics.enableScissor(
                        floor(command.x()),
                        floor(command.y()),
                        ceil(command.x() + command.w()),
                        ceil(command.y() + command.h())
                );
                scissorDepth++;
            }

            case SCISSOR_POP -> {
                if (scissorDepth > 0) {
                    graphics.disableScissor();
                    scissorDepth--;
                }
            }

            // Будут реализованы отдельными shader passes.
            case BLUR_REGION, BLOOM_GLOW -> {
            }
        }
    }

    private void drawRect(Command command) {
        int x1 = floor(command.x());
        int y1 = floor(command.y());
        int x2 = ceil(command.x() + command.w());
        int y2 = ceil(command.y() + command.h());

        if (x2 <= x1 || y2 <= y1) {
            return;
        }

        graphics.fill(
                x1, y1, x2, y2,
                command.colorPrimary()
        );

        float stroke = command.strokeWidth();

        if (stroke <= 0f || (command.strokeColor() >>> 24) == 0) {
            return;
        }

        int s = Math.max(1, Math.round(stroke));
        int color = command.strokeColor();

        graphics.fill(x1, y1, x2, Math.min(y2, y1 + s), color);
        graphics.fill(x1, Math.max(y1, y2 - s), x2, y2, color);
        graphics.fill(x1, y1, Math.min(x2, x1 + s), y2, color);
        graphics.fill(Math.max(x1, x2 - s), y1, x2, y2, color);
    }

    private void drawGradient(Command command) {
        int x1 = floor(command.x());
        int y1 = floor(command.y());
        int x2 = ceil(command.x() + command.w());
        int y2 = ceil(command.y() + command.h());

        int width = x2 - x1;
        if (width <= 0 || y2 <= y1) {
            return;
        }

        int steps = Math.min(64, Math.max(1, (width + 3) / 4));

        for (int i = 0; i < steps; i++) {
            float t0 = (float) i / steps;
            float t1 = (float) (i + 1) / steps;

            int left = x1 + Math.round(width * t0);
            int right = x1 + Math.round(width * t1);

            if (right <= left) {
                continue;
            }

            int color = lerpColor(
                    command.colorPrimary(),
                    command.colorSecondary(),
                    (t0 + t1) * 0.5f
            );

            graphics.fill(left, y1, right, y2, color);
        }
    }

    private void drawCircle(Command command) {
        float radius = Math.max(0f, command.radius());

        if (radius <= 0f) {
            return;
        }

        float centerX = command.x() + command.w() * 0.5f;
        float centerY = command.y() + command.h() * 0.5f;

        int top = floor(centerY - radius);
        int bottom = ceil(centerY + radius);

        for (int y = top; y < bottom; y++) {
            float dy = (y + 0.5f) - centerY;
            float dx = (float) Math.sqrt(
                    Math.max(0f, radius * radius - dy * dy)
            );

            graphics.fill(
                    floor(centerX - dx),
                    y,
                    ceil(centerX + dx),
                    y + 1,
                    command.colorPrimary()
            );
        }
    }

    private static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));

        int aa = (a >>> 24) & 255;
        int ar = (a >>> 16) & 255;
        int ag = (a >>> 8) & 255;
        int ab = a & 255;

        int ba = (b >>> 24) & 255;
        int br = (b >>> 16) & 255;
        int bg = (b >>> 8) & 255;
        int bb = b & 255;

        int alpha = Math.round(aa + (ba - aa) * t);
        int red = Math.round(ar + (br - ar) * t);
        int green = Math.round(ag + (bg - ag) * t);
        int blue = Math.round(ab + (bb - ab) * t);

        return (alpha << 24)
                | (red << 16)
                | (green << 8)
                | blue;
    }

    private static int floor(float value) {
        return (int) Math.floor(value);
    }

    private static int ceil(float value) {
        return (int) Math.ceil(value);
    }
}
