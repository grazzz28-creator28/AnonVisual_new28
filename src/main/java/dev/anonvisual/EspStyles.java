package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/** Дополнительные стили TargetESP: разряд, молнии, души, скобы, звёзды, цепи, стрижи, пыль, рой, нимб, волны, трещины, лепестки. */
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

    private static double[] p(double x, double y, double z) { return new double[]{x, y, z}; }

    /** Сглаженный 0..1. */
    private static double sm(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    /** Огоньки и линии у самой камеры гаснут, чтобы не закрывать экран. */
    private static double near(Draw d, double x, double y, double z) {
        return sm((d.distance(x, y, z) - 0.35) / 0.9);
    }

    private static void orb(Draw d, double x, double y, double z, double r, int rgb, double a) {
        double k = near(d, x, y, z);
        if (k > 0.02 && a > 0.01) d.orb(x, y, z, r, rgb, a * k);
    }

    private static void dot(Draw d, double x, double y, double z, double r, int rgb, double a) {
        double k = near(d, x, y, z);
        if (k > 0.02 && a > 0.01) d.dot(x, y, z, r, rgb, a * k);
    }

    private static void line(Draw d, List<double[]> pts, double w, double a, int rgb, boolean closed) {
        if (pts.isEmpty() || a < 0.01) return;
        double[] c = pts.get(pts.size() / 2);
        double k = near(d, c[0], c[1], c[2]);
        if (k > 0.02) d.line(pts, w, a * k, rgb, closed);
    }

    public static void draw(Draw d, int style, double x, double y, double z, double w, double h,
                            double size, double t, double fade, double pulse, int[] c) {
        double spread = (1 + 0.5 * (1 - Scene.easeOut(fade))) * (1 + 0.12 * pulse);
        double r = (w * 0.8 + 0.25) * size * spread;
        double s = Math.max(0.6, Math.min(1.7, h / 1.8)) * size; // масштаб деталей по росту цели
        double f = Scene.easeOut(fade);
        // мягкое кольцо у ног для всех стилей, кроме тех, что рисуют землю сами
        if (style != RIPPLE && style != CRACKS && style != DISCHARGE) {
            d.ground(1, x, y + 0.02, z, r * 0.95, t * 0.4, 0.035, c[1], 0.35 * f, 0.07 * f);
        }
        switch (style) {
            case DISCHARGE -> discharge(d, x, y, z, r, h, s, t, f, c);
            case BOLTS -> bolts(d, x, y, z, r, h, s, t, f, c);
            case SOULS -> souls(d, x, y, z, r, h, s, t, f, c);
            case BRACKETS -> brackets(d, x, y, z, r, h, s, t, f, c);
            case STARS -> stars(d, x, y, z, r, h, s, t, f, c);
            case CHAINS -> chains(d, x, y, z, r, h, s, t, f, c);
            case SWIFTS -> swifts(d, x, y, z, r, h, s, t, f, c);
            case DUST -> dust(d, x, y, z, r, h, s, t, f, c);
            case HALO -> ShaderEsp.halo(d, x, y + h + 0.28, z, 0.3 + w * 0.1, t, c[1], f);
            case RIPPLE -> ripple(d, x, y, z, r, t, f, c);
            case CRACKS -> cracks(d, x, y, z, r, t, f, c);
            case PETALS -> petals(d, x, y, z, r, h, s, t, f, c);
            default -> swarm(d, x, y, z, r, h, s, t, f, c);
        }
    }

    /** Свечение вокруг тела: яркая нижняя часть, ореол и поднимающиеся искры. */
    private static void discharge(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        int n = 20;
        double pul = 0.82 + 0.18 * Math.sin(t * 3);
        for (int layer = 0; layer < 2; layer++) {
            double rr = r * (layer == 0 ? 1.0 : 0.72);
            double top = h * (layer == 0 ? 1.05 : 0.8);
            double a = (layer == 0 ? 0.55 : 0.35) * f * pul;
            for (int i = 0; i < n; i++) {
                double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
                double[] b0 = p(x + Math.cos(a0) * rr, y, z + Math.sin(a0) * rr);
                double[] b1 = p(x + Math.cos(a1) * rr, y, z + Math.sin(a1) * rr);
                double[] t0 = p(x + Math.cos(a0) * rr * 0.8, y + top, z + Math.sin(a0) * rr * 0.8);
                double[] t1 = p(x + Math.cos(a1) * rr * 0.8, y + top, z + Math.sin(a1) * rr * 0.8);
                int hot = Draw.whiten(c[0], layer == 0 ? 0.45 : 0.7);
                d.quad(b0, Draw.argb(hot, a), b1, Draw.argb(hot, a), t1, Draw.argb(c[1], 0), t0, Draw.argb(c[1], 0));
            }
        }
        d.ground(1, x, y + 0.02, z, r * 1.1, t, 0.05, Draw.whiten(c[0], 0.5), 0.9 * f, 0.5 * f * pul);
        for (int i = 0; i < 10; i++) {
            double a = t * (1.0 + i % 3 * 0.25) + i * 0.63;
            double k = (t * 0.55 + i / 10.0) % 1;
            dot(d, x + Math.cos(a) * r * 0.85, y + k * h, z + Math.sin(a) * r * 0.85, 0.06 * s + 0.03 * s * (i % 2),
                    i % 2 == 0 ? c[1] : Draw.whiten(c[0], 0.5), 0.85 * f * Math.sin(k * Math.PI));
        }
    }

    /** Зубчатая молния от точки a к b с ответвлением. */
    private static List<double[]> bolt(long seed, double[] a, double[] b, int segs, double jag) {
        List<double[]> pts = new ArrayList<>();
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        for (int i = 0; i <= segs; i++) {
            double k = i / (double) segs;
            double e = (i == 0 || i == segs) ? 0 : 1;
            pts.add(p(a[0] + dx * k + (rnd(seed + i * 3) - 0.5) * jag * e,
                    a[1] + dy * k + (rnd(seed + i * 3 + 1) - 0.5) * jag * 0.4 * e,
                    a[2] + dz * k + (rnd(seed + i * 3 + 2) - 0.5) * jag * e));
        }
        return pts;
    }

    private static void drawBolt(Draw d, List<double[]> pts, double s, double a, int c0, int c1) {
        line(d, pts, 0.14 * s, 0.3 * a, c1, false);
        line(d, pts, 0.045 * s, 0.95 * a, Draw.whiten(c0, 0.9), false);
    }

    private static void bolts(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        long slot = (long) (t * 9);
        double flick = 1 - ((t * 9) % 1) * 0.65;
        for (int b = 0; b < 6; b++) {
            long seed = slot * 131 + b * 977;
            double a = rnd(seed) * Math.PI * 2;
            double rr = r * (0.7 + rnd(seed + 5) * 0.6);
            if (b < 3) {
                // удар сверху вниз рядом с целью
                double[] top = p(x + Math.cos(a) * rr * 0.6, y + h * 1.5, z + Math.sin(a) * rr * 0.6);
                double[] low = p(x + Math.cos(a) * rr, y + 0.05, z + Math.sin(a) * rr);
                List<double[]> pts = bolt(seed, top, low, 8, 0.45 * s);
                drawBolt(d, pts, s, f * flick, c[0], c[1]);
                orb(d, low[0], low[1], low[2], 0.28 * s, c[1], 0.7 * f * flick);
                // ответвление
                double[] mid = pts.get(4);
                double[] end = p(mid[0] + Math.cos(a + 1.2) * 0.5 * s, mid[1] - 0.5 * s, mid[2] + Math.sin(a + 1.2) * 0.5 * s);
                drawBolt(d, bolt(seed + 50, mid, end, 3, 0.25 * s), s * 0.6, f * flick, c[0], c[1]);
            } else {
                // короткие дуги вокруг тела
                double y0 = y + h * (0.15 + rnd(seed + 1) * 0.7);
                double[] from = p(x + Math.cos(a) * rr * 0.5, y0, z + Math.sin(a) * rr * 0.5);
                double[] to = p(x + Math.cos(a + 0.8) * rr * 1.1, y0 + (rnd(seed + 2) - 0.5) * h * 0.5, z + Math.sin(a + 0.8) * rr * 1.1);
                drawBolt(d, bolt(seed + 9, from, to, 5, 0.3 * s), s * 0.8, f * flick, c[0], c[1]);
            }
        }
        orb(d, x, y + h * 0.5, z, h * 0.4, c[1], 0.12 * f);
    }

    private static void souls(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 6; i++) {
            double sp = 1.1 + i * 0.14;
            double a = t * sp + i * 1.047;
            double yy = h * (0.5 + 0.38 * Math.sin(t * 1.4 + i * 1.7));
            double rr = r * (0.95 + 0.12 * Math.sin(t * 0.9 + i));
            List<double[]> tail = new ArrayList<>();
            for (int k = 0; k < 12; k++) {
                double aa = a - k * 0.11;
                double y2 = h * (0.5 + 0.38 * Math.sin(t * 1.4 - k * 0.09 + i * 1.7));
                tail.add(p(x + Math.cos(aa) * rr, y + y2, z + Math.sin(aa) * rr));
            }
            double[] hd = tail.get(0);
            if (near(d, hd[0], hd[1], hd[2]) > 0.05) d.comet(tail, 0.15 * s, 0.75 * f * near(d, hd[0], hd[1], hd[2]), c[i % 2]);
            orb(d, hd[0], hd[1], hd[2], 0.17 * s, Draw.whiten(c[0], 0.6), f);
            // искорка отстаёт от души
            double[] sp2 = tail.get(7);
            dot(d, sp2[0], sp2[1] - 0.05, sp2[2], 0.05 * s, c[1], 0.7 * f);
        }
    }

    private static void brackets(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        double rot = t * 0.9;
        for (int i = 0; i < 4; i++) {
            double a = rot + Math.PI / 2 * i;
            double span = 0.55;
            for (int row = 0; row < 2; row++) {
                double yy = y + (row == 0 ? 0.08 : h - 0.08);
                double dir = row == 0 ? 1 : -1;
                List<double[]> arc = new ArrayList<>();
                for (int k = 0; k <= 8; k++) {
                    double aa = a - span / 2 + span * k / 8;
                    arc.add(p(x + Math.cos(aa) * r, yy, z + Math.sin(aa) * r));
                }
                line(d, arc, 0.075 * s, 0.95 * f, c[row], false);
                for (int e = 0; e < 2; e++) {
                    double aa = a + (e == 0 ? -span / 2 : span / 2);
                    List<double[]> v = new ArrayList<>();
                    v.add(p(x + Math.cos(aa) * r, yy, z + Math.sin(aa) * r));
                    v.add(p(x + Math.cos(aa) * r, yy + dir * h * 0.24, z + Math.sin(aa) * r));
                    line(d, v, 0.075 * s, 0.95 * f, c[row], false);
                    orb(d, v.get(0)[0], v.get(0)[1], v.get(0)[2], 0.09 * s, Draw.whiten(c[row], 0.5), 0.8 * f);
                }
            }
        }
    }

    private static void stars(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 12; i++) {
            double a = t * (0.6 + (i % 3) * 0.2) + i * 0.52;
            double yy = h * ((i * 0.37 + t * 0.12) % 1);
            double tw = 0.5 + 0.5 * Math.sin(t * 4 + i * 2);
            double rr = r * (0.85 + 0.25 * (i % 2));
            double px = x + Math.cos(a) * rr, pz = z + Math.sin(a) * rr, py = y + yy;
            double k = near(d, px, py, pz);
            if (k < 0.05) continue;
            int col = i % 2 == 0 ? c[0] : c[1];
            d.star(px, py, pz, (0.18 + 0.08 * (i % 3)) * s * (0.7 + 0.3 * tw), t * 1.6 + i, col, f * (0.45 + 0.55 * tw) * k);
            d.orb(px, py, pz, 0.09 * s, col, 0.4 * f * tw * k);
        }
    }

    /** Звено цепи: вытянутое кольцо вокруг точки, ориентированное осью u/v. */
    private static void link(Draw d, double[] c, double[] u, double[] v, double lu, double lv, double w, double a, int rgb) {
        List<double[]> ring = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            double an = Math.PI * 2 * i / 10;
            double cu = Math.cos(an) * lu, cv = Math.sin(an) * lv;
            ring.add(p(c[0] + u[0] * cu + v[0] * cv, c[1] + u[1] * cu + v[1] * cv, c[2] + u[2] * cu + v[2] * cv));
        }
        line(d, ring, w, a, rgb, true);
    }

    private static void chains(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int row = 0; row < 3; row++) {
            double yy = y + h * (0.18 + 0.32 * row);
            double dir = row % 2 == 0 ? 1 : -1;
            int links = 16;
            for (int k = 0; k < links; k++) {
                double a = t * 0.7 * dir + Math.PI * 2 * k / links;
                double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
                double[] tan = {-Math.sin(a) * dir, 0, Math.cos(a) * dir};
                double[] up = {0, 1, 0};
                double[] rad = {Math.cos(a), 0, Math.sin(a)};
                boolean even = k % 2 == 0;
                int col = Draw.mix(c[row % 2], Draw.whiten(c[row % 2], 0.5), even ? 0.2 : 0.6);
                link(d, p(px, yy, pz), tan, even ? up : rad, 0.2 * s, 0.07 * s, 0.035 * s, 0.9 * f, col);
            }
        }
    }

    private static void swifts(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 7; i++) {
            double sp = 2.0 + i * 0.22;
            double a = t * sp + i * 0.9;
            double ph = i * 2.3;
            List<double[]> tail = new ArrayList<>();
            for (int k = 0; k < 14; k++) {
                double aa = a - k * 0.1;
                double y2 = h * (0.5 + 0.45 * Math.sin(t * 1.1 - k * 0.045 + ph));
                double rr = r * 1.05 * (1 + 0.1 * Math.sin(aa * 2 + ph));
                tail.add(p(x + Math.cos(aa) * rr, y + y2, z + Math.sin(aa) * rr));
            }
            double[] hd = tail.get(0);
            double k = near(d, hd[0], hd[1], hd[2]);
            if (k > 0.05) d.comet(tail, 0.17 * s, 0.9 * f * k, c[i % 2]);
            orb(d, hd[0], hd[1], hd[2], 0.1 * s, Draw.whiten(c[i % 2], 0.6), f);
        }
    }

    private static void dust(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 40; i++) {
            double base = rnd(i * 13L);
            double k = (t * (0.1 + base * 0.14) + rnd(i * 5L)) % 1;
            double a = rnd(i * 7L + 3) * Math.PI * 2 + t * (0.3 + base * 0.5) + k * 3;
            double rr = r * (0.55 + 0.65 * rnd(i * 11L)) * (1 - 0.25 * k);
            int col = i % 4 == 0 ? c[1] : Draw.mix(c[0], 0x9AA0A8, 0.55);
            dot(d, x + Math.cos(a) * rr, y + k * h * 1.05, z + Math.sin(a) * rr, (0.04 + 0.04 * base) * s, col, f * Math.sin(k * Math.PI) * 0.9);
        }
    }

    private static void swarm(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 18; i++) {
            double sp = 0.8 + rnd(i * 3L) * 1.6;
            double ph = rnd(i * 5L) * 6.28;
            double rr = r * (0.7 + 0.5 * rnd(i * 17L));
            double fr = 0.8 + rnd(i * 9L);
            List<double[]> tail = new ArrayList<>();
            for (int k = 0; k < 6; k++) {
                double a = t * sp + ph - k * 0.12;
                double yy = h * (0.5 + 0.5 * Math.sin(t * fr - k * 0.08 + i));
                tail.add(p(x + Math.cos(a) * rr, y + yy, z + Math.sin(a) * rr));
            }
            double[] hd = tail.get(0);
            double k = near(d, hd[0], hd[1], hd[2]);
            if (k > 0.05) d.comet(tail, 0.07 * s, 0.6 * f * k, c[i % 2]);
            orb(d, hd[0], hd[1], hd[2], 0.075 * s, c[i % 2], 0.95 * f);
        }
    }

    /** Расходящиеся по земле кольца, как волна от прыжка. */
    private static void ripple(Draw d, double x, double y, double z, double r, double t, double f, int[] c) {
        for (int i = 0; i < 3; i++) {
            double k = (t * 0.55 + i / 3.0) % 1;
            double rr = r * (0.4 + 1.7 * k);
            double a = Math.sin(Math.min(1, k * 1.2) * Math.PI * 0.5) * (1 - k) * f;
            d.ground(1, x, y + 0.02, z, rr, 0, 0.04 + 0.03 * (1 - k), c[i % 2], a, 0.14 * a);
        }
        d.ground(1, x, y + 0.02, z, r * 0.5, t * 0.5, 0.03, c[0], 0.6 * f, 0.15 * f);
    }

    /** Трещины-молнии от центра по земле и внешнее кольцо. */
    private static void cracks(Draw d, double x, double y, double z, double r, double t, double f, int[] c) {
        long slot = (long) (t * 5);
        double flick = 0.6 + 0.4 * Math.sin(t * 20);
        for (int b = 0; b < 9; b++) {
            double a = Math.PI * 2 * b / 9 + rnd(slot * 7 + b) * 0.4;
            List<double[]> pts = new ArrayList<>();
            double px = x, pz = z;
            for (int i = 0; i <= 7; i++) {
                pts.add(p(px, y + 0.03, pz));
                double aa = a + (rnd(slot * 31 + b * 11 + i) - 0.5) * 1.0;
                px += Math.cos(aa) * r * 0.2;
                pz += Math.sin(aa) * r * 0.2;
            }
            line(d, pts, 0.09, 0.4 * f * flick, c[1], false);
            line(d, pts, 0.03, 0.95 * f * flick, Draw.whiten(c[0], 0.8), false);
        }
        orb(d, x, y + 0.12, z, 0.35, c[0], 0.6 * f * flick);
        d.ground(1, x, y + 0.02, z, r * 1.35, 0, 0.05, c[0], 0.8 * f, 0.1 * f);
    }

    /** Лепестки, кружащие вокруг цели и медленно падающие. */
    private static void petals(Draw d, double x, double y, double z, double r, double h, double s, double t, double f, int[] c) {
        for (int i = 0; i < 24; i++) {
            double base = rnd(i * 19L);
            double k = (t * (0.13 + base * 0.1) + rnd(i * 3L)) % 1;
            double a = rnd(i * 7L + 1) * Math.PI * 2 + t * (0.5 + base * 0.6) + Math.sin(k * 8 + i) * 0.4;
            double rr = r * (0.7 + 0.7 * rnd(i * 13L));
            dot(d, x + Math.cos(a) * rr, y + h * 1.1 * (1 - k), z + Math.sin(a) * rr, (0.07 + 0.05 * base) * s,
                    Draw.mix(c[i % 2], 0xFFB6D2, 0.5), f * Math.sin(k * Math.PI));
        }
    }
}
