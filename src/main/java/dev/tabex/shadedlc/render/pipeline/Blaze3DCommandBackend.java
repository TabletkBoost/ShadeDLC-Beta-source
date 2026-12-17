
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
            float extraParam,
            String text,
            float textSize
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
                strokeColor, extraParam,
                null, 0f
        ));
    }

    @Override
    public void executeTextCommand(String text, float x, float y, float sizePx, int argb) {
        if (graphics == null || text == null || text.isEmpty() || sizePx <= 0f) return;
        commands.add(new Command(
                GlassRenderEngine.PassType.TEXT,
                x, y, 0f, 0f, 0f, 0f,
                argb, argb, 0, 0f,
                text, sizePx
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

            case SDF_GLASS_RECT ->
                    drawGlassRect(command);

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

            case TEXT -> drawText(command);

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

    private void drawText(Command command) {
        float scale = command.textSize() / 9.0f;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(command.x(), command.y());
            graphics.pose().scale(scale, scale);
            graphics.text(
                    net.minecraft.client.Minecraft.getInstance().font,
                    command.text(),
                    0, 0, command.colorPrimary(), false
            );
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private void drawGlassRect(Command command) {
        submitSdf(command, command.radius(), 0f,
                command.colorPrimary(), command.colorSecondary(), true);
    }

    private void drawRect(Command command) {
        submitSdf(command, command.radius(), 0f, command.colorPrimary(), command.colorPrimary(), false);
        if (command.strokeWidth() > 0f && (command.strokeColor() >>> 24) != 0) {
            submitSdf(command, command.radius(), command.strokeWidth(),
                    command.strokeColor(), command.strokeColor(), false);
        }
    }

    private void drawGradient(Command command) {
        submitSdf(command, command.radius(), 0f,
                command.colorPrimary(), command.colorSecondary(), false);
    }

    private void drawCircle(Command command) {
        float radius = Math.max(0f, command.radius());
        if (radius <= 0f) {
            return;
        }

        Command circle = new Command(
                command.pass(),
                command.x(), command.y(),
                command.w(), command.h(),
                -radius,
                command.strokeWidth(),
                command.colorPrimary(),
                command.colorSecondary(),
                command.strokeColor(),
                command.extraParam(),
                command.text(), command.textSize()
        );
        drawRect(circle);
    }

    private void submitSdf(
            Command command,
            float radius,
            float strokeWidth,
            int leftColor,
            int rightColor,
            boolean glass
    ) {
        int x0 = floor(command.x());
        int y0 = floor(command.y());
        int x1 = ceil(command.x() + command.w());
        int y1 = ceil(command.y() + command.h());

        if (x1 <= x0 || y1 <= y0) {
            return;
        }

        graphics.guiRenderState.addGuiElement(
                glass
                        ? SdfGuiElementRenderState.createGlass(
                                graphics.pose(),
                                x0, y0, x1, y1,
                                leftColor, rightColor,
                                radius, strokeWidth,
                                graphics.scissorStack.peek()
                        )
                        : SdfGuiElementRenderState.create(
                        graphics.pose(),
                        x0, y0, x1, y1,
                        leftColor, rightColor,
                        radius, strokeWidth,
                        graphics.scissorStack.peek()
                )
        );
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
