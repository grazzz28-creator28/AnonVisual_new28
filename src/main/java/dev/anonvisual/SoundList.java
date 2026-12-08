package dev.anonvisual;

/** Свои звуки мода. Порядок совпадает с вариантами в настройках; 0 означает тишину. */
public final class SoundList {
    static final String[] IDS = {null, "click", "pop", "bell", "crystal", "punch", "slash", "bit",
            "harp", "marimba", "drop", "glass", "sparkle", "coin", "kalimba", "flute", "magic", "soft", "ding"};

    private SoundList() {}

    /** Имя звука из sounds.json или null, если звук не нужен. */
    public static String id(int index) {
        return index >= 0 && index < IDS.length ? IDS[index] : null;
    }

    public static String[] names() {
        return new String[]{"Без звука", "Щелчок", "Пузырь", "Колокольчик", "Кристалл", "Удар", "Взмах", "8 бит",
                "Арфа", "Маримба", "Капля", "Стекло", "Искры", "Монетка", "Калимба", "Флейта", "Магия",
                "Мягкий удар", "Дзынь"};
    }

    /** Высота тона; random от 0 до 1 даёт разброс примерно на 8% в обе стороны. */
    public static float pitch(float base, boolean vary, float random) {
        float value = vary ? base * (0.92f + 0.16f * random) : base;
        return Math.max(0.5f, Math.min(2f, value));
    }
}
