package dev.anonvisual;

/** Логика новых эффектов. Не зависит от Minecraft. */
public final class FxMath {
    private FxMath() {}

    /** Ловит приземление и считает высоту падения. */
    public static final class Landing {
        private boolean air;
        private double peak;

        public void reset() {
            air = false;
        }

        /** Возвращает высоту падения в тик приземления, иначе -1. */
        public double update(boolean onGround, double y) {
            if (!onGround) {
                peak = air ? Math.max(peak, y) : y;
                air = true;
                return -1;
            }
            if (!air) return -1;
            air = false;
            return Math.max(0, peak - y);
        }
    }

    /** Отмеряет шаги по пройденному пути. */
    public static final class Steps {
        private double walked;
        private int side = 1;

        /** 0: шага ещё нет; 1 или -1: пора ставить след правой или левой ногой. */
        public int update(double moved, double stride) {
            // слишком большой скачок за тик означает телепорт
            if (moved > 2) {
                walked = 0;
                return 0;
            }
            walked += moved;
            if (walked < stride) return 0;
            walked %= stride;
            side = -side;
            return side;
        }
    }

    /** Условия критического удара из самой игры: сильный замах во время падения. */
    public static boolean critical(float cooldown, float fallDistance, boolean onGround, boolean climbing,
                                   boolean inWater, boolean blind, boolean riding, boolean sprinting) {
        return cooldown > 0.9f && fallDistance > 0 && !onGround && !climbing && !inWater
                && !blind && !riding && !sprinting;
    }

    /** Замечает новый уровень, пропуская первые секунды, пока сервер присылает опыт. */
    public static final class Levels {
        private static final int WARMUP = 60;
        private int level;
        private int age;

        public void reset() {
            age = 0;
        }

        public boolean update(int now) {
            boolean up = age >= WARMUP && now > level;
            level = now;
            if (age < WARMUP) age++;
            return up;
        }
    }

    /**
     * Размер всплывающей плашки: появляется с лёгким перелётом, держится и сжимается.
     * age и life в миллисекундах.
     */
    public static float popup(long age, long life) {
        if (age < 0 || age >= life) return 0;
        float in = IslandAnim.spring(age / 280f);
        float out = IslandAnim.smooth((life - age) / 240f);
        return in * out;
    }

    /** Сила линий скорости от 0 до 1. Скорость и порог в блоках в секунду. */
    public static float speed(double blocksPerSecond, double threshold) {
        return IslandAnim.clamp((float) ((blocksPerSecond - threshold) / (threshold * 1.5)));
    }
}
