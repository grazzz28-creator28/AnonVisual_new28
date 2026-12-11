package dev.anonvisual;

/**
 * Своё время суток: час берётся из пресета или слайдера, время может стоять на месте или идти со своей скоростью.
 * Не зависит от Minecraft. В игре 0 тиков это 6:00, а 1000 тиков равны одному часу.
 */
public final class TimeLock {
    /** Часы для пресетов: рассвет, утро, полдень, закат, ночь, полночь. Последний вариант это свой час. */
    private static final double[] PRESET_HOURS = {6, 9, 12, 18, 21, 0};

    private static long start;
    private static double lastBase = Double.NaN;
    private static int lastMode = -1;

    private TimeLock() {}

    /** Час суток по настройкам: от 0 до 24. */
    public static double hour(int preset, double custom) {
        return preset >= 0 && preset < PRESET_HOURS.length ? PRESET_HOURS[preset] : custom;
    }

    /** Тики суток для игры, если время идёт не со скоростью мира. */
    public static long baseTicks(double hour) {
        double shifted = ((hour + 18) % 24 + 24) % 24;
        return Math.round(shifted * 1000);
    }

    /**
     * mode 0: время стоит на выбранном часе; mode 1: идёт вперёд от выбранного часа со скоростью speed
     * (1 это скорость мира, 20 это целые сутки примерно за минуту).
     */
    public static long ticks(int mode, int preset, double custom, double speed, long nowMillis) {
        long base = baseTicks(hour(preset, custom));
        if (mode == 0) {
            lastMode = 0;
            return base;
        }
        if (lastMode != mode || lastBase != base) {
            start = nowMillis;
            lastBase = base;
            lastMode = mode;
        }
        double elapsed = Math.max(0, nowMillis - start) / 50.0; // тики мира за прошедшее время
        return base + Math.round(elapsed * speed);
    }
}
