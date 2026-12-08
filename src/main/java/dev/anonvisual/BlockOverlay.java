package dev.anonvisual;

/** Заливка граней блока выбранным узором. Не зависит от Minecraft. */
public final class BlockOverlay {
    private BlockOverlay() {}

    /**
     * Рисует только грани, обращённые к камере. lo и hi: углы блока, alpha: общая непрозрачность,
     * t: время в секундах.
     */
    public static void draw(Draw draw, double[] lo, double[] hi, double camX, double camY, double camZ,
                            int mode, int rgb, double alpha, double t) {
        double[] cam = {camX, camY, camZ};
        int cells = BlockPattern.cells(mode);
        double grow = 0.003; // чуть больше блока, чтобы грани не мерцали
        for (int axis = 0; axis < 3; axis++) {
            for (int side = 0; side < 2; side++) {
                boolean visible = side == 1 ? cam[axis] > hi[axis] : cam[axis] < lo[axis];
                if (!visible) continue;
                face(draw, lo, hi, axis, side, mode, rgb, alpha, t, cells, grow);
            }
        }
    }

    private static void face(Draw draw, double[] lo, double[] hi, int axis, int side, int mode, int rgb,
                             double alpha, double t, int cells, double grow) {
        int b = (axis + 1) % 3, c = (axis + 2) % 3;
        int n = cells + 1;
        int[][] colors = new int[n][n];
        double[][][] points = new double[n][n][];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double u = (double) i / cells, v = (double) j / cells;
                double[] p = new double[3];
                double[] local = new double[3];
                p[axis] = side == 1 ? hi[axis] + grow : lo[axis] - grow;
                local[axis] = side;
                p[b] = lo[b] - grow + (hi[b] - lo[b] + 2 * grow) * u;
                local[b] = u;
                p[c] = lo[c] - grow + (hi[c] - lo[c] + 2 * grow) * v;
                local[c] = v;
                int sample = BlockPattern.sample(mode, rgb, local[0], local[1], local[2], u, v,
                        axis * 2 + side, t, cells);
                int a = (int) Math.round((sample >>> 24) * Math.max(0, Math.min(1, alpha)));
                colors[i][j] = a << 24 | sample & 0xFFFFFF;
                points[i][j] = p;
            }
        }
        for (int i = 0; i < cells; i++) {
            for (int j = 0; j < cells; j++) {
                // совсем прозрачные клетки не рисуем
                if ((colors[i][j] >>> 24) + (colors[i + 1][j] >>> 24) + (colors[i][j + 1] >>> 24)
                        + (colors[i + 1][j + 1] >>> 24) < 4) continue;
                draw.quad(points[i][j], colors[i][j], points[i + 1][j], colors[i + 1][j],
                        points[i + 1][j + 1], colors[i + 1][j + 1], points[i][j + 1], colors[i][j + 1]);
            }
        }
    }
}
