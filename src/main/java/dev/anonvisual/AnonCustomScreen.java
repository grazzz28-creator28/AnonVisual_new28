package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Custom: цвет фона и обои главного меню. Узор остаётся тем же, меняется только цвет. */
public class AnonCustomScreen extends AnonScreen {
    private static final int[] SWATCHES = {0x8B5CFF, 0x3D7BFF, 0x2FC8E8, 0x2FD08A, 0xE8B84A, 0xFF4D5E, 0xFF5CB8, 0x9AA0B8};
    private static final String[] MODES = {"Лучи", "Сетка", "Аврора", "Фото", "Глаз", "FHD"};
    private boolean dragHue;
    private List<String> images;

    public AnonCustomScreen() {
        super("Custom", -1);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(new AnonTitleScreen());
    }

    private static final int PH = 244;
    private static final int Y_COLOR = 34, Y_HUE = 80, Y_WALL = 98, Y_TILE = 112, Y_IMG = 144, Y_BTN = 168, Y_BT = 182, Y_DONE = 214;
    private static final String[] BTN_STYLES = {"Liquid Glass", "iOS"};

    private int pw() {
        return Math.min(380, width - 30);
    }

    private int px() {
        return (width - pw()) / 2;
    }

    private int py() {
        return Math.max(6, (height - PH) / 2);
    }

    @Override
    protected void content(DrawContext c, int mx, int my, float in) {
        if (images == null) images = UiKit.wallpapers();
        Config cfg = AnonVisual.config;
        int x = px(), y = py(), w = pw();
        float slide = (1f - in) * 12f;
        UiKit.rr(c, x, y + slide, w, PH, 16, 0x0C0820, 0.72f * in);
        UiKit.rr(c, x + 1, y + 1 + slide, w - 2, PH - 2, 15, 0x1A1238, 0.5f * in);
        UiKit.big(c, textRenderer, "Custom", x + 16, y + 8 + slide, 1.5f, 0xFFFFFF, in);

        // цвет
        int cy = y + Y_COLOR;
        UiKit.text(c, textRenderer, "Цвет оформления", x + 16, cy, 0xE9E4FF, in);
        for (int i = 0; i < SWATCHES.length; i++) {
            float sx = x + 26 + i * 27;
            boolean sel = cfg.menuColor == SWATCHES[i];
            if (sel) UiKit.circle(c, sx, cy + 24, 11, 0xFFFFFF, in);
            UiKit.circle(c, sx, cy + 24, sel ? 9 : 10, SWATCHES[i], in);
        }
        // ползунок тона
        float hx = x + 16, hy = y + Y_HUE, hw = w - 32;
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
        UiKit.text(c, textRenderer, "Обои", x + 16, y + Y_WALL, 0xE9E4FF, in);
        int tw = (w - 32 - (MODES.length - 1) * 8) / MODES.length;
        for (int i = 0; i < MODES.length; i++) {
            float tx = x + 16 + i * (tw + 8);
            boolean sel = cfg.menuWallpaper == i;
            boolean over = UiKit.in(mx, my, tx, y + Y_TILE, tw, 26);
            if (sel) UiKit.rr(c, tx - 2, y + Y_TILE - 2, tw + 4, 30, 11, 0xC9B6FF, in);
            UiKit.rr(c, tx, y + Y_TILE, tw, 26, 9, UiKit.mix(0x000000, cfg.menuColor, over ? 0.35f : 0.22f), in);
            UiKit.centered(c, textRenderer, MODES[i], Math.round(tx + tw / 2f), y + Y_TILE + 9, 0xFFFFFF, in);
        }
        if (cfg.menuWallpaper == 3 || cfg.menuWallpaper == 5) {
            String label;
            if (cfg.menuWallpaper == 5) label = UiKit.ART_NAMES[Math.max(0, Math.min(UiKit.ART_NAMES.length - 1, cfg.menuArt))];
            else if (images.isEmpty()) label = "Положи PNG в папку anonvisual/wallpapers";
            else label = cfg.menuImage.isEmpty() ? "Выбери картинку" : cfg.menuImage;
            int ly = y + Y_IMG;
            boolean l = UiKit.in(mx, my, x + 16, ly, 22, 20), r = UiKit.in(mx, my, x + w - 38, ly, 22, 20);
            UiKit.rr(c, x + 16, ly, 22, 20, 10, 0xFFFFFF, (l ? 0.25f : 0.1f) * in);
            UiKit.rr(c, x + w - 38, ly, 22, 20, 10, 0xFFFFFF, (r ? 0.25f : 0.1f) * in);
            UiKit.text(c, textRenderer, "<", x + 24, ly + 6, 0xFFFFFF, in);
            UiKit.text(c, textRenderer, ">", x + w - 30, ly + 6, 0xFFFFFF, in);
            UiKit.centered(c, textRenderer, UiKit.fit(textRenderer, label, w - 100), x + w / 2, ly + 6, 0xE9E4FF, in);
        }

        // стиль кнопок
        UiKit.text(c, textRenderer, "Кнопки", x + 16, y + Y_BTN, 0xE9E4FF, in);
        int bw = (w - 32 - 8) / 2;
        for (int i = 0; i < 2; i++) {
            float bx = x + 16 + i * (bw + 8);
            boolean sel = cfg.menuButtons == i;
            boolean over = UiKit.in(mx, my, bx, y + Y_BT, bw, 24);
            if (sel) UiKit.rr(c, bx - 2, y + Y_BT - 2, bw + 4, 28, 14, 0xC9B6FF, in);
            // кнопка показана в своём стиле независимо от выбранного
            int saved = cfg.menuButtons;
            cfg.menuButtons = i;
            UiKit.button(c, bx, y + Y_BT, bw, 24, 12, over ? 1f : 0f, in, true);
            cfg.menuButtons = saved;
            UiKit.centered(c, textRenderer, BTN_STYLES[i], Math.round(bx + bw / 2f), y + Y_BT + 8, 0xFFFFFF, in);
        }

        // кнопка «Готово»
        int by = y + Y_DONE;
        boolean over = UiKit.in(mx, my, x + w - 116, by, 100, 24);
        UiKit.button(c, x + w - 116, by, 100, 24, 12, over ? 1f : 0f, in, true);
        UiKit.centered(c, textRenderer, "Готово", x + w - 66, by + 8, 0xFFFFFF, in);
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
        int cy = y + Y_COLOR;
        for (int i = 0; i < SWATCHES.length; i++) {
            if (UiKit.in(mx, my, x + 26 + i * 27 - 12, cy + 12, 24, 24)) {
                cfg.menuColor = SWATCHES[i];
                cfg.save();
                return true;
            }
        }
        if (UiKit.in(mx, my, x + 10, y + Y_HUE - 4, w - 20, 18)) {
            dragHue = true;
            setHue(mx);
            return true;
        }
        int tw = (w - 32 - (MODES.length - 1) * 8) / MODES.length;
        for (int i = 0; i < MODES.length; i++) {
            if (UiKit.in(mx, my, x + 16 + i * (tw + 8), y + Y_TILE, tw, 26)) {
                cfg.menuWallpaper = i;
                if (i == 3 && cfg.menuImage.isEmpty() && !images.isEmpty()) cfg.menuImage = images.get(0);
                cfg.save();
                return true;
            }
        }
        if (cfg.menuWallpaper == 5) {
            int ly = y + Y_IMG;
            int n = UiKit.ART_NAMES.length;
            if (UiKit.in(mx, my, x + 16, ly, 22, 20)) {
                cfg.menuArt = (cfg.menuArt + n - 1) % n;
                cfg.save();
                return true;
            }
            if (UiKit.in(mx, my, x + w - 38, ly, 22, 20)) {
                cfg.menuArt = (cfg.menuArt + 1) % n;
                cfg.save();
                return true;
            }
        }
        if (cfg.menuWallpaper == 3 && !images.isEmpty()) {
            int ly = y + Y_IMG;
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
        int bw = (w - 32 - 8) / 2;
        for (int i = 0; i < 2; i++) {
            if (UiKit.in(mx, my, x + 16 + i * (bw + 8), y + Y_BT, bw, 24)) {
                cfg.menuButtons = i;
                cfg.save();
                return true;
            }
        }
        if (UiKit.in(mx, my, x + w - 116, y + Y_DONE, 100, 24)) {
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
