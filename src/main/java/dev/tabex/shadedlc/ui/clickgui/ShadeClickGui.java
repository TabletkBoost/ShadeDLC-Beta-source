package dev.tabex.shadedlc.ui.clickgui;

import dev.tabex.shadedlc.module.Category;
import dev.tabex.shadedlc.module.Module;
import dev.tabex.shadedlc.module.setting.Setting;
import dev.tabex.shadedlc.render.anim.AnimatedValue;
import dev.tabex.shadedlc.render.anim.Easing;
import dev.tabex.shadedlc.render.brand.ShadeBrandRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.hand.HandRenderSettings;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Locale;
import org.lwjgl.glfw.GLFW;

public final class ShadeClickGui {

    private static final float BASE_WINDOW_W = 560f;
    private static final float BASE_WINDOW_H = 360f;
    private static final float SIDEBAR_W = 124f;
    private static final float HEADER_ROW_H = 44f;

    private final List<Module> modules;
    private final Map<Setting.BooleanSetting, AnimatedValue> booleanSettingAnimations = new IdentityHashMap<>();
    private final Map<Setting.BindSetting, AnimatedValue> bindSettingAnimations = new IdentityHashMap<>();
    private final Map<Setting.ModeSetting, Map<String, AnimatedValue>> modeSettingAnimations = new IdentityHashMap<>();
    private Category selectedCategory = Category.VISUALS;
    private boolean open = false;
    private float scrollOffset = 0f;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private Module previewModule;
    private boolean previewAuto = true;
    private boolean previewRepeat = false;
    private float previewPhase = 0f;
    private boolean handEditorOpen = false;
    private int handEditorTab = 0;
    private int handMaterialColor = 0xFF9B7BFF;
    private boolean handGridVisible = true;
    private boolean handVisible = true;
    private boolean handLeftVisible = true;
    private boolean handRightVisible = true;
    private boolean handSwingEnabled = true;
    private float handSwingSpeed = 0.72f;
    private float handSwingAmplitude = 0.48f;
    private float handSwingPhase;
    private int draggingHandSlider = -1;
    private float handSliderTrackX;
    private float handSliderTrackW;
    private static final int[] HAND_COLOR_PRESETS = {
            0xFF9B7BFF, 0xFFB7A1FF, 0xFF7C8CFF,
            0xFF6FB7D8, 0xFFD58BB7, 0xFFB58B70
    };

    private final AnimatedValue openAnim = new AnimatedValue(0f, 15f);

    private record Layout(float x, float y, float w, float h, float scale,
                          float sidebarW, float contentX, float contentY,
                          float contentW, float contentH,
                          float previewX, float previewW, boolean previewVisible) {}

    private Layout layoutFor(int screenW, int screenH, float progress) {
        float targetW = Math.min(screenW - 32f, Math.max(560f, Math.min(1120f, screenW * 0.66f)));
        float targetH = Math.min(screenH - 32f, Math.max(360f, Math.min(720f, screenH * 0.70f)));
        boolean showPreview = previewModule != null;
        float fit = showPreview ? Math.min(1f, (screenW - 32f) / (targetW + 12f)) : 1f;
        float groupW = targetW * fit;
        float mainBaseW = showPreview ? groupW * 0.78f : groupW;
        float previewBaseW = showPreview ? groupW * 0.22f : 0f;
        float gapBase = showPreview ? 12f * fit : 0f;
        float scale = 0.96f + 0.04f * Easing.clamp01(progress);
        float w = mainBaseW * scale;
        float previewW = previewBaseW * scale;
        float h = targetH * fit * scale;
        float totalW = (groupW + gapBase) * scale;
        float x = (screenW - totalW) * 0.5f;
        float y = (screenH - h) * 0.5f;
        float sidebarW = w * 0.21f;
        float previewX = x + w + gapBase * scale;
        return new Layout(x, y, w, h, scale, sidebarW,
                x + sidebarW + 10f * scale, y + 48f * scale,
                w - sidebarW - 20f * scale, h - 58f * scale,
                previewX, previewW, showPreview);
    }

    private record SearchBounds(float x, float y, float w, float h) {}

    private SearchBounds searchBounds(Layout layout) {
        float headingY = layout.y() + 16f * layout.scale();
        float searchW = Math.min(148f * layout.scale(), layout.contentW() * 0.40f);
        // Reserve a fixed lane for the hand-editor and language controls.
        return new SearchBounds(
                layout.contentX() + layout.contentW() - searchW - 98f * layout.scale(),
                headingY - 3f * layout.scale(),
                searchW,
                24f * layout.scale()
        );
    }

    private record CardLayout(Module module, float x, float y, float w,
                               float height, float settingsHeight, float expand, float toggle) {}

    private List<CardLayout> buildCardLayouts(float contentX, float contentY,
                                               float contentW, float contentH) {
        List<Module> visible = modules.stream()
                .filter(module -> module.category() == selectedCategory)
                .filter(this::matchesSearch)
                .toList();
        List<CardLayout> cards = new java.util.ArrayList<>(visible.size());
        float gap = 10f;
        float cardW = (contentW - gap) * 0.5f;
        float rowY = contentY - scrollOffset;
        for (int i = 0; i < visible.size(); i += 2) {
            Module left = visible.get(i);
            float leftExpand = Easing.easeOutCubic(left.expandAnim().get());
            float leftSettings = left.getSettingsPanelHeight() * leftExpand;
            float leftHeight = HEADER_ROW_H + leftSettings;

            Module right = i + 1 < visible.size() ? visible.get(i + 1) : null;
            float rightExpand = right == null ? 0f : Easing.easeOutCubic(right.expandAnim().get());
            float rightSettings = right == null ? 0f : right.getSettingsPanelHeight() * rightExpand;
            float rightHeight = right == null ? 0f : HEADER_ROW_H + rightSettings;
            float rowHeight = Math.max(leftHeight, rightHeight);

            cards.add(new CardLayout(left, contentX, rowY, cardW, leftHeight,
                    leftSettings, leftExpand, left.toggleAnim().get()));
            if (right != null) {
                cards.add(new CardLayout(right, contentX + cardW + gap, rowY, cardW,
                        rightHeight, rightSettings, rightExpand, right.toggleAnim().get()));
            }
            rowY += rowHeight + 8f;
        }
        return cards;
    }

    private float getGridContentHeight(float contentW) {
        List<Module> visible = modules.stream()
                .filter(module -> module.category() == selectedCategory)
                .filter(this::matchesSearch)
                .toList();
        float total = 0f;
        for (int i = 0; i < visible.size(); i += 2) {
            Module left = visible.get(i);
            float leftHeight = HEADER_ROW_H
                    + left.getSettingsPanelHeight() * Easing.easeOutCubic(left.expandAnim().get());
            float rightHeight = 0f;
            if (i + 1 < visible.size()) {
                Module right = visible.get(i + 1);
                rightHeight = HEADER_ROW_H
                        + right.getSettingsPanelHeight() * Easing.easeOutCubic(right.expandAnim().get());
            }
            total += Math.max(leftHeight, rightHeight) + 8f;
        }
        return Math.max(0f, total - 8f);
    }

    // Active drag & bind states
    private Setting.SliderSetting draggingSlider = null;
    private float dragTrackX = 0f;
    private float dragTrackW = 1f;
    private Setting.BindSetting listeningBind = null;

    // Color presets for ColorSetting
    private static final int[] COLOR_PRESETS = {
            0xFF6366F1, // Indigo
            0xFF8B5CF6, // Violet
            0xFFA5B4FC, // Soft Lavender
            0xFF38BDF8, // Sky
            0xFFF472B6, // Rose
            0xFF34D399  // Emerald
    };

    public ShadeClickGui(List<Module> modules) {
        this.modules = modules;
    }

    public void setOpen(boolean open) {
        this.open = open;
        this.openAnim.setTarget(open ? 1f : 0f);
        if (!open) {
            draggingSlider = null;
            listeningBind = null;
            handEditorOpen = false;
            searchFocused = false;
        }
    }

    public boolean isOpen() {
        return open || openAnim.get() > 0.005f;
    }

    public void render(GlassRenderEngine gfx, ShadeFontRenderer fonts, int screenW, int screenH, double mouseX, double mouseY, float dt) {
        float progress = openAnim.update(dt);
        if (progress <= 0.005f) return;

        if (handEditorOpen && handSwingEnabled) {
            handSwingPhase = (handSwingPhase + dt * handSwingSpeed * 4.0f) % (float) (Math.PI * 2.0);
        }
        Layout layout = layoutFor(screenW, screenH, progress);
        float scale = layout.scale();
        float w = layout.w();
        float h = layout.h();
        float x = layout.x();
        float y = layout.y();

        // Backdrop glass window
        gfx.drawGlassPanel(
                x, y, w, h, 20f, 16f * progress,
                ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, progress),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DEFAULT, progress)
        );

        // Left category sidebar
        float sbW = layout.sidebarW();
        gfx.drawRoundedRect(
                x + 8f, y + 8f, sbW - 8f, h - 16f, 12f,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, progress),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress),
                1.0f
        );

        float logoX = x + 18f;
        float logoY = y + 18f;
        ShadeBrandRenderer.drawIcon(gfx, logoX, logoY, 20f, 1.0f, progress);
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_SEMIBOLD, "Shade",
                logoX + 26f, logoY + 2.5f, 14f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress)
        );
        float shadeW = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, "Shade", 14f);
        ShadeBrandRenderer.drawDlcBadge(gfx, fonts, logoX + 31f + shadeW, logoY + 2f, 16f, 9.5f, 1.0f, progress);

        float catY = y + 56f;
        for (Category cat : Category.values()) {
            boolean active = cat == selectedCategory;
            if (active) {
                gfx.drawGradientRect(
                        x + 14f, catY, sbW - 20f, 26f, 6f,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, 0.24f * progress),
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, 0.14f * progress)
                );
                gfx.drawRoundedRect(
                        x + 14f, catY + 5f, 2f, 16f, 1f,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, progress), 0, 0f
                );
            }
            fonts.drawString(
                    FontFamily.PLUS_JAKARTA_MEDIUM,
                    cat.title(),
                    x + 24f,
                    catY + 6.5f,
                    12f,
                    ShadePalette.scaleAlpha(active ? ShadePalette.TEXT_PRIMARY : ShadePalette.TEXT_SECONDARY, progress)
            );
            long categoryCount = modules.stream().filter(module -> module.category() == cat).count();
            String countLabel = Long.toString(categoryCount);
            float countW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, countLabel, 8f);
            fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, countLabel,
                    x + sbW - countW - 20f, catY + 8f, 8f,
                    ShadePalette.scaleAlpha(active ? ShadePalette.ACCENT_END : ShadePalette.TEXT_SECONDARY, progress * 0.82f));
            catY += 32f;
        }
        float statusY = y + h - 54f;
        gfx.drawRoundedRect(x + 14f, statusY, sbW - 20f, 38f, 8f,
                ShadePalette.scaleAlpha(ShadePalette.ICON_BG, progress),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress), 1f);
        gfx.drawCircle(x + 25f, statusY + 13f, 3f,
                ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, progress), 0, 0f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "SHADE DLC",
                x + 34f, statusY + 7f, 8.5f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress));
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "CLIENT ACTIVE",
                x + 34f, statusY + 20f, 7f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));

        // Content heading and compact search field.
        float headingX = layout.contentX();
        float headingY = y + 16f * scale;
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, selectedCategory.title(),
                headingX, headingY, 15f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress));
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "MODULE CONFIGURATION",
                headingX, headingY + 19f * scale, 7.5f * scale,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress * 0.88f));
        gfx.drawRoundedRect(headingX, headingY + 34f * scale,
                Math.min(42f * scale, layout.contentW() * 0.16f), 1f, 0.5f,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, progress * 0.72f), 0, 0f);
        SearchBounds search = searchBounds(layout);
        gfx.drawRoundedRect(search.x(), search.y(), search.w(), search.h(), 7f,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, progress),
                ShadePalette.scaleAlpha(searchFocused
                        ? ShadePalette.ACCENT_START : ShadePalette.STROKE_SUBTLE, progress),
                searchFocused ? 1.25f : 1f);
        String searchLabel = searchQuery.isEmpty() ? "Поиск модулей..." : searchQuery;
        float searchTextMax = search.w() - (searchQuery.isEmpty() ? 18f : 34f) * scale;
        while (!searchLabel.isEmpty()
                && fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, searchLabel, 10.5f * scale) > searchTextMax) {
            searchLabel = searchLabel.substring(0, searchLabel.offsetByCodePoints(searchLabel.length(), -1));
        }
        if (!searchQuery.isEmpty() && !searchLabel.equals(searchQuery)) {
            while (!searchLabel.isEmpty()
                    && fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, searchLabel + "…", 10.5f * scale) > searchTextMax) {
                searchLabel = searchLabel.substring(0, searchLabel.offsetByCodePoints(searchLabel.length(), -1));
            }
            searchLabel += "…";
        }
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, searchLabel,
                search.x() + 9f * scale, search.y() + 7f * scale, 10.5f * scale,
                ShadePalette.scaleAlpha(searchQuery.isEmpty()
                        ? ShadePalette.TEXT_SECONDARY : ShadePalette.TEXT_PRIMARY, progress));
        if (!searchQuery.isEmpty()) {
            float clearX = search.x() + search.w() - 20f * scale;
            gfx.drawCircle(clearX + 5f * scale, search.y() + 12f * scale, 7f * scale,
                    ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, progress),
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress), 0.8f);
            fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "×",
                    clearX + 2.2f * scale, search.y() + 5.2f * scale, 11f * scale,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));
        }
        float languageX = layout.contentX() + layout.contentW() - 28f * scale;
        gfx.drawRoundedRect(languageX, search.y(), 28f * scale, 24f * scale, 7f * scale,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, progress),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "RU",
                languageX + 7f * scale, search.y() + 7f * scale, 9f * scale,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));
        float handButtonX = languageX - 62f * scale;
        gfx.drawRoundedRect(handButtonX, search.y(), 56f * scale, 24f * scale, 7f * scale,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, progress),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "РУКИ",
                handButtonX + 9f * scale, search.y() + 7f * scale, 8.5f * scale,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));

        // Right module list viewport
        float contentX = layout.contentX();
        float contentY = layout.contentY();
        float contentW = layout.contentW();
        float contentH = layout.contentH();

        for (Module mod : modules) {
            if (mod.category() == selectedCategory) {
                mod.toggleAnim().update(dt);
                mod.expandAnim().update(dt);
            }
        }
        if (previewModule != null && (previewAuto || previewRepeat)) {
            previewPhase += dt * (previewRepeat ? 2.4f : 0.8f);
            if (previewPhase > (float) (Math.PI * 2.0)) {
                previewPhase %= (float) (Math.PI * 2.0);
            }
        }
        float contentTotalH = getGridContentHeight(contentW);
        scrollOffset = Math.max(0f, Math.min(scrollOffset,
                Math.max(0f, contentTotalH - contentH)));

        gfx.pushScissor(contentX, contentY, contentW, contentH);
        for (CardLayout card : buildCardLayouts(contentX, contentY, contentW, contentH)) {
            Module mod = card.module();
            float cardX = card.x();
            float cardY = card.y();
            float cardW = card.w();
            float totalCardH = card.height();
            float settingsH = card.settingsHeight();
            float eEase = card.expand();
            float tAnim = card.toggle();

            boolean hovered = mouseX >= cardX && mouseX <= cardX + cardW
                    && mouseY >= cardY && mouseY <= cardY + totalCardH
                    && mouseY >= contentY && mouseY <= contentY + contentH;
            int hoverStroke = ShadePalette.withAlpha(0xB9A5FF, hovered ? 0.24f : 0.0f);
            int cardStroke = ShadePalette.lerpColor(
                    ShadePalette.lerpColor(ShadePalette.STROKE_SUBTLE, hoverStroke, hovered ? 1f : 0f),
                    ShadePalette.withAlpha(0x9B7BFF, 0.45f),
                    tAnim
            );
            gfx.drawRoundedRect(
                    cardX, cardY, cardW, totalCardH, 11f,
                    ShadePalette.scaleAlpha(hovered
                            ? ShadePalette.lerpColor(ShadePalette.CARD_BG, 0xFF20202D, 0.24f)
                            : ShadePalette.CARD_BG, progress),
                    ShadePalette.scaleAlpha(cardStroke, progress), 1.0f
            );

            if (tAnim > 0.02f) {
                gfx.drawRoundedRect(cardX + 1f, cardY + 8f, 2f, 22f, 1f,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, progress * tAnim), 0, 0f);
            }

            fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, mod.name(),
                    cardX + 12f, cardY + 8f, 12.5f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress));
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, mod.subtitle(),
                    cardX + 12f, cardY + 24f, 10.5f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));

            String keyLabel = formatKey(mod.keyCode());
            float keyW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, keyLabel, 10f) + 10f;
            float switchW = 30f;
            float switchH = 16f;
            float switchX = cardX + cardW - switchW - 12f;
            float switchY = cardY + (HEADER_ROW_H - switchH) * 0.5f;
            float keyX = switchX - keyW - 8f;
            float previewButtonX = keyX - 34f;
            boolean previewSelected = previewModule == mod;
            gfx.drawRoundedRect(previewButtonX, switchY, 30f, switchH, 4f,
                    ShadePalette.scaleAlpha(previewSelected ? ShadePalette.ACCENT_START : ShadePalette.HUD_PANEL_BG, progress),
                    ShadePalette.scaleAlpha(previewSelected ? ShadePalette.ACCENT_END : ShadePalette.STROKE_SUBTLE, progress), 1f);
            fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "VIEW",
                    previewButtonX + 5f, switchY + 3f, 8f,
                    ShadePalette.scaleAlpha(previewSelected ? ShadePalette.TEXT_PRIMARY : ShadePalette.TEXT_SECONDARY, progress));

            gfx.drawRoundedRect(keyX, switchY, keyW, switchH, 4f,
                    ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, progress),
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress), 1.0f);
            fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, keyLabel,
                    keyX + 5f, switchY + 2.5f, 10f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));

            int trackColor = ShadePalette.lerpColor(
                    ShadePalette.withAlpha(0xFFFFFF, 0.10f), ShadePalette.ACCENT_START, tAnim);
            gfx.drawRoundedRect(switchX, switchY, switchW, switchH, switchH * 0.5f,
                    ShadePalette.scaleAlpha(trackColor, progress), 0, 0f);
            float knobX = switchX + 3f + (switchW - 16f) * tAnim;
            gfx.drawCircle(knobX + 5f, switchY + switchH * 0.5f, 5f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress), 0, 0f);

            if (eEase > 0.01f && !mod.settings().isEmpty()) {
                float panelX = cardX + 8f;
                float panelY = cardY + HEADER_ROW_H;
                float panelW = cardW - 16f;
                gfx.pushScissor(panelX, panelY, panelW, Math.max(1f, settingsH - 4f));
                gfx.drawRoundedRect(panelX + 4f, panelY, panelW - 8f, 1f, 0f,
                        ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, progress * eEase), 0, 0f);

                float rowY = panelY + 6f;
                float rowAlpha = progress * eEase;
                for (Setting<?> setting : mod.settings()) {
                    if (!setting.isVisible()) continue;
                    if (setting instanceof Setting.BooleanSetting boolSet) {
                        rowY = renderBooleanRow(gfx, fonts, panelX + 4f, rowY, panelW - 8f, boolSet, rowAlpha, dt);
                    } else if (setting instanceof Setting.SliderSetting sliderSet) {
                        rowY = renderSliderRow(gfx, fonts, panelX + 4f, rowY, panelW - 8f, sliderSet, rowAlpha);
                    } else if (setting instanceof Setting.ModeSetting modeSet) {
                        rowY = renderModeRow(gfx, fonts, panelX + 4f, rowY, panelW - 8f, modeSet, rowAlpha, dt);
                    } else if (setting instanceof Setting.BindSetting bindSet) {
                        rowY = renderBindRow(gfx, fonts, panelX + 4f, rowY, panelW - 8f, bindSet, rowAlpha, dt);
                    } else if (setting instanceof Setting.ColorSetting colorSet) {
                        rowY = renderColorRow(gfx, fonts, panelX + 4f, rowY, panelW - 8f, colorSet, rowAlpha);
                    }
                }
                gfx.popScissor();
            }
        }
        gfx.popScissor();

        boolean hasVisibleModules = modules.stream()
                .anyMatch(module -> module.category() == selectedCategory && matchesSearch(module));
        if (!hasVisibleModules) {
            String emptyTitle = searchQuery.isBlank()
                    ? "ПОКА ПУСТО" : "НИЧЕГО НЕ НАЙДЕНО";
            String emptyHint = searchQuery.isBlank()
                    ? "В этой категории пока нет модулей"
                    : "Попробуй изменить поисковый запрос";
            float centerX = contentX + contentW * 0.5f;
            float centerY = contentY + contentH * 0.5f;
            float titleWidth = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, emptyTitle, 12f);
            float hintWidth = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, emptyHint, 10f);
            fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, emptyTitle,
                    centerX - titleWidth * 0.5f, centerY - 10f, 12f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, progress));
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, emptyHint,
                    centerX - hintWidth * 0.5f, centerY + 9f, 10f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, progress));
        }

        if (layout.previewVisible()) {
            renderPreviewPanel(gfx, fonts, layout, progress);
        }
        if (handEditorOpen) {
            renderHandEditor(gfx, fonts, screenW, screenH, progress);
        }
    }

    private void renderHandEditor(
            GlassRenderEngine gfx, ShadeFontRenderer fonts, int screenW, int screenH, float alpha
    ) {
        float widthRatio = screenW < 600 ? 0.96f : 0.74f;
        float heightRatio = screenH < 560 ? 0.90f : 0.70f;
        float w = Math.min(screenW - 16f, Math.min(1200f, screenW * widthRatio));
        float h = Math.min(screenH - 16f, Math.min(760f, screenH * heightRatio));
        float x = (screenW - w) * 0.5f;
        float y = (screenH - h) * 0.5f;
        gfx.drawRoundedRect(0f, 0f, screenW, screenH, 0f,
                ShadePalette.withAlpha(0x08070D, 0.68f * alpha), 0, 0f);
        gfx.drawGlassPanel(x, y, w, h, 19f, 0f,
                ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DEFAULT, alpha));
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "КАСТОМИЗАЦИЯ РУК",
                x + 20f, y + 18f, 14f, ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
        float closeX = x + w - 86f;
        gfx.drawRoundedRect(closeX, y + 12f, 66f, 25f, 7f,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha * 0.22f),
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "✓ ГОТОВО",
                closeX + 8f, y + 20f, 9f, ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));

        float bodyY = y + 54f;
        float leftW = w * 0.57f;
        float viewerX = x + 16f;
        float viewerW = leftW - 20f;
        float bodyH = h - 72f;
        gfx.drawRoundedRect(viewerX, bodyY, viewerW, bodyH, 12f,
                ShadePalette.withAlpha(0x11131B, 0.96f),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
        if (handGridVisible) {
            for (int i = 0; i < 7; i++) {
                float gx = viewerX + 18f + i * (viewerW - 36f) / 6f;
                gfx.drawRoundedRect(gx, bodyY + 18f, 1f, bodyH - 36f, 0f,
                        ShadePalette.withAlpha(0xAAB0C8, 0.08f * alpha), 0, 0f);
            }
            for (int i = 0; i < 6; i++) {
                float gy = bodyY + 20f + i * (bodyH - 40f) / 5f;
                gfx.drawRoundedRect(viewerX + 18f, gy, viewerW - 36f, 1f, 0f,
                        ShadePalette.withAlpha(0xAAB0C8, 0.08f * alpha), 0, 0f);
            }
        }
        float viewerControlY = bodyY + 10f;
        gfx.drawRoundedRect(viewerX + 10f, viewerControlY, 54f, 20f, 6f,
                ShadePalette.scaleAlpha(handGridVisible ? ShadePalette.ACCENT_START : ShadePalette.CARD_BG, alpha * (handGridVisible ? 0.28f : 1f)),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "СЕТКА",
                viewerX + 20f, viewerControlY + 6f, 8f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
        gfx.drawRoundedRect(viewerX + 70f, viewerControlY, 86f, 20f, 6f,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "СБРОС ВИДА",
                viewerX + 78f, viewerControlY + 6f, 8f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        float handY = bodyY + bodyH * 0.48f;
        float swingOffset = handSwingEnabled
                ? (float) Math.sin(handSwingPhase) * handSwingAmplitude * 12f : 0f;
        int handColor = ShadePalette.lerpColor(0xFFB8A4A0, handMaterialColor, handEditorTab == 1 ? 0.35f : 0.12f);
        if (handVisible && handLeftVisible) {
            gfx.drawRoundedRect(viewerX + viewerW * 0.34f, handY - 26f + swingOffset, 30f, 76f, 12f,
                    ShadePalette.scaleAlpha(handColor, alpha), 0, 0f);
        }
        if (handVisible && handRightVisible) {
            gfx.drawRoundedRect(viewerX + viewerW * 0.54f, handY - 26f - swingOffset, 30f, 76f, 12f,
                    ShadePalette.scaleAlpha(handColor, alpha), 0, 0f);
        }
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "ЛЕВАЯ",
                viewerX + viewerW * 0.30f, bodyY + bodyH - 27f, 9f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "ПРАВАЯ",
                viewerX + viewerW * 0.52f, bodyY + bodyH - 27f, 9f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));

        float panelX = viewerX + viewerW + 14f;
        float panelW = x + w - 16f - panelX;
        String[] tabs = {"Руки", "Материал", "Анимация"};
        float tabY = bodyY + 4f;
        float tabW = (panelW - 8f) / 3f;
        for (int i = 0; i < tabs.length; i++) {
            float tx = panelX + i * (tabW + 4f);
            boolean selected = handEditorTab == i;
            gfx.drawRoundedRect(tx, tabY, tabW, 24f, 6f,
                    ShadePalette.scaleAlpha(selected ? ShadePalette.ACCENT_START : ShadePalette.CARD_BG, alpha * (selected ? 0.30f : 1f)),
                    ShadePalette.scaleAlpha(selected ? ShadePalette.ACCENT_END : ShadePalette.STROKE_SUBTLE, alpha), 1f);
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, tabs[i],
                    tx + 4f, tabY + 7f, 8f,
                    ShadePalette.scaleAlpha(selected ? ShadePalette.TEXT_PRIMARY : ShadePalette.TEXT_SECONDARY, alpha));
        }
        String sectionTitle = handEditorTab == 0 ? "ПАРАМЕТРЫ РУК"
                : handEditorTab == 1 ? "ЦВЕТ И МАТЕРИАЛ" : "ВЗМАХ РУКИ";
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, sectionTitle,
                panelX, tabY + 42f, 10f, ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
        if (handEditorTab == 1) {
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "Цвет материала",
                    panelX, tabY + 68f, 9.5f, ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
            float swatchGap = Math.min(8f, Math.max(3f, (panelW - 84f) / 5f));
            float swatchSize = Math.min(20f, (panelW - swatchGap * 5f) / 6f);
            for (int i = 0; i < HAND_COLOR_PRESETS.length; i++) {
                int color = HAND_COLOR_PRESETS[i];
                float sx = panelX + i * (swatchSize + swatchGap);
                boolean selected = (handMaterialColor & 0x00FFFFFF) == (color & 0x00FFFFFF);
                gfx.drawCircle(sx + swatchSize * 0.5f, tabY + 108f,
                        swatchSize * 0.5f, ShadePalette.scaleAlpha(color, alpha),
                        selected ? ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha) : 0,
                        selected ? 2f : 0f);
            }
            String hex = String.format(Locale.ROOT, "#%06X", handMaterialColor & 0x00FFFFFF);
            fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, hex,
                    panelX, tabY + 132f, 9f, ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "Выберите готовый оттенок",
                    panelX, tabY + 158f, 8.5f, ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
            gfx.drawRoundedRect(panelX, tabY + 184f, Math.min(126f, panelW), 23f, 6f,
                    ShadePalette.scaleAlpha(ShadePalette.CARD_BG, alpha),
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
            fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "СБРОСИТЬ ЦВЕТ",
                    panelX + 9f, tabY + 191f, 8f,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        } else if (handEditorTab == 0) {
            float rowY = tabY + 68f;
            renderHandToggle(gfx, fonts, panelX, rowY, panelW, "Отображение рук", handVisible, alpha);
            renderHandToggle(gfx, fonts, panelX, rowY + 48f, panelW, "Левая рука", handLeftVisible, alpha);
            renderHandToggle(gfx, fonts, panelX, rowY + 96f, panelW, "Правая рука", handRightVisible, alpha);
        } else {
            float rowY = tabY + 68f;
            renderHandToggle(gfx, fonts, panelX, rowY, panelW, "Анимация взмаха", handSwingEnabled, alpha);
            renderHandSlider(gfx, fonts, panelX, rowY + 48f, panelW, "Скорость",
                    (handSwingSpeed - 0.1f) / 1.9f, String.format(Locale.ROOT, "%.2fx", handSwingSpeed), alpha);
            renderHandSlider(gfx, fonts, panelX, rowY + 96f, panelW, "Амплитуда",
                    handSwingAmplitude, String.format(Locale.ROOT, "%.0f%%", handSwingAmplitude * 100f), alpha);
        }
    }

    private void renderHandToggle(
            GlassRenderEngine gfx, ShadeFontRenderer fonts, float x, float y, float w,
            String label, boolean enabled, float alpha
    ) {
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, label,
                x, y + 4f, 9.5f, ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        float sx = x + w - 34f;
        float sy = y + 1f;
        gfx.drawRoundedRect(sx, sy, 30f, 16f, 8f,
                ShadePalette.scaleAlpha(enabled ? ShadePalette.ACCENT_START : ShadePalette.CARD_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
        gfx.drawCircle(sx + (enabled ? 22f : 8f), sy + 8f, 5f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha), 0, 0f);
    }

    private void renderHandSlider(
            GlassRenderEngine gfx, ShadeFontRenderer fonts, float x, float y, float w,
            String label, float ratio, String value, float alpha
    ) {
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, label,
                x, y + 2f, 9.5f, ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        float valueW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, value, 8.5f);
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, value,
                x + w - valueW, y + 2f, 8.5f, ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
        float trackY = y + 22f;
        float clamped = Easing.clamp01(ratio);
        gfx.drawRoundedRect(x, trackY, w, 5f, 3f,
                ShadePalette.withAlpha(0xFFFFFF, 0.09f * alpha), 0, 0f);
        gfx.drawRoundedRect(x, trackY, w * clamped, 5f, 3f,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha), 0, 0f);
        gfx.drawCircle(x + w * clamped, trackY + 2.5f, 5f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha), 0, 0f);
    }

    private void renderPreviewPanel(
            GlassRenderEngine gfx, ShadeFontRenderer fonts, Layout layout, float alpha
    ) {
        float x = layout.previewX();
        float y = layout.y();
        float w = layout.previewW();
        float h = layout.h();
        float s = layout.scale();
        gfx.drawGlassPanel(x, y, w, h, 16f * s, 0f,
                ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DEFAULT, alpha));

        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "Предпросмотр",
                x + 14f * s, y + 15f * s, 12f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, previewModule.name(),
                x + 14f * s, y + 34f * s, 10.5f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        gfx.drawCircle(x + 17f * s, y + 61f * s, 2.5f * s,
                ShadePalette.scaleAlpha(previewModule.isEnabled()
                        ? ShadePalette.PARTICLE_TINT : ShadePalette.TEXT_SECONDARY, alpha), 0, 0f);
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM,
                previewModule.isEnabled() ? "ACTIVE PREVIEW" : "STANDBY",
                x + 24f * s, y + 57.5f * s, 7f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha * 0.9f));

        float closeX = x + w - 27f * s;
        float closeY = y + 12f * s;
        gfx.drawRoundedRect(closeX, closeY, 16f * s, 16f * s, 5f * s,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, "×",
                closeX + 4.5f * s, closeY + 1f * s, 12f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));

        float badgeW = 34f * s;
        float badgeX = x + w - badgeW - 14f * s;
        float badgeY = y + 56f * s;
        boolean enabled = previewModule.isEnabled();
        gfx.drawRoundedRect(badgeX, badgeY, badgeW, 16f * s, 8f * s,
                ShadePalette.scaleAlpha(enabled ? ShadePalette.ACCENT_START : ShadePalette.CARD_BG, alpha * (enabled ? 0.34f : 1f)),
                ShadePalette.scaleAlpha(enabled ? ShadePalette.ACCENT_END : ShadePalette.STROKE_SUBTLE, alpha), 1f);
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, enabled ? "ON" : "OFF",
                badgeX + 8f * s, badgeY + 3f * s, 8f * s,
                ShadePalette.scaleAlpha(enabled ? ShadePalette.PARTICLE_TINT : ShadePalette.TEXT_SECONDARY, alpha));

        float sceneX = x + 12f * s;
        float sceneY = y + 82f * s;
        float sceneW = w - 24f * s;
        float sceneH = Math.max(90f * s, h - 154f * s);
        gfx.drawGradientRect(sceneX, sceneY, sceneW, sceneH, 10f * s,
                ShadePalette.scaleAlpha(0xFF171827, alpha),
                ShadePalette.scaleAlpha(0xFF10131C, alpha));

        // Quiet technical grid keeps the preview readable without competing with the target.
        for (int i = 1; i < 5; i++) {
            float gx = sceneX + sceneW * i / 5f;
            gfx.drawRoundedRect(gx, sceneY + 10f * s, 0.65f * s,
                    Math.max(1f, sceneH - 28f * s), 0f,
                    ShadePalette.scaleAlpha(0xFF9B7BFF, alpha * 0.075f), 0, 0f);
        }
        for (int i = 1; i < 5; i++) {
            float gy = sceneY + sceneH * i / 5f;
            gfx.drawRoundedRect(sceneX + 8f * s, gy,
                    Math.max(1f, sceneW - 16f * s), 0.65f * s, 0f,
                    ShadePalette.scaleAlpha(0xFF9B7BFF, alpha * 0.075f), 0, 0f);
        }
        gfx.drawRoundedRect(sceneX, sceneY, sceneW, sceneH, 10f * s,
                0, ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha), 1f);

        float cx = sceneX + sceneW * 0.5f;
        float cy = sceneY + sceneH * 0.46f;
        float orbit = Math.min(sceneW, sceneH) * 0.27f;
        gfx.drawCircle(cx, cy, orbit * 1.48f, 0,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.14f), 0.8f * s);
        gfx.drawCircle(cx, cy, orbit, 0,
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DIVIDER, alpha), 1f);
        gfx.drawCircle(cx, cy, orbit * 0.52f, 0,
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DIVIDER, alpha * 0.72f), 0.7f * s);

        // Four small corner marks create a restrained target-lock frame.
        float mark = Math.min(7f * s, sceneW * 0.12f);
        float inset = 9f * s;
        int markColor = ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.82f);
        gfx.drawRoundedRect(sceneX + inset, sceneY + inset, mark, 1.2f * s, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + inset, sceneY + inset, 1.2f * s, mark, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + sceneW - inset - mark, sceneY + inset, mark, 1.2f * s, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + sceneW - inset - 1.2f * s, sceneY + inset, 1.2f * s, mark, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + inset, sceneY + sceneH - inset - 1.2f * s, mark, 1.2f * s, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + inset, sceneY + sceneH - inset - mark, 1.2f * s, mark, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + sceneW - inset - mark, sceneY + sceneH - inset - 1.2f * s, mark, 1.2f * s, 0.6f * s, markColor, 0, 0f);
        gfx.drawRoundedRect(sceneX + sceneW - inset - 1.2f * s, sceneY + sceneH - inset - mark, 1.2f * s, mark, 0.6f * s, markColor, 0, 0f);

        float orbX = cx + (float) Math.cos(previewPhase) * orbit;
        float orbY = cy + (float) Math.sin(previewPhase) * orbit * 0.58f;
        gfx.drawGlow(orbX, orbY, 10f * s,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_GLOW, alpha * 0.45f), 0.6f);
        gfx.drawCircle(orbX, orbY, 5f * s,
                ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, alpha), 0, 0f);
        gfx.drawCircle(cx, cy, 9f * s,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha), 0, 0f);
        gfx.drawRoundedRect(cx - 13f * s, cy - 0.5f * s, 26f * s, 1f * s, 0.5f * s,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.45f), 0, 0f);
        gfx.drawRoundedRect(cx - 0.5f * s, cy - 13f * s, 1f * s, 26f * s, 0.5f * s,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.45f), 0, 0f);

        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, "LOCK / 01",
                sceneX + 9f * s, sceneY + 9f * s, 7f * s,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.88f));
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, "X: 124  Y: 086",
                sceneX + 9f * s, sceneY + sceneH - 28f * s, 6.5f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, "ВИЗУАЛЬНЫЙ МАКЕТ",
                sceneX + 9f * s, sceneY + sceneH - 17f * s, 7.5f * s,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha));

        float controlsY = y + h - 52f * s;
        float controlGap = 5f * s;
        float controlW = (w - 28f * s - controlGap * 2f) / 3f;
        drawPreviewControl(gfx, fonts, x + 12f * s, controlsY, controlW, 24f * s,
                "Авто", previewAuto, alpha, s);
        drawPreviewControl(gfx, fonts, x + 12f * s + controlW + controlGap, controlsY,
                controlW, 24f * s, "Цикл", previewRepeat, alpha, s);
        drawPreviewControl(gfx, fonts, x + 12f * s + (controlW + controlGap) * 2f,
                controlsY, controlW, 24f * s, "Сброс", false, alpha, s);
    }

    private void drawPreviewControl(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, float h, String label,
            boolean active, float alpha, float scale
    ) {
        gfx.drawRoundedRect(x, y, w, h, 6f * scale,
                ShadePalette.scaleAlpha(active ? ShadePalette.ACCENT_START : ShadePalette.CARD_BG, alpha * (active ? 0.28f : 1f)),
                ShadePalette.scaleAlpha(active ? ShadePalette.ACCENT_END : ShadePalette.STROKE_SUBTLE, alpha), 1f);
        float textW = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, label, 7.5f * scale);
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, label,
                x + Math.max(3f * scale, (w - textW) * 0.5f), y + 8f * scale,
                7.5f * scale, ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));
    }

    private float renderBooleanRow(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, Setting.BooleanSetting set, float alpha, float dt
    ) {
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_MEDIUM, set.name(),
                x, y + 4f, 11f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha)
        );
        float boxW = 24f;
        float boxH = 13f;
        float bx = x + w - boxW;
        float by = y + 3.5f;
        boolean val = set.get();
        AnimatedValue animation = booleanSettingAnimations.computeIfAbsent(
                set, ignored -> new AnimatedValue(val ? 1f : 0f, 18f));
        animation.setTarget(val ? 1f : 0f);
        float blend = Easing.clamp01(animation.update(dt));

        int trackColor = ShadePalette.lerpColor(
                ShadePalette.HUD_PANEL_BG, ShadePalette.ACCENT_START, blend);
        gfx.drawRoundedRect(bx, by, boxW, boxH, boxH * 0.5f,
                ShadePalette.scaleAlpha(trackColor, alpha), 0, 0f);
        gfx.drawRoundedRect(bx, by, boxW, boxH, boxH * 0.5f,
                0, ShadePalette.scaleAlpha(ShadePalette.lerpColor(
                        ShadePalette.STROKE_SUBTLE, ShadePalette.ACCENT_START, blend), alpha), 0.8f);
        float dotX = bx + 2.5f + (boxW - 13f) * blend;
        gfx.drawCircle(dotX + 4f, by + boxH * 0.5f, 4f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha), 0, 0f);
        return y + 24f;
    }

    private float renderSliderRow(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, Setting.SliderSetting set, float alpha
    ) {
        String valText = formatNumber(set.get());
        float valW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, valText, 10.5f);

        fonts.drawString(
                FontFamily.PLUS_JAKARTA_MEDIUM, set.name(),
                x, y + 3f, 11f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha)
        );
        fonts.drawString(
                FontFamily.JETBRAINS_MONO_MEDIUM, valText,
                x + w - valW, y + 3.5f, 10.5f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha)
        );

        float trackX = x;
        float trackY = y + 18f;
        float trackW = w;
        float trackH = 4f;

        gfx.drawRoundedRect(trackX, trackY, trackW, trackH, 2f,
                ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha * 0.72f), 0.7f);

        double span = Math.max(1e-6, set.max() - set.min());
        float ratio = Easing.clamp01((float) ((set.get() - set.min()) / span));
        float thumbX = trackX + trackW * ratio;
        float thumbY = trackY + trackH * 0.5f;
        float fillW = Math.max(0f, thumbX - trackX);

        if (fillW > 0.5f) {
            gfx.drawGradientRect(trackX, trackY, fillW, trackH, 2f,
                    ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha),
                    ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha));
        }
        // A restrained halo and double-ring thumb keep the value readable
        // without turning every setting row into a glowing element.
        gfx.drawCircle(thumbX, thumbY, 6.2f, 0,
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_GLOW, alpha * 0.72f), 1.1f);
        gfx.drawCircle(thumbX, thumbY, 3.8f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha),
                ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha), 0.8f);

        return y + 24f;
    }

    private float renderModeRow(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, Setting.ModeSetting set, float alpha, float dt
    ) {
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_MEDIUM, set.name(),
                x, y + 2f, 11f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha)
        );

        float pillY = y + 17f;
        float pillH = 18f;
        float pillX = x;
        float gap = 5f;
        Map<String, AnimatedValue> animations = modeSettingAnimations.computeIfAbsent(
                set, ignored -> new java.util.HashMap<>());

        for (String mode : set.modes()) {
            boolean selected = mode.equals(set.get());
            AnimatedValue animation = animations.computeIfAbsent(
                    mode, ignored -> new AnimatedValue(selected ? 1f : 0f, 17f));
            animation.setTarget(selected ? 1f : 0f);
            float blend = Easing.clamp01(animation.update(dt));
            float mw = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, mode, 10.5f) + 14f;

            gfx.drawRoundedRect(pillX, pillY, mw, pillH, 5f,
                    ShadePalette.scaleAlpha(ShadePalette.HUD_PANEL_BG, alpha),
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha * (1f - blend)), 0.8f);
            if (blend > 0.005f) {
                gfx.drawGradientRect(pillX, pillY, mw, pillH, 5f,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha * 0.72f * blend),
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.72f * blend));
                gfx.drawRoundedRect(pillX, pillY, mw, pillH, 5f, 0,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha * 0.78f * blend), 0.8f);
                gfx.drawRoundedRect(pillX + 1f, pillY + 1f, Math.max(0f, mw - 2f), 1f, 0.5f,
                        ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha * 0.16f * blend), 0, 0f);
            }
            int labelColor = ShadePalette.lerpColor(
                    ShadePalette.TEXT_SECONDARY, ShadePalette.TEXT_PRIMARY, blend);
            fonts.drawString(
                    FontFamily.PLUS_JAKARTA_MEDIUM, mode,
                    pillX + 7f, pillY + 3.5f, 10.5f,
                    ShadePalette.scaleAlpha(labelColor, alpha)
            );
            pillX += mw + gap;
        }
        return y + 42f;
    }

    private float renderBindRow(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, Setting.BindSetting set, float alpha, float dt
    ) {
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_MEDIUM, set.name(),
                x, y + 4f, 11f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha)
        );
        boolean listening = (listeningBind == set);
        AnimatedValue focus = bindSettingAnimations.computeIfAbsent(
                set, ignored -> new AnimatedValue(listening ? 1f : 0f, 16f));
        focus.setTarget(listening ? 1f : 0f);
        float focusBlend = Easing.clamp01(focus.update(dt));

        String label = listening ? "PRESS KEY..." : formatKey(set.get());
        float chipW = Math.min(w, Math.max(54f,
                fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, label, 10f) + 14f));
        float chipH = 16f;
        float cx = x + w - chipW;
        float cy = y + 2.5f;
        int chipFill = ShadePalette.lerpColor(
                ShadePalette.HUD_PANEL_BG, ShadePalette.ACCENT_START, focusBlend * 0.22f);
        int chipStroke = ShadePalette.lerpColor(
                ShadePalette.STROKE_SUBTLE, ShadePalette.ACCENT_END, focusBlend);

        gfx.drawRoundedRect(cx, cy, chipW, chipH, 4f,
                ShadePalette.scaleAlpha(chipFill, alpha),
                ShadePalette.scaleAlpha(chipStroke, alpha), 0.9f);
        if (focusBlend > 0.01f) {
            gfx.drawRoundedRect(cx + 1f, cy + 1f, Math.max(0f, chipW - 2f), 1f, 0.5f,
                    ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, alpha * focusBlend * 0.24f), 0, 0f);
        }
        fonts.drawString(
                FontFamily.JETBRAINS_MONO_MEDIUM, label,
                cx + 7f, cy + 3f, 10f,
                ShadePalette.scaleAlpha(
                        ShadePalette.lerpColor(ShadePalette.TEXT_SECONDARY, ShadePalette.PARTICLE_TINT, focusBlend),
                        alpha)
        );
        return y + 24f;
    }

    private float renderColorRow(
            GlassRenderEngine gfx, ShadeFontRenderer fonts,
            float x, float y, float w, Setting.ColorSetting set, float alpha
    ) {
        fonts.drawString(FontFamily.PLUS_JAKARTA_MEDIUM, set.name(),
                x, y + 7f, 10f,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, alpha));

        float size = 14f;
        float gap = 6f;
        float totalW = COLOR_PRESETS.length * (size + gap) - gap;
        float startX = x + w - totalW;
        float cy = y + 4f;

        for (int preset : COLOR_PRESETS) {
            boolean active = (set.get() & 0x00FFFFFF) == (preset & 0x00FFFFFF);
            float centerX = startX + size * 0.5f;
            float centerY = cy + size * 0.5f;
            if (active) {
                gfx.drawCircle(centerX, centerY, size * 0.5f + 2.2f,
                        0, ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, alpha), 1f);
            }
            gfx.drawCircle(centerX, centerY, size * 0.5f,
                    ShadePalette.scaleAlpha(preset, alpha),
                    ShadePalette.scaleAlpha(active ? ShadePalette.TEXT_PRIMARY : ShadePalette.STROKE_SUBTLE,
                            alpha * (active ? 0.9f : 0.65f)),
                    active ? 1.1f : 0.7f);
            startX += size + gap;
        }
        return y + 28f;
    }

    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button,
            int screenW,
            int screenH,
            ShadeFontRenderer fonts
    ) {
        if (!open) return false;
        listeningBind = null;

        Layout layout = layoutFor(screenW, screenH, openAnim.get());
        if (handEditorOpen) {
            float widthRatio = screenW < 600 ? 0.96f : 0.74f;
            float heightRatio = screenH < 560 ? 0.90f : 0.70f;
            float modalW = Math.min(screenW - 16f, Math.min(1200f, screenW * widthRatio));
            float modalH = Math.min(screenH - 16f, Math.min(760f, screenH * heightRatio));
            float modalX = (screenW - modalW) * 0.5f;
            float modalY = (screenH - modalH) * 0.5f;
            if (button == 0 && mouseX >= modalX + modalW - 86f && mouseX <= modalX + modalW - 20f
                    && mouseY >= modalY + 12f && mouseY <= modalY + 37f) {
                handEditorOpen = false;
                return true;
            }
            float viewerX = modalX + 16f;
            float viewerControlY = modalY + 64f;
            if (button == 0 && mouseY >= viewerControlY && mouseY <= viewerControlY + 20f) {
                if (mouseX >= viewerX + 10f && mouseX <= viewerX + 64f) {
                    handGridVisible = !handGridVisible;
                    return true;
                }
                if (mouseX >= viewerX + 70f && mouseX <= viewerX + 156f) {
                    handGridVisible = true;
                    return true;
                }
            }
            float panelX = modalX + 16f + (modalW * 0.57f - 20f) + 14f;
            float panelW = modalX + modalW - 16f - panelX;
            float tabW = (panelW - 8f) / 3f;
            if (button == 0 && mouseY >= modalY + 58f && mouseY <= modalY + 82f
                    && mouseX >= panelX && mouseX <= panelX + panelW) {
                handEditorTab = Math.max(0, Math.min(2, (int) ((mouseX - panelX) / (tabW + 4f))));
                return true;
            }
            float handRowsY = modalY + 126f;
            if (button == 0 && handEditorTab == 0) {
                for (int i = 0; i < 3; i++) {
                    float rowY = handRowsY + i * 48f;
                    if (mouseX >= panelX && mouseX <= panelX + panelW
                            && mouseY >= rowY && mouseY <= rowY + 30f) {
                        if (i == 0) handVisible = !handVisible;
                        else if (i == 1) handLeftVisible = !handLeftVisible;
                        else handRightVisible = !handRightVisible;
                        return true;
                    }
                }
            }
            if (button == 0 && handEditorTab == 2) {
                if (mouseX >= panelX && mouseX <= panelX + panelW
                        && mouseY >= handRowsY && mouseY <= handRowsY + 30f) {
                    handSwingEnabled = !handSwingEnabled;
                    return true;
                }
                float speedTrackY = handRowsY + 48f + 22f;
                float amplitudeTrackY = handRowsY + 96f + 22f;
                if (mouseX >= panelX - 4f && mouseX <= panelX + panelW + 4f
                        && mouseY >= speedTrackY - 7f && mouseY <= speedTrackY + 12f) {
                    draggingHandSlider = 0;
                    handSliderTrackX = panelX;
                    handSliderTrackW = panelW;
                    applyHandSliderMouse(mouseX);
                    return true;
                }
                if (mouseX >= panelX - 4f && mouseX <= panelX + panelW + 4f
                        && mouseY >= amplitudeTrackY - 7f && mouseY <= amplitudeTrackY + 12f) {
                    draggingHandSlider = 1;
                    handSliderTrackX = panelX;
                    handSliderTrackW = panelW;
                    applyHandSliderMouse(mouseX);
                    return true;
                }
            }
            if (button == 0 && handEditorTab == 1
                    && mouseY >= modalY + 242f && mouseY <= modalY + 265f
                    && mouseX >= panelX && mouseX <= panelX + Math.min(126f, panelW)) {
                handMaterialColor = 0xFF9B7BFF;
                return true;
            }
            if (button == 0 && handEditorTab == 1
                    && mouseY >= modalY + 156f && mouseY <= modalY + 176f
                    && mouseX >= panelX && mouseX <= panelX + panelW) {
                float swatchGap = Math.min(8f, Math.max(3f, (panelW - 84f) / 5f));
                float swatchSize = Math.min(20f, (panelW - swatchGap * 5f) / 6f);
                int index = (int) ((mouseX - panelX) / (swatchSize + swatchGap));
                if (index >= 0 && index < HAND_COLOR_PRESETS.length) {
                    float swatchX = panelX + index * (swatchSize + swatchGap);
                    if (mouseX <= swatchX + swatchSize) {
                        handMaterialColor = HAND_COLOR_PRESETS[index];
                    }
                }
                return true;
            }
            return true;
        }

        if (layout.previewVisible()
                && mouseX >= layout.previewX() && mouseX <= layout.previewX() + layout.previewW()
                && mouseY >= layout.y() && mouseY <= layout.y() + layout.h()) {
            float px = layout.previewX();
            float py = layout.y();
            float pw = layout.previewW();
            float scale = layout.scale();
            if (button == 0 && mouseX >= px + pw - 30f * scale
                    && mouseY >= py + 8f * scale && mouseY <= py + 32f * scale) {
                previewModule = null;
                return true;
            }
            float controlsY = py + layout.h() - 52f * scale;
            float gap = 5f * scale;
            float controlW = (pw - 28f * scale - gap * 2f) / 3f;
            if (button == 0 && mouseY >= controlsY && mouseY <= controlsY + 24f * scale) {
                float relativeX = (float) mouseX - (px + 12f * scale);
                if (relativeX >= 0f && relativeX <= controlW) {
                    previewAuto = !previewAuto;
                    return true;
                }
                if (relativeX >= controlW + gap && relativeX <= controlW * 2f + gap) {
                    previewRepeat = !previewRepeat;
                    return true;
                }
                if (relativeX >= (controlW + gap) * 2f) {
                    previewPhase = 0f;
                    previewAuto = true;
                    previewRepeat = false;
                    return true;
                }
            }
            return true;
        }

        SearchBounds topSearch = searchBounds(layout);
        float topLanguageX = layout.contentX() + layout.contentW() - 28f * layout.scale();
        float topHandX = topLanguageX - 62f * layout.scale();
        if (button == 0 && mouseX >= topHandX && mouseX <= topHandX + 56f * layout.scale()
                && mouseY >= topSearch.y() && mouseY <= topSearch.y() + topSearch.h()) {
            handEditorOpen = true;
            searchFocused = false;
            return true;
        }

        float x = layout.x();
        float y = layout.y();
        float sbW = layout.sidebarW();

        float catY = y + 56f;
        for (Category cat : Category.values()) {
            if (button == 0 && mouseX >= x + 14f && mouseX <= x + sbW - 6f && mouseY >= catY && mouseY <= catY + 26f) {
                selectedCategory = cat;
                searchFocused = false;
                scrollOffset = 0f;
                return true;
            }
            catY += 32f;
        }

        SearchBounds search = searchBounds(layout);
        if (button == 0 && mouseX >= search.x() && mouseX <= search.x() + search.w()
                && mouseY >= search.y() && mouseY <= search.y() + search.h()) {
            float clearX = search.x() + search.w() - 20f * layout.scale();
            if (!searchQuery.isEmpty() && mouseX >= clearX - 2f * layout.scale()) {
                searchQuery = "";
                scrollOffset = 0f;
            }
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        float contentX = layout.contentX();
        float contentY = layout.contentY();
        float contentW = layout.contentW();
        float contentH = layout.contentH();
        if (mouseX < contentX || mouseX > contentX + contentW
                || mouseY < contentY || mouseY > contentY + contentH) {
            return false;
        }
        float contentTotalH = getGridContentHeight(contentW);
        scrollOffset = Math.max(0f, Math.min(scrollOffset,
                Math.max(0f, contentTotalH - contentH)));

        for (CardLayout card : buildCardLayouts(contentX, contentY, contentW, contentH)) {
            Module mod = card.module();
            float cardX = card.x();
            float cardY = card.y();
            float cardW = card.w();
            float totalCardH = card.height();

            float switchW = 30f;
            float switchX = cardX + cardW - switchW - 12f;
            float switchH = 16f;
            float switchY = cardY + (HEADER_ROW_H - switchH) * 0.5f;
            String keyLabel = formatKey(mod.keyCode());
            float keyW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, keyLabel, 10f) + 10f;
            float keyX = switchX - keyW - 8f;
            float previewButtonX = keyX - 34f;
            if (button == 0 && mouseX >= previewButtonX && mouseX <= previewButtonX + 30f
                    && mouseY >= switchY && mouseY <= switchY + switchH
                    && mouseY >= cardY && mouseY <= cardY + HEADER_ROW_H) {
                previewModule = previewModule == mod ? null : mod;
                previewPhase = 0f;
                return true;
            }
            if (button == 0 && mouseX >= switchX - 4f && mouseX <= switchX + switchW + 4f
                    && mouseY >= cardY && mouseY <= cardY + HEADER_ROW_H) {
                mod.toggle();
                return true;
            }

            if (mouseX >= cardX && mouseX <= cardX + cardW
                    && mouseY >= cardY && mouseY <= cardY + HEADER_ROW_H) {
                if (button == 0 || button == 1) {
                    mod.setExpanded(!mod.isExpanded());
                    return true;
                }
            }

            if (mod.isExpanded() && mouseY >= cardY + HEADER_ROW_H
                    && mouseY <= cardY + totalCardH
                    && mouseX >= cardX && mouseX <= cardX + cardW) {
                float panelX = cardX + 12f;
                float panelW = cardW - 24f;
                float rowY = cardY + HEADER_ROW_H + 6f;

                for (Setting<?> setting : mod.settings()) {
                    if (!setting.isVisible()) continue;

                    if (setting instanceof Setting.BooleanSetting boolSet) {
                        if (button == 0 && mouseY >= rowY && mouseY < rowY + 24f) {
                            boolSet.toggle();
                            return true;
                        }
                        rowY += 24f;
                    } else if (setting instanceof Setting.SliderSetting sliderSet) {
                        if (button == 0 && mouseY >= rowY + 12f && mouseY <= rowY + 23f
                                && mouseX >= panelX && mouseX <= panelX + panelW) {
                            draggingSlider = sliderSet;
                            dragTrackX = panelX;
                            dragTrackW = panelW;
                            applySliderMouse(mouseX);
                            return true;
                        }
                        rowY += 24f;
                    } else if (setting instanceof Setting.ModeSetting modeSet) {
                        float pillY = rowY + 17f;
                        float pillX = panelX;
                        for (String mode : modeSet.modes()) {
                            float mw = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_MEDIUM, mode, 10.5f) + 14f;
                            if (button == 0 && mouseX >= pillX && mouseX <= pillX + mw
                                    && mouseY >= pillY && mouseY <= pillY + 18f) {
                                modeSet.set(mode);
                                return true;
                            }
                            pillX += mw + 5f;
                        }
                        rowY += 42f;
                    } else if (setting instanceof Setting.BindSetting bindSet) {
                        if (button == 0 && mouseY >= rowY && mouseY < rowY + 24f) {
                            listeningBind = bindSet;
                            return true;
                        }
                        rowY += 24f;
                    } else if (setting instanceof Setting.ColorSetting colorSet) {
                        float size = 14f, gap = 6f;
                        float startX = panelX + panelW - (COLOR_PRESETS.length * (size + gap) - gap);
                        float cy = rowY + 4f;
                        for (int preset : COLOR_PRESETS) {
                            if (button == 0 && mouseX >= startX && mouseX <= startX + size
                                    && mouseY >= cy && mouseY <= cy + size) {
                                colorSet.set(preset);
                                return true;
                            }
                            startX += size + gap;
                        }
                        rowY += 28f;
                    }
                }
            }
        }
        return false;
    }

    public void mouseDragged(double mouseX, double mouseY, int button) {
        if (button != 0) return;
        if (draggingSlider != null) {
            applySliderMouse(mouseX);
        } else if (draggingHandSlider >= 0) {
            applyHandSliderMouse(mouseX);
        }
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            draggingSlider = null;
            draggingHandSlider = -1;
        }
    }

    private void applyHandSliderMouse(double mouseX) {
        if (draggingHandSlider < 0) return;
        float ratio = Easing.clamp01(((float) mouseX - handSliderTrackX) / Math.max(1f, handSliderTrackW));
        if (draggingHandSlider == 0) {
            handSwingSpeed = 0.1f + ratio * 1.9f;
        } else {
            handSwingAmplitude = ratio;
        }
    }

    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double verticalAmount,
            int screenW,
            int screenH
    ) {
        if (!open || verticalAmount == 0.0) return false;
        // The modal owns pointer input while open; never scroll the module grid behind it.
        if (handEditorOpen) return true;

        Layout layout = layoutFor(screenW, screenH, openAnim.get());
        float contentX = layout.contentX();
        float contentY = layout.contentY();
        float contentW = layout.contentW();
        float contentH = layout.contentH();

        // Only the module viewport consumes wheel input; sidebar and empty
        // space remain available to the game screen.
        if (mouseX < contentX || mouseX > contentX + contentW
                || mouseY < contentY || mouseY > contentY + contentH) {
            return false;
        }

        float contentTotalH = getGridContentHeight(contentW);
        float maxScroll = Math.max(0f, contentTotalH - contentH);
        scrollOffset = Math.max(0f, Math.min(
                maxScroll,
                scrollOffset - (float) (verticalAmount * 22.0)
        ));
        return true;
    }

    public boolean keyPressed(int keyCode) {
        if (!open) return false;
        if (listeningBind != null) {
            listeningBind.set(keyCode == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : keyCode);
            listeningBind = null;
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (!searchQuery.isEmpty()) {
                int end = searchQuery.offsetByCodePoints(searchQuery.length(), -1);
                searchQuery = searchQuery.substring(0, end);
                scrollOffset = 0f;
            }
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_DELETE) {
            searchQuery = "";
            scrollOffset = 0f;
            return true;
        }
        if (handEditorOpen && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            handEditorOpen = false;
            draggingHandSlider = -1;
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            searchFocused = false;
            return true;
        }
        return false;
    }

    /**
     * Returns a renderer-facing immutable snapshot of the current hand options.
     * Rendering code can consume this without depending on ClickGUI internals.
     */
    public HandRenderSettings handRenderSettings() {
        return new HandRenderSettings(
                handVisible,
                handLeftVisible,
                handRightVisible,
                handSwingEnabled,
                handSwingSpeed,
                handSwingAmplitude,
                handMaterialColor,
                handGridVisible,
                handSwingPhase
        );
    }

    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        if (!open || !searchFocused || event == null || !event.isAllowedChatCharacter()) {
            return false;
        }
        String typed = event.codepointAsString();
        if (typed.isEmpty() || searchQuery.codePointCount(0, searchQuery.length()) >= 48) {
            return true;
        }
        searchQuery += typed;
        scrollOffset = 0f;
        return true;
    }

    private boolean matchesSearch(Module module) {
        if (searchQuery.isBlank()) return true;
        String query = searchQuery.toLowerCase(Locale.ROOT);
        return module.name().toLowerCase(Locale.ROOT).contains(query)
                || module.subtitle().toLowerCase(Locale.ROOT).contains(query);
    }

    private void applySliderMouse(double mouseX) {
        if (draggingSlider == null) return;
        float ratio = Easing.clamp01(((float) mouseX - dragTrackX) / Math.max(1f, dragTrackW));
        double nextVal = draggingSlider.min() + ratio * (draggingSlider.max() - draggingSlider.min());
        draggingSlider.set(nextVal);
    }

    private static String formatKey(int keyCode) {
        if (keyCode <= GLFW.GLFW_KEY_UNKNOWN) return "NONE";
        try {
            String name = GLFW.glfwGetKeyName(keyCode, 0);
            if (name != null && !name.isBlank()) {
                return name.toUpperCase(Locale.ROOT);
            }
        } catch (Throwable ignored) {
        }
        return "KEY_" + keyCode;
    }

    private static String formatNumber(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-4) {
            return Long.toString(Math.round(v));
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }
}