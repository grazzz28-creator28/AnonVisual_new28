package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/** Дополнительные стили TargetESP: разряд, молнии, души, скобы, звёзды, цепи, стрижи, пыль, рой. */
public final class EspStyles {
    public static final int DISCHARGE = 3, BOLTS = 4, SOULS = 5, BRACKETS = 6, STARS = 7,
            CHAINS = 8, SWIFTS = 9, DUST = 10, SWARM = 11, HALO = 12, RIPPLE = 13, CRACKS = 14, PETALS = 15;

    private EspStyles() {}

    private static double rnd(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    public static void draw(Draw d, int style, double x, double y, double z, double w, double h,
                            double size, double t, double fade, double pulse, int[] c) {
        double r = (w * 0.8 + 0.25) * size * (1 + 0.4 * (1 - fade)) * (1 + 0.12 * pulse);
        switch (style) {
            case DISCHARGE -> discharge(d, x, y, z, r, h, t, fade, c);
            case BOLTS -> bolts(d, x, y, z, r, h, t, fade, c);
            case SOULS -> souls(d, x, y, z, r, h, t, fade, c);
            case BRACKETS -> brackets(d, x, y, z, r, h, t, fade, c);
            case STARS -> stars(d, x, y, z, r, h, t, fade, c);
            case CHAINS -> chains(d, x, y, z, r, h, t, fade, c);
            case SWIFTS -> swifts(d, x, y, z, r, h, t, fade, c);
            case DUST -> dust(d, x, y, z, r, h, t, fade, c);
            case HALO -> ShaderEsp.halo(d, x, y + h + 0.28, z, 0.3 + w * 0.1, t, c[1], fade);
            case RIPPLE -> ripple(d, x, y, z, r, t, fade, c);
            case CRACKS -> cracks(d, x, y, z, r, t, fade, c);
            case PETALS -> petals(d, x, y, z, r, h, t, fade, c);
            default -> swarm(d, x, y, z, r, h, t, fade, c);
        }
    }

    private static double[] p(double x, double y, double z) { return new double[]{x, y, z}; }

    /** Свечение вокруг тела: яркая нижняя часть и мягкий ореол. */
    private static void discharge(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        int n = 16;
        double pul = 0.8 + 0.2 * Math.sin(t * 3);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            double[] b0 = p(x + Math.cos(a0) * r, y, z + Math.sin(a0) * r);
            double[] b1 = p(x + Math.cos(a1) * r, y, z + Math.sin(a1) * r);
            double[] t0 = p(x + Math.cos(a0) * r * 0.85, y + h * 1.05, z + Math.sin(a0) * r * 0.85);
            double[] t1 = p(x + Math.cos(a1) * r * 0.85, y + h * 1.05, z + Math.sin(a1) * r * 0.85);
            d.quad(b0, Draw.argb(Draw.whiten(c[0], 0.4), 0.6 * f * pul), b1, Draw.argb(Draw.whiten(c[0], 0.4), 0.6 * f * pul),
                    t1, Draw.argb(c[1], 0), t0, Draw.argb(c[1], 0));
        }
        d.ground(1, x, y + 0.02, z, r * 1.05, t, 0.05, Draw.whiten(c[0], 0.5), 0.9 * f, 0.5 * f * pul);
        for (int i = 0; i < 6; i++) {
            double a = t * 1.3 + i * 1.05;
            double k = (t * 0.6 + i / 6.0) % 1;
            d.dot(x + Math.cos(a) * r * 0.9, y + k * h, z + Math.sin(a) * r * 0.9, 0.07, c[1], 0.8 * f * (1 - k));
        }
    }

    private static void bolts(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        long slot = (long) (t * 12);
        for (int b = 0; b < 5; b++) {
            long seed = slot * 31 + b * 977;
            double a = rnd(seed) * Math.PI * 2;
            double y0 = rnd(seed + 1) * h;
            double len = h * (0.35 + rnd(seed + 2) * 0.4);
            List<double[]> pts = new ArrayList<>();
            double cx = x + Math.cos(a) * r, cz = z + Math.sin(a) * r, cy = y + y0;
            int segs = 7;
            for (int i = 0; i <= segs; i++) {
                double k = i / (double) segs;
                double j = (rnd(seed + 10 + i) - 0.5) * 0.4;
                double aa = a + (rnd(seed + 40 + i) - 0.5) * 0.5;
                pts.add(p(cx + Math.cos(aa + 1.57) * j + Math.cos(a) * (rnd(seed + 70 + i) - 0.5) * 0.25,
                        cy + len * k - len / 2, cz + Math.sin(aa + 1.57) * j + Math.sin(a) * (rnd(seed + 70 + i) - 0.5) * 0.25));
            }
            d.line(pts, 0.1, 0.35 * f, c[1], false);
            d.line(pts, 0.035, 0.95 * f, Draw.whiten(c[0], 0.85), false);
        }
        d.orb(x, y + h * 0.5, z, h * 0.35, c[1], 0.15 * f);
    }

    private static void souls(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 5; i++) {
            double sp = 1.2 + i * 0.15;
            double a = t * sp + i * 1.26;
            double yy = h * (0.5 + 0.4 * Math.sin(t * 1.5 + i * 1.7));
            List<double[]> tail = new ArrayList<>();
            for (int k = 0; k < 8; k++) {
                double aa = a - k * 0.13;
                double y2 = h * (0.5 + 0.4 * Math.sin(t * 1.5 - k * 0.1 + i * 1.7));
                tail.add(p(x + Math.cos(aa) * r, y + y2, z + Math.sin(aa) * r));
            }
            d.comet(tail, 0.12, 0.8 * f, c[1]);
            d.orb(x + Math.cos(a) * r, y + yy, z + Math.sin(a) * r, 0.16, Draw.whiten(c[0], 0.6), f);
        }
    }

    private static void brackets(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        double rot = t * 0.9;
        for (int i = 0; i < 4; i++) {
            double a = rot + Math.PI / 2 * i;
            double span = 0.5;
            for (int row = 0; row < 2; row++) {
                double yy = y + (row == 0 ? 0.1 : h - 0.1);
                List<double[]> arc = new ArrayList<>();
                for (int k = 0; k <= 6; k++) {
                    double aa = a - span / 2 + span * k / 6;
                    arc.add(p(x + Math.cos(aa) * r, yy, z + Math.sin(aa) * r));
                }
                d.line(arc, 0.07, 0.95 * f, c[row], false);
                double dir = row == 0 ? 1 : -1;
                for (int e = 0; e < 2; e++) {
                    double aa = a + (e == 0 ? -span / 2 : span / 2);
                    List<double[]> v = new ArrayList<>();
                    v.add(p(x + Math.cos(aa) * r, yy, z + Math.sin(aa) * r));
                    v.add(p(x + Math.cos(aa) * r, yy + dir * h * 0.22, z + Math.sin(aa) * r));
                    d.line(v, 0.07, 0.95 * f, c[row], false);
                }
            }
        }
    }

    private static void stars(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 9; i++) {
            double a = t * (0.7 + (i % 3) * 0.2) + i * 0.7;
            double yy = h * ((i * 0.37 + t * 0.15) % 1);
            double tw = 0.6 + 0.4 * Math.sin(t * 4 + i * 2);
            d.star(x + Math.cos(a) * r * (0.9 + 0.2 * (i % 2)), y + yy, z + Math.sin(a) * r * (0.9 + 0.2 * (i % 2)),
                    0.2 + 0.08 * (i % 3), t * 2 + i, i % 2 == 0 ? c[0] : c[1], f * tw);
        }
    }

    private static void chains(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 3; i++) {
            double yy = y + h * (0.2 + 0.3 * i);
            double dir = i % 2 == 0 ? 1 : -1;
            int links = 14;
            for (int k = 0; k < links; k++) {
                double a = t * 0.8 * dir + Math.PI * 2 * k / links;
                double a2 = a + 0.2 * dir;
                double cx = x + Math.cos(a) * r, cz = z + Math.sin(a) * r;
                double nx = x + Math.cos(a2) * r, nz = z + Math.sin(a2) * r;
                if (k % 2 == 0) {
                    d.line(java.util.List.of(p(cx, yy, cz), p(nx, yy, nz)), 0.09, 0.95 * f, c[i % 2], false);
                } else {
                    d.line(java.util.List.of(p(cx, yy - 0.06, cz), p(nx, yy + 0.06, nz)), 0.05, 0.7 * f, Draw.whiten(c[i % 2], 0.4), false);
                }
            }
        }
    }

    private static void swifts(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 6; i++) {
            double sp = 2.2 + i * 0.2;
            double a = t * sp + i * 1.05;
            double yy = h * (0.5 + 0.45 * Math.sin(t * 1.1 + i * 2.3));
            List<double[]> tail = new ArrayList<>();
            for (int k = 0; k < 10; k++) {
                double aa = a - k * 0.12;
                double y2 = h * (0.5 + 0.45 * Math.sin(t * 1.1 - k * 0.05 + i * 2.3));
                tail.add(p(x + Math.cos(aa) * r * 1.05, y + y2, z + Math.sin(aa) * r * 1.05));
            }
            d.comet(tail, 0.16, 0.9 * f, c[i % 2]);
            d.orb(x + Math.cos(a) * r * 1.05, y + yy, z + Math.sin(a) * r * 1.05, 0.1, Draw.whiten(c[i % 2], 0.6), f);
        }
    }

    private static void dust(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 26; i++) {
            double base = rnd(i * 13L);
            double a = rnd(i * 7L + 3) * Math.PI * 2 + t * (0.3 + base * 0.5);
            double k = (t * (0.12 + base * 0.15) + rnd(i * 5L)) % 1;
            double rr = r * (0.6 + 0.6 * rnd(i * 11L));
            d.dot(x + Math.cos(a) * rr, y + k * h, z + Math.sin(a) * rr, 0.045 + 0.04 * base, i % 3 == 0 ? c[1] : Draw.mix(c[0], 0x9AA0A8, 0.5),
                    f * Math.sin(k * Math.PI) * 0.9);
        }
    }

    private static void swarm(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 16; i++) {
            double sp = 0.8 + rnd(i * 3L) * 1.6;
            double a = t * sp + rnd(i * 5L) * 6.28;
            double yy = h * (0.5 + 0.5 * Math.sin(t * (0.8 + rnd(i * 9L)) + i));
            double rr = r * (0.7 + 0.5 * rnd(i * 17L));
            d.orb(x + Math.cos(a) * rr, y + yy, z + Math.sin(a) * rr, 0.08, c[i % 2], 0.95 * f);
        }
    }

    /** Расходящиеся по земле кольца, как волна от прыжка. */
    private static void ripple(Draw d, double x, double y, double z, double r, double t, double f, int[] c) {
        for (int i = 0; i < 3; i++) {
            double k = (t * 0.6 + i / 3.0) % 1;
            double rr = r * (0.4 + 1.6 * k);
            d.ground(1, x, y + 0.02, z, rr, 0, 0.04 + 0.03 * (1 - k), c[i % 2], (1 - k) * f, 0.12 * (1 - k) * f);
        }
    }

    /** Трещины-молнии от центра по земле и внешнее кольцо. */
    private static void cracks(Draw d, double x, double y, double z, double r, double t, double f, int[] c) {
        long slot = (long) (t * 6);
        for (int b = 0; b < 8; b++) {
            double a = Math.PI * 2 * b / 8 + rnd(slot * 7 + b) * 0.4;
            List<double[]> pts = new ArrayList<>();
            double px = x, pz = z;
            for (int i = 0; i <= 6; i++) {
                pts.add(p(px, y + 0.03, pz));
                double aa = a + (rnd(slot * 31 + b * 11 + i) - 0.5) * 0.9;
                px += Math.cos(aa) * r * 0.2;
                pz += Math.sin(aa) * r * 0.2;
            }
            d.line(pts, 0.08, 0.4 * f, c[1], false);
            d.line(pts, 0.03, 0.95 * f, Draw.whiten(c[0], 0.8), false);
        }
        d.ground(1, x, y + 0.02, z, r * 1.3, 0, 0.05, c[0], 0.8 * f, 0.1 * f);
    }

    /** Лепестки, кружащие вокруг цели и медленно падающие. */
    private static void petals(Draw d, double x, double y, double z, double r, double h, double t, double f, int[] c) {
        for (int i = 0; i < 18; i++) {
            double base = rnd(i * 19L);
            double k = (t * (0.15 + base * 0.12) + rnd(i * 3L)) % 1;
            double a = rnd(i * 7L + 1) * Math.PI * 2 + t * (0.6 + base * 0.6);
            double rr = r * (0.7 + 0.7 * rnd(i * 13L));
            d.dot(x + Math.cos(a) * rr, y + h * (1 - k), z + Math.sin(a) * rr, 0.06 + 0.04 * base,
                    Draw.mix(c[0], 0xFFB6D2, 0.5), f * Math.sin(k * Math.PI));
        }
    }
}
