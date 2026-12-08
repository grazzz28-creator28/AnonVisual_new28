package dev.anonvisual;

/**
 * Объёмная модель меча из рисунка: каждый непрозрачный пиксель становится тонким кубиком,
 * лишние грани между соседними пикселями выбрасываются. Единицы: блоки, центр рисунка в нуле,
 * как у плоских предметов в игре (рисунок 32 на 32 занимает 1 блок, толщина 1/16 блока).
 */
public final class SwordMesh {
    public static final float PIXEL = 1f / SwordCanvas.N;
    public static final float HALF_THICK = 1f / 32f;

    /** По 12 чисел на грань (4 вершины x, y, z). */
    public final float[] verts;
    /** По 3 числа на грань. */
    public final float[] normals;
    /** По 2 числа на грань: координаты центра пикселя в текстуре. */
    public final float[] uvs;
    public final int quads;

    private SwordMesh(float[] v, float[] n, float[] uv, int quads) {
        this.verts = v;
        this.normals = n;
        this.uvs = uv;
        this.quads = quads;
    }

    private static boolean solid(int[] px, int x, int y) {
        return SwordCanvas.inside(x, y) && (px[y * SwordCanvas.N + x] >>> 24) != 0;
    }

    public static SwordMesh build(int[] px) {
        int n = SwordCanvas.N;
        float[] v = new float[n * n * 6 * 12];
        float[] nm = new float[n * n * 6 * 3];
        float[] uv = new float[n * n * 6 * 2];
        int q = 0;
        float h = HALF_THICK;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                if (!solid(px, i, j)) continue;
                float x0 = (i - n / 2) * PIXEL, x1 = x0 + PIXEL;
                float y1 = (n / 2 - j) * PIXEL, y0 = y1 - PIXEL;
                float u = (i + 0.5f) / n, w = (j + 0.5f) / n;
                q = quad(v, nm, uv, q, new float[]{x0, y0, h, x1, y0, h, x1, y1, h, x0, y1, h}, 0, 0, 1, u, w);
                q = quad(v, nm, uv, q, new float[]{x1, y0, -h, x0, y0, -h, x0, y1, -h, x1, y1, -h}, 0, 0, -1, u, w);
                if (!solid(px, i - 1, j)) {
                    q = quad(v, nm, uv, q, new float[]{x0, y0, -h, x0, y0, h, x0, y1, h, x0, y1, -h}, -1, 0, 0, u, w);
                }
                if (!solid(px, i + 1, j)) {
                    q = quad(v, nm, uv, q, new float[]{x1, y0, h, x1, y0, -h, x1, y1, -h, x1, y1, h}, 1, 0, 0, u, w);
                }
                if (!solid(px, i, j - 1)) {
                    q = quad(v, nm, uv, q, new float[]{x0, y1, h, x1, y1, h, x1, y1, -h, x0, y1, -h}, 0, 1, 0, u, w);
                }
                if (!solid(px, i, j + 1)) {
                    q = quad(v, nm, uv, q, new float[]{x0, y0, -h, x1, y0, -h, x1, y0, h, x0, y0, h}, 0, -1, 0, u, w);
                }
            }
        }
        return new SwordMesh(java.util.Arrays.copyOf(v, q * 12), java.util.Arrays.copyOf(nm, q * 3),
                java.util.Arrays.copyOf(uv, q * 2), q);
    }

    private static int quad(float[] v, float[] n, float[] uv, int q, float[] corners, float nx, float ny, float nz,
                            float u, float w) {
        System.arraycopy(corners, 0, v, q * 12, 12);
        n[q * 3] = nx;
        n[q * 3 + 1] = ny;
        n[q * 3 + 2] = nz;
        uv[q * 2] = u;
        uv[q * 2 + 1] = w;
        return q + 1;
    }
}
