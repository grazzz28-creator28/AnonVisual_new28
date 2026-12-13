package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Custom: цвет фона и обои главного меню. Узор остаётся тем же, меняется только цвет. */
public class AnonCustomScreen extends AnonScreen {
    private static final int[] SWATCHES = {0x8B5CFF, 0x3D7BFF, 0x2FC8E8, 0x2FD08A, 0xE8B84A, 0xFF4D5E, 0xFF5CB8, 0x9AA0B8};
    private static final String[] MODES = {"Лучи", "Сетка", "Аврора", "Фото", "Глаз"};
    private boolean dragHue;
    private List<String> images;

    public AnonCustomScreen() {
        super("Custom", -1);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(new AnonTitleScreen());
    }

    private int pw() {
        return Math.min(380, width - 30);
    }

    private int px() {
        return (width - pw()) / 2;
    }

    private int py() {
        return Math.round(height * 0.16f);
    }

    @Override
    protected void content(DrawContext c, int mx, int my, float in) {
        if (images == null) images = UiKit.wallpapers();
        Config cfg = AnonVisual.config;
        int x = px(), y = py(), w = pw();
        float slide = (1f - in) * 12f;
        UiKit.rr(c, x, y + slide, w, 232, 16, 0x0C0820, 0.72f * in);
        UiKit.rr(c, x + 1, y + 1 + slide, w - 2, 230, 15, 0x1A1238, 0.5f * in);
        UiKit.big(c, textRenderer, "Custom", x + 16, y + 12 + slide, 1.6f, 0xFFFFFF, in);
        UiKit.text(c, textRenderer, "Цвет и обои главного меню", x + 16, y + 36 + (int) slide, 0xB9B2D8, in * 0.9f);

        // цвет
        int cy = y + 60;
        UiKit.text(c, textRenderer, "Цвет оформления", x + 16, cy, 0xE9E4FF, in);
        for (int i = 0; i < SWATCHES.length; i++) {
            float sx = x + 26 + i * 27;
            boolean sel = cfg.menuColor == SWATCHES[i];
            if (sel) UiKit.circle(c, sx, cy + 24, 11, 0xFFFFFF, in);
            UiKit.circle(c, sx, cy + 24, sel ? 9 : 10, SWATCHES[i], in);
        }
        // ползунок тона
        float hx = x + 16, hy = cy + 44, hw = w - 32;
        UiKit.rr(c, hx - 1, hy - 1, hw + 2, 12, 6, 0xFFFFFF, 0.25f * in);
        for (int i = 0; i < 60; i++) {
            float x0 = hx + hw * i / 60f;
            c.fill(Math.round(x0), Math.round(hy + 1), Math.round(hx + hw * (i + 1) / 60f) + 1, Math.round(hy + 9),
                    UiKit.argb(UiKit.hsv(i / 60f, 0.62f, 1f), in));
        }
        float thumbH = hueOf(cfg.menuColor);
        UiKit.circle(c, hx + hw * thumbH, hy + 5, 7, 0xFFFFFF, in);
        UiKit.circle(c, hx + hw * thumbH, hy + 5, 5, cfg.menuColor, in);

        // обои
        int wy = cy + 74;
        UiKit.text(c, textRenderer, "Обои", x + 16, wy, 0xE9E4FF, in);
        int tw = (w - 32 - 4 * 8) / 5;
        for (int i = 0; i < 5; i++) {
            float tx = x + 16 + i * (tw + 8);
            boolean sel = cfg.menuWallpaper == i;
            boolean over = UiKit.in(mx, my, tx, wy + 16, tw, 34);
            if (sel) UiKit.rr(c, tx - 2, wy + 14, tw + 4, 38, 11, 0xC9B6FF, in);
            UiKit.rr(c, tx, wy + 16, tw, 34, 9, UiKit.mix(0x000000, cfg.menuColor, over ? 0.35f : 0.22f), in);
            UiKit.centered(c, textRenderer, MODES[i], Math.round(tx + tw / 2f), wy + 28, 0xFFFFFF, in);
        }
        if (cfg.menuWallpaper == 3) {
            String label;
            if (images.isEmpty()) label = "Положи PNG в папку anonvisual/wallpapers";
            else label = cfg.menuImage.isEmpty() ? "Выбери картинку" : cfg.menuImage;
            int ly = wy + 58;
            boolean l = UiKit.in(mx, my, x + 16, ly, 22, 20), r = UiKit.in(mx, my, x + w - 38, ly, 22, 20);
            UiKit.rr(c, x + 16, ly, 22, 20, 10, 0xFFFFFF, (l ? 0.25f : 0.1f) * in);
            UiKit.rr(c, x + w - 38, ly, 22, 20, 10, 0xFFFFFF, (r ? 0.25f : 0.1f) * in);
            UiKit.text(c, textRenderer, "<", x + 24, ly + 6, 0xFFFFFF, in);
            UiKit.text(c, textRenderer, ">", x + w - 30, ly + 6, 0xFFFFFF, in);
            UiKit.centered(c, textRenderer, UiKit.fit(textRenderer, label, w - 100), x + w / 2, ly + 6, 0xE9E4FF, in);
        }

        // кнопка «Готово»
        int by = y + 196;
        boolean over = UiKit.in(mx, my, x + w - 116, by, 100, 24);
        UiKit.rr(c, x + w - 116, by, 100, 24, 12, 0xFFFFFF, (over ? 1f : 0.92f) * in);
        UiKit.centered(c, textRenderer, "Готово", x + w - 66, by + 8, 0x14102A, in);
        UiKit.text(c, textRenderer, "Esc назад", x + 16, by + 8, 0x8E86B8, in * 0.8f);
    }

    private static float hueOf(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        if (d < 1e-4f) return 0f;
        float h;
        if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        return h < 0 ? h + 1f : h;
    }

    private void setHue(double mx) {
        float hw = pw() - 32;
        float v = (float) Math.max(0, Math.min(1, (mx - (px() + 16)) / hw));
        AnonVisual.config.menuColor = UiKit.hsv(v * 0.999f, 0.62f, 1f);
    }

    @Override
    protected boolean clickContent(double mx, double my, int button) {
        if (button != 0) return false;
        Config cfg = AnonVisual.config;
        int x = px(), y = py(), w = pw();
        int cy = y + 60;
        for (int i = 0; i < SWATCHES.length; i++) {
            if (UiKit.in(mx, my, x + 26 + i * 27 - 12, cy + 12, 24, 24)) {
                cfg.menuColor = SWATCHES[i];
                cfg.save();
                return true;
            }
        }
        if (UiKit.in(mx, my, x + 10, cy + 40, w - 20, 18)) {
            dragHue = true;
            setHue(mx);
            return true;
        }
        int wy = cy + 74;
        int tw = (w - 32 - 4 * 8) / 5;
        for (int i = 0; i < 5; i++) {
            if (UiKit.in(mx, my, x + 16 + i * (tw + 8), wy + 16, tw, 34)) {
                cfg.menuWallpaper = i;
                if (i == 3 && cfg.menuImage.isEmpty() && !images.isEmpty()) cfg.menuImage = images.get(0);
                cfg.save();
                return true;
            }
        }
        if (cfg.menuWallpaper == 3 && !images.isEmpty()) {
            int ly = wy + 58;
            int idx = Math.max(0, images.indexOf(cfg.menuImage));
            if (UiKit.in(mx, my, x + 16, ly, 22, 20)) {
                cfg.menuImage = images.get((idx + images.size() - 1) % images.size());
                cfg.save();
                return true;
            }
            if (UiKit.in(mx, my, x + w - 38, ly, 22, 20)) {
                cfg.menuImage = images.get((idx + 1) % images.size());
                cfg.save();
                return true;
            }
        }
        if (UiKit.in(mx, my, x + w - 116, y + 196, 100, 24)) {
            close();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragHue) {
            setHue(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragHue) {
            dragHue = false;
            AnonVisual.config.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }
}
