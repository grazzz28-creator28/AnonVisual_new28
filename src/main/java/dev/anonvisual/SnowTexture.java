package dev.anonvisual;

/**
 * Текстура снега: мелкое зерно, едва заметные пятна и редкие блестящие кристаллики.
 * Размер size на size пикселей, бесшовная: края стыкуются при повторе. Не зависит от Minecraft.
 */
public final class SnowTexture {
    private SnowTexture() {}

    public static int[] generate(int size) {
        int[] out = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double u = x / (double) size, v = y / (double) size;
                // крупные едва заметные пятна: неровно спрессованный снег
                double blotch = periodic(u * 6, v * 6, 6) * 0.6 + periodic(u * 18 + 3, v * 18 + 7, 18) * 0.4;
                // рябь вдоль ветра
                double wind = periodic(u * 4, v * 22 + 5, 22) ;
                double grain = hash(x, y, 1);
                double k = 0.935 + 0.05 * blotch + 0.02 * wind + 0.03 * (grain - 0.5);
                double blue = Math.max(0, 0.5 - blotch) * 0.05; // чуть холоднее в низинках
                double r = k - blue * 1.3, g = k - blue * 0.5, b = k + 0.02;
                double sparkle = hash(x, y, 2);
                if (sparkle > 0.9965) {          // кристаллик: яркая точка
                    r = g = b = 1.0;
                } else if (sparkle > 0.992) {    // соседний полутон делает кристаллик мягким
                    r += 0.03; g += 0.03; b += 0.04;
                }
                out[y * size + x] = 0xFF000000 | to8(r) << 16 | to8(g) << 8 | to8(b);
            }
        }
        return out;
    }

    private static int to8(double v) {
        return (int) Math.round(255 * Math.max(0, Math.min(1, v)));
    }

    /** Шум с периодом period по обеим осям, чтобы текстура была бесшовной. */
    private static double periodic(double x, double y, int period) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = lattice(xi, yi, period), b = lattice(xi + 1, yi, period);
        double c = lattice(xi, yi + 1, period), d = lattice(xi + 1, yi + 1, period);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    private static double lattice(int x, int y, int period) {
        return hash(Math.floorMod(x, period), Math.floorMod(y, period), 9);
    }

    private static double hash(int x, int y, int salt) {
        int h = x * 374761393 + y * 668265263 + salt * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
