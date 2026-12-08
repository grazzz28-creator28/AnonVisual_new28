package dev.anonvisual;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Живые плавные эффекты. Движение считается по времени, поэтому на каждом кадре
 * картинка новая, а не только 20 раз в секунду. Не зависит от Minecraft.
 */
public final class Scene {
    /** Виды искр: огонёк, звезда, сердце, черта по полёту, осколок, бабочка, кубик. */
    public static final int ORB = 0, STAR = 1, HEART = 2, STREAK = 3, SHARD = 4, FLUTTER = 5, CUBE = 6;
    /** Виды отпечатков. */
    public static final int OVAL = 0, PAW = 1, STAR_PRINT = 2, HEART_PRINT = 3, RING_PRINT = 4;

    private static final int MAX_SPARKS = 700;
    private static final int MAX_OTHER = 80;

    private record Spark(int kind, double x, double y, double z, double vx, double vy, double vz,
                         double drag, double gravity, double size, int rgb, long born, long life, double spin) {}

    /** Расходящаяся фигура. flat: лежит на земле, иначе повёрнута к камере. */
    private record Wave(boolean flat, int shape, double x, double y, double z, double yaw,
                        double from, double to, int rgb, long born, long life) {}

    private record Print(int kind, double x, double y, double z, double dx, double dz, double size, int rgb,
                         long born, long life) {}

    private record Bolt(double[] from, double[] to, double jitter, double width, int seed, int rgb,
                        long born, long life) {}

    /** Витки света, поднимающиеся вокруг тела. */
    private record Swirl(double x, double y, double z, double radius, double height, int strands,
                         int rgb, long born, long life) {}

    private record Beam(double x, double y, double z, double height, double width, int rgb,
                        long born, long life) {}

    private final Deque<Spark> sparks = new ArrayDeque<>();
    private final List<Wave> waves = new ArrayList<>();
    private final Deque<Print> prints = new ArrayDeque<>();
    private final List<Swirl> swirls = new ArrayList<>();
    private final List<Beam> beams = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();

    public void clear() {
        sparks.clear();
        waves.clear();
        prints.clear();
        swirls.clear();
        beams.clear();
        bolts.clear();
    }

    public int size() {
        return sparks.size() + waves.size() + prints.size() + swirls.size() + beams.size() + bolts.size();
    }

    public void spark(int kind, double x, double y, double z, double vx, double vy, double vz,
                      double drag, double gravity, double size, int rgb, long born, long life) {
        sparks.addLast(new Spark(kind, x, y, z, vx, vy, vz, drag, gravity, size, rgb, born,
                Math.max(1, life), (x * 31 + vz * 17 + born % 1000) % 6.28));
        while (sparks.size() > MAX_SPARKS) sparks.removeFirst();
    }

    /** Разлёт искр из точки во все стороны. speed задана в блоках в секунду. */
    public void burst(Random random, int kind, int count, double x, double y, double z, double speed,
                      double gravity, double size, int rgb, long now, long life) {
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double up = random.nextDouble() * 2 - 0.7;
            double flat = Math.sqrt(Math.max(0, 1 - Math.min(1, up * up)));
            double v = speed * (0.45 + 0.55 * random.nextDouble());
            spark(kind, x, y, z, Math.cos(a) * flat * v, up * v * 0.8, Math.sin(a) * flat * v,
                    3.2, gravity, size * (0.7 + 0.6 * random.nextDouble()), rgb, now,
                    (long) (life * (0.7 + 0.5 * random.nextDouble())));
        }
    }

    public void wave(boolean flat, int shape, double x, double y, double z, double yaw,
                     double from, double to, int rgb, long born, long life) {
        waves.add(new Wave(flat, shape, x, y, z, yaw, from, to, rgb, born, Math.max(1, life)));
        while (waves.size() > MAX_OTHER) waves.remove(0);
    }

    public void print(int kind, double x, double y, double z, double dx, double dz, double size, int rgb,
                      long born, long life) {
        prints.addLast(new Print(kind, x, y, z, dx, dz, size, rgb, born, Math.max(1, life)));
        while (prints.size() > MAX_OTHER) prints.removeFirst();
    }

    public void swirl(double x, double y, double z, double radius, double height, int strands, int rgb,
                      long born, long life) {
        swirls.add(new Swirl(x, y, z, radius, height, strands, rgb, born, Math.max(1, life)));
        while (swirls.size() > MAX_OTHER) swirls.remove(0);
    }

    public void beam(double x, double y, double z, double height, double width, int rgb, long born, long life) {
        beams.add(new Beam(x, y, z, height, width, rgb, born, Math.max(1, life)));
        while (beams.size() > MAX_OTHER) beams.remove(0);
    }

    public void bolt(double[] from, double[] to, double jitter, double width, int seed, int rgb,
                     long born, long life) {
        bolts.add(new Bolt(from, to, jitter, width, seed, rgb, born, Math.max(1, life)));
        while (bolts.size() > MAX_OTHER) bolts.remove(0);
    }

    /** Положение искры через t секунд: сопротивление воздуха гасит скорость, тяжесть тянет вниз. */
    public static double travel(double velocity, double drag, double t) {
        return drag <= 0 ? velocity * t : velocity * (1 - Math.exp(-drag * t)) / drag;
    }

    /** Быстрое начало и мягкое замедление. */
    public static double easeOut(double k) {
        double r = 1 - Math.max(0, Math.min(1, k));
        return 1 - r * r * r;
    }

    private static double progress(long born, long life, long now) {
        return (now - born) / (double) life;
    }

    public void draw(Draw d, long now) {
        for (Iterator<Print> it = prints.iterator(); it.hasNext(); ) {
            Print p = it.next();
            double k = progress(p.born, p.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue;
            double alpha = Math.min(1, k * 12) * (1 - k) * 0.85;
            if (p.kind == PAW) {
                Models.paw(d, p.x, p.y, p.z, p.dx, p.dz, p.size, p.rgb, alpha);
            } else if (p.kind == OVAL) {
                d.oval(p.x, p.y, p.z, p.dx, p.dz, p.size * 0.42, p.size * 0.24, p.rgb, alpha);
            } else {
                int shape = p.kind == STAR_PRINT ? 2 : p.kind == HEART_PRINT ? 3 : 0;
                // «верх» фигуры смотрит по направлению шага
                double yaw = Math.toDegrees(Math.atan2(-p.dx, p.dz));
                double radius = p.size * (p.kind == RING_PRINT ? 0.14 + 0.2 * easeOut(k * 2.5) : 0.2);
                d.ground(shape, p.x, p.y, p.z, radius, yaw, 0.045, p.rgb, alpha, alpha * 0.4);
            }
        }
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            Wave w = it.next();
            double k = progress(w.born, w.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue; // эхо волны появляется чуть позже
            double radius = w.from + (w.to - w.from) * easeOut(k);
            double alpha = Math.min(1, k * 10) * Math.pow(1 - k, 1.4);
            double width = 0.06 + 0.12 * (1 - k);
            if (w.flat) {
                d.ground(w.shape, w.x, w.y, w.z, radius, w.yaw, width, w.rgb, alpha, alpha * 0.22);
            } else {
                double[] at = d.toward(w.x, w.y, w.z, 0.55);
                d.facing(at[0], at[1], at[2], w.shape, radius, width * 0.8, w.rgb, alpha);
            }
        }
        for (Iterator<Beam> it = beams.iterator(); it.hasNext(); ) {
            Beam b = it.next();
            double k = progress(b.born, b.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue;
            double height = b.height * easeOut(k * 3);
            double alpha = Math.pow(1 - k, 1.2);
            List<double[]> points = new ArrayList<>();
            double[] widths = new double[9];
            double[] alphas = new double[9];
            for (int i = 0; i < 9; i++) {
                double part = i / 8.0;
                points.add(new double[]{b.x, b.y + height * part, b.z});
                widths[i] = b.width * (1 - 0.5 * k) * (1 - 0.6 * part);
                alphas[i] = alpha * (1 - part);
            }
            d.ribbon(points, widths, alphas, b.rgb, false);
        }
        for (Iterator<Bolt> it = bolts.iterator(); it.hasNext(); ) {
            Bolt b = it.next();
            double k = progress(b.born, b.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue;
            // изломы меняются 25 раз в секунду, поэтому молния «дрожит»
            int seed = b.seed + (int) ((now - b.born) / 40);
            double alpha = 1 - k * k;
            List<double[]> main = Models.boltPoints(b.from, b.to, b.jitter, seed, 10);
            d.line(main, b.width, alpha, b.rgb, false);
            double[] fork = main.get(4);
            double[] end = {fork[0] + Models.noise(seed, 3, 4) * b.jitter * 4,
                    fork[1] - b.jitter * 2, fork[2] + Models.noise(seed, 5, 6) * b.jitter * 4};
            d.line(Models.boltPoints(fork, end, b.jitter * 0.6, seed + 7, 5), b.width * 0.5,
                    alpha * 0.7, b.rgb, false);
        }
        for (Iterator<Swirl> it = swirls.iterator(); it.hasNext(); ) {
            Swirl s = it.next();
            double k = progress(s.born, s.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue;
            double alpha = Math.min(1, k * 8) * Math.min(1, (1 - k) * 3);
            for (int strand = 0; strand < s.strands; strand++) {
                List<double[]> tail = new ArrayList<>();
                for (int i = 0; i < 18; i++) {
                    double at = Math.max(0, easeOut(k) - i * 0.022);
                    double a = at * Math.PI * 3.2 + Math.PI * 2 * strand / s.strands;
                    tail.add(new double[]{s.x + Math.cos(a) * s.radius, s.y + s.height * at,
                            s.z + Math.sin(a) * s.radius});
                }
                d.comet(tail, 0.13, alpha, s.rgb);
                double[] head = tail.get(0);
                d.orb(head[0], head[1], head[2], 0.14, s.rgb, alpha);
            }
        }
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            double k = progress(s.born, s.life, now);
            if (k >= 1) {
                it.remove();
                continue;
            }
            if (k < 0) continue;
            double[] p = position(s, (now - s.born) / 1000.0);
            // у самой камеры искра закрыла бы весь экран
            if (d.distance(p[0], p[1], p[2]) < 0.35) continue;
            double alpha = Math.min(1, k * 14) * (1 - k * k);
            double size = s.size * (1 - 0.5 * k);
            if (s.kind == STAR) {
                d.star(p[0], p[1], p[2], size * 1.6, s.spin + k * 3, s.rgb, alpha);
                d.orb(p[0], p[1], p[2], size * 0.7, s.rgb, alpha * 0.7);
            } else if (s.kind == HEART) {
                d.facing(p[0], p[1], p[2], 3, size, size * 0.4, s.rgb, alpha);
            } else if (s.kind == STREAK) {
                double t = (now - s.born) / 1000.0;
                List<double[]> tail = new ArrayList<>();
                for (int i = 0; i < 4; i++) tail.add(position(s, Math.max(0, t - i * 0.025)));
                d.comet(tail, size * 0.75, alpha, s.rgb);
            } else if (s.kind == SHARD) {
                double a = s.spin + k * 9;
                double dx = Math.cos(a) * size, dy = Math.sin(a * 1.3) * size, dz = Math.sin(a) * size;
                Models.spike(d, new double[]{p[0] - dx, p[1] - dy, p[2] - dz},
                        new double[]{p[0] + dx, p[1] + dy, p[2] + dz}, size * 0.4, 0.4, a, s.rgb, alpha);
            } else if (s.kind == FLUTTER) {
                double heading = Math.atan2(s.vz, s.vx) + Math.sin(k * 5 + s.spin) * 0.7;
                Models.butterfly(d, p[0], p[1], p[2], Math.cos(heading), Math.sin(heading), size * 1.5,
                        0.2 + 0.75 * Math.sin(now / 70.0 + s.spin * 3), s.rgb, alpha);
            } else if (s.kind == CUBE) {
                Models.cube(d, p[0], p[1], p[2], size * 1.2, s.spin + k * 6, k * 5, s.rgb, alpha);
            } else {
                d.orb(p[0], p[1], p[2], size, s.rgb, alpha);
            }
        }
    }

    private static double[] position(Spark s, double t) {
        return new double[]{
                s.x + travel(s.vx, s.drag, t),
                s.y + travel(s.vy, s.drag, t) - s.gravity * t * t / 2,
                s.z + travel(s.vz, s.drag, t)};
    }
}
