package dev.anonvisual;

/** Расчёты для MotionBlur. Не зависят от Minecraft. */
public final class MotionMath {
    private MotionMath() {}

    /** Разница углов с учётом перехода через 180 градусов. */
    public static float wrap(float degrees) {
        float d = degrees % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    /**
     * На сколько картинка сместилась за кадр, в долях экрана {по ширине, по высоте}.
     * Поворот вправо двигает мир влево, взгляд вниз двигает его вверх. Длина вектора ограничена maxLen,
     * strength: какая часть кадра считается «открытым затвором».
     */
    public static float[] shift(float dYaw, float dPitch, float fovDegrees, float aspect, float strength, float maxLen) {
        double half = 2 * Math.tan(Math.toRadians(Math.max(10f, Math.min(170f, fovDegrees))) / 2);
        double x = -Math.toRadians(wrap(dYaw)) / (half * Math.max(0.1f, aspect));
        double y = Math.toRadians(dPitch) / half;
        x *= strength;
        y *= strength;
        double length = Math.sqrt(x * x + y * y);
        if (length > maxLen && length > 0) {
            x *= maxLen / length;
            y *= maxLen / length;
        }
        return new float[]{(float) x, (float) y};
    }

    /** Мягкое приближение к новому значению: размытие не дёргается от кадра к кадру. */
    public static float smooth(float old, float target, float k) {
        return old + (target - old) * Math.max(0f, Math.min(1f, k));
    }

    public static int samples(int quality) {
        return switch (quality) {
            case 0 -> 8;
            case 2 -> 32;
            default -> 16;
        };
    }
}
