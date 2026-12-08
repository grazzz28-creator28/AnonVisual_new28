package dev.anonvisual;

import java.util.ArrayList;
import java.util.List;

/** Формы прицела, маркера удара и эффектов в мире. Не зависит от Minecraft. */
public final class Shapes {
    private Shapes() {}

    // ---------- прицел: прямоугольники {x1, y1, x2, y2} относительно центра ----------

    /** Дополнительные формы прицела: 4 круг, 5 квадрат, 6 уголки, 7 галочка. */
    public static List<int[]> crosshair(int style, int gap, int length, int thickness) {
        List<int[]> parts = new ArrayList<>();
        int o = thickness / 2;
        int r = gap + length;
        if (style == 4) {
            for (int[] p : circle(Math.max(2, r))) parts.add(cell(p[0], p[1], thickness, o));
        } else if (style == 5) {
            int s = Math.max(2, r);
            for (int k = -s; k <= s; k++) {
                parts.add(cell(k, -s, thickness, o));
                parts.add(cell(k, s, thickness, o));
                if (k > -s && k < s) {
                    parts.add(cell(-s, k, thickness, o));
                    parts.add(cell(s, k, thickness, o));
                }
            }
        } else if (style == 6) {
            int s = Math.max(3, r);
            int arm = Math.max(1, Math.min(s - 1, length));
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    parts.add(cell(sx * s, sy * s, thickness, o));
                    for (int k = 1; k <= arm; k++) {
                        parts.add(cell(sx * (s - k), sy * s, thickness, o));
                        parts.add(cell(sx * s, sy * (s - k), thickness, o));
                    }
                }
            }
        } else if (style == 7) {
            int top = Math.max(1, gap);
            parts.add(cell(0, top, thickness, o));
            for (int k = 1; k <= length + 1; k++) {
                parts.add(cell(-k, top + k, thickness, o));
                parts.add(cell(k, top + k, thickness, o));
            }
        }
        return parts;
    }

    private static int[] cell(int x, int y, int size, int offset) {
        return new int[]{x - offset, y - offset, x - offset + size, y - offset + size};
    }

    /** Точки окружности по пикселям, без повторов. */
    private static List<int[]> circle(int r) {
        List<int[]> result = new ArrayList<>();
        java.util.Set<Long> used = new java.util.HashSet<>();
        int steps = r * 12;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps;
            int x = (int) Math.round(Math.cos(a) * r);
            int y = (int) Math.round(Math.sin(a) * r);
            if (used.add(((long) x << 32) ^ (y & 0xffffffffL))) result.add(new int[]{x, y});
        }
        return result;
    }

    // ---------- маркер удара: пиксели {x, y} ----------

    /** 0 крестик, 1 плюс, 2 круг, 3 ромб. */
    public static List<int[]> marker(int view, int size) {
        List<int[]> pixels = new ArrayList<>();
        if (view == 2) return circle(size + 4);
        if (view == 3) {
            int r = size + 4;
            for (int x = -r; x <= r; x++) {
                int y = r - Math.abs(x);
                pixels.add(new int[]{x, y});
                if (y != 0) pixels.add(new int[]{x, -y});
            }
            return pixels;
        }
        for (int k = 4; k < 4 + size; k++) {
            if (view == 1) {
                pixels.add(new int[]{k, 0});
                pixels.add(new int[]{-k, 0});
                pixels.add(new int[]{0, k});
                pixels.add(new int[]{0, -k});
            } else {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) pixels.add(new int[]{sx * k, sy * k});
                }
            }
        }
        return pixels;
    }

    // ---------- плоские фигуры на земле: точка {x, z} при радиусе 1 ----------

    /** 0 кольцо, 1 двойное, 2 звезда, 3 сердце, 4 квадрат, 5 шестигранник, 6 цветок, 7 солнце. k от 0 до 1. */
    public static double[] flat(int shape, double k) {
        double a = Math.PI * 2 * k;
        if (shape == 1) {
            // первая половина точек: внешнее кольцо, вторая: внутреннее
            double inner = k < 0.5 ? 1 : 0.6;
            return new double[]{Math.cos(a * 2) * inner, Math.sin(a * 2) * inner};
        }
        if (shape == 2) {
            // пять лучей: идём по отрезкам между остриями и впадинами
            double s = (k % 1) * 10;
            int i = (int) s;
            double f = s - i;
            double[] from = tip(i);
            double[] to = tip(i + 1);
            return new double[]{from[0] + (to[0] - from[0]) * f, from[1] + (to[1] - from[1]) * f};
        }
        if (shape == 3) {
            double x = 16 * Math.pow(Math.sin(a), 3);
            double z = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
            return new double[]{x / 17, z / 17};
        }
        if (shape == 4) {
            double x = Math.cos(a);
            double z = Math.sin(a);
            double m = Math.max(Math.abs(x), Math.abs(z));
            return new double[]{x / m * 0.85, z / m * 0.85};
        }
        if (shape == 5) {
            double s = (k % 1) * 6;
            int i = (int) s;
            double f = s - i;
            double from = Math.PI / 2 + Math.PI / 3 * i;
            double to = from + Math.PI / 3;
            return new double[]{(Math.cos(from) * (1 - f) + Math.cos(to) * f) * 1.05,
                    (Math.sin(from) * (1 - f) + Math.sin(to) * f) * 1.05};
        }
        if (shape == 6) {
            double r = 0.7 + 0.45 * Math.abs(Math.sin(a * 3));
            return new double[]{Math.cos(a) * r, Math.sin(a) * r};
        }
        if (shape == 7) {
            // двенадцать коротких лучей
            double s = (k % 1) * 24;
            int i = (int) s;
            double f = s - i;
            double[] from = ray(i);
            double[] to = ray(i + 1);
            return new double[]{from[0] + (to[0] - from[0]) * f, from[1] + (to[1] - from[1]) * f};
        }
        return new double[]{Math.cos(a), Math.sin(a)};
    }

    private static double[] ray(int i) {
        double a = Math.PI * 2 * (i % 24) / 24;
        double r = i % 2 == 0 ? 1.18 : 0.78;
        return new double[]{Math.sin(a) * r, Math.cos(a) * r};
    }

    /** Точка наклонной орбиты «атома»: три орбиты повёрнуты друг к другу на 60 градусов. */
    public static double[] atom(double a, int orbit, double radius, double height) {
        double turn = Math.PI / 3 * orbit;
        double along = Math.cos(a) * radius;
        double across = Math.sin(a) * radius * 0.45;
        return new double[]{along * Math.cos(turn) - across * Math.sin(turn),
                height + 0.9 + Math.sin(a) * radius * 0.85,
                along * Math.sin(turn) + across * Math.cos(turn)};
    }

    private static double[] tip(int i) {
        double a = Math.PI * 2 * (i % 10) / 10;
        double r = i % 2 == 0 ? 1.15 : 0.5;
        return new double[]{Math.sin(a) * r, Math.cos(a) * r};
    }

    /** Поворачивает фигуру вслед за взглядом, чтобы «верх» смотрел вперёд. */
    public static double[] turn(double[] point, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double right = point[0];
        double forward = point[1];
        return new double[]{
                -Math.sin(yaw) * forward - Math.cos(yaw) * right,
                Math.cos(yaw) * forward - Math.sin(yaw) * right};
    }

    // ---------- эффекты вокруг игрока и цели: точки {x, y, z} ----------

    /** 0 орбита, 1 два кольца, 2 спираль, 3 нимб, 4 атом, 5 кристаллы, 6 бабочки. */
    public static List<double[]> aura(int view, double angle, int count, double radius, double height) {
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double a = angle + Math.PI * 2 * i / count;
            if (view == 1) {
                points.add(ring(a, radius, height));
                points.add(ring(-a, radius, height + 0.9));
            } else if (view == 2) {
                double rise = fraction(angle * 0.07 + (double) i / count);
                points.add(ring(a, radius, height + rise * 1.8));
            } else if (view == 3) {
                points.add(ring(a, radius * 0.55, 2.15));
                points.add(ring(a + Math.PI / count, radius * 0.55, 2.15));
            } else if (view == 4) {
                points.add(atom(a * 1.4 + i, i % 3, radius, height));
            } else if (view == 5) {
                points.add(ring(a, radius + 0.15, height + 0.75 + 0.18 * Math.sin(angle * 1.7 + i * 2)));
            } else if (view == 6) {
                points.add(ring(a, radius + 0.25, height + 0.9 + 0.55 * Math.sin(angle * 0.9 + i * 2.4)));
            } else {
                points.add(ring(a, radius, height));
            }
        }
        return points;
    }

    /** 0 орбита, 1 две спирали, 2 корона, 3 сфера, 4 кристаллы, 5 ромб над головой. */
    public static List<double[]> target(int view, double angle, double width, double height) {
        List<double[]> points = new ArrayList<>();
        double radius = width * 0.8 + 0.2;
        if (view == 1) {
            double rise = fraction(angle * 0.08);
            points.add(ring(angle, radius, height * rise));
            points.add(ring(angle + Math.PI, radius, height * (1 - rise)));
        } else if (view == 2) {
            for (int i = 0; i < 6; i++) {
                double a = angle * 0.5 + Math.PI * 2 * i / 6;
                points.add(ring(a, radius * 0.7, height + 0.25 + (i % 2) * 0.18));
            }
        } else if (view == 4) {
            for (int i = 0; i < 4; i++) {
                points.add(ring(angle * 0.45 + Math.PI / 2 * i, radius + 0.45, height * 0.55));
            }
        } else if (view == 5) {
            points.add(new double[]{0, height + 0.55 + 0.08 * Math.sin(angle * 0.4), 0});
        } else if (view == 3) {
            double half = height / 2;
            for (int i = 0; i < 4; i++) {
                double tilt = Math.sin(angle * 0.3 + i * Math.PI / 2) * Math.PI / 2;
                points.add(ring(angle + i * Math.PI / 2, Math.cos(tilt) * (radius + 0.15),
                        half + Math.sin(tilt) * (half + 0.15)));
            }
        } else {
            double y = height * (0.5 + 0.4 * Math.sin(angle * 0.35));
            for (int i = 0; i < 3; i++) points.add(ring(angle + Math.PI * 2 * i / 3, radius, y));
        }
        return points;
    }

    /**
     * Смещение следа: {вбок, вверх}. 0 линия, 1 две дорожки, 2 спираль, 3 волна, 4 три нити, 5 косичка.
     * phase растёт по мере движения.
     */
    public static List<double[]> trail(int view, double phase) {
        List<double[]> points = new ArrayList<>();
        if (view == 1) {
            points.add(new double[]{-0.28, 0});
            points.add(new double[]{0.28, 0});
        } else if (view == 2) {
            points.add(new double[]{Math.cos(phase) * 0.35, 0.35 + Math.sin(phase) * 0.35});
            points.add(new double[]{-Math.cos(phase) * 0.35, 0.35 - Math.sin(phase) * 0.35});
        } else if (view == 3) {
            points.add(new double[]{0, 0.3 + Math.sin(phase) * 0.3});
        } else if (view == 4) {
            points.add(new double[]{-0.3, 0});
            points.add(new double[]{0, 0.28});
            points.add(new double[]{0.3, 0});
        } else if (view == 5) {
            for (int i = 0; i < 3; i++) {
                double a = phase * 0.9 + Math.PI * 2 * i / 3;
                points.add(new double[]{Math.sin(a) * 0.28, 0.22 + Math.sin(a * 2) * 0.14});
            }
        } else {
            points.add(new double[]{0, 0});
        }
        return points;
    }

    private static double[] ring(double a, double radius, double y) {
        return new double[]{Math.cos(a) * radius, y, Math.sin(a) * radius};
    }

    private static double fraction(double v) {
        return v - Math.floor(v);
    }
}
