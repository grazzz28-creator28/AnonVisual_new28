package dev.anonvisual;

/** Дополнительное движение руки во время удара. Не зависит от Minecraft. */
public final class SwingMath {
    private SwingMath() {}

    /**
     * Смещение и поворот {x, y, z, поворотX, поворотY, поворотZ} для момента удара progress от 0 до 1.
     * view: 0 плавный взмах, 1 укол, 2 вращение, 3 удар сверху, 4 отведение.
     * side равна 1 для правой руки и -1 для левой. В начале и в конце удара рука на месте.
     */
    public static float[] pose(int view, float progress, float power, float side) {
        float p = Math.max(0f, Math.min(1f, progress));
        if (p <= 0f || p >= 1f) return new float[6];
        // быстрый замах и плавный возврат
        float k = (float) Math.sin(Math.sqrt(p) * Math.PI) * power;
        float even = (float) Math.sin(p * Math.PI) * power;
        return switch (view) {
            case 1 -> new float[]{-0.12f * k * side, 0.06f * k, -0.45f * k, -12f * k, 0f, 0f};
            case 2 -> {
                // полный оборот: 360 градусов совпадают с исходным положением
                float turn = p * p * (3 - 2 * p) * 360f;
                yield new float[]{0f, 0.08f * even, 0f, -turn, 0f, 0f};
            }
            case 3 -> new float[]{-0.1f * k * side, 0.22f * k, -0.08f * k, -70f * k, 0f, 8f * k * side};
            case 4 -> new float[]{0.18f * k * side, -0.04f * k, 0.12f * k, 10f * k, 35f * k * side, -25f * k * side};
            default -> new float[]{-0.14f * k * side, 0.05f * even, -0.1f * k, -28f * k, 22f * k * side, 18f * k * side};
        };
    }
}
