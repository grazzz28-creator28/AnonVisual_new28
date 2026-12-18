package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Общие помощники для экранов в стиле заставки: фон с лучами, шрифт Montserrat, скруглённые заливки. */
public final class UiKit {
    private static final Style STYLE = Style.EMPTY.withFont(Identifier.of("anonvisual", "ui"));
    public static final int[] PALETTE = {0x5B3FD0, 0x2F6BFF, 0xD0409A, 0x20A878, 0xE08A2E, 0x8B3FD0, 0x2FA3C8, 0xC84040};

    private UiKit() {}

    // ---------------------------------------------------------------- текст

    public static Text t(String s) {
        return Text.literal(s).setStyle(STYLE);
    }

    public static int w(TextRenderer tr, String s) {
        return tr.getWidth(t(s));
    }

    public static String fit(TextRenderer tr, String s, int width) {
        while (s.length() > 1 && w(tr, s) > width) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static int argb(int rgb, float a) {
        return Math.round(Math.max(0f, Math.min(1f, a)) * 255f) << 24 | (rgb & 0xFFFFFF);
    }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int rgb, float a) {
        if (a < 0.03f) return;
        c.drawText(tr, t(s), x, y, argb(rgb, a), false);
    }

    public static void big(DrawContext c, TextRenderer tr, String s, float x, float y, float scale, int rgb, float a) {
        if (a < 0.03f) return;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(tr, t(s), 0, 0, argb(rgb, a), false);
        c.getMatrices().pop();
    }

    public static void bigCentered(DrawContext c, TextRenderer tr, String s, float cx, float y, float scale, int rgb, float a) {
        big(c, tr, s, cx - w(tr, s) * scale / 2f, y, scale, rgb, a);
    }

    public static void centered(DrawContext c, TextRenderer tr, String s, int cx, int y, int rgb, float a) {
        text(c, tr, s, cx - w(tr, s) / 2, y, rgb, a);
    }

    // ---------------------------------------------------------------- математика

    public static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    public static float ease(float v) {
        v = clamp(v);
        return v * v * (3 - 2 * v);
    }

    public static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        x ^= x >>> 16;
        return (x & 0xFFFF) / 65535f;
    }

    public static int mix(int a, int b, float t) {
        t = clamp(t);
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    public static boolean in(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static float time() {
        return Util.getMeasuringTimeMs() / 1000f;
    }

    // ---------------------------------------------------------------- фигуры

    // Фигуры рисуются текстурой со сглаженным кругом (билинейная фильтрация) в сетке 1/16 пикселя интерфейса,
    // поэтому края гладкие при любом масштабе интерфейса и плитки плавно меняют размер.
    private static final float K = 16f;
    private static final Identifier CIRCLE = Identifier.of("anonvisual", "ui_circle");
    private static final Identifier CIRCLE_INV = Identifier.of("anonvisual", "ui_circle_inv");
    private static boolean shapesTried, shapesOk;

    private static boolean shapes() {
        if (shapesTried) return shapesOk;
        shapesTried = true;
        try {
            for (int pass = 0; pass < 2; pass++) {
                net.minecraft.client.texture.NativeImage img = new net.minecraft.client.texture.NativeImage(64, 64, true);
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) {
                        int hit = 0;
                        for (int sy = 0; sy < 4; sy++) {
                            for (int sx = 0; sx < 4; sx++) {
                                double dx = x + (sx + 0.5) / 4 - 32, dy = y + (sy + 0.5) / 4 - 32;
                                if (dx * dx + dy * dy <= 32 * 32) hit++;
                            }
                        }
                        int alpha = Math.round(hit * 255f / 16f);
                        if (pass == 1) alpha = 255 - alpha;
                        img.setColorArgb(x, y, alpha << 24 | 0xFFFFFF);
                    }
                }
                net.minecraft.client.texture.NativeImageBackedTexture tex = new net.minecraft.client.texture.NativeImageBackedTexture(img);
                tex.setFilter(true, false);
                tex.setClamp(true);
                mc().getTextureManager().registerTexture(pass == 0 ? CIRCLE : CIRCLE_INV, tex);
            }
            shapesOk = true;
        } catch (Throwable e) {
            shapesOk = false;
        }
        return shapesOk;
    }

    private static void corners(DrawContext c, Identifier tex, int W, int H, int R, int col) {
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex, 0, 0, 0f, 0f, R, R, 32, 32, 64, 64, col);
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex, W - R, 0, 32f, 0f, R, R, 32, 32, 64, 64, col);
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex, 0, H - R, 0f, 32f, R, R, 32, 32, 64, 64, col);
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex, W - R, H - R, 32f, 32f, R, R, 32, 32, 64, 64, col);
    }

    /** Скруглённый прямоугольник со сглаженными краями. */
    public static void rr(DrawContext c, float fx, float fy, float fw, float fh, float fr, int rgb, float a) {
        if (a <= 0.004f || fw <= 0.05f || fh <= 0.05f) return;
        int col = argb(rgb, a);
        int W = Math.round(fw * K), H = Math.round(fh * K);
        int R = Math.round(Math.max(0f, Math.min(fr, Math.min(fw, fh) / 2f)) * K);
        c.getMatrices().push();
        c.getMatrices().translate(fx, fy, 0);
        c.getMatrices().scale(1f / K, 1f / K, 1f);
        if (R <= 1 || !shapes()) {
            c.fill(0, 0, W, H, col);
        } else {
            c.fill(R, 0, W - R, H, col);
            if (H > 2 * R) {
                c.fill(0, R, R, H - R, col);
                c.fill(W - R, R, W, H - R, col);
            }
            corners(c, CIRCLE, W, H, R, col);
        }
        c.getMatrices().pop();
    }

    public static void circle(DrawContext c, float cx, float cy, float r, int rgb, float a) {
        if (a <= 0.004f || r <= 0.05f) return;
        if (!shapes()) {
            c.fill(Math.round(cx - r), Math.round(cy - r), Math.round(cx + r), Math.round(cy + r), argb(rgb, a));
            return;
        }
        int D = Math.round(r * 2 * K);
        c.getMatrices().push();
        c.getMatrices().translate(cx - r, cy - r, 0);
        c.getMatrices().scale(1f / K, 1f / K, 1f);
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, CIRCLE, 0, 0, 0f, 0f, D, D, 64, 64, 64, 64, argb(rgb, a));
        c.getMatrices().pop();
    }

    /** Картинка со скруглёнными углами: углы закрашиваются цветом фона плитки. */
    public static void drawTexRounded(DrawContext c, Tex tex, float x, float y, float size, float r, int bgRgb, float a) {
        if (tex == null) return;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(1f / K, 1f / K, 1f);
        int S = Math.round(size * K);
        int R = Math.round(Math.max(0f, Math.min(r, size / 2f)) * K);
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex.id(), 0, 0, 0f, 0f, S, S,
                tex.w(), tex.h(), tex.w(), tex.h(), argb(0xFFFFFF, a));
        if (R > 1 && shapes()) corners(c, CIRCLE_INV, S, S, R, argb(bgRgb, a));
        c.getMatrices().pop();
    }

    /** Шестерёнка: кольцо и зубцы. */
    public static void gear(DrawContext c, float cx, float cy, float r, int rgb, float a) {
        circle(c, cx, cy, r * 0.8f, rgb, a);
        circle(c, cx, cy, r * 0.38f, 0x1A1238, a);
        float tw = Math.max(2f, r * 0.45f);
        for (int k = 0; k < 8; k++) {
            double ang = k * Math.PI / 4;
            float px = cx + (float) Math.cos(ang) * r * 0.95f;
            float py = cy + (float) Math.sin(ang) * r * 0.95f;
            rr(c, px - tw / 2, py - tw / 2, tw, tw, 1, rgb, a);
        }
    }

    // ---------------------------------------------------------------- фон

    /** Тёмный фон с лучами света и звёздами. Время общее для всех экранов, поэтому переходы без скачков. */
    public static void bg(DrawContext c, int w, int h) {
        float t = time();
        Config cfg = AnonVisual.config;
        int accent = cfg == null ? 0x8B5CFF : cfg.menuColor;
        int mode = cfg == null ? 0 : cfg.menuWallpaper;
        if (mode == 4) {
            eye(c, w, h, t);
            return;
        }
        if (mode == 5 && drawBundled(c, w, h)) {
            // встроенная заставка 1920x1080 с мягким мерцанием звёзд поверх
            for (int i = 0; i < 40; i++) {
                float x = hash(i * 7) * w, y = hash(i * 7 + 1) * h * 0.85f;
                float tw = 0.5f + 0.5f * (float) Math.sin(t * 1.6f + i * 2.1f);
                circle(c, x, y, 0.9f + hash(i) * 0.8f, 0xFFFFFF, 0.5f * tw);
            }
            return;
        }
        int top = mix(0x000000, accent, 0.035f);
        int bot = mix(0x000000, accent, 0.17f);
        c.fillGradient(0, 0, w, h, argb(top, 1f), argb(bot, 1f));
        boolean image = false;
        if (mode == 3) {
            image = drawWallpaper(c, w, h);
            if (image) c.fillGradient(0, 0, w, h, argb(top, 0.6f), argb(bot, 0.4f));
        }
        if (!image && mode == 1) grid(c, w, h, t, accent);
        else if (!image && mode == 2) aurora(c, w, h, t, accent);
        else if (!image) beams(c, w, h, t, accent);
        int stars = image ? 50 : 140;
        for (int i = 0; i < stars; i++) {
            float x = (((hash(i * 5) - t * 0.004f * (0.3f + hash(i + 2))) % 1f) + 1f) % 1f * w;
            float y = ((hash(i * 5 + 1) + t * 0.006f * (0.3f + hash(i + 3))) % 1f) * h;
            float tw = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * 2f + i * 1.3f));
            float rad = 0.35f + hash(i) * 0.5f;
            circle(c, x, y, rad, mix(0xFFFFFF, accent, 0.2f), 0.6f * tw);
        }
    }

    private static void beams(DrawContext c, int w, int h, float t, int accent) {
        float[][] beams = {{-0.05f, 0.55f, 0.05f, 0.16f, 0.55f}, {0.05f, 0.85f, 0.03f, 0.10f, 0.40f},
                {-0.15f, 0.30f, 0.08f, 0.22f, 0.30f}};
        int light = mix(accent, 0xFFFFFF, 0.4f);
        for (int k = 0; k < beams.length; k++) {
            float[] b = beams[k];
            float br = 0.75f + 0.25f * (float) Math.sin(t * 0.9f + k * 2);
            for (int y = 0; y < h; y += 3) {
                float ccx = b[0] * w + y * b[1] * (1f + 0.03f * (float) Math.sin(t * 0.5f + k));
                float half = b[2] * w * 0.25f + y * b[3] * 0.5f * (h / 270f) * (w / 480f);
                float fall = (float) Math.pow(1f - (float) y / h, 1.4);
                int col = mix(light, accent, Math.min(1f, y / (h * 0.5f)));
                for (int m = 1; m <= 4; m++) {
                    int x0 = Math.round(ccx - half * m / 4f), x1 = Math.round(ccx + half * m / 4f);
                    if (x1 > x0) c.fill(x0, y, x1, y + 3, argb(col, b[4] * 0.2f * fall * br));
                }
            }
        }
    }

    private static void grid(DrawContext c, int w, int h, float t, int accent) {
        int step = Math.max(16, h / 11);
        int off = Math.round((t * 6f) % step);
        int col = mix(accent, 0xFFFFFF, 0.25f);
        for (int x = -off; x < w; x += step) c.fill(x, 0, x + 1, h, argb(col, 0.07f));
        for (int y = -off; y < h; y += step) c.fill(0, y, w, y + 1, argb(col, 0.07f));
        for (int k = 3; k >= 1; k--) {
            circle(c, w * 0.8f, h * 0.2f, h * 0.12f * k, accent, 0.05f);
            circle(c, w * 0.15f, h * 0.85f, h * 0.1f * k, accent, 0.04f);
        }
    }

    private static void aurora(DrawContext c, int w, int h, float t, int accent) {
        int light = mix(accent, 0xFFFFFF, 0.35f);
        for (int x = 0; x < w; x += 4) {
            float wave = (float) (Math.sin(x * 0.012f + t * 0.35f) * 0.5 + Math.sin(x * 0.027f - t * 0.2f) * 0.5);
            int y0 = Math.round(h * 0.18f + wave * h * 0.08f);
            int y1 = Math.round(h * 0.75f + wave * h * 0.05f);
            float a = 0.22f + 0.1f * (float) Math.sin(x * 0.02f + t * 0.5f);
            c.fillGradient(x, y0, x + 4, y1, argb(light, 0f), argb(accent, a));
        }
    }

    // ---------------------------------------------------------------- глаз (обои)

    private static float eyeGx, eyeGy, eyeT = -1f;

    private static float vn(float x, float y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        float a = hash(xi * 374761 + yi * 668265), b = hash((xi + 1) * 374761 + yi * 668265);
        float d = hash(xi * 374761 + (yi + 1) * 668265), e = hash((xi + 1) * 374761 + (yi + 1) * 668265);
        return (a + (b - a) * fx) + ((d + (e - d) * fx) - (a + (b - a) * fx)) * fy;
    }

    private static float fbm(float x, float y) {
        return vn(x, y) * 0.55f + vn(x * 2.1f + 5f, y * 2.1f + 3f) * 0.3f + vn(x * 4.3f + 9f, y * 4.3f + 1f) * 0.15f;
    }

    private static int rgbf(float r, float g, float b) {
        return Math.round(clamp(r) * 255) << 16 | Math.round(clamp(g) * 255) << 8 | Math.round(clamp(b) * 255);
    }

    private static void eye(DrawContext c, int w, int h, float t) {
        // фон: тёмно-красный
        c.fillGradient(0, 0, w, h, argb(0x090203, 1f), argb(0x1B0508, 1f));
        // курсор -> направление взгляда (с плавным следованием)
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        float tx = 0f, ty = 0f;
        if (mc != null && mc.getWindow() != null) {
            double mxs = mc.mouse.getX() * w / (double) mc.getWindow().getWidth();
            double mys = mc.mouse.getY() * h / (double) mc.getWindow().getHeight();
            tx = clamp2((float) ((mxs - w / 2.0) / (w * 0.4)));
            ty = clamp2((float) ((mys - h / 2.0) / (h * 0.4)));
        }
        float dt = eyeT < 0 ? 1f : Math.min(0.1f, Math.max(0f, t - eyeT));
        eyeT = t;
        float k = 1f - (float) Math.exp(-dt * 9f);
        eyeGx += (tx - eyeGx) * k;
        eyeGy += (ty - eyeGy) * k;
        // моргание
        float ph = (t % 6.5f);
        float blink = ph > 6.2f ? (float) Math.sin((ph - 6.2f) / 0.3f * Math.PI) : 0f;
        float openK = 1f - 0.92f * blink;

        float hh = h * 0.25f * openK, hhFull = h * 0.25f;
        float wHalf = Math.min(hhFull * 2.45f, w * 0.43f);
        float cx = w / 2f + eyeGx * w * 0.012f, cy = h / 2f + eyeGy * h * 0.015f;
        float R = wHalf * 1.05f;
        float thx = eyeGx * 0.95f, thy = eyeGy * 0.5f;
        float gX = (float) (Math.sin(thx) * Math.cos(thy)), gY = (float) Math.sin(thy), gZ = (float) (Math.cos(thx) * Math.cos(thy));
        // базис вокруг направления взгляда
        float ux = gZ, uy = 0f, uz = -gX;
        float ul = (float) Math.sqrt(ux * ux + uz * uz);
        ux /= ul; uz /= ul;
        float vx = gY * uz - 0f, vy = gZ * ux - gX * uz, vz = 0f - gY * ux;
        float vl = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        vx /= vl; vy /= vl; vz /= vl;
        final float irisD = 0.892f, pupD = 0.982f;

        int ch = Math.max(3, Math.round(h / 66f));
        int cw = Math.max(2, Math.round(ch * 0.75f));
        int x0 = Math.max(0, Math.round(cx - wHalf * 1.3f)), x1 = Math.min(w, Math.round(cx + wHalf * 1.3f));
        int y0 = Math.max(0, Math.round(cy - hhFull * 1.8f)), y1 = Math.min(h, Math.round(cy + hhFull * 1.8f));
        for (int py = y0; py < y1; py += ch) {
            for (int px = x0; px < x1; px += cw) {
                float fx = px + cw / 2f, fy = py + ch / 2f;
                float u = (fx - cx) / wHalf;
                float nu = (fy - cy) / Math.max(1f, hh) + 0.14f * u;
                float lid = u > -1f && u < 1f ? (float) Math.pow(1f - u * u, 0.7) : 0f;
                float r, g, b, lum;
                float edge = lid > 0 ? 1f - Math.abs(nu) / lid : -1f;
                if (edge <= 0f) {
                    // кожа вокруг глаза
                    float dist = Math.max(Math.abs(u) * 0.8f - 0.8f, Math.abs(nu) * 0.5f);
                    float n = fbm(fx * 0.035f + 3f, fy * 0.035f);
                    lum = clamp(0.22f * n * (1.25f - Math.min(1f, Math.abs(edge) * 0.8f)) + 0.04f);
                    if (lum < 0.03f) continue;
                    r = 0.8f; g = 0.07f; b = 0.07f;
                    c.fill(px, py, px + cw - 1, py + ch - 1, argb(rgbf(r, g, b), lum * 1.2f));
                    continue;
                }
                float sx = (fx - cx) / R, sy = (fy - cy) / R;
                float r2 = sx * sx + sy * sy;
                if (r2 >= 1f) { sx *= 0.99f / (float) Math.sqrt(r2); sy *= 0.99f / (float) Math.sqrt(r2); r2 = 0.98f; }
                float sz = (float) Math.sqrt(1f - r2);
                float d = sx * gX + sy * gY + sz * gZ;
                if (d > irisD) {
                    if (d > pupD) {
                        r = 0.1f; g = 0.01f; b = 0.01f; lum = 0.35f;
                    } else {
                        float q = (d - irisD) / (pupD - irisD);       // 1 у зрачка, 0 у края радужки
                        float az = (float) Math.atan2(sx * vx + sy * vy + sz * vz, sx * ux + sy * uy + sz * uz);
                        float stri = vn(az * 11f, 0.5f) * 0.6f + vn(az * 27f, q * 2f) * 0.4f;
                        float base = 0.5f + 0.4f * stri;
                        base *= 0.55f + 0.5f * (1f - Math.abs(q - 0.5f));
                        float red = clamp((q - 0.25f) * 1.5f + (vn(az * 6f, 2f) - 0.4f) * 1.6f);
                        red *= clamp(1.6f - (1f - q) * 1.2f);
                        r = 0.9f - 0.1f * red + 0.0f; g = 0.88f * (1f - red * 0.95f); b = 0.85f * (1f - red * 0.95f);
                        r = r * (1f - red) + 0.78f * red;
                        lum = base * (1f + 0.3f * red);
                        if (d < irisD + 0.012f) lum *= 0.35f;
                    }
                } else if (d > 0.86f) {
                    r = 0.2f; g = 0.1f; b = 0.1f; lum = 0.2f;
                } else {
                    float nn = fbm(fx * 0.05f + sx * 3f, fy * 0.05f - 4f);
                    float red = clamp(0.3f + (1f - sz) * 0.9f + (nn - 0.45f) * 1.1f);
                    r = 0.85f * (1f - red) + 0.6f * red; g = 0.82f * (1f - red) + 0.05f * red; b = 0.8f * (1f - red) + 0.05f * red;
                    lum = (0.3f + 0.45f * sz) * (0.55f + 0.6f * nn);
                }
                // тень от века и толстый тёмный контур
                lum *= clamp(edge * 4f) * (0.4f + 0.6f * clamp(edge * 2.2f));
                float shade = 1f;
                c.fill(px, py, px + cw - 1, py + ch - 1, argb(rgbf(r, g, b), clamp(lum * shade * 1.25f)));
            }
        }
        // блики на зрачке
        float pr = R * 0.19f * gZ;
        float ppx = cx + R * gX, ppy = cy + R * gY;
        if (openK > 0.6f && gZ > 0.3f) {
            circle(c, ppx - pr * 0.38f, ppy - pr * 0.4f, Math.max(1.2f, pr * 0.2f), 0xFFFFFF, 0.9f);
            circle(c, ppx + pr * 0.45f, ppy + pr * 0.25f, Math.max(1f, pr * 0.12f), 0xFFFFFF, 0.5f);
        }
    }

    private static float clamp2(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }

    // ---------------------------------------------------------------- обои из папки

    private static final java.util.Map<String, Tex> WALL = new java.util.HashMap<>();
    private static final java.util.Set<String> WALL_TRIED = new java.util.HashSet<>();

    public static java.io.File wallpaperDir() {
        java.io.File dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("anonvisual").resolve("wallpapers").toFile();
        dir.mkdirs();
        return dir;
    }

    /** Список PNG-обоев в папке anonvisual/wallpapers. */
    public static java.util.List<String> wallpapers() {
        java.util.List<String> names = new java.util.ArrayList<>();
        java.io.File[] files = wallpaperDir().listFiles();
        if (files != null) {
            for (java.io.File f : files) {
                if (f.isFile() && f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".png")) names.add(f.getName());
            }
        }
        java.util.Collections.sort(names);
        return names;
    }

    public static final String[] ART_NAMES = {"Аврора", "Закат", "Ночь", "Незер", "Энд"};
    private static final String[] ART_FILES = {"menu_bg", "menu_art_sunset", "menu_art_night", "menu_art_nether", "menu_art_end"};
    private static final Tex[] BUNDLED = new Tex[ART_FILES.length];
    private static final boolean[] BUNDLED_TRIED = new boolean[ART_FILES.length];

    /** Встроенная заставка в Full HD (1920x1080), растягивается на экран с сохранением пропорций. */
    private static boolean drawBundled(DrawContext c, int w, int h) {
        int art = Math.max(0, Math.min(ART_FILES.length - 1, AnonVisual.config == null ? 0 : AnonVisual.config.menuArt));
        if (!BUNDLED_TRIED[art]) {
            BUNDLED_TRIED[art] = true;
            try (java.io.InputStream in = UiKit.class.getResourceAsStream("/assets/anonvisual/textures/gui/" + ART_FILES[art] + ".png")) {
                if (in != null) BUNDLED[art] = register(Identifier.of("anonvisual", "wall_art_" + art), in);
            } catch (Exception ignored) {
            }
        }
        Tex tex = BUNDLED[art];
        if (tex == null) return false;
        float aspect = w / (float) h;
        int rw, rh, u = 0, v = 0;
        if (tex.w() / (float) tex.h() > aspect) {
            rh = tex.h();
            rw = Math.round(tex.h() * aspect);
            u = (tex.w() - rw) / 2;
        } else {
            rw = tex.w();
            rh = Math.round(tex.w() / aspect);
            v = (tex.h() - rh) / 2;
        }
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex.id(), 0, 0, (float) u, (float) v, w, h,
                rw, rh, tex.w(), tex.h(), 0xFFFFFFFF);
        return true;
    }

    private static boolean drawWallpaper(DrawContext c, int w, int h) {
        String name = AnonVisual.config.menuImage;
        if (name == null || name.isEmpty()) return false;
        if (WALL_TRIED.add(name)) {
            try (java.io.InputStream in = java.nio.file.Files.newInputStream(new java.io.File(wallpaperDir(), name).toPath())) {
                WALL.put(name, register(Identifier.of("anonvisual", "wall_" + Integer.toHexString(name.hashCode())), in));
            } catch (Exception ignored) {
            }
        }
        Tex tex = WALL.get(name);
        if (tex == null) return false;
        float aspect = w / (float) h;
        int rw, rh, u = 0, v = 0;
        if (tex.w() / (float) tex.h() > aspect) {
            rh = tex.h();
            rw = Math.round(tex.h() * aspect);
            u = (tex.w() - rw) / 2;
        } else {
            rw = tex.w();
            rh = Math.round(tex.w() / aspect);
            v = (tex.h() - rh) / 2;
        }
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex.id(), 0, 0, (float) u, (float) v, w, h,
                rw, rh, tex.w(), tex.h(), 0xFFFFFFFF);
        return true;
    }

    /** Цвет из тона (0..1), насыщенность и яркость фиксированы. */
    public static int hsv(float hue, float sat, float val) {
        float hh = (hue - (float) Math.floor(hue)) * 6f;
        int i = (int) hh;
        float f = hh - i, p = val * (1 - sat), q = val * (1 - sat * f), tt = val * (1 - sat * (1 - f));
        float r, g, b;
        switch (i) {
            case 0 -> { r = val; g = tt; b = p; }
            case 1 -> { r = q; g = val; b = p; }
            case 2 -> { r = p; g = val; b = tt; }
            case 3 -> { r = p; g = q; b = val; }
            case 4 -> { r = tt; g = p; b = val; }
            default -> { r = val; g = p; b = q; }
        }
        return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    /** Кнопка меню в выбранном стиле: Liquid Glass (стекло с бликом) или iOS (плотная заливка). strong: главная кнопка. */
    public static void button(DrawContext c, float x, float y, float w, float h, float r, float hover, float a, boolean strong) {
        Config cfg = AnonVisual.config;
        int style = cfg == null ? 0 : cfg.menuButtons;
        int acc = cfg == null ? 0x8B5CFF : cfg.menuColor;
        r = Math.min(r, Math.min(w, h) / 2f);
        rr(c, x - 1, y + 2.5f, w + 2, h + 2, Math.min(r + 1, (h + 2) / 2f), 0x000000, (style == 1 ? 0.34f : 0.2f) * a);
        if (style == 0) {
            int tint = strong ? mix(0xFFFFFF, acc, 0.5f) : 0xFFFFFF;
            rr(c, x, y, w, h, r, tint, ((strong ? 0.34f : 0.12f) + 0.1f * hover) * a);
            rr(c, x + 1, y + 1, w - 2, h * 0.5f, Math.min(r - 1, h * 0.25f), 0xFFFFFF, 0.1f * a);
            float lw = Math.max(2f, w - r * 1.4f);
            rr(c, x + (w - lw) / 2f, y + 0.5f, lw, 1.2f, 0.6f, 0xFFFFFF, (0.55f + 0.2f * hover) * a);
            rr(c, x + (w - lw) / 2f, y + h - 1.7f, lw, 1f, 0.5f, 0xFFFFFF, 0.14f * a);
            if (h >= 16f) circle(c, x + r * 0.85f, y + h * 0.27f, Math.max(0.8f, h * 0.045f), 0xFFFFFF, 0.55f * a);
        } else {
            int base = strong ? acc : 0x464658;
            rr(c, x, y, w, h, r, base, (strong ? 0.97f : 0.9f) * a);
            rr(c, x, y, w, h * 0.5f, Math.min(r, h * 0.25f), 0xFFFFFF, 0.07f * a);
            if (hover > 0.01f) rr(c, x, y, w, h, r, 0xFFFFFF, 0.14f * hover * a);
        }
    }

    public static String clock() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        String[] days = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
        return String.format("%02d:%02d  %s", now.getHour(), now.getMinute(), days[now.getDayOfWeek().getValue() - 1]);
    }

    /** Загруженная в игру картинка: идентификатор и размер. */
    public record Tex(Identifier id, int w, int h) {}

    /** Регистрирует PNG из потока как текстуру; null, если не вышло. */
    public static Tex register(Identifier id, java.io.InputStream in) {
        try {
            net.minecraft.client.texture.NativeImage image = net.minecraft.client.texture.NativeImage.read(in);
            int w = image.getWidth(), h = image.getHeight();
            net.minecraft.client.texture.NativeImageBackedTexture tex = new net.minecraft.client.texture.NativeImageBackedTexture(image);
            tex.setFilter(true, false);
            mc().getTextureManager().registerTexture(id, tex);
            return new Tex(id, w, h);
        } catch (Throwable e) {
            return null;
        }
    }

    public static void drawTex(DrawContext c, Tex tex, float x, float y, float size, float a) {
        if (tex == null) return;
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, tex.id(), Math.round(x), Math.round(y), 0f, 0f,
                Math.round(size), Math.round(size), tex.w(), tex.h(), tex.w(), tex.h(), argb(0xFFFFFF, a));
    }

    public static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }
}
