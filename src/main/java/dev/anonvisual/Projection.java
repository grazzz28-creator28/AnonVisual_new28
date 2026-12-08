package dev.anonvisual;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Переводит точку мира (относительно камеры) в точку на экране. */
public final class Projection {
    /** offscreen: точка за пределами экрана, координаты прижаты к краю. */
    public record Point(float x, float y, boolean offscreen) {}

    private Projection() {}

    public static Point project(Matrix4f matrix, float dx, float dy, float dz, int width, int height, int margin) {
        Vector4f v = new Vector4f(dx, dy, dz, 1f).mul(matrix);
        boolean behind = v.w <= 0.05f;
        float divisor = Math.max(0.05f, Math.abs(v.w));
        float nx = v.x / divisor;
        float ny = v.y / divisor;
        if (!behind && Math.abs(nx) <= 1 && Math.abs(ny) <= 1) {
            return new Point((nx + 1) / 2 * width, (1 - ny) / 2 * height, false);
        }
        // вне экрана: направление от центра, прижатое к краю
        if (Math.abs(nx) < 0.0001f && Math.abs(ny) < 0.0001f) ny = -1;
        float k = 1f / Math.max(Math.abs(nx), Math.abs(ny));
        float x = width / 2f + nx * k * (width / 2f - margin);
        float y = height / 2f - ny * k * (height / 2f - margin);
        return new Point(x, y, true);
    }
}
