package dev.anonvisual;

/** Решает, какую цель отмечать, и ведёт плавное появление и затухание. Не зависит от Minecraft. */
public final class EspTracker<T> {
    private T shown;     // чей маркер сейчас на экране
    private T held;      // последняя цель, на которую наводились или которую ударили
    private long until;  // до какого момента помнить её после этого
    private double fade;

    public void clear() {
        shown = null;
        held = null;
        fade = 0;
    }

    /** Прицел или удар по цели: помнить её ещё hold миллисекунд. */
    public void mark(T target, long now, long hold) {
        held = target;
        until = now + hold;
    }

    /** Цель, которую сейчас нужно отмечать, или null. */
    public T wanted(long now) {
        if (held != null && now > until) held = null;
        return held;
    }

    /** Перестаёт держать цель: маркер на ней плавно погаснет. */
    public void release(T target) {
        if (held == target) held = null;
    }

    /** Забывает цель сразу, без затухания: например, она скрылась из виду. */
    public void drop(T target) {
        if (held == target) held = null;
        if (shown == target) {
            shown = null;
            fade = 0;
        }
    }

    /** Продвигает анимацию на dt секунд и возвращает цель, чей маркер рисовать. */
    public T step(long now, double dt) {
        T wanted = wanted(now);
        if (wanted != null && wanted != shown) {
            shown = wanted;
            fade = 0;
        }
        fade += (wanted != null ? 5 : -3) * dt;
        fade = Math.max(0, Math.min(1, fade));
        if (fade <= 0 && wanted == null) shown = null;
        return shown;
    }

    public T shown() {
        return shown;
    }

    public double fade() {
        return fade;
    }
}
