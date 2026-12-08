package dev.anonvisual;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** Считает отрисованные кадры по их реальному времени. */
public final class FpsCounter {
    private static final long SECOND = 1_000_000_000L;
    private static final long LOW_WINDOW = 5 * SECOND;

    private static final Deque<Long> FRAMES = new ArrayDeque<>(); // время кадров за 5 секунд
    private static long shownAt;
    private static int fps;
    private static int low;

    private FpsCounter() {}

    /** Вызывается один раз в каждом кадре. */
    public static void frame(long now, long refreshNanos) {
        // после долгой паузы (загрузка, скрытый HUD) начинаем измерять заново
        if (!FRAMES.isEmpty() && now - FRAMES.peekLast() > SECOND) {
            FRAMES.clear();
            fps = 0;
            low = 0;
        }
        FRAMES.addLast(now);
        while (now - FRAMES.peekFirst() > LOW_WINDOW) FRAMES.removeFirst();

        if (fps != 0 && now - shownAt < refreshNanos) return;
        shownAt = now;
        recalculate(now);
    }

    private static void recalculate(long now) {
        int count = 0;
        long first = now;
        for (var it = FRAMES.descendingIterator(); it.hasNext(); ) {
            long time = it.next();
            if (now - time > SECOND) break;
            first = time;
            count++;
        }
        // число промежутков между кадрами, делённое на прошедшее время
        if (count < 2 || now == first) return;
        fps = (int) Math.round((count - 1) * (double) SECOND / (now - first));

        // 1% low: средняя скорость самого медленного 1% кадров за 5 секунд
        long[] gaps = new long[FRAMES.size() - 1];
        long previous = -1;
        int i = 0;
        for (long time : FRAMES) {
            if (previous >= 0) gaps[i++] = time - previous;
            previous = time;
        }
        Arrays.sort(gaps);
        int worst = Math.max(1, gaps.length / 100);
        long sum = 0;
        for (int k = gaps.length - worst; k < gaps.length; k++) sum += gaps[k];
        low = sum > 0 ? (int) Math.round(worst * (double) SECOND / sum) : 0;
    }

    public static int fps() {
        return fps;
    }

    public static int low() {
        return low;
    }
}
