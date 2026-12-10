package dev.anonvisual;

/**
 * Форма снежного покрова: толщина снега в любой точке мира и освещение его склонов.
 * Сугробы большие и пологие, на них мелкая рябь, вытянутая по ветру (как застругами в поле).
 * Значения зависят только от координат, поэтому швы между чанками и блоками невидимы. Не зависит от Minecraft.
 */
public final class SnowField {
    /** Направление на низкое зимнее солнце: склоны к нему светлые, противоположные уходят в голубую тень. */
    private static final double SX = -0.55, SY = 0.72, SZ = 0.42;

    private SnowField() {}

    /** Толщина снега в блоках: от 0.04 до примерно 0.30, в среднем 0.15 (около двух слоёв). */
    public static double thickness(double x, double z) {
        double dune = fbm(x * 0.045 + 3.1, z * 0.045 + 8.7, 3);          // крупные сугробы, десятки блоков
        double mound = fbm(x * 0.14 + 11, z * 0.14 + 2, 3);              // холмики на несколько блоков
        double ripple = ridge(x * 0.11 + z * 0.03, z * 0.5 + 5);          // рябь вдоль ветра
        double t = 0.05 + 0.15 * dune + 0.07 * mound + 0.035 * ripple;
        return t + 0.012 * noise(x * 2.3, z * 2.3);                     // мелкая неровность корки
    }

    /** Освещённость склона: 0.8 на ровном месте, больше на склонах к солнцу, меньше на противоположных. */
    public static double light(double x, double z) {
        double e = 0.3;
        double hx = (thickness(x + e, z) - thickness(x - e, z)) / (2 * e);
        double hz = (thickness(x, z + e) - thickness(x, z - e)) / (2 * e);
        // уклон сильно преувеличен: иначе пологие сугробы почти не имеют теней
        double nx = -hx * 9, ny = 1, nz = -hz * 9;
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double dot = (nx * SX + ny * SY + nz * SZ) / length / Math.sqrt(SX * SX + SY * SY + SZ * SZ);
        return dot;
    }

    /** Цвет снега в точке: на свету тёплый белый, в тени и ложбинах холодный голубой, как у настоящего снега. */
    public static int color(double x, double z, double depth) {
        double light = light(x, z);
        double thickness = thickness(x, z) * depth;
        double hollow = Math.max(0, Math.min(1, (0.16 - thickness) / 0.12)); // тонкий снег темнее, сквозь него видна земля
        double k = Math.max(0, Math.min(1, 0.93 + (light - 0.8) * 1.4 - hollow * 0.12));
        return mixColor(0x9DB6DC, 0xFFFFFF, k);
    }

    // ---------- шум ----------

    private static double ridge(double x, double z) {
        return 1 - Math.abs(2 * noise(x, z) - 1);
    }

    private static double fbm(double x, double z, int octaves) {
        double sum = 0, amp = 0.5, total = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * noise(x, z);
            total += amp;
            x *= 2.07;
            z *= 2.07;
            amp *= 0.5;
        }
        return sum / total;
    }

    static double noise(double x, double z) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(xi, zi), b = hash(xi + 1, zi), c = hash(xi, zi + 1), d = hash(xi + 1, zi + 1);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }

    static double hash(int x, int z) {
        int h = x * 374761393 + z * 668265263 + 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Плавный переход между двумя цветами RGB, k от 0 до 1. */
    public static int mixColor(int a, int b, double k) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255, to = b >> shift & 255;
            out |= (int) Math.round(from + (to - from) * k) << shift;
        }
        return out;
    }
}
