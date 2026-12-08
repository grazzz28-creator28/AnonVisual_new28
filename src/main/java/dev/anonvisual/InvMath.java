package dev.anonvisual;

/** Расчёты для CustomInventory. Не зависят от Minecraft. */
public final class InvMath {
    private InvMath() {}

    /**
     * Какую часть картинки показать, чтобы закрыть окно без искажений: обрезка по центру.
     * Возвращает {u, v, ширина, высота} в пикселях картинки.
     */
    public static int[] cover(int texW, int texH, int boxW, int boxH) {
        if (texW <= 0 || texH <= 0 || boxW <= 0 || boxH <= 0) return new int[]{0, 0, Math.max(1, texW), Math.max(1, texH)};
        double box = (double) boxW / boxH;
        int w = texW;
        int h = texH;
        if ((double) texW / texH > box) w = Math.max(1, Math.min(texW, (int) Math.round(texH * box)));
        else h = Math.max(1, Math.min(texH, (int) Math.round(texW / box)));
        return new int[]{(texW - w) / 2, (texH - h) / 2, w, h};
    }

    /** Размер, в который вписывается картинка, если длинная сторона не больше max. Увеличивать не нужно. */
    public static int[] fit(int w, int h, int max) {
        int longest = Math.max(w, h);
        if (longest <= max) return new int[]{w, h};
        double k = (double) max / longest;
        return new int[]{Math.max(1, (int) Math.round(w * k)), Math.max(1, (int) Math.round(h * k))};
    }

    /** Цвет надписей на сплошном фоне: светлый на тёмном и тёмный на светлом. */
    public static int textColor(int rgb) {
        double r = (rgb >> 16 & 255) / 255.0;
        double g = (rgb >> 8 & 255) / 255.0;
        double b = (rgb & 255) / 255.0;
        double light = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return light > 0.6 ? 0x202030 : 0xFFFFFF;
    }
}
