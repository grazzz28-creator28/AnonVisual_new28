package dev.anonvisual;

/**
 * Узоры для своего неба: картинка во всю сферу неба (облака, туманность, сияние и так далее).
 * Всё считается формулами, готовых картинок нет. Яркость узора хранится в прозрачности:
 * узор добавляется поверх цвета неба, а чёрные места ничего не меняют.
 */
public final class SkyPattern {
    public static final String[] NAMES = {"Нет", "Облака", "Туманность", "Облачное море", "Закат", "Сияние", "Звёзды"};
    /** Цвет неба под узором. */
    private static final int[] BASE = {0, 0x5B9BE8, 0x040A1E, 0xB8B4F4, 0x2A1B5E, 0x03071A, 0x02040F};

    private SkyPattern() {}

    public static int base(int pattern) {
        return pattern > 0 && pattern < BASE.length ? BASE[pattern] : 0;
    }

    /** Нужна ли картинка неба (для «Звёзд» картинки нет, только точки). */
    public static boolean hasDome(int pattern) {
        return pattern >= 1 && pattern <= 5;
    }

    /** Нужны ли звёзды-точки. */
    public static boolean hasStars(int pattern) {
        return pattern == 2 || pattern == 5 || pattern == 6;
    }

    /** Картинка неба: развёртка сферы, ширина w, высота h, цвета ARGB. Верх картинки это зенит. */
    public static int[] generate(int pattern, int w, int h) {
        int[] out = new int[w * h];
        for (int j = 0; j < h; j++) {
            double lat = (0.5 - (j + 0.5) / h) * Math.PI;
            double y = Math.sin(lat);
            double r = Math.cos(lat);
            for (int i = 0; i < w; i++) {
                double lon = (i + 0.5) / w * Math.PI * 2;
                double x = r * Math.cos(lon);
                double z = r * Math.sin(lon);
                out[j * w + i] = texel(pattern, x, y, z, lon);
            }
        }
        return out;
    }

    private static int texel(int pattern, double x, double y, double z, double lon) {
        switch (pattern) {
            case 1: return clouds(x, y, z, 0.42, 0xE9EFFA);
            case 2: return nebula(x, y, z, lon);
            case 3: return sea(x, y, z);
            case 4: return sunset(x, y, z);
            case 5: return aurora(x, y, z, lon);
            default: return 0;
        }
    }

    // ---------- узоры ----------

    private static int clouds(double x, double y, double z, double threshold, int shade) {
        double n = fbm(x * 2.2 + 7, y * 4.5, z * 2.2, 5);
        double cover = smooth(threshold, threshold + 0.3, n);
        double fade = smooth(-0.03, 0.14, y) * (0.65 + 0.35 * (1 - Math.max(0, y)));
        double cirrus = smooth(0.5, 0.9, fbm(x * 3, y * 14 + 3, z * 3, 4)) * 0.35 * smooth(0.15, 0.8, y);
        double a = Math.max(cover * 0.95 * fade, cirrus);
        return argb(a, mix(shade, 0xFFFFFF, cover));
    }

    private static int nebula(double x, double y, double z, double lon) {
        double band = Math.exp(-sq((y - 0.13 * Math.sin(lon + 0.6)) * 1.6));
        double warp = fbm(x * 2, y * 2, z * 2, 3);
        double n = fbm(x * 3 + warp * 1.6, y * 3 + warp, z * 3, 5);
        double cloud = Math.pow(smooth(0.34, 0.85, n), 1.6);
        double haze = 0.07 * fbm(x * 6, y * 6, z * 6, 3);
        double a = (cloud * 1.1 + haze * 1.6) * band + 0.05;
        int color = mix(0x0B2E9E, 0x2CC8FF, smooth(0.5, 0.9, n));
        color = mix(color, 0x8A5CFF, 0.25 * smooth(0.45, 0.7, warp) * (1 - cloud));
        return argb(a, color);
    }

    private static int sea(double x, double y, double z) {
        double glow = Math.exp(-sq(y * 6)) * 0.45;
        if (y < 0) {
            // море облаков под горизонтом: плоскость, уходящая вдаль
            double d = -y + 0.06;
            double n = fbm(x / d * 0.9, z / d * 0.9, 1.3, 5);
            double cover = 0.25 + 0.75 * smooth(0.3, 0.72, n);
            double far = smooth(0.0, 0.2, -y);
            double a = Math.max(glow, cover * (0.3 + 0.6 * far));
            return argb(Math.min(1, a), mix(0xC9C2F2, 0xFFFFFF, smooth(0.4, 0.8, n)));
        }
        int c = clouds(x, y, z, 0.56, 0xE8E4FF);
        int ca = c >>> 24;
        double a = Math.max(ca / 255.0, glow * smooth(0.5, 0, y));
        return argb(Math.min(1, a), 0xF2EFFF);
    }

    private static int sunset(double x, double y, double z) {
        double glow = Math.exp(-sq(y / 0.24)) * 0.8 * (y < -0.1 ? 0 : 1);
        int gc = mix(0xFF7A3D, 0xFFC27A, smooth(0, 0.3, 0.3 - Math.abs(y)));
        double n = fbm(x * 2.5 + 11, y * 9, z * 2.5, 5);
        double cover = smooth(0.5, 0.78, n) * smooth(0, 0.12, y) * (1 - smooth(0.32, 0.75, y));
        int cc = mix(0xFF9A6B, 0xFF5F8A, Math.min(1, Math.max(0, y * 2.2)));
        double a = Math.min(1, glow + cover * 0.85);
        return argb(a, cover > 0.05 ? mix(gc, cc, Math.min(1, cover * 1.4)) : gc);
    }

    private static int aurora(double x, double y, double z, double lon) {
        double bend = fbm(x * 1.4, y * 0.6, z * 1.4, 3);
        double curtain = Math.pow(0.5 + 0.5 * Math.sin(lon * 3 + 4.5 * bend), 4);
        double profile = smooth(0.04, 0.28, y) * Math.exp(-sq((y - 0.4) / 0.3));
        double ray = 0.55 + 0.45 * fbm(x * 15, y * 1.6, z * 15, 3);
        double a = curtain * profile * ray * 0.95;
        int color = mix(0x3CFF9A, 0x28D8FF, smooth(0.25, 0.5, y));
        color = mix(color, 0xB060FF, smooth(0.5, 0.8, y));
        return argb(a, color);
    }

    // ---------- звёзды ----------

    /**
     * Звёзды-точки: на каждую по шесть чисел: x, y, z (направление), размер в радианах,
     * яркость от 0 до 1 и оттенок от 0 (белый) до 1 (голубой).
     */
    public static float[] stars(int pattern, long seed) {
        int count = pattern == 6 ? 2600 : pattern == 5 ? 1200 : 1800;
        float[] out = new float[count * 6];
        java.util.Random random = new java.util.Random(seed + pattern);
        int i = 0;
        while (i < count) {
            double y = random.nextDouble() * 2 - 1;
            double lon = random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(1 - y * y);
            if (pattern == 5 && y < -0.05) continue; // над горизонтом
            if (pattern != 5 && y < -0.2 && random.nextDouble() < 0.6) continue;
            double big = random.nextDouble();
            double size = big > 0.985 ? 0.010 + random.nextDouble() * 0.004 : 0.0022 + random.nextDouble() * 0.004;
            out[i * 6] = (float) (r * Math.cos(lon));
            out[i * 6 + 1] = (float) y;
            out[i * 6 + 2] = (float) (r * Math.sin(lon));
            out[i * 6 + 3] = (float) size;
            out[i * 6 + 4] = (float) (0.35 + 0.65 * random.nextDouble());
            out[i * 6 + 5] = (float) random.nextDouble();
            i++;
        }
        return out;
    }

    /** Мягкая точка для звёзд: размер n на n, яркость падает от центра. */
    public static int[] dot(int n) {
        int[] out = new int[n * n];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                double dx = (i + 0.5) / n * 2 - 1;
                double dy = (j + 0.5) / n * 2 - 1;
                double d = Math.sqrt(dx * dx + dy * dy);
                double a = Math.pow(Math.max(0, 1 - d), 1.8);
                out[j * n + i] = argb(a, 0xFFFFFF);
            }
        }
        return out;
    }

    // ---------- вспомогательное ----------

    static int argb(double alpha, int rgb) {
        int a = (int) Math.round(255 * Math.max(0, Math.min(1, alpha)));
        return a << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, double k) {
        k = Math.max(0, Math.min(1, k));
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            int to = b >> shift & 255;
            result |= (int) Math.round(from + (to - from) * k) << shift;
        }
        return result;
    }

    private static double sq(double v) {
        return v * v;
    }

    static double smooth(double from, double to, double v) {
        double t = (v - from) / (to - from);
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static double fbm(double x, double y, double z, int octaves) {
        double sum = 0;
        double amp = 0.5;
        double total = 0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * noise(x, y, z);
            total += amp;
            x *= 2.03;
            y *= 2.03;
            z *= 2.03;
            amp *= 0.5;
        }
        return sum / total;
    }

    private static double noise(double x, double y, double z) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        int zi = (int) Math.floor(z);
        double fx = x - xi;
        double fy = y - yi;
        double fz = z - zi;
        double u = fx * fx * (3 - 2 * fx);
        double v = fy * fy * (3 - 2 * fy);
        double w = fz * fz * (3 - 2 * fz);
        double c00 = lerp(hash(xi, yi, zi), hash(xi + 1, yi, zi), u);
        double c10 = lerp(hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi), u);
        double c01 = lerp(hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1), u);
        double c11 = lerp(hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1), u);
        return lerp(lerp(c00, c10, v), lerp(c01, c11, v), w);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
