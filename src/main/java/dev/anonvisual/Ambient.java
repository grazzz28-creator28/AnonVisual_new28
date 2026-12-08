package dev.anonvisual;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Плавная атмосфера вокруг игрока. Не зависит от Minecraft. */
public final class Ambient {
    private static final int MAX = 360;
    private static final long LIFE = 5000;

    private record Mote(double x, double y, double z, double phase, double speed, long born) {}

    private final List<Mote> motes = new ArrayList<>();
    private double pending; // дробный остаток ещё не созданных точек

    public void clear() {
        motes.clear();
        pending = 0;
    }

    public int size() {
        return motes.size();
    }

    public void update(Random random, double dt, int density, double radius,
                       double x, double y, double z, long now) {
        motes.removeIf(m -> now - m.born >= LIFE);
        pending += dt * density * 14;
        while (pending >= 1) {
            pending -= 1;
            if (motes.size() >= MAX) continue;
            motes.add(new Mote(x + (random.nextDouble() - 0.5) * radius * 2,
                    y + random.nextDouble() * 5,
                    z + (random.nextDouble() - 0.5) * radius * 2,
                    random.nextDouble() * Math.PI * 2, 0.6 + random.nextDouble() * 0.8, now));
        }
    }

    /** type: 0 снег, 1 лепестки, 2 светлячки, 3 листья, 4 бабочки, 5 звездопад, 6 пузыри. */
    public void draw(Draw d, long now, int type) {
        int index = 0;
        for (Iterator<Mote> it = motes.iterator(); it.hasNext(); ) {
            Mote m = it.next();
            index++;
            // крупные модельки показываются реже мелких, чтобы не загораживать обзор
            int every = type == 4 ? 7 : type == 5 || type == 6 ? 3 : 1;
            if (index % every != 0) continue;
            double t = (now - m.born) / 1000.0;
            double k = t * 1000 / LIFE;
            if (k >= 1) continue;
            double alpha = Math.min(1, Math.min(k * 5, (1 - k) * 3));
            double sway = Math.sin(t * 1.7 * m.speed + m.phase);
            double drift = Math.cos(t * 1.3 * m.speed + m.phase);
            double fall = type == 0 ? -0.55 : type == 1 || type == 3 ? -0.4 : type == 5 ? -2.2
                    : type == 6 ? 0.35 : 0.12;
            double reach = type == 2 ? 0.55 : type == 4 ? 0.9 : type == 5 ? 0 : 0.25;
            double slide = type == 5 ? 1.1 * m.speed * t : 0;
            double x = m.x + sway * reach + slide;
            double y = m.y + fall * m.speed * t + (type == 2 || type == 4 ? drift * 0.2 : 0)
                    + (type == 5 ? 3 : 0);
            double z = m.z + drift * reach;
            if (d.distance(x, y, z) < 0.7) continue;
            if (type == 1) {
                petal(d, x, y, z, t * 2.2 * m.speed + m.phase, alpha, 1, 0xFFD3E4, 0xFF9EC4, 0xF27BAA);
            } else if (type == 3) {
                int warm = (index & 1) == 0 ? 0xE8862E : 0xD9B23A;
                petal(d, x, y, z, t * 2 * m.speed + m.phase, alpha, 1.35, 0xF6D36A, warm, 0xB5521F);
            } else if (type == 2) {
                double pulse = 0.55 + 0.45 * Math.sin(t * 4 * m.speed + m.phase);
                d.orb(x, y, z, 0.09, 0xD8FF7A, alpha * pulse);
            } else if (type == 4) {
                // производная от смещения: бабочка смотрит туда, куда летит
                double vx = drift, vz = -sway;
                int[] colors = {0x8FD0FF, 0xFFB35C, 0xD79BFF};
                Models.butterfly(d, x, y, z, vx, vz, 0.13, 0.2 + 0.75 * Math.sin(t * 13 + m.phase),
                        colors[index / 7 % 3], alpha);
            } else if (type == 5) {
                List<double[]> tail = List.of(new double[]{x, y, z},
                        new double[]{x - 0.28 * m.speed, y + 0.56 * m.speed, z},
                        new double[]{x - 0.55 * m.speed, y + 1.1 * m.speed, z});
                d.comet(tail, 0.07, alpha, 0xBFD8FF);
                d.star(x, y, z, 0.09, t * 3, 0xFFF1C2, alpha);
            } else if (type == 6) {
                double radius = 0.05 + 0.05 * m.speed;
                d.facing(x, y, z, 0, radius, 0.018, 0xA8E4FF, alpha * 0.8);
                double[][] b = d.basis(x, y, z);
                d.orb(x - b[0][0] * radius * 0.4 + b[1][0] * radius * 0.4, y + b[1][1] * radius * 0.4,
                        z - b[0][2] * radius * 0.4 + b[1][2] * radius * 0.4, radius * 0.35, 0xFFFFFF, alpha);
            } else {
                d.orb(x, y, z, 0.05, 0xEAF4FF, alpha * 0.9);
            }
        }
    }

    /** Лепесток или лист кувыркается: поворачивается и то сужается, то раскрывается. */
    private static void petal(Draw d, double x, double y, double z, double spin, double alpha, double scale,
                              int light, int middle, int dark) {
        double[][] b = d.basis(x, y, z);
        double cos = Math.cos(spin * 0.6), sin = Math.sin(spin * 0.6);
        double open = 0.35 + 0.65 * Math.abs(Math.sin(spin));
        double[][] corners = {{0.1, 0}, {0, 0.05 * open}, {-0.07, 0}, {0, -0.05 * open}};
        double[][] points = new double[4][];
        for (int i = 0; i < 4; i++) {
            double u = (corners[i][0] * cos - corners[i][1] * sin) * scale;
            double v = (corners[i][0] * sin + corners[i][1] * cos) * scale;
            points[i] = new double[]{
                    x + b[0][0] * u + b[1][0] * v,
                    y + b[0][1] * u + b[1][1] * v,
                    z + b[0][2] * u + b[1][2] * v};
        }
        d.quad(points[0], Draw.argb(light, alpha), points[1], Draw.argb(middle, alpha * 0.85),
                points[2], Draw.argb(dark, alpha), points[3], Draw.argb(middle, alpha * 0.85));
    }
}
