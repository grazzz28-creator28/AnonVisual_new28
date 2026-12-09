package dev.anonvisual;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Плавная атмосфера вокруг игрока. Не зависит от Minecraft. */
public final class Ambient {
    private static final int MAX = 360;
    private static final int MAX_DENSE = 1800;
    private static final long LIFE = 5000;
    /** Ветер для плотных видов: направление по осям X и Z. */
    private static final double WX = 0.8;
    private static final double WZ = 0.35;

    private record Mote(double x, double y, double z, double phase, double speed, long born) {}

    private final List<Mote> motes = new ArrayList<>();
    private double pending; // дробный остаток ещё не созданных точек
    private int lastType = -1;
    /** Для вайба «Зима»: добавлять ли среди снега разноцветные огни гирлянд. */
    public boolean festive = true;

    public void clear() {
        motes.clear();
        pending = 0;
    }

    public int size() {
        return motes.size();
    }

    public void update(Random random, double dt, int density, double radius,
                       double x, double y, double z, long now) {
        update(random, dt, density, radius, x, y, z, now, 0, true);
    }

    /** Время жизни точки в миллисекундах: дождь живёт недолго, туман и пепел долго. */
    static long life(int type) {
        return switch (type) {
            case 7 -> 6000;
            case 8 -> 3200;
            case 9 -> 1400;
            case 10 -> 7000;
            case 11 -> 9000;
            case 12 -> 2500;
            case 13 -> 8000;
            case 14 -> 7000;
            default -> LIFE;
        };
    }

    /** Во сколько раз чаще появляются точки: плотные виды требуют сотен частиц. */
    private static double rate(int type) {
        return switch (type) {
            case 7 -> 3;
            case 8 -> 4;
            case 9 -> 5;
            case 10 -> 2;
            case 11 -> 0.25;
            case 12 -> 5;
            case 13 -> 3;
            case 14 -> 4;
            default -> 1;
        };
    }

    /** spawn = false: новые точки не создаются (например, под крышей), старые доживают. */
    public void update(Random random, double dt, int density, double radius,
                       double x, double y, double z, long now, int type, boolean spawn) {
        if (type != lastType) {
            lastType = type;
            clear();
        }
        long life = life(type);
        motes.removeIf(m -> now - m.born >= life);
        if (!spawn) return;
        int max = type >= 7 ? MAX_DENSE : MAX;
        double height = type == 9 ? 10 : type == 11 ? 2.5 : 5;
        double lift = type == 9 ? 3 : 0;
        pending += dt * density * 14 * rate(type);
        while (pending >= 1) {
            pending -= 1;
            if (motes.size() >= max) continue;
            motes.add(new Mote(x + (random.nextDouble() - 0.5) * radius * 2,
                    y + lift + random.nextDouble() * height,
                    z + (random.nextDouble() - 0.5) * radius * 2,
                    random.nextDouble() * Math.PI * 2, 0.6 + random.nextDouble() * 0.8, now));
        }
    }

    /** type: 0 снег, 1 лепестки, 2 светлячки, 3 листья, 4 бабочки, 5 звездопад, 6 пузыри. */
    public void draw(Draw d, long now, int type) {
        if (type >= 7) {
            weather(d, now, type);
            return;
        }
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

    /**
     * Плотные и реалистичные виды: 7 густой снег, 8 метель, 9 дождь, 10 пепел и угли, 11 туман, 12 пыльная буря, 13 золотые искры.
     * Всё движется по общему ветру, поэтому частицы летят согласованно, а не каждая сама по себе.
     */
    private void weather(Draw d, long now, int type) {
        double life = life(type) / 1000.0;
        int index = 0;
        for (Mote m : motes) {
            index++;
            double t = (now - m.born) / 1000.0;
            double k = t / life;
            if (k >= 1 || k < 0) continue;
            double alpha = Math.min(1, Math.min(k * 6, (1 - k) * 4));
            double sway = Math.sin(t * 1.4 * m.speed + m.phase);
            double drift = Math.cos(t * 1.1 * m.speed + m.phase);
            double size = m.speed - 0.6; // от 0 до 0.8
            double x, y, z;
            switch (type) {
                case 7 -> {
                    x = m.x + WX * 0.45 * t + sway * 0.35;
                    y = m.y - 1.1 * m.speed * t;
                    z = m.z + WZ * 0.45 * t + drift * 0.3;
                    if (d.distance(x, y, z) < 0.6) continue;
                    d.dot(x, y, z, 0.03 + 0.035 * size, 0xFFFFFF, alpha * 0.9);
                }
                case 8 -> {
                    double gust = 0.6 + 0.4 * Math.sin(now / 1100.0 + m.phase * 0.3);
                    x = m.x + WX * 5.5 * m.speed * gust * t + sway * 0.3;
                    y = m.y - 1.5 * m.speed * t + drift * 0.25;
                    z = m.z + WZ * 5.5 * m.speed * gust * t + drift * 0.3;
                    if (d.distance(x, y, z) < 0.7) continue;
                    d.dot(x, y, z, 0.035 + 0.03 * size, 0xFFFFFF, alpha * 0.9);
                    if (index % 3 == 0) {
                        // короткий след по ветру: снег несётся, а не висит
                        d.comet(List.of(new double[]{x, y, z},
                                new double[]{x - WX * 0.55, y + 0.12, z - WZ * 0.55}), 0.03, alpha * 0.55, 0xEEF6FF);
                    }
                }
                case 9 -> {
                    double fall = 16 * m.speed;
                    x = m.x + WX * 1.6 * t;
                    y = m.y - fall * t;
                    z = m.z + WZ * 1.6 * t;
                    if (d.distance(x, y, z) < 0.8) continue;
                    // капля вытянута вдоль своего движения: хвост уходит вверх и против ветра
                    d.comet(List.of(new double[]{x, y, z},
                            new double[]{x - WX * 1.6 * 0.04, y + fall * 0.04, z - WZ * 1.6 * 0.04}),
                            0.011, alpha * 0.6, 0xB9D3EE);
                }
                case 10 -> {
                    boolean ember = index % 5 == 0;
                    x = m.x + sway * 0.55 + WX * 0.3 * t;
                    y = m.y + (ember ? 0.7 : -0.45) * m.speed * t;
                    z = m.z + drift * 0.55 + WZ * 0.3 * t;
                    if (d.distance(x, y, z) < 0.6) continue;
                    if (ember) {
                        double pulse = 0.6 + 0.4 * Math.sin(t * 9 * m.speed + m.phase);
                        d.dot(x, y, z, 0.045, 0xFF7A2A, alpha * pulse);
                    } else {
                        d.dot(x, y, z, 0.03 + 0.03 * size, (index & 1) == 0 ? 0x8A8A8E : 0xB8B0A8, alpha * 0.85);
                    }
                }
                case 11 -> {
                    x = m.x + WX * 0.3 * t + sway * 0.9;
                    y = m.y + drift * 0.15;
                    z = m.z + WZ * 0.3 * t + drift * 0.9;
                    if (d.distance(x, y, z) < 1.8) continue;
                    d.dot(x, y, z, 1.0 + 1.1 * size, 0xDDE6EE, alpha * 0.11);
                }
                case 14 -> {
                    // зимний снегопад: мягкие хлопья, ледяные снежинки-звёздочки и огни гирлянд
                    x = m.x + WX * 0.3 * t + sway * 0.45;
                    y = m.y - (index % 9 == 0 ? 0.18 : 1.0) * m.speed * t;
                    z = m.z + WZ * 0.3 * t + drift * 0.4;
                    if (d.distance(x, y, z) < 0.6) continue;
                    if (festive && index % 9 == 0) {
                        int[] colors = {0xFF4D5A, 0x4DFF8C, 0xFFD24D, 0x4DB8FF};
                        int color = colors[(index / 9) % 4];
                        double twinkle = 0.55 + 0.45 * Math.sin(t * 4 * m.speed + m.phase);
                        d.dot(x, y, z, 0.1, color, alpha * twinkle * 0.7);
                        d.dot(x, y, z, 0.04, 0xFFFFFF, alpha * twinkle);
                    } else if (index % 7 == 0) {
                        d.dot(x, y, z, 0.05, 0xDDEEFF, alpha * 0.35);
                        d.star(x, y, z, 0.04 + 0.035 * size, t * 1.2 * m.speed + m.phase, 0xFFFFFF, alpha * 0.95);
                    } else {
                        d.dot(x, y, z, 0.03 + 0.035 * size, 0xFFFFFF, alpha * 0.9);
                    }
                }
                case 13 -> {
                    // золотые искры: тёплые светящиеся точки медленно плывут и мерцают, часть из них со звёздным бликом
                    x = m.x + sway * 0.6 + WX * 0.15 * t;
                    y = m.y + drift * 0.25 + 0.1 * t;
                    z = m.z + drift * 0.6 + WZ * 0.15 * t;
                    double twinkle = 0.55 + 0.45 * Math.sin(t * 5 * m.speed + m.phase);
                    boolean bokeh = index % 14 == 0;
                    if (d.distance(x, y, z) < (bokeh ? 0.9 : 0.5)) continue;
                    if (bokeh) {
                        // крупное размытое пятно света, как огни на фоне
                        d.dot(x, y, z, 0.17 + 0.12 * size, 0xFFB347, alpha * 0.3);
                    } else {
                        double r = 0.05 + 0.045 * size;
                        d.dot(x, y, z, r, 0xFFB84A, alpha * twinkle * 0.6);
                        d.dot(x, y, z, r * 0.4, 0xFFF2C0, alpha * twinkle);
                        if (index % 3 == 0) d.star(x, y, z, 0.07 + 0.05 * size, t * 0.4, 0xFFF0B8, alpha * twinkle);
                    }
                }
                default -> {
                    double gust = 0.7 + 0.3 * Math.sin(now / 900.0 + m.phase * 0.4);
                    x = m.x + WX * 7 * m.speed * gust * t + sway * 0.2;
                    y = m.y + drift * 0.3 + sway * 0.1;
                    z = m.z + WZ * 7 * m.speed * gust * t + drift * 0.2;
                    if (d.distance(x, y, z) < 0.7) continue;
                    d.dot(x, y, z, 0.035 + 0.03 * size, (index & 1) == 0 ? 0xD9B77A : 0xC49A5C, alpha * 0.6);
                }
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
