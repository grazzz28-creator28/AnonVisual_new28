package dev.anonvisual;

import java.util.List;

/**
 * Геометрия плавных эффектов: светящиеся ленты, огни, кольца и поверхности.
 * Всё собирается из цветных четырёхугольников и не зависит от Minecraft.
 */
public final class Draw {
    /** Приёмник вершин. Координаты заданы относительно камеры, каждые четыре вершины образуют грань. */
    public interface Sink {
        void vertex(float x, float y, float z, int argb);
    }

    private final Sink sink;
    private final double camX, camY, camZ;

    public Draw(Sink sink, double camX, double camY, double camZ) {
        this.sink = sink;
        this.camX = camX;
        this.camY = camY;
        this.camZ = camZ;
    }

    public static int argb(int rgb, double alpha) {
        int a = (int) Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        return a << 24 | (rgb & 0xFFFFFF);
    }

    /** Смешивает цвет с белым: так получается яркая сердцевина свечения. */
    public static int whiten(int rgb, double k) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        r += (int) Math.round((255 - r) * k);
        g += (int) Math.round((255 - g) * k);
        b += (int) Math.round((255 - b) * k);
        return r << 16 | g << 8 | b;
    }

    /** Плавный переход между двумя цветами: k от 0 до 1. */
    public static int mix(int a, int b, double k) {
        k = Math.max(0, Math.min(1, k));
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            int to = b >> shift & 255;
            result |= (int) Math.round(from + (to - from) * k) << shift;
        }
        return result;
    }

    /** Расстояние от камеры до точки. */
    public double distance(double x, double y, double z) {
        return Math.sqrt((x - camX) * (x - camX) + (y - camY) * (y - camY) + (z - camZ) * (z - camZ));
    }

    /** Сдвигает точку к камере, чтобы эффект не прятался внутри тела цели. */
    public double[] toward(double x, double y, double z, double shift) {
        double length = distance(x, y, z);
        if (length < 1e-6) return new double[]{x, y, z};
        double k = Math.min(shift, length * 0.5) / length;
        return new double[]{x + (camX - x) * k, y + (camY - y) * k, z + (camZ - z) * k};
    }

    private void put(double x, double y, double z, int color) {
        sink.vertex((float) (x - camX), (float) (y - camY), (float) (z - camZ), color);
    }

    public void quad(double[] a, int ca, double[] b, int cb, double[] c, int cc, double[] d, int cd) {
        put(a[0], a[1], a[2], ca);
        put(b[0], b[1], b[2], cb);
        put(c[0], c[1], c[2], cc);
        put(d[0], d[1], d[2], cd);
    }

    // ---------- светящаяся лента ----------

    /**
     * Лента по точкам, всегда повёрнутая к камере. У краёв прозрачная, по центру яркая.
     * widths и alphas задаются для каждой точки.
     */
    public void ribbon(List<double[]> points, double[] widths, double[] alphas, int rgb, boolean closed) {
        glow(points, widths, alphas, rgb, 1.0, 0.6, closed);
        // узкая светлая сердцевина поверх мягкого свечения
        glow(points, widths, alphas, whiten(rgb, 0.65), 0.3, 1.0, closed);
    }

    private void glow(List<double[]> points, double[] widths, double[] alphas, int rgb,
                      double widthScale, double alphaScale, boolean closed) {
        int n = points.size();
        if (n < 2) return;
        double[][] sides = new double[n][];
        for (int i = 0; i < n; i++) {
            double[] p = points.get(i);
            double[] before = points.get(i > 0 ? i - 1 : closed ? n - 1 : 0);
            double[] after = points.get(i < n - 1 ? i + 1 : closed ? 0 : n - 1);
            double[] tangent = {after[0] - before[0], after[1] - before[1], after[2] - before[2]};
            double[] view = {camX - p[0], camY - p[1], camZ - p[2]};
            double[] side = normalize(cross(tangent, view));
            double half = widths[i] * widthScale / 2;
            sides[i] = new double[]{side[0] * half, side[1] * half, side[2] * half};
        }
        int segments = closed ? n : n - 1;
        for (int i = 0; i < segments; i++) {
            int j = (i + 1) % n;
            double[] p = points.get(i), q = points.get(j);
            int mid = argb(rgb, alphas[i] * alphaScale), midNext = argb(rgb, alphas[j] * alphaScale);
            int edge = argb(rgb, 0);
            quad(add(p, sides[i], 1), edge, p, mid, q, midNext, add(q, sides[j], 1), edge);
            quad(p, mid, add(p, sides[i], -1), edge, add(q, sides[j], -1), edge, q, midNext);
        }
    }

    /** Лента одной ширины и яркости. */
    public void line(List<double[]> points, double width, double alpha, int rgb, boolean closed) {
        double[] widths = new double[points.size()];
        double[] alphas = new double[points.size()];
        java.util.Arrays.fill(widths, width);
        java.util.Arrays.fill(alphas, alpha);
        ribbon(points, widths, alphas, rgb, closed);
    }

    /** Лента-хвост: первая точка это яркая голова, дальше она сужается и гаснет. */
    public void comet(List<double[]> points, double width, double alpha, int rgb) {
        int n = points.size();
        double[] widths = new double[n];
        double[] alphas = new double[n];
        for (int i = 0; i < n; i++) {
            double k = n == 1 ? 1 : 1 - (double) i / (n - 1);
            widths[i] = width * (0.15 + 0.85 * k);
            alphas[i] = alpha * k;
        }
        ribbon(points, widths, alphas, rgb, false);
    }

    // ---------- фигуры, повёрнутые к камере ----------

    /** Два направления на экране для точки: {вправо, вверх}. */
    public double[][] basis(double x, double y, double z) {
        double[] view = normalize(new double[]{camX - x, camY - y, camZ - z});
        double[] right = cross(new double[]{0, 1, 0}, view);
        // взгляд строго сверху или снизу: берём любое горизонтальное направление
        if (length(right) < 1e-4) right = new double[]{1, 0, 0};
        right = normalize(right);
        return new double[][]{right, normalize(cross(view, right))};
    }

    private static double[] on(double[] c, double[][] basis, double u, double v) {
        return new double[]{
                c[0] + basis[0][0] * u + basis[1][0] * v,
                c[1] + basis[0][1] * u + basis[1][1] * v,
                c[2] + basis[0][2] * u + basis[1][2] * v};
    }

    /** Мягкий круглый огонёк. */
    public void orb(double x, double y, double z, double radius, int rgb, double alpha) {
        double[] c = {x, y, z};
        double[][] b = basis(x, y, z);
        disc(c, b, radius, argb(rgb, alpha * 0.55), argb(rgb, 0));
        disc(c, b, radius * 0.38, argb(whiten(rgb, 0.7), alpha), argb(rgb, alpha * 0.4));
    }

    /** Дешёвая мягкая точка для плотных эффектов (снег, пыль, туман): четыре сектора вместо шестнадцати. */
    public void dot(double x, double y, double z, double radius, int rgb, double alpha) {
        double[] c = {x, y, z};
        double[][] b = basis(x, y, z);
        int center = argb(rgb, alpha);
        int rim = argb(rgb, 0);
        for (int i = 0; i < 4; i++) {
            double a0 = Math.PI * 2 * i / 4 + 0.4;
            double a1 = Math.PI * 2 * (i + 0.5) / 4 + 0.4;
            double a2 = Math.PI * 2 * (i + 1) / 4 + 0.4;
            quad(c, center,
                    on(c, b, Math.cos(a0) * radius, Math.sin(a0) * radius), rim,
                    on(c, b, Math.cos(a1) * radius, Math.sin(a1) * radius), rim,
                    on(c, b, Math.cos(a2) * radius, Math.sin(a2) * radius), rim);
        }
    }

    private void disc(double[] c, double[][] b, double radius, int center, int rim) {
        int quads = 8;
        for (int i = 0; i < quads; i++) {
            double a0 = Math.PI * 2 * i / quads;
            double a1 = Math.PI * 2 * (i + 0.5) / quads;
            double a2 = Math.PI * 2 * (i + 1) / quads;
            quad(c, center,
                    on(c, b, Math.cos(a0) * radius, Math.sin(a0) * radius), rim,
                    on(c, b, Math.cos(a1) * radius, Math.sin(a1) * radius), rim,
                    on(c, b, Math.cos(a2) * radius, Math.sin(a2) * radius), rim);
        }
    }

    /** Четырёхлучевая звезда-блик. */
    public void star(double x, double y, double z, double radius, double angle, int rgb, double alpha) {
        double[] c = {x, y, z};
        double[][] b = basis(x, y, z);
        int center = argb(whiten(rgb, 0.7), alpha);
        for (int i = 0; i < 4; i++) {
            double a = angle + Math.PI / 2 * i;
            double[] left = on(c, b, Math.cos(a - Math.PI / 4) * radius * 0.2, Math.sin(a - Math.PI / 4) * radius * 0.2);
            double[] tip = on(c, b, Math.cos(a) * radius, Math.sin(a) * radius);
            double[] right = on(c, b, Math.cos(a + Math.PI / 4) * radius * 0.2, Math.sin(a + Math.PI / 4) * radius * 0.2);
            quad(c, center, left, argb(rgb, alpha * 0.75), tip, argb(rgb, 0), right, argb(rgb, alpha * 0.75));
        }
    }

    /** Фигура из Shapes.flat, поставленная лицом к камере: 0 кольцо, 3 сердце и другие. */
    public void facing(double x, double y, double z, int shape, double radius, double width,
                       int rgb, double alpha) {
        double[] c = {x, y, z};
        double[][] b = basis(x, y, z);
        for (double scale : rings(shape)) {
            List<double[]> points = new java.util.ArrayList<>();
            int samples = shape == 0 ? 36 : 48;
            for (int i = 0; i < samples; i++) {
                double[] spot = Shapes.flat(shape == 1 ? 0 : shape, (double) i / samples);
                points.add(on(c, b, spot[0] * radius * scale, spot[1] * radius * scale));
            }
            line(points, width, alpha, rgb, true);
        }
    }

    // ---------- фигуры на земле ----------

    private static double[] rings(int shape) {
        return shape == 1 ? new double[]{1, 0.6} : new double[]{1};
    }

    /** Контур фигуры на горизонтальной плоскости, «верх» фигуры смотрит по yaw. */
    public static List<double[]> outline(int shape, double x, double y, double z, double radius, double yaw) {
        // 120 точек делятся на 6, 10 и 24, поэтому углы фигур остаются острыми
        int samples = 120;
        List<double[]> points = new java.util.ArrayList<>(samples);
        for (int i = 0; i < samples; i++) {
            double[] spot = Shapes.turn(Shapes.flat(shape == 1 ? 0 : shape, (double) i / samples), yaw);
            points.add(new double[]{x + spot[0] * radius, y, z + spot[1] * radius});
        }
        return points;
    }

    /** Светящаяся фигура на земле с лёгкой заливкой от центра. */
    public void ground(int shape, double x, double y, double z, double radius, double yaw, double width,
                       int rgb, double alpha, double fill) {
        for (double scale : rings(shape)) {
            line(outline(shape, x, y, z, radius * scale, yaw), width, alpha, rgb, true);
        }
        if (fill <= 0) return;
        List<double[]> edge = outline(shape, x, y, z, radius, yaw);
        double[] center = {x, y, z};
        for (int i = 0; i < edge.size(); i += 2) {
            quad(center, argb(rgb, 0), edge.get(i), argb(rgb, fill),
                    edge.get(i + 1), argb(rgb, fill), edge.get((i + 2) % edge.size()), argb(rgb, fill));
        }
    }

    /** Мягкий овал на земле, вытянутый вдоль направления (dx, dz) единичной длины. */
    public void oval(double x, double y, double z, double dx, double dz, double length, double width,
                     int rgb, double alpha) {
        double[] center = {x, y, z};
        int samples = 16;
        double[][] edge = new double[samples][];
        for (int i = 0; i < samples; i++) {
            double a = Math.PI * 2 * i / samples;
            double along = Math.cos(a) * length / 2;
            double across = Math.sin(a) * width / 2;
            edge[i] = new double[]{x + dx * along - dz * across, y, z + dz * along + dx * across};
        }
        for (int i = 0; i < samples; i += 2) {
            quad(center, argb(whiten(rgb, 0.4), alpha), edge[i], argb(rgb, alpha * 0.1),
                    edge[i + 1], argb(rgb, alpha * 0.1), edge[(i + 2) % samples], argb(rgb, alpha * 0.1));
        }
        List<double[]> border = java.util.Arrays.asList(edge);
        line(border, width * 0.22, alpha * 0.8, rgb, true);
    }

    // ---------- шляпа и крылья ----------

    /** Полупрозрачный конус со светящимся краем. */
    public void cone(double x, double y, double z, double radius, double height, int rgb) {
        double[] apex = {x, y + height, z};
        int samples = 48;
        List<double[]> rim = new java.util.ArrayList<>(samples);
        for (int i = 0; i < samples; i++) {
            double a = Math.PI * 2 * i / samples;
            rim.add(new double[]{x + Math.cos(a) * radius, y, z + Math.sin(a) * radius});
        }
        for (int i = 0; i < samples; i++) {
            // чередование яркости создаёт мягкие грани
            double shade = 0.34 + 0.1 * Math.sin(Math.PI * 2 * i / samples * 3);
            double[] a = rim.get(i), b = rim.get((i + 1) % samples);
            quad(apex, argb(whiten(rgb, 0.45), 0.75), a, argb(rgb, shade), b, argb(rgb, shade), apex,
                    argb(whiten(rgb, 0.45), 0.75));
        }
        line(rim, 0.05, 0.9, rgb, true);
    }

    /**
     * Точка крыла в местных координатах: {наружу от спины, назад, вверх}.
     * k идёт от основания (0) к кончику (1), row от верхнего края (0) к нижнему (1).
     */
    public static double[] wing(double k, double row, double size, double flap) {
        double out = (0.15 + k * 0.9) * size;
        double back = 0.3 + k * (0.25 + flap);
        double top = 1.15 + Math.sin(k * Math.PI * 0.75) * 0.55 * size;
        // нижний край волнистый, как кончики перьев
        double scallop = 1 + 0.18 * Math.abs(Math.sin(k * Math.PI * 5));
        double drop = row * 0.62 * size * Math.sin(Math.min(1, k * 0.9 + 0.05) * Math.PI) * scallop;
        return new double[]{out, back, top - drop};
    }

    /** Пара крыльев за спиной; yaw задан в градусах. */
    public void wings(double x, double y, double z, double yaw, double size, double flap, int rgb) {
        double angle = Math.toRadians(yaw);
        double fx = -Math.sin(angle), fz = Math.cos(angle);
        int steps = 24;
        for (int side = -1; side <= 1; side += 2) {
            List<double[]> top = new java.util.ArrayList<>();
            List<double[]> bottom = new java.util.ArrayList<>();
            for (int i = 0; i <= steps; i++) {
                double k = (double) i / steps;
                top.add(place(wing(k, 0, size, flap), side, x, y, z, fx, fz));
                bottom.add(place(wing(k, 1, size, flap), side, x, y, z, fx, fz));
            }
            for (int i = 0; i < steps; i++) {
                double fade = 1 - 0.35 * i / steps;
                quad(top.get(i), argb(whiten(rgb, 0.35), 0.62 * fade), top.get(i + 1),
                        argb(whiten(rgb, 0.35), 0.62 * fade), bottom.get(i + 1), argb(rgb, 0.1),
                        bottom.get(i), argb(rgb, 0.1));
            }
            line(top, 0.075, 0.95, rgb, false);
            line(bottom, 0.03, 0.55, rgb, false);
            for (int feather = 1; feather <= 4; feather++) {
                double k = feather * 0.2;
                line(List.of(place(wing(k * 0.75, 0, size, flap), side, x, y, z, fx, fz),
                        place(wing(k, 0.9, size, flap), side, x, y, z, fx, fz)), 0.025, 0.5, rgb, false);
            }
        }
    }

    private static double[] place(double[] local, int side, double x, double y, double z, double fx, double fz) {
        double out = local[0] * side;
        double back = local[1];
        return new double[]{x + fz * out - fx * back, y + local[2], z - fx * out - fz * back};
    }

    // ---------- векторы ----------

    private static double[] add(double[] a, double[] b, double k) {
        return new double[]{a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double length(double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static double[] normalize(double[] a) {
        double length = length(a);
        return length < 1e-9 ? new double[]{0, 0, 0} : new double[]{a[0] / length, a[1] / length, a[2] / length};
    }
}
