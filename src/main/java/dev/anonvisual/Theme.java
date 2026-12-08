package dev.anonvisual;

/** Тёмная и светлая тема с плавным переходом между ними. */
public final class Theme {
    private static float blend = -1; // 0 = тёмная, 1 = светлая
    private static long last = System.nanoTime();

    private Theme() {}

    public static float blend() {
        float target = AnonVisual.config.lightTheme ? 1 : 0;
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        if (blend < 0) blend = target;
        blend += (target - blend) * (1 - (float) Math.exp(-12 * dt));
        return blend;
    }

    /** Основной цвет текста. */
    public static int text() {
        return mix(0xFFFFFF, 0x14172A, blend());
    }

    /** Цвет второстепенного текста. */
    public static int subText() {
        return mix(0xC4C8DA, 0x40465F, blend());
    }

    /** Цвет полупрозрачных подложек поверх стекла. */
    public static int overlay() {
        return mix(0xFFFFFF, 0x1B2040, blend());
    }

    /** Яркие цвета на светлом стекле делаются темнее, чтобы читались. */
    public static int readable(int color) {
        return mix(color, mix(color, 0x000000, 0.55f), blend());
    }

    /** На светлой теме тень у тёмного текста мешает, поэтому она отключается. */
    public static boolean shadow(boolean wanted) {
        return wanted && blend() < 0.5f;
    }

    public static int mix(int a, int b, float k) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            int to = b >> shift & 255;
            result |= Math.round(from + (to - from) * k) << shift;
        }
        return result;
    }
}
