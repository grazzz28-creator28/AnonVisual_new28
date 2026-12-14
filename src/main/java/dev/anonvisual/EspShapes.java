package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/** Маркер TargetESP: призраки, круг и квадрат. Не зависит от Minecraft. */
public final class EspShapes {
    public static final int GHOSTS = 0, CIRCLE = 1, SQUARE = 2;
    private static final int HEALTH = 0, RAINBOW = 8, OWN = 9;

    /** Пары цветов готовых наборов, начиная со второго варианта настройки. */
    private static final int[][] SETS = {
            {0x58E6FF, 0x5C7CFF}, // голубой
            {0xFF8FD0, 0xFF4F9A}, // розовый
            {0xC79BFF, 0x6F5BFF}, // фиолетовый
            {0x8CFFD2, 0x2FD6A0}, // мятный
            {0xFFB35C, 0xFF4F8B}, // закат
            {0x5CFFE1, 0x2F6BFF}, // океан
            {0xFFF0A0, 0xFFA928}, // золото
    };

    private EspShapes() {}

    /** Цвет по доле здоровья: полное зелёное, половина жёлтая, мало красное. */
    public static int health(double ratio) {
        double k = Math.max(0, Math.min(1, ratio));
        return k >= 0.5 ? mix(0xFFE14D, 0x55F27A, (k - 0.5) * 2) : mix(0xFF4545, 0xFFE14D, k * 2);
    }

    public static int mix(int from, int to, double k) {
        k = Math.max(0, Math.min(1, k));
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            result |= (int) Math.round(a + (b - a) * k) << shift;
        }
        return result;
    }

    /**
     * Два цвета маркера. set: 0 по здоровью, 1–7 готовые наборы, 8 радуга, 9 свой цвет.
     * hue от 0 до 1 нужен только радуге.
     */
    public static int[] colors(int set, double healthRatio, double hue, int own) {
        if (set == HEALTH) {
            int color = health(healthRatio);
            return new int[]{color, color};
        }
        if (set == RAINBOW) return new int[]{rainbow(hue), rainbow(hue + 0.25)};
        if (set == OWN || set < 0 || set > SETS.length) return new int[]{own, own};
        return SETS[set - 1].clone();
    }

    private static int rainbow(double hue) {
        double h = (hue - Math.floor(hue)) * 6;
        int result = 0;
        for (int i = 0; i < 3; i++) {
            // каналы сдвинуты на треть круга; насыщенность смягчена
            double k = (h + 6 - i * 2) % 6;
            double v = Math.max(0, Math.min(1, Math.abs(k - 3) - 1));
            result = result << 8 | (int) Math.round(255 * (0.4 + 0.6 * v));
        }
        return result;
    }

    /**
     * Рисует маркер вокруг цели с ногами в точке (x, y, z).
     * fade от 0 до 1 отвечает за появление и затухание, pulse от 0 до 1 за толчок после удара.
     */
    public static void draw(Draw d, int style, double x, double y, double z, double width, double height,
                            double size, double time, double fade, double pulse, int[] colors) {
        if (fade <= 0.001) return;
        // при появлении маркер сжимается к цели, после удара ненадолго расширяется
        double spread = (1 + 0.55 * (1 - Scene.easeOut(fade))) * (1 + 0.14 * pulse);
        if (style >= EspStyles.DISCHARGE) {
            EspStyles.draw(d, style, x, y, z, width, height, size, time, fade, pulse, colors);
        } else if (style == CIRCLE) {
            circle(d, x, y, z, (width * 0.8 + 0.2) * size * spread, height, time, fade, colors);
        } else if (style == SQUARE) {
            square(d, x, y, z, width, height, size * spread, time, fade, colors);
        } else {
            ghosts(d, x, y, z, (width * 0.8 + 0.2) * size * spread, height, size, time, fade, colors);
        }
    }

    /** Положение призрака number (0–2) в момент phase относительно ног цели. */
    public static double[] ghost(int number, double phase, double radius, double height) {
        double a = phase * 2.6 + Math.PI * 2 * number / 3;
        double y = height * 0.5 + Math.sin(phase * 1.9 + number * 2.1) * height * 0.38;
        return new double[]{Math.cos(a) * radius, y, Math.sin(a) * radius};
    }

    private static void ghosts(Draw d, double x, double y, double z, double radius, double height,
                               double size, double time, double fade, int[] colors) {
        int length = 20;
        for (int number = 0; number < 3; number++) {
            List<double[]> tail = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                double[] p = ghost(number, time - i * 0.028, radius, height);
                tail.add(new double[]{x + p[0], y + p[1], z + p[2]});
            }
            int color = mix(colors[0], colors[1], number / 2.0);
            d.comet(tail, 0.2 * size, 0.8 * fade, color);
            // цепочка тающих огоньков делает хвост похожим на призрака
            for (int i = length - 1; i >= 0; i -= 2) {
                double k = 1 - (double) i / length;
                double[] p = tail.get(i);
                if (d.distance(p[0], p[1], p[2]) < 0.4) continue;
                d.orb(p[0], p[1], p[2], (0.05 + 0.15 * k * k) * size,
                        mix(colors[1], color, k), (0.15 + 0.85 * k) * fade);
            }
        }
    }

    private static void circle(Draw d, double x, double y, double z, double radius, double height,
                               double time, double fade, int[] colors) {
        double swing = time * 2.4;
        double level = y + height * (0.5 - 0.5 * Math.cos(swing));
        // шлейф тянется за кольцом в сторону, противоположную движению
        double tail = Math.max(y, Math.min(y + height, level - Math.sin(swing) * height * 0.36));
        List<double[]> ring = Draw.outline(0, x, level, z, radius, 0);
        int count = ring.size();
        for (int i = 0; i < count; i += 2) {
            double[] a = ring.get(i), b = ring.get((i + 2) % count);
            int first = around(colors, (double) i / count), second = around(colors, (double) (i + 2) / count);
            d.quad(a, Draw.argb(first, 0.48 * fade), b, Draw.argb(second, 0.48 * fade),
                    new double[]{b[0], tail, b[2]}, Draw.argb(second, 0),
                    new double[]{a[0], tail, a[2]}, Draw.argb(first, 0));
        }
        // кольцо из двух половин, чтобы были видны оба цвета набора
        for (int half = 0; half < 2; half++) {
            List<double[]> arc = new ArrayList<>();
            for (int i = 0; i <= count / 2; i++) arc.add(ring.get((half * count / 2 + i) % count));
            double[] widths = new double[arc.size()];
            double[] alphas = new double[arc.size()];
            java.util.Arrays.fill(widths, 0.09);
            java.util.Arrays.fill(alphas, fade);
            d.ribbon(arc, widths, alphas, colors[half], false);
        }
    }

    private static int around(int[] colors, double k) {
        return mix(colors[0], colors[1], 1 - Math.abs(1 - 2 * (k - Math.floor(k))));
    }

    private static void square(Draw d, double x, double y, double z, double width, double height,
                               double scale, double time, double fade, int[] colors) {
        // квадрат стоит перед телом, чтобы оно его не закрывало
        double[] at = d.toward(x, y + height * 0.52, z, width * 0.75 + 0.15);
        double half = Math.max(width * 0.75, height * 0.3) * scale;
        double angle = Math.sin(time * 0.9) * Math.PI * 0.5 + time * 0.8;
        double[][] basis = d.basis(at[0], at[1], at[2]);
        double[][] corners = new double[4][];
        for (int i = 0; i < 4; i++) {
            double a = angle + Math.PI / 4 + Math.PI / 2 * i;
            corners[i] = on(at, basis, Math.cos(a) * half * 1.414, Math.sin(a) * half * 1.414);
        }
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i], b = corners[(i + 1) % 4];
            int color = colors[i % 2];
            d.quad(at, Draw.argb(color, 0), a, Draw.argb(color, 0.2 * fade), b,
                    Draw.argb(color, 0.2 * fade), at, Draw.argb(color, 0));
            // тонкая рамка по всей стороне и яркие плечи у углов
            d.line(List.of(a, b), 0.035, 0.55 * fade, color, false);
            d.line(List.of(a, between(a, b, 0.28)), 0.1, fade, color, false);
            d.line(List.of(b, between(b, a, 0.28)), 0.1, fade, color, false);
            d.orb(a[0], a[1], a[2], 0.075, color, fade);
        }
    }

    private static double[] on(double[] c, double[][] basis, double u, double v) {
        return new double[]{c[0] + basis[0][0] * u + basis[1][0] * v,
                c[1] + basis[0][1] * u + basis[1][1] * v,
                c[2] + basis[0][2] * u + basis[1][2] * v};
    }

    private static double[] between(double[] a, double[] b, double k) {
        return new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
    }
}
