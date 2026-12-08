package dev.anonvisual;

/** Математика превращения верхней плашки в меню. Не зависит от Minecraft. */
public final class IslandAnim {
    private IslandAnim() {}

    public static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    /** Плавный старт и плавная остановка. */
    public static float smooth(float t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    /** Быстрый разгон и мягкая остановка с лёгким перелётом, как у капли. */
    public static float spring(float t) {
        t = clamp(t);
        float s = 0.9f;
        float u = t - 1;
        return 1 + (s + 1) * u * u * u + s * u * u;
    }

    /** Ширина растёт первой. */
    public static float width(float t) {
        return spring(t / 0.82f);
    }

    /** Высота догоняет ширину чуть позже: так стекло будто растекается. */
    public static float height(float t) {
        return spring((t - 0.12f) / 0.88f);
    }

    /** Сдвиг сверху вниз до места меню. */
    public static float drop(float t) {
        float u = 1 - clamp(t / 0.75f);
        return 1 - u * u * u;
    }

    /** Прозрачность содержимого меню. */
    public static float content(float t) {
        return smooth((t - 0.32f) / 0.58f);
    }

    /** Прозрачность названия и времени внутри капсулы. */
    public static float label(float t) {
        return 1 - smooth(t / 0.24f);
    }

    /**
     * Значение при закрытии. Начинается ровно с того, что было на экране,
     * поэтому нет рывка, даже если меню закрыли до конца открытия.
     */
    public static float closing(float atStart, float t, float tStart) {
        return tStart <= 0 ? 0 : atStart * smooth(t / tStart);
    }

    public static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }
}
