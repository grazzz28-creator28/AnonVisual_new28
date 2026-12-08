package dev.anonvisual;

/** Расчёты для AspectRatio. Не зависят от Minecraft. */
public final class AspectMath {
    private static final double[] RATIOS = {16.0 / 9, 4.0 / 3, 21.0 / 9, 1.0, 32.0 / 9};

    private AspectMath() {}

    public static String[] names() {
        return new String[]{"16:9", "4:3", "21:9", "1:1", "32:9"};
    }

    public static double ratio(int index) {
        return RATIOS[Math.max(0, Math.min(RATIOS.length - 1, index))];
    }

    /**
     * Во сколько раз изменить горизонтальный масштаб проекции, чтобы картинка получила нужные
     * пропорции: больше единицы растягивает, меньше сжимает по ширине.
     */
    public static float factor(int windowW, int windowH, int index) {
        if (windowW <= 0 || windowH <= 0) return 1f;
        return (float) (((double) windowW / windowH) / ratio(index));
    }
}
