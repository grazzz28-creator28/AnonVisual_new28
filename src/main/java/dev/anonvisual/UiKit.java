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

    /** Скруглённый прямоугольник из заливок: тело и полосы по углам. */
    public static void rr(DrawContext c, float fx, float fy, float fw, float fh, float fr, int rgb, float a) {
        if (a <= 0.004f) return;
        int x = Math.round(fx), y = Math.round(fy), w = Math.round(fw), h = Math.round(fh);
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(Math.round(fr), Math.min(w, h) / 2));
        int col = argb(rgb, a);
        if (r == 0) {
            c.fill(x, y, x + w, y + h, col);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, col);
        }
    }

    public static void circle(DrawContext c, float cx, float cy, float r, int rgb, float a) {
        rr(c, cx - r, cy - r, r * 2, r * 2, r, rgb, a);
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
        c.fillGradient(0, 0, w, h, argb(0x05040F, 1f), argb(0x140C34, 1f));
        float[][] beams = {{-0.05f, 0.55f, 0.05f, 0.16f, 0.55f}, {0.05f, 0.85f, 0.03f, 0.10f, 0.40f},
                {-0.15f, 0.30f, 0.08f, 0.22f, 0.30f}};
        for (int k = 0; k < beams.length; k++) {
            float[] b = beams[k];
            float br = 0.75f + 0.25f * (float) Math.sin(t * 0.9f + k * 2);
            for (int y = 0; y < h; y += 3) {
                float ccx = b[0] * w + y * b[1] * (1f + 0.03f * (float) Math.sin(t * 0.5f + k));
                float half = b[2] * w * 0.25f + y * b[3] * 0.5f * (h / 270f) * (w / 480f);
                float fall = (float) Math.pow(1f - (float) y / h, 1.4);
                int col = mix(0xFF86D8, 0x8B5CFF, Math.min(1f, y / (h * 0.5f)));
                for (int m = 1; m <= 4; m++) {
                    int x0 = Math.round(ccx - half * m / 4f), x1 = Math.round(ccx + half * m / 4f);
                    if (x1 > x0) c.fill(x0, y, x1, y + 3, argb(col, b[4] * 0.2f * fall * br));
                }
            }
        }
        float u = h / 270f;
        for (int i = 0; i < 140; i++) {
            float x = (((hash(i * 5) - t * 0.004f * (0.3f + hash(i + 2))) % 1f) + 1f) % 1f * w;
            float y = ((hash(i * 5 + 1) + t * 0.006f * (0.3f + hash(i + 3))) % 1f) * h;
            float tw = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * 2f + i * 1.3f));
            int sz = Math.max(1, Math.round(u * (1f + hash(i) * 0.8f)));
            int xi = Math.round(x), yi = Math.round(y);
            c.fill(xi, yi, xi + sz, yi + sz, argb(0xDCD7FF, 0.55f * tw));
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
            mc().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(image));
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
