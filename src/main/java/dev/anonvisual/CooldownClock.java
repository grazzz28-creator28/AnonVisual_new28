package dev.anonvisual;

/**
 * Оценивает, сколько секунд осталось до конца перезарядки: игра отдаёт только долю,
 * поэтому время вычисляется по тому, как быстро она убывает. Не зависит от Minecraft.
 */
public final class CooldownClock {
    private float first;
    private float last = -1;
    private long firstTick;
    private float seconds = -1;

    /** progress: оставшаяся доля от 1 до 0; tick растёт на 1 за игровой тик. Возвращает секунды или -1. */
    public float update(float progress, long tick) {
        if (last < 0 || progress > last + 0.001f) {
            // началась новая перезарядка
            first = progress;
            firstTick = tick;
            seconds = -1;
        } else if (tick > firstTick && first > progress) {
            float perTick = (first - progress) / (tick - firstTick);
            seconds = progress / perTick / 20f;
        }
        last = progress;
        return seconds;
    }
}
