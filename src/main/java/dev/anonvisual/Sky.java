package dev.anonvisual;

/** Цвета кастомного неба и облаков. */
public final class Sky {
    private static final int[] SKY = {0x3B2A78, 0xFF8A5B, 0xFFA8CF, 0x1FBF9A, 0x070A1F};
    private static final int[] CLOUDS = {0xFFFFFF, 0xFFB7D5, 0xB59CFF, 0xFFD27A, 0x44485C};

    private Sky() {}

    public static int skyColor() {
        int preset = Settings.getInt("sky.preset");
        int base = preset < SKY.length ? SKY[preset] : customSky();
        int pattern = Settings.getInt("sky.pattern");
        if (pattern > 0) return SkyPattern.base(pattern); // под узором цвет неба задан самим узором
        if (!Settings.on("sky.shimmer")) return base;
        // перелив: цвет медленно уходит к соседнему оттенку и обратно (цикл около 12 секунд)
        float k = 0.35f * (0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() % 12000 / 12000.0 * Math.PI * 2));
        int other = (base & 255) << 16 | (base & 0xFF0000) >> 8 | (base >> 8 & 255); // сдвиг каналов
        return mix(base, other, k);
    }

    public static int cloudColor() {
        int preset = Settings.getInt("clouds.preset");
        return preset < CLOUDS.length ? CLOUDS[preset] : customClouds();
    }

    public static int customSky() {
        return AnonVisual.config.customColors.getOrDefault("sky", 0x5A3CA0);
    }

    public static int customClouds() {
        return AnonVisual.config.customColors.getOrDefault("clouds", 0xFFB7D5);
    }

    private static int mix(int a, int b, float k) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            int to = b >> shift & 255;
            result |= Math.round(from + (to - from) * k) << shift;
        }
        return result;
    }
}
