package dev.anonvisual;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Логика удобных функций. Не зависит от Minecraft. */
public final class QolLogic {
    private QolLogic() {}

    /** Срабатывает один раз, когда условие стало верным, и не чаще, чем раз в cooldown тиков. */
    public static final class Latch {
        private boolean was;
        private long next;

        public boolean update(boolean now, long tick, long cooldown) {
            boolean fire = now && !was && tick >= next;
            // пока идёт пауза между подсказками, новое срабатывание не теряется
            if (fire) {
                next = tick + cooldown;
                was = true;
            } else if (!now) {
                was = false;
            }
            return fire;
        }

        public void reset() {
            was = false;
            next = 0;
        }
    }

    /** Напоминание о перерыве через равные промежутки игрового времени. */
    public static final class Break {
        private long played;
        private int interval;

        /** Возвращает, сколько минут прошло, в момент напоминания; иначе 0. */
        public int tick(int minutes) {
            if (minutes != interval) {
                interval = minutes;
                played = 0;
            }
            if (minutes <= 0) return 0;
            played++;
            return played % (minutes * 1200L) == 0 ? (int) (played / 1200) : 0;
        }
    }

    /** Находит, каких предметов стало больше. */
    public static final class Pickups {
        private Map<String, Integer> last;

        public void reset() {
            last = null;
        }

        /** ignore: открыт экран, где предметы перекладываются вручную. */
        public Map<String, Integer> update(Map<String, Integer> counts, boolean ignore) {
            Map<String, Integer> gained = new LinkedHashMap<>();
            if (last != null && !ignore) {
                for (Map.Entry<String, Integer> e : counts.entrySet()) {
                    int more = e.getValue() - last.getOrDefault(e.getKey(), 0);
                    if (more > 0) gained.put(e.getKey(), more);
                }
            }
            last = new HashMap<>(counts);
            return gained;
        }
    }

    /** true с 13000 до 23000 тиков суток: в это время появляются монстры. */
    public static boolean night(long timeOfDay) {
        long t = Math.floorMod(timeOfDay, 24000L);
        return t >= 13000 && t < 23000;
    }

    /** Секунды до следующей смены дня и ночи. */
    public static int secondsToChange(long timeOfDay) {
        long t = Math.floorMod(timeOfDay, 24000L);
        long left = t < 13000 ? 13000 - t : t < 23000 ? 23000 - t : 24000 - t + 13000;
        return (int) ((left + 19) / 20);
    }

    public static String clock(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** Плавное приближение; от FPS не зависит. */
    public static float zoom(float now, float target, float dt, boolean smooth) {
        if (!smooth) return target;
        float next = now + (target - now) * (1 - (float) Math.exp(-14 * dt));
        return Math.abs(next - target) < 0.005f ? target : next;
    }
}
