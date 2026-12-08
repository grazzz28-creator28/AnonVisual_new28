package dev.anonvisual;

import net.minecraft.util.math.MathHelper;

import java.util.function.IntConsumer;

/** Состояние открытой палитры: оттенок, насыщенность и яркость. */
public final class ColorPicker {
    public final String title;
    /** Функция, у которой есть режимы «Общий» и «Радуга», или null. */
    public final String feature;
    private final IntConsumer onPick;
    public float hue;
    public float saturation;
    public float value;

    public ColorPicker(String title, String feature, int rgb, IntConsumer onPick) {
        this.title = title;
        this.feature = feature;
        this.onPick = onPick;
        read(rgb);
    }

    public int rgb() {
        return rgb(hue, saturation, value);
    }

    public static int rgb(float h, float s, float v) {
        return MathHelper.hsvToRgb(Math.min(0.999f, h), s, v) & 0xFFFFFF;
    }

    /** Переносит цвет на палитру без применения. */
    private void read(int color) {
        float r = (color >> 16 & 255) / 255f;
        float g = (color >> 8 & 255) / 255f;
        float b = (color & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float delta = max - Math.min(r, Math.min(g, b));
        value = max;
        saturation = max == 0 ? 0 : delta / max;
        if (delta == 0) {
            hue = 0;
            return;
        }
        float h;
        if (max == r) h = (g - b) / delta;
        else if (max == g) h = (b - r) / delta + 2;
        else h = (r - g) / delta + 4;
        hue = (h / 6 + 1) % 1;
    }

    public void apply() {
        onPick.accept(rgb());
    }

    public void choose(int color) {
        read(color);
        onPick.accept(color);
    }
}
