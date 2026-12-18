package dev.anonvisual;

/** 3D-персонажи мода. Порядок совпадает с вариантами в настройках. */
public final class ModelList {
    static final String[] IDS = {"screamer", "wraith", "bear", "pumpkin", "golem"};

    static final String[] SWORD_IDS = {"sword_crystal", "sword_flame", "sword_katana", "sword_royal", "sword_frost",
            "sword_void", "sword_rainbow", "sword_sapphire", "sword_moon", "sword_crimson", "sword_teal", "sword_paint"};

    /** Меч, который игрок рисует сам в редакторе. У него нет файла модели. */
    public static final String PAINT_ID = "sword_paint";

    private ModelList() {}

    public static String[] swordNames() {
        return new String[]{"Кристальный", "Огненный", "Катана тени", "Королевский", "Ледяной",
                "Бездна", "Радужный", "Сапфировый", "Лунный", "Багровый", "Бирюзовый", "Нарисованный"};
    }

    public static String swordId(int index) {
        if (index >= 200) {
            int m = index - 200;
            return m < Cosmetics.MSWORD_IDS.length ? "msword_" + Cosmetics.MSWORD_IDS[m] : null;
        }
        if (index >= 100) {
            int k = index - 100;
            return k < Cosmetics.KNIFE_IDS.length ? "knife_" + Cosmetics.KNIFE_IDS[k] : null;
        }
        return index >= 0 && index < SWORD_IDS.length ? SWORD_IDS[index] : null;
    }

    public static int swordCount() {
        return SWORD_IDS.length;
    }

    public static String[] names() {
        return new String[]{"Крикун", "Дух-страж", "Медведь", "Тыквоголов", "Голем"};
    }

    public static String id(int index) {
        return index >= 0 && index < IDS.length ? IDS[index] : null;
    }

    public static int count() {
        return IDS.length;
    }
}
