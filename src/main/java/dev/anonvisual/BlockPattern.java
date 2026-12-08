package dev.anonvisual;

/** Узоры заливки блока: цвет, паутина, небула, космос и плазма. Не зависят от Minecraft. */
public final class BlockPattern {
    public static final int COLOR = 0, WEB = 1, NEBULA = 2, COSMOS = 3, PLASMA = 4;

    private BlockPattern() {}

    public static String[] names() {
        return new String[]{"Цвет", "Паутина", "Небула", "Космос", "Плазма"};
    }

    /** На сколько клеток делится грань: чем тоньше узор, тем больше. */
    public static int cells(int mode) {
        return switch (mode) {
            case WEB -> 32;
            case COSMOS -> 24;
            case NEBULA, PLASMA -> 14;
            default -> 1;
        };
    }

    /**
     * Цвет точки грани. px, py, pz: положение в блоке от 0 до 1; u, v: положение на грани;
     * t: время в секундах. Возвращает ARGB: прозрачность узора уже внутри.
     */
    public static int sample(int mode, int rgb, double px, double py, double pz,
                             double u, double v, int face, double t, int cells) {
        return switch (mode) {
            case WEB -> web(rgb, u, v, face, t);
            case NEBULA -> nebula(rgb, px, py, pz, t);
            case COSMOS -> cosmos(rgb, px, py, pz, u, v, face, t, cells);
            case PLASMA -> plasma(rgb, px, py, pz, t);
            default -> 0xFF000000 | rgb & 0xFFFFFF;
        };
    }

    private static int plasma(int rgb, double x, double y, double z, double t) {
        double v = Math.sin(x * 6 + t) + Math.sin(y * 6 - t * 1.3) + Math.sin((x + y + z) * 5 + t * 0.7)
                + Math.sin(Math.sqrt((x - 0.5) * (x - 0.5) + (z - 0.5) * (z - 0.5) + (y - 0.5) * (y - 0.5)) * 10 - t * 1.6);
        double k = smooth(Math.max(0, Math.min(1, ((v / 4 + 1) / 2 - 0.2) / 0.6)));
        int color = mix(mix(0x0A0A1E, rgb, 0.55), rotate(rgb), k);
        color = Draw.whiten(color, 0.45 * k * k);
        return pack(color, 0.3 + 0.7 * k);
    }

    private static int nebula(int rgb, double x, double y, double z, double t) {
        double n = fbm(x * 2.3 + t * 0.18, y * 2.3 + t * 0.07, z * 2.3 - t * 0.12);
        double k = smooth(Math.max(0, Math.min(1, (n - 0.25) / 0.6)));
        int dark = mix(0x0A0A1E, rgb, 0.3);
        int color = mix(dark, mix(rgb, rotate(rgb), n), k);
        color = Draw.whiten(color, Math.max(0, n - 0.62) * 1.6);
        return pack(color, 0.22 + 0.78 * k);
    }

    private static int cosmos(int rgb, double x, double y, double z, double u, double v, int face, double t, int cells) {
        double n = fbm(x * 1.8 + t * 0.05, y * 1.8, z * 1.8 + t * 0.03);
        int color = mix(0x04051A, mix(0x0C0E30, rgb, 0.45), n * n);
        double star = hash((int) Math.round(u * cells), (int) Math.round(v * cells), face);
        double glow = 0;
        if (star > 0.9) {
            double twinkle = 0.55 + 0.45 * Math.sin(t * 3 + star * 60);
            glow = twinkle * (0.6 + 0.4 * (star - 0.9) * 10);
        }
        color = Draw.whiten(color, glow);
        return pack(color, 0.78 + 0.22 * glow);
    }

    private static int web(int rgb, double u, double v, int face, double t) {
        double x = u - 0.5, y = v - 0.5;
        double r = Math.sqrt(x * x + y * y);
        double a = Math.atan2(y, x) + face * 0.4;
        double spacing = Math.PI * 2 / 8;
        double off = Math.abs(((a % spacing) + spacing) % spacing - spacing / 2);
        double distance = r * Math.sin(spacing / 2 - off);
        double line = Math.exp(-sq(distance / 0.028));
        for (double ring : new double[]{0.13, 0.26, 0.39}) {
            // между лучами нить провисает к центру
            double sag = ring * (1 - 0.12 * (1 - Math.abs(off - spacing / 2) / (spacing / 2)));
            line = Math.max(line, Math.exp(-sq((r - sag) / 0.03)));
        }
        double shimmer = 0.78 + 0.22 * Math.sin(t * 2 + r * 12);
        double w = line * shimmer;
        return pack(Draw.whiten(rgb, 0.5 + 0.3 * w), 0.05 + 0.95 * w);
    }

    // ---------- помощники ----------

    private static int pack(int rgb, double alpha) {
        return Draw.argb(rgb, alpha);
    }

    private static double sq(double v) {
        return v * v;
    }

    private static double smooth(double k) {
        return k * k * (3 - 2 * k);
    }

    private static int mix(int a, int b, double k) {
        k = Math.max(0, Math.min(1, k));
        int r = (int) Math.round((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
        int g = (int) Math.round((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
        int bl = (int) Math.round((a & 255) * (1 - k) + (b & 255) * k);
        return r << 16 | g << 8 | bl;
    }

    /** Соседний по тону цвет: каналы сдвигаются по кругу. */
    private static int rotate(int rgb) {
        return (rgb & 255) << 16 | (rgb >> 16 & 255) << 8 | (rgb >> 8 & 255);
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private static double noise(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = smooth(x - ix), fy = smooth(y - iy), fz = smooth(z - iz);
        double[] c = new double[2];
        for (int dz = 0; dz < 2; dz++) {
            double a = lerp(hash(ix, iy, iz + dz), hash(ix + 1, iy, iz + dz), fx);
            double b = lerp(hash(ix, iy + 1, iz + dz), hash(ix + 1, iy + 1, iz + dz), fx);
            c[dz] = lerp(a, b, fy);
        }
        return lerp(c[0], c[1], fz);
    }

    private static double fbm(double x, double y, double z) {
        double sum = 0, amp = 0.5, total = 0;
        for (int i = 0; i < 3; i++) {
            sum += noise(x, y, z) * amp;
            total += amp;
            x *= 2.1;
            y *= 2.1;
            z *= 2.1;
            amp *= 0.5;
        }
        return sum / total;
    }

    private static double lerp(double a, double b, double k) {
        return a + (b - a) * k;
    }
}
