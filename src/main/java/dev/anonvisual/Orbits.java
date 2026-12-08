package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/** Аура вокруг игрока и кольцо вокруг цели. Не зависит от Minecraft. */
public final class Orbits {
    private static final int TAIL = 14;
    private static final double TAIL_STEP = 0.13;

    private Orbits() {}

    private interface Motion {
        List<double[]> at(double angle);
    }

    /**
     * Аура. view: 0 орбита, 1 два кольца, 2 спираль, 3 нимб, 4 атом, 5 кристаллы, 6 бабочки.
     * speed это поворот за 1/20 секунды.
     */
    public static void aura(Draw d, int view, double x, double y, double z, int count, double radius,
                            double height, double size, double speed, int rgb, long now) {
        double angle = now / 50.0 * speed;
        if (view == 5 || view == 6) {
            // модельки летают медленнее огней, иначе их не рассмотреть
            double slow = angle * 0.3;
            List<double[]> spots = Shapes.aura(view, slow, count + 2, radius, height);
            for (int i = 0; i < spots.size(); i++) {
                double[] p = spots.get(i);
                double px = x + p[0], py = y + p[1], pz = z + p[2];
                if (d.distance(px, py, pz) < 0.6) continue;
                if (view == 5) {
                    Models.crystal(d, px, py, pz, 0.085 * size, 0.32 * size, slow * 2 + i, rgb, 1);
                } else {
                    // голова бабочки смотрит вдоль орбиты
                    double a = Math.atan2(p[2], p[0]);
                    Models.butterfly(d, px, py, pz, -Math.sin(a), Math.cos(a), 0.22 * size,
                            0.2 + 0.75 * Math.sin(now / 90.0 + i * 2), rgb, 1);
                }
            }
            return;
        }
        if (view == 3) d.line(Draw.outline(0, x, y + 2.15, z, radius * 0.55, 0), 0.09, 0.75, rgb, true);
        if (view == 4) {
            for (int orbit = 0; orbit < 3; orbit++) {
                List<double[]> ring = new ArrayList<>();
                for (int i = 0; i < 48; i++) {
                    double[] p = Shapes.atom(Math.PI * 2 * i / 48, orbit, radius, height);
                    ring.add(new double[]{x + p[0], y + p[1], z + p[2]});
                }
                d.line(ring, 0.025, 0.4, rgb, true);
            }
        }
        comets(d, x, y, z, angle, a -> Shapes.aura(view, a, count, radius, height),
                0.15 * size, 1, 1, rgb, 0.5);
    }

    /**
     * Кольцо цели. view: 0 орбита, 1 две спирали, 2 корона, 3 сфера, 4 кристаллы, 5 ромб, 6 захват.
     * fade от 0 до 1 плавно показывает и прячет эффект.
     */
    public static void target(Draw d, int view, double x, double y, double z, double width, double height,
                              double speed, double fade, int rgb, long now) {
        double angle = now / 50.0 * speed;
        // при появлении эффект плавно сжимается к цели
        double spread = 1 + 0.5 * (1 - Scene.easeOut(fade));
        if (view == 6) {
            double[] at = d.toward(x, y + height * 0.55, z, width * 0.7 + 0.15);
            double half = Math.max(width, height * 0.5) * 0.55 * spread * (1 + 0.04 * Math.sin(angle * 0.5));
            Models.brackets(d, at[0], at[1], at[2], half, angle * 0.12, rgb, fade);
            d.orb(at[0], at[1], at[2], 0.07, rgb, fade);
            return;
        }
        List<double[]> points = Shapes.target(view, angle, width, height);
        List<double[]> world = new ArrayList<>();
        for (double[] p : points) world.add(new double[]{x + p[0] * spread, y + p[1], z + p[2] * spread});
        if (view == 2) {
            // корона: все зубцы соединены одной линией
            d.line(world, 0.08, 0.9 * fade, rgb, true);
            for (double[] p : world) d.orb(p[0], p[1], p[2], 0.09, rgb, fade);
        } else if (view == 4) {
            for (int i = 0; i < world.size(); i++) {
                double[] p = world.get(i);
                // шипы смотрят остриём на цель
                Models.spike(d, p, new double[]{x + (p[0] - x) * 0.5, p[1], z + (p[2] - z) * 0.5},
                        0.075, 0.35, angle * 0.4 + i, rgb, fade);
                d.orb(p[0], p[1], p[2], 0.1, rgb, 0.5 * fade);
            }
        } else if (view == 5) {
            double[] p = world.get(0);
            Models.crystal(d, p[0], p[1], p[2], 0.14, 0.46, angle * 0.35, rgb, fade);
            d.ground(0, x, y + 0.05, z, (width * 0.8 + 0.2) * spread, 0, 0.06, rgb, 0.8 * fade, 0.15 * fade);
        } else {
            if (view == 0) {
                d.ground(0, x, y + points.get(0)[1], z, width * 0.8 + 0.2, 0, 0.05, rgb, 0.45 * fade, 0);
            }
            comets(d, x, y, z, angle, a -> Shapes.target(view, a, width, height),
                    0.1, spread, fade, rgb, height * 0.5);
        }
    }

    /** Огоньки с хвостами: хвост показывает, где огонёк был чуть раньше. */
    private static void comets(Draw d, double x, double y, double z, double angle, Motion motion,
                               double size, double spread, double alpha, int rgb, double maxJump) {
        List<List<double[]>> history = new ArrayList<>();
        for (int j = 0; j < TAIL; j++) history.add(motion.at(angle - j * TAIL_STEP));
        for (int i = 0; i < history.get(0).size(); i++) {
            List<double[]> tail = new ArrayList<>();
            double[] previous = null;
            for (List<double[]> moment : history) {
                double[] p = moment.get(i);
                // спираль прыгает с верха вниз: на прыжке хвост обрывается
                if (previous != null && Math.abs(p[1] - previous[1]) > maxJump) break;
                tail.add(new double[]{x + p[0] * spread, y + p[1], z + p[2] * spread});
                previous = p;
            }
            double[] head = tail.get(0);
            if (d.distance(head[0], head[1], head[2]) < 0.5) continue;
            d.comet(tail, size, 0.95 * alpha, rgb);
            d.orb(head[0], head[1], head[2], size, rgb, alpha);
        }
    }
}
