package dev.anonvisual;

/** Общие расчёты плавных анимаций интерфейса: Tab, чат, камера F5. */
public final class SmoothUi {
    private static long lastTab, tabOpen;
    private static long chatMsg, chatOpen;
    private static boolean chatWasFocused;
    private static double cam;
    private static long camLast;

    private SmoothUi() {}

    private static long ms() { return System.nanoTime() / 1_000_000L; }

    public static double ease(double x) {
        x = Math.max(0, Math.min(1, x));
        return 1 - Math.pow(1 - x, 3);
    }

    // ---------- Tab ----------

    /** Сдвиг по вертикали и масштаб списка игроков: 0 → полностью открыт. Вызывать при каждом кадре показа списка. */
    public static double[] tab() {
        long now = ms();
        if (now - lastTab > 200) tabOpen = now;
        lastTab = now;
        double k = ease((now - tabOpen) / 260.0);
        return new double[]{-26 * (1 - k), 0.9 + 0.1 * k};
    }

    // ---------- Chat ----------

    public static void chatMessage() { chatMsg = ms(); }

    /** Смещение чата вниз в пикселях: новое сообщение «выталкивает» строки вверх, при открытии чат выезжает. */
    public static double chatOffset(boolean focused) {
        long now = ms();
        if (focused && !chatWasFocused) chatOpen = now;
        chatWasFocused = focused;
        double off = 10 * (1 - ease((now - chatMsg) / 220.0));
        off += 14 * (1 - ease((now - chatOpen) / 240.0));
        return off;
    }

    // ---------- Камера F5 ----------

    /** Доля расстояния камеры от первого лица (0) до третьего (1). */
    public static double camera(boolean third) {
        long now = ms();
        double dt = camLast == 0 ? 0 : Math.min(0.1, (now - camLast) / 1000.0);
        camLast = now;
        double target = third ? 1 : 0;
        double speed = 7.0 * Settings.get("smoothF5.speed");
        cam += (target - cam) * (1 - Math.exp(-speed * dt));
        if (Math.abs(target - cam) < 0.003) cam = target;
        return cam;
    }

    public static double cameraFactor() { return cam; }
}
