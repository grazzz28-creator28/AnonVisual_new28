package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/**
 * Объёмные модельки из света: кристаллы, бабочки, шляпы, крылья, спутники.
 * Строятся из граней и лент, не используют текстуры и не зависят от Minecraft.
 */
public final class Models {
    private Models() {}

    /** Местная система координат: начало и направление взгляда на плоскости. */
    public record Frame(double x, double y, double z, double fx, double fz) {
        /** yaw в градусах, как в игре: 0 смотрит в +Z, 90 в -X. */
        public static Frame yaw(double x, double y, double z, double yawDegrees) {
            double a = Math.toRadians(yawDegrees);
            return new Frame(x, y, z, -Math.sin(a), Math.cos(a));
        }

        public double[] at(double right, double up, double forward) {
            return new double[]{x - fz * right + fx * forward, y + up, z + fx * right + fz * forward};
        }
    }

    private static List<double[]> pts(double[]... points) {
        return java.util.Arrays.asList(points);
    }

    private static void tri(Draw d, double[] a, int ca, double[] b, int cb, double[] c, int cc) {
        d.quad(a, ca, b, cb, c, cc, c, cc);
    }

    /** Веер треугольников от center по контуру, с яркой линией по краю. */
    private static void membrane(Draw d, double[] center, List<double[]> edge, int rgb,
                                 double inner, double outer, double line, double alpha) {
        for (int i = 0; i + 1 < edge.size(); i++) {
            tri(d, center, Draw.argb(Draw.whiten(rgb, 0.35), inner * alpha),
                    edge.get(i), Draw.argb(rgb, outer * alpha), edge.get(i + 1), Draw.argb(rgb, outer * alpha));
        }
        if (line > 0) d.line(edge, line, 0.9 * alpha, rgb, false);
    }

    // ---------- простые тела ----------

    /** Гранёный шип от base до tip с самым широким местом на доле belly. */
    public static void spike(Draw d, double[] base, double[] tip, double radius, double belly,
                             double spin, int rgb, double alpha) {
        double[] axis = {tip[0] - base[0], tip[1] - base[1], tip[2] - base[2]};
        double[] one = unit(cross(axis, Math.abs(axis[0]) + Math.abs(axis[2]) < 1e-6
                ? new double[]{1, 0, 0} : new double[]{0, 1, 0}));
        double[] two = unit(cross(axis, one));
        double[][] ring = new double[4][];
        for (int i = 0; i < 4; i++) {
            double a = spin + Math.PI / 2 * i;
            double c = Math.cos(a) * radius, s = Math.sin(a) * radius;
            ring[i] = new double[]{
                    base[0] + axis[0] * belly + one[0] * c + two[0] * s,
                    base[1] + axis[1] * belly + one[1] * c + two[1] * s,
                    base[2] + axis[2] * belly + one[2] * c + two[2] * s};
        }
        for (int i = 0; i < 4; i++) {
            double[] a = ring[i], b = ring[(i + 1) % 4];
            double light = i % 2 == 0 ? 0.45 : 0.12;
            tri(d, tip, Draw.argb(Draw.whiten(rgb, light + 0.3), 0.75 * alpha),
                    a, Draw.argb(Draw.whiten(rgb, light), 0.5 * alpha), b, Draw.argb(rgb, 0.5 * alpha));
            tri(d, base, Draw.argb(rgb, 0.65 * alpha),
                    a, Draw.argb(Draw.whiten(rgb, light * 0.6), 0.4 * alpha), b, Draw.argb(rgb, 0.4 * alpha));
            d.line(pts(tip, a, base), radius * 0.2, 0.8 * alpha, rgb, false);
            d.line(pts(a, b), radius * 0.16, 0.6 * alpha, rgb, false);
        }
    }

    public static void crystal(Draw d, double x, double y, double z, double radius, double height,
                               double spin, int rgb, double alpha) {
        d.orb(x, y, z, radius * 2, rgb, alpha * 0.35);
        spike(d, new double[]{x, y - height / 2, z}, new double[]{x, y + height / 2, z},
                radius, 0.5, spin, rgb, alpha);
    }

    /** Кубик с прозрачными гранями и светящимися рёбрами. */
    public static void cube(Draw d, double x, double y, double z, double size, double spin, double tilt,
                            int rgb, double alpha) {
        double[][] v = new double[8][];
        for (int i = 0; i < 8; i++) {
            double px = ((i & 1) == 0 ? -0.5 : 0.5) * size;
            double py = ((i & 2) == 0 ? -0.5 : 0.5) * size;
            double pz = ((i & 4) == 0 ? -0.5 : 0.5) * size;
            double ty = py * Math.cos(tilt) - pz * Math.sin(tilt);
            double tz = py * Math.sin(tilt) + pz * Math.cos(tilt);
            v[i] = new double[]{x + px * Math.cos(spin) - tz * Math.sin(spin), y + ty,
                    z + px * Math.sin(spin) + tz * Math.cos(spin)};
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int i = 0; i < faces.length; i++) {
            int color = Draw.argb(Draw.whiten(rgb, i * 0.08), 0.24 * alpha);
            d.quad(v[faces[i][0]], color, v[faces[i][1]], color, v[faces[i][2]], color, v[faces[i][3]], color);
        }
        int[][] edges = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) d.line(pts(v[e[0]], v[e[1]]), size * 0.14, alpha, rgb, false);
    }

    private static final double[][] UPPER = {{0.04, 0.1}, {0.45, 0.62}, {0.88, 0.72}, {1, 0.46},
            {0.85, 0.12}, {0.45, 0.02}, {0.04, 0}};
    private static final double[][] LOWER = {{0.04, 0}, {0.5, -0.04}, {0.72, -0.3}, {0.6, -0.62},
            {0.33, -0.66}, {0.12, -0.38}, {0.03, -0.06}};

    /** Бабочка размахом около 2·size; flap это угол подъёма крыльев в радианах. */
    public static void butterfly(Draw d, double x, double y, double z, double fx, double fz,
                                 double size, double flap, int rgb, double alpha) {
        Frame f = new Frame(x, y, z, fx, fz);
        double[] center = f.at(0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            for (double[][] shape : new double[][][]{UPPER, LOWER}) {
                List<double[]> edge = new ArrayList<>();
                for (double[] p : shape) {
                    edge.add(f.at(side * p[0] * size * Math.cos(flap), p[0] * size * Math.sin(flap),
                            p[1] * size));
                }
                membrane(d, center, edge, rgb, 0.75, 0.35, size * 0.09, alpha);
            }
            d.line(pts(f.at(0, 0, size * 0.28), f.at(side * size * 0.28, size * 0.12, size * 0.66)),
                    size * 0.04, 0.8 * alpha, rgb, false);
        }
        d.line(pts(f.at(0, 0, -size * 0.38), f.at(0, 0, size * 0.28)), size * 0.16, alpha, rgb, false);
    }

    /** Ломаная молния между двумя точками; seed задаёт форму изломов. */
    public static List<double[]> boltPoints(double[] from, double[] to, double jitter, int seed, int steps) {
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i <= steps; i++) {
            double k = (double) i / steps;
            double sway = i == 0 || i == steps ? 0 : jitter;
            points.add(new double[]{
                    from[0] + (to[0] - from[0]) * k + noise(seed, i, 1) * sway,
                    from[1] + (to[1] - from[1]) * k + noise(seed, i, 2) * sway * 0.5,
                    from[2] + (to[2] - from[2]) * k + noise(seed, i, 3) * sway});
        }
        return points;
    }

    /** Повторяемое «случайное» число от -1 до 1. */
    public static double noise(int seed, int index, int axis) {
        double v = Math.sin(seed * 12.9898 + index * 78.233 + axis * 37.719) * 43758.5453;
        return (v - Math.floor(v)) * 2 - 1;
    }

    /** Уголки захвата вокруг точки, повёрнутые к камере. */
    public static void brackets(Draw d, double x, double y, double z, double half, double angle,
                                int rgb, double alpha) {
        double[][] b = d.basis(x, y, z);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double arm = half * 0.55;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                // уголок из трёх точек: конец плеча, вершина, конец второго плеча
                double[][] local = {{sx * (half - arm), sy * half}, {sx * half, sy * half},
                        {sx * half, sy * (half - arm)}};
                List<double[]> mark = new ArrayList<>();
                for (double[] p : local) {
                    double u = p[0] * cos - p[1] * sin;
                    double v = p[0] * sin + p[1] * cos;
                    mark.add(new double[]{x + b[0][0] * u + b[1][0] * v, y + b[0][1] * u + b[1][1] * v,
                            z + b[0][2] * u + b[1][2] * v});
                }
                d.line(mark, half * 0.13, alpha, rgb, false);
            }
        }
    }

    /** Отпечаток лапы: подушечка и четыре пальчика. */
    public static void paw(Draw d, double x, double y, double z, double dx, double dz, double size,
                           int rgb, double alpha) {
        d.oval(x - dx * size * 0.07, y, z - dz * size * 0.07, dx, dz, size * 0.2, size * 0.24, rgb, alpha);
        double[][] toes = {{0.1, -0.15}, {0.18, -0.055}, {0.18, 0.055}, {0.1, 0.15}};
        for (double[] toe : toes) {
            d.oval(x + (dx * toe[0] - dz * toe[1]) * size, y, z + (dz * toe[0] + dx * toe[1]) * size,
                    dx, dz, size * 0.095, size * 0.075, rgb, alpha);
        }
    }

    // ---------- головные уборы ----------

    /** view: 0 конус, 1 нимб, 2 корона, 3 ушки, 4 рожки, 5 колпак. top это макушка игрока. */
    public static void hat(Draw d, int view, double x, double top, double z, double yaw, double size,
                           int rgb, long now) {
        Frame f = Frame.yaw(x, top, z, yaw);
        if (view == 1) {
            double y = top + 0.26 + Math.sin(now / 500.0) * 0.03;
            d.line(Draw.outline(0, x, y, z, size * 0.55, 0), 0.11, 0.95, rgb, true);
            d.line(Draw.outline(0, x, y, z, size * 0.4, 0), 0.04, 0.6, rgb, true);
            double a = now / 400.0;
            d.orb(x + Math.cos(a) * size * 0.55, y, z + Math.sin(a) * size * 0.55, 0.09, rgb, 1);
        } else if (view == 2) {
            double radius = size * 0.52;
            int teeth = 8;
            for (int i = 0; i < teeth; i++) {
                double a = Math.PI * 2 * i / teeth + Math.toRadians(yaw);
                double b = Math.PI * 2 * (i + 1) / teeth + Math.toRadians(yaw);
                double m = (a + b) / 2;
                double[] low = {x + Math.cos(a) * radius, top + 0.01, z + Math.sin(a) * radius};
                double[] lowNext = {x + Math.cos(b) * radius, top + 0.01, z + Math.sin(b) * radius};
                double[] high = {low[0], top + 0.09, low[2]};
                double[] highNext = {lowNext[0], top + 0.09, lowNext[2]};
                double[] tip = {x + Math.cos(m) * radius * 1.08, top + 0.09 + 0.28 * size,
                        z + Math.sin(m) * radius * 1.08};
                int solid = Draw.argb(rgb, 0.7), light = Draw.argb(Draw.whiten(rgb, 0.45), 0.8);
                d.quad(low, solid, lowNext, solid, highNext, light, high, light);
                tri(d, high, Draw.argb(rgb, 0.5), highNext, Draw.argb(rgb, 0.5), tip, light);
                d.line(pts(high, tip, highNext), 0.025, 0.95, rgb, false);
                d.line(pts(low, lowNext), 0.03, 0.9, rgb, false);
                d.orb(tip[0], tip[1], tip[2], 0.045, rgb, 1);
            }
        } else if (view == 3) {
            double s = size / 0.6;
            for (int side = -1; side <= 1; side += 2) {
                double[] outer = f.at(side * 0.25 * s, -0.02, 0);
                double[] inner = f.at(side * 0.05 * s, 0.01, 0);
                double[] tip = f.at(side * 0.23 * s, 0.25 * s, 0);
                double[] back = f.at(side * 0.15 * s, 0.01, -0.12 * s);
                int fill = Draw.argb(rgb, 0.7), dim = Draw.argb(rgb, 0.45);
                tri(d, outer, fill, tip, Draw.argb(Draw.whiten(rgb, 0.35), 0.8), inner, fill);
                tri(d, outer, dim, tip, dim, back, dim);
                tri(d, inner, dim, tip, dim, back, dim);
                int pink = Draw.argb(0xFFC2DA, 0.85);
                tri(d, f.at(side * 0.21 * s, 0.02, 0.012), pink, f.at(side * 0.215 * s, 0.18 * s, 0.012), pink,
                        f.at(side * 0.09 * s, 0.025, 0.012), pink);
                d.line(pts(outer, tip, inner), 0.03, 0.95, rgb, false);
            }
        } else if (view == 4) {
            double s = size / 0.6;
            for (int side = -1; side <= 1; side += 2) {
                List<double[]> horn = new ArrayList<>();
                for (int i = 0; i <= 12; i++) {
                    double k = i / 12.0;
                    horn.add(f.at(side * (0.15 + 0.2 * Math.sin(k * Math.PI * 0.75)) * s,
                            (-0.04 + 0.34 * k * k + 0.05 * k) * s, (0.04 - 0.1 * k + 0.2 * k * k) * s));
                }
                double[] widths = new double[horn.size()];
                double[] alphas = new double[horn.size()];
                for (int i = 0; i < widths.length; i++) {
                    widths[i] = 0.17 * s * (1 - 0.85 * i / 12.0);
                    alphas[i] = 1;
                }
                d.ribbon(horn, widths, alphas, rgb, false);
                double[] end = horn.get(horn.size() - 1);
                d.orb(end[0], end[1], end[2], 0.05, rgb, 1);
            }
        } else if (view == 5) {
            double brim = size * 0.82, height = size * 1.05;
            int samples = 32;
            for (int i = 0; i < samples; i++) {
                double a = Math.PI * 2 * i / samples, b = Math.PI * 2 * (i + 1) / samples;
                d.quad(circle(x, top + 0.02, z, brim * 0.5, a), Draw.argb(rgb, 0.7),
                        circle(x, top + 0.02, z, brim, a), Draw.argb(rgb, 0.35),
                        circle(x, top + 0.02, z, brim, b), Draw.argb(rgb, 0.35),
                        circle(x, top + 0.02, z, brim * 0.5, b), Draw.argb(rgb, 0.7));
            }
            // колпак из колец: кверху он сужается и загибается назад
            int layers = 6;
            for (int layer = 0; layer < layers; layer++) {
                double k = (double) layer / layers, n = (layer + 1.0) / layers;
                double[] c0 = f.at(0, 0.02 + height * k, -0.24 * k * k * k);
                double[] c1 = f.at(0, 0.02 + height * n, -0.24 * n * n * n);
                double r0 = brim * 0.52 * (1 - k * 0.97), r1 = brim * 0.52 * (1 - n * 0.97);
                for (int i = 0; i < samples; i++) {
                    double a = Math.PI * 2 * i / samples, b = Math.PI * 2 * (i + 1) / samples;
                    double shade = 0.1 + 0.18 * (0.5 + 0.5 * Math.sin(a * 2));
                    int color = Draw.argb(Draw.whiten(rgb, shade), 0.62);
                    d.quad(circle(c0[0], c0[1], c0[2], r0, a), color, circle(c0[0], c0[1], c0[2], r0, b), color,
                            circle(c1[0], c1[1], c1[2], r1, b), color, circle(c1[0], c1[1], c1[2], r1, a), color);
                }
            }
            d.line(Draw.outline(0, x, top + 0.02, z, brim, 0), 0.045, 0.95, rgb, true);
            d.line(Draw.outline(0, x, top + 0.1, z, brim * 0.49, 0), 0.05, 0.9, Draw.whiten(rgb, 0.5), true);
            double[] end = f.at(0, 0.02 + height, -0.24);
            d.star(end[0], end[1], end[2], 0.13, now / 600.0, 0xFFE27C, 1);
        } else {
            d.cone(x, top + 0.08, z, size, size * 0.55, rgb);
        }
    }

    private static double[] circle(double x, double y, double z, double radius, double a) {
        return new double[]{x + Math.cos(a) * radius, y, z + Math.sin(a) * radius};
    }

    // ---------- крылья ----------

    private static final double[][] MOTH_UPPER = {{0.1, 1.28}, {0.45, 1.85}, {0.95, 2.05}, {1.18, 1.75},
            {1, 1.32}, {0.55, 1.18}, {0.1, 1.2}};
    private static final double[][] MOTH_LOWER = {{0.1, 1.18}, {0.62, 1.12}, {0.86, 0.82}, {0.72, 0.5},
            {0.46, 0.46}, {0.22, 0.75}, {0.08, 1.08}};

    /** Точка крыла за спиной: out наружу, up от земли; кончики отведены назад и машут. */
    private static double[] backPoint(Frame f, int side, double out, double up, double size, double flap) {
        return f.at(side * out * size, 1.2 + (up - 1.2) * size, -(0.22 + out * size * (0.3 + flap)));
    }

    /** view: 0 перья, 1 бабочка, 2 дракон, 3 кристаллы. flap обычно от -0.2 до 0.2. */
    public static void wings(Draw d, int view, double x, double y, double z, double yaw, double size,
                             double flap, int rgb, long now) {
        if (view == 0) {
            d.wings(x, y, z, yaw, size, flap, rgb);
            return;
        }
        Frame f = Frame.yaw(x, y, z, yaw);
        for (int side = -1; side <= 1; side += 2) {
            if (view == 1) {
                for (double[][] shape : new double[][][]{MOTH_UPPER, MOTH_LOWER}) {
                    List<double[]> edge = new ArrayList<>();
                    for (double[] p : shape) edge.add(backPoint(f, side, p[0], p[1], size, flap));
                    double[] root = backPoint(f, side, 0.08, 1.2, size, flap);
                    membrane(d, root, edge, rgb, 0.7, 0.28, 0.05, 1);
                    for (int i = 2; i <= 4; i++) d.line(pts(root, edge.get(i)), 0.02, 0.55, rgb, false);
                }
                double[] eye = backPoint(f, side, 0.8, 1.68, size, flap);
                d.orb(eye[0], eye[1], eye[2], 0.1 * size, Draw.whiten(rgb, 0.6), 0.9);
            } else if (view == 2) {
                double[] root = backPoint(f, side, 0.08, 1.3, size, flap);
                double[] elbow = backPoint(f, side, 0.55, 1.78, size, flap);
                double[] wrist = backPoint(f, side, 0.85, 1.98, size, flap);
                double[][] fingers = {{1.42, 1.75}, {1.28, 1.2}, {0.92, 0.82}, {0.45, 0.72}};
                double[] previous = null;
                for (double[] finger : fingers) {
                    double[] end = backPoint(f, side, finger[0], finger[1], size, flap);
                    if (previous != null) {
                        // перепонка между пальцами провисает дугой внутрь
                        double[] dip = {(previous[0] + end[0]) / 2 * 0.7 + wrist[0] * 0.3,
                                (previous[1] + end[1]) / 2 * 0.7 + wrist[1] * 0.3,
                                (previous[2] + end[2]) / 2 * 0.7 + wrist[2] * 0.3};
                        membrane(d, wrist, pts(previous, dip, end), rgb, 0.55, 0.3, 0.028, 1);
                    }
                    d.line(pts(wrist, end), 0.035, 0.9, rgb, false);
                    previous = end;
                }
                membrane(d, elbow, pts(wrist, previous, root), rgb, 0.45, 0.25, 0, 1);
                d.line(pts(previous, root), 0.028, 0.8, rgb, false);
                d.line(pts(root, elbow, wrist), 0.085, 1, rgb, false);
                d.line(pts(wrist, backPoint(f, side, 0.9, 2.18, size, flap)), 0.04, 1, rgb, false);
            } else {
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(58 - i * 21);
                    double length = (1.05 - Math.abs(i - 1.5) * 0.13);
                    double hover = Math.sin(now / 380.0 + i * 0.9) * 0.035;
                    double[] from = backPoint(f, side, 0.2 + Math.cos(a) * 0.12,
                            1.38 + Math.sin(a) * 0.12 + hover, size, flap);
                    double[] to = backPoint(f, side, 0.2 + Math.cos(a) * length,
                            1.38 + Math.sin(a) * length * 0.85 + hover, size, flap);
                    spike(d, from, to, 0.065 * size, 0.28, now / 900.0 + i, rgb, 0.9);
                }
            }
        }
    }

    // ---------- спутник ----------

    /** view: 0 огонёк, 1 бабочка, 2 кристалл, 3 куб, 4 призрак. (fx, fz) направление взгляда. */
    public static void pet(Draw d, int view, double x, double y, double z, double fx, double fz,
                           double size, int rgb, long now) {
        double t = now / 1000.0;
        if (view == 1) {
            butterfly(d, x, y, z, fx, fz, 0.24 * size, 0.2 + 0.75 * Math.sin(t * 11), rgb, 1);
        } else if (view == 2) {
            crystal(d, x, y, z, 0.1 * size, 0.38 * size, t * 1.6, rgb, 1);
            for (int i = 0; i < 3; i++) {
                double a = t * 2.4 + Math.PI * 2 * i / 3;
                crystal(d, x + Math.cos(a) * 0.27 * size, y + Math.sin(a * 2) * 0.05,
                        z + Math.sin(a) * 0.27 * size, 0.025 * size, 0.09 * size, -t * 3, rgb, 0.9);
            }
        } else if (view == 3) {
            cube(d, x, y, z, 0.24 * size, t * 1.3, t * 0.9, rgb, 1);
            cube(d, x, y, z, 0.1 * size, -t * 2.1, t * 1.7, Draw.whiten(rgb, 0.5), 1);
        } else if (view == 4) {
            ghost(d, new Frame(x, y, z, fx, fz), size, rgb, t);
        } else {
            double pulse = 1 + 0.12 * Math.sin(t * 5);
            d.orb(x, y, z, 0.24 * size * pulse, rgb, 1);
            for (int i = 0; i < 3; i++) {
                double a = t * 3 + Math.PI * 2 * i / 3;
                d.star(x + Math.cos(a) * 0.26 * size, y + Math.sin(a * 1.5) * 0.1 * size,
                        z + Math.sin(a) * 0.26 * size, 0.06 * size, t * 2, rgb, 0.9);
            }
        }
    }

    private static void ghost(Draw d, Frame f, double size, int rgb, double t) {
        // профиль тела сверху вниз: {высота, радиус}
        double[][] profile = {{0.2, 0}, {0.18, 0.08}, {0.12, 0.135}, {0.04, 0.16}, {-0.08, 0.165}, {-0.18, 0.175}};
        int samples = 24;
        for (int layer = 0; layer + 1 < profile.length; layer++) {
            for (int i = 0; i < samples; i++) {
                double a = Math.PI * 2 * i / samples, b = Math.PI * 2 * (i + 1) / samples;
                double[][] p = {profile[layer], profile[layer], profile[layer + 1], profile[layer + 1]};
                double[] angle = {a, b, b, a};
                double[][] v = new double[4][];
                for (int k = 0; k < 4; k++) {
                    boolean hem = p[k] == profile[profile.length - 1];
                    double wave = hem ? Math.sin(angle[k] * 6 + t * 6) * 0.035 : 0;
                    v[k] = f.at(Math.cos(angle[k]) * p[k][1] * size, (p[k][0] + wave) * size,
                            Math.sin(angle[k]) * p[k][1] * size);
                }
                int top = Draw.argb(Draw.whiten(rgb, 0.75 - layer * 0.1), 0.5 - layer * 0.04);
                int bottom = Draw.argb(Draw.whiten(rgb, 0.65 - layer * 0.1), 0.46 - layer * 0.04);
                d.quad(v[0], top, v[1], top, v[2], bottom, v[3], bottom);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int dark = Draw.argb(0x1A1830, 0.95);
            d.quad(f.at(side * 0.062 * size, 0.1 * size, 0.172 * size), dark,
                    f.at(side * 0.088 * size, 0.062 * size, 0.172 * size), dark,
                    f.at(side * 0.062 * size, 0.024 * size, 0.172 * size), dark,
                    f.at(side * 0.036 * size, 0.062 * size, 0.172 * size), dark);
        }
        d.orb(f.x(), f.y(), f.z(), 0.36 * size, rgb, 0.22);
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double[] a) {
        double length = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return length < 1e-9 ? new double[]{0, 0, 0} : new double[]{a[0] / length, a[1] / length, a[2] / length};
    }
}
