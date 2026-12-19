package dev.anonvisual;

import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Настройки каждой функции: открываются правой кнопкой мыши. */
public final class Settings {
    public enum Type { SLIDER, SWITCH, CHOICE, COLOR, PALETTE }

    public record Setting(String key, String name, Type type, float min, float max, float step,
                          float def, String[] options) {
        public String format(float v) {
            if (type == Type.CHOICE || type == Type.COLOR) return options[Math.max(0, Math.min(options.length - 1, Math.round(v)))];
            if (step >= 1) return String.valueOf(Math.round(v));
            return String.format("%.2f", v);
        }
    }

    private static final String[] COLORS = {"Общий", "Фиолетовый", "Голубой", "Розовый", "Мятный", "Оранжевый", "Радуга", "Свой"};
    public static final int RAINBOW = 6;
    public static final int CUSTOM = 7;
    private static final Map<String, List<Setting>> BY_FEATURE = new HashMap<>();
    private static final Map<String, Setting> BY_KEY = new HashMap<>();

    static {
        hud("fps", toggle("dot", "Точка слева", true));
        // дополнительные настройки счётчика FPS
        extend("fps", choice("refresh", "Обновление", 1, "0.25 сек", "0.5 сек", "1 сек"),
                toggle("low", "Показывать 1% low", false));
        hud("coords", toggle("height", "Показывать высоту Y", true));
        hud("armor", toggle("vertical", "Вертикально", false));
        hud("effects", toggle("time", "Показывать время", true));
        extend("effects", toggle("bars", "Полоска времени", true),
                toggle("hideVanilla", "Убрать значки Minecraft", true));
        hud("ping", toggle("quality", "Цвет по качеству", true));
        hud("clock", toggle("seconds", "Секунды", false));
        hud("speed", choice("unit", "Единицы", 0, "бл/с", "км/ч"));
        hud("direction", toggle("axis", "Показывать ось", true));
        hud("keys", toggle("space", "Клавиша пробела", true));
        hud("cps", toggle("right", "Считать ПКМ", true));

        hud("mouse", toggle("cps", "CPS на кнопках", true));
        hud("item", toggle("total", "Общее количество", true));
        hud("watermark", toggle("fps", "FPS рядом с названием", false));

        add("island", color(), toggle("seconds", "Секунды", false),
                toggle("pulse", "Мигание точки", true),
                choice("speed", "Открытие меню", 1, "Медленно", "Плавно", "Быстро"));

        add("vignette", color(), slider("strength", "Яркость", 0.1f, 0.8f, 0.05f, 0.35f),
                slider("size", "Ширина", 8, 60, 1, 28));
        add("lowHealth", slider("hearts", "Порог, сердец", 1, 9, 1, 4),
                slider("strength", "Яркость", 0.2f, 0.8f, 0.05f, 0.5f),
                toggle("pulse", "Пульсация", true),
                toggle("heartbeat", "Звук сердцебиения", false));
        add("durability", slider("percent", "Порог прочности, %", 5, 30, 1, 10),
                toggle("armor", "Проверять броню", true));

        hud("targetHud", toggle("distance", "Показывать дистанцию", true));
        extend("targetHud", toggle("attach", "Над головой цели", true));
        hud("hitCounter", slider("timeout", "Сброс серии, сек", 1, 10, 1, 3));
        hud("deathMarker", toggle("distance", "Показывать расстояние", true));

        add("hotbar", color(), slider("tint", "Насыщенность цвета", 0f, 0.5f, 0.02f, 0.06f),
                slider("dim", "Затемнение стекла", 0f, 0.5f, 0.02f, 0.08f),
                slider("radius", "Скругление", 0, 11, 1, 11),
                toggle("numbers", "Номера ячеек", true),
                slider("select", "Яркость выбора", 0.2f, 1f, 0.05f, 0.55f),
                toggle("glow", "Свечение выбора", true),
                textColorChoice());
        add("hotbarAnim", slider("speed", "Скорость", 10, 40, 1, 22),
                slider("stretch", "Жидкое растяжение", 0f, 1f, 0.05f, 0.7f),
                slider("lift", "Подъём предмета", 0f, 1f, 0.05f, 0.8f),
                slider("bounce", "Пружинистость", 0f, 1f, 0.05f, 0.5f));

        add("optimization", choice("preset", "Профиль", 1, "Красиво", "Баланс", "Макс. FPS"),
                toggle("keepClouds", "Не менять облака", false),
                toggle("keepParticles", "Не менять частицы", false));

        add("hands", slider("mainSize", "Правая (основная): размер", 0.3f, 2f, 0.05f, 1f),
                slider("mainX", "Правая (основная): в сторону", -1f, 1f, 0.02f, 0f),
                slider("mainY", "Правая (основная): высота", -1f, 1f, 0.02f, 0f),
                slider("mainZ", "Правая (основная): дальность", -0.5f, 1.5f, 0.02f, 0f),
                slider("mainRotX", "Правая (основная): наклон X", -180, 180, 5, 0),
                slider("mainRotY", "Правая (основная): поворот Y", -180, 180, 5, 0),
                slider("mainRotZ", "Правая (основная): поворот Z", -180, 180, 5, 0),
                toggle("link", "Обе руки одинаково", false),
                slider("offSize", "Левая (вторая): размер", 0.3f, 2f, 0.05f, 1f),
                slider("offX", "Левая (вторая): в сторону", -1f, 1f, 0.02f, 0f),
                slider("offY", "Левая (вторая): высота", -1f, 1f, 0.02f, 0f),
                slider("offZ", "Левая (вторая): дальность", -0.5f, 1.5f, 0.02f, 0f),
                slider("offRotX", "Левая (вторая): наклон X", -180, 180, 5, 0),
                slider("offRotY", "Левая (вторая): поворот Y", -180, 180, 5, 0),
                slider("offRotZ", "Левая (вторая): поворот Z", -180, 180, 5, 0));

        hud("supplies", toggle("empty", "Показывать нулевые", false));
        hudMany("betterNear", slider("range", "Радиус поиска, блоков", 8, 128, 4, 48), slider("limit", "Строк в списке", 1, 10, 1, 5), toggle("health", "Показывать здоровье", true));
        hud("memory", toggle("percent", "Только проценты", false));
        hud("biome", toggle("title", "Слово «Биом»", true));
        hud("gameTime", toggle("day", "Номер дня", true));
        hud("session", toggle("seconds", "Секунды", true));
        hud("light", toggle("max", "Показывать максимум", true));
        hud("server", toggle("title", "Слово «Сервер»", true));
        hud("xp", toggle("percent", "Проценты", true));
        add("waypoints", slider("size", "Размер метки", 0.6f, 1.8f, 0.1f, 1f),
                toggle("distance", "Расстояние", true),
                toggle("edge", "Указатель у края экрана", true));
        add("hitMarker", color(), slider("size", "Размер", 2, 10, 1, 4));
        add("killEffect", slider("count", "Количество искр", 10, 100, 5, 40),
                new Setting("color", "Цвет", Type.COLOR, 0, COLORS.length - 1, 1, 5, COLORS));
        add("ambient", choice("type", "Вид", 1, "Снег", "Лепестки", "Светлячки", "Листья", "Бабочки",
                        "Звездопад", "Пузыри", "Густой снег", "Метель", "Дождь", "Пепел", "Туман",
                        "Пыльная буря", "Золотые искры"),
                slider("density", "Плотность", 1, 8, 1, 2),
                slider("radius", "Радиус вокруг", 3, 16, 1, 8),
                choice("vibe", "Вайб", 0, "Нет", "Зима"),
                slider("snow", "Зима: густота снега", 1, 8, 1, 5),
                toggle("cover", "Зима: снег на земле", true),
                slider("snowDepth", "Зима: глубина снега", 0.5f, 2f, 0.1f, 1f),
                toggle("coverAll", "Зима: снег на всю прорисовку", true),
                slider("coverRadius", "Зима: дальность снега (чанки)", 2, 32, 1, 8),
                toggle("tracks", "Зима: следы на снегу", true),
                toggle("creak", "Зима: скрип снега", true),
                toggle("lights", "Зима: огни гирлянд", true),
                toggle("frost", "Зима: иней по краям", true));
        add("chinaHat", color(), slider("size", "Размер", 0.35f, 1f, 0.05f, 0.6f));
        add("wings", color(), slider("size", "Размер", 0.6f, 1.6f, 0.1f, 1f));
        add("noRender", choice("fire", "Огонь на экране", 1, "Обычный", "Низкий", "Очень низкий", "Убрать"),
                slider("shield", "Опустить щит", 0f, 0.6f, 0.05f, 0.2f),
                toggle("pExplosion", "Убрать: взрывы", true),
                toggle("pSmoke", "Убрать: дым", true),
                toggle("pPoof", "Убрать: облачка", false),
                toggle("pPotion", "Убрать: зелья", false),
                toggle("pFlame", "Убрать: пламя и лаву", false),
                toggle("pWater", "Убрать: капли и воду", false),
                toggle("pCrit", "Убрать: удары игры", false),
                toggle("pTotem", "Убрать: искры тотема", false),
                toggle("pBlock", "Убрать: крошки", false),
                toggle("pMagic", "Убрать: порталы, чары", false),
                toggle("pGuardian", "Убрать: призрак стража", false),
                toggle("hurtCam", "Без тряски от урона", true),
                toggle("totem", "Без анимации тотема", false),
                toggle("weather", "Без дождя и снега", false),
                toggle("boss", "Без полосы босса", false),
                toggle("scoreboard", "Без таблицы справа", false),
                toggle("effectIcons", "Без значков эффектов", false),
                toggle("portal", "Без пелены портала", false),
                toggle("vignette", "Без затемнения краёв", false));
        add("motionBlur", slider("strength", "Сила размытия", 0.2f, 1.5f, 0.1f, 0.8f),
                choice("quality", "Качество", 1, "Низкое", "Среднее", "Высокое"));
        add("colorGrade", choice("preset", "Набор", 0, "Свои настройки", "Яркий", "Тёплый", "Холодный", "Кино", "Чёрно-белый", "Неон"),
                slider("vibrance", "Вибрантность", -1f, 1f, 0.05f, 0f),
                slider("saturation", "Насыщенность", 0f, 2f, 0.05f, 1f),
                slider("contrast", "Контраст", 0.5f, 1.6f, 0.05f, 1f),
                slider("gamma", "Гамма", 0.5f, 2f, 0.05f, 1f),
                slider("temperature", "Температура", -1f, 1f, 0.05f, 0f),
                slider("tint", "Оттенок", -1f, 1f, 0.05f, 0f));
        add("deadEffect",
                slider("rise", "Время подъёма, с", 0.5f, 4f, 0.1f, 1.6f),
                slider("height", "Высота подъёма", 1f, 10f, 0.5f, 4f),
                slider("speed", "Скорость улёта", 5f, 200f, 5f, 60f),
                toggle("look", "Смотреть вниз на тело", true));
        add("altManager", toggle("button", "Кнопка в главном меню", true));
        add("shulkerView", toggle("inventory", "В инвентаре (сетка у курсора)", true),
                toggle("ground", "На земле (панель над шалкером)", true),
                slider("range", "Дальность, блоков", 3f, 24f, 1f, 12f),
                slider("size", "Размер панели", 0.5f, 1.5f, 0.05f, 0.8f));
        add("prediction", color(),
                choice("style", "Вид линии", 0, "Лента", "Пунктир", "Комета"),
                slider("width", "Толщина", 0.03f, 0.3f, 0.01f, 0.09f),
                toggle("landing", "Метка, куда упадёт", true),
                toggle("entities", "Красным, если попадёт в существо", true),
                toggle("arrows", "Луки и арбалеты", true),
                toggle("tridents", "Трезубец", true));
        add("handFx", choice("mode", "Режим", 2, "Nothing", "Заливка", "Шейдер", "Зеркало", "Заливка+шейдер"),
                choice("pattern", "Узор шейдера", 0, "Магма", "Плазма", "Вихрь"), color(),
                slider("strength", "Сила заливки", 0.2f, 1f, 0.05f, 0.85f),
                slider("speed", "Скорость узора", 0.2f, 3f, 0.1f, 1f),
                slider("glowBlur", "Глоу: размытие, px", 0f, 40f, 1f, 12f),
                slider("glowBright", "Глоу: яркость", 0f, 3f, 0.1f, 1.2f),
                slider("innerGlow", "Глоу: внутреннее свечение", 0f, 1f, 0.05f, 0.5f),
                slider("outline", "Обводка: толщина, px", 0f, 8f, 0.5f, 2f),
                toggle("trail", "Шлейф", true),
                slider("fade", "Шлейф: скорость затухания", 0.5f, 10f, 0.5f, 3f),
                slider("lift", "Шлейф: подъём", 0f, 1f, 0.05f, 0.3f),
                slider("sway", "Шлейф: качание", 0f, 1f, 0.05f, 0.3f),
                slider("camTrail", "Шлейф камеры", 0f, 2f, 0.1f, 1f),
                slider("turb", "Шлейф: турбулентность", 0f, 1f, 0.05f, 0.4f),
                slider("flicker", "Шлейф: мерцание", 0f, 1f, 0.05f, 0.2f));
        add("handShader", choice("pattern", "Узор", 0, "Магма", "Плазма", "Вихрь"),
                choice("part", "Где", 0, "Заливка", "Обводка", "Оба"), color(),
                slider("strength", "Сила заливки", 0.2f, 1f, 0.05f, 0.9f),
                slider("thickness", "Толщина обводки", 1f, 6f, 0.5f, 2.5f),
                slider("speed", "Скорость узора", 0.2f, 3f, 0.1f, 1f));
        add("blockOverlay", choice("mode", "Режим", 0, BlockPattern.names()), color(),
                slider("alpha", "Непрозрачность", 0.1f, 0.9f, 0.05f, 0.45f),
                slider("speed", "Скорость узора", 0.2f, 3f, 0.1f, 1f));
        add("aspectRatio", choice("ratio", "Формат", 1, AspectMath.names()));
        add("customModels", choice("model", "Модель", 0, ModelList.names()),
                choice("who", "Кому", 1, "Только мне", "Мне и друзьям"));
        add("customSword", choice("model", "Меч", 0, ModelList.swordNames()),
                choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("size", "Размер модели", 0.4f, 2.5f, 0.05f, 1f),
                toggle("editor", "Нарисовать свой меч", false));
        add("capes", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("swing", "Развевание", 0f, 2f, 0.1f, 1f));
        add("knives", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("size", "Размер ножа", 0.5f, 2f, 0.05f, 1f));
        add("cars", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                toggle("spin", "Колёса крутятся", true),
                slider("size", "Размер машины", 0.6f, 2f, 0.05f, 1.3f));
        add("wings", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("size", "Размер крыльев", 0.5f, 1.8f, 0.05f, 1f),
                slider("flap", "Взмахи", 0f, 2f, 0.1f, 1f));
        add("hats", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("size", "Размер", 0.6f, 1.6f, 0.05f, 1f));
        add("pets", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                choice("side", "Сторона", 0, "Слева", "Справа"),
                slider("size", "Размер питомца", 0.4f, 1.6f, 0.05f, 0.9f));
        add("mswords", choice("who", "Кому", 1, "Только мне", "Мне и друзьям"),
                slider("size", "Размер оружия", 0.4f, 1.8f, 0.05f, 0.85f));
        add("playerEmotes",
                choice("s1", "Слот 1", 0, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s2", "Слот 2", 1, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s3", "Слот 3", 2, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s4", "Слот 4", 3, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s5", "Слот 5", 4, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s6", "Слот 6", 5, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s7", "Слот 7", 6, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                choice("s8", "Слот 8", 7, "Wave", "Dance", "Cheer", "Bow", "Clap", "Salute", "Flex", "Spin", "Shrug", "Facepalm", "Пусто"),
                toggle("thirdPerson", "Вид от 3-го лица на время эмоции", true));
        add("creamyKey", choice("style", "Звук", 0, "Кремовый", "Глубокий", "Звонкий"),
                slider("volume", "Громкость", 0f, 1f, 0.05f, 0.5f),
                toggle("keys", "Клавиатура", true),
                toggle("mouse", "Мышь", true),
                toggle("release", "Звук при отпускании", false),
                toggle("menus", "Звучит и в меню", true));
        add("emotes", slider("duration", "Длительность, с", 2f, 15f, 1f, 5f),
                toggle("stop", "Прерывать при движении", false));
        add("keysFix", toggle("reset", "Сбросить клавиши игры", false));
        add("customInventory", choice("style", "Стиль", 0, "Ликвид гласс", "Цвет", "Картинка"),
                color(),
                slider("opacity", "Плотность", 0.2f, 1f, 0.05f, 0.7f),
                choice("slots", "Ячейки", 0, "Круглые", "Квадрат", "Без фона"),
                toggle("folder", "Папка с картинкой", false));
        add("deathSound", choice("sound", "Звук", 0, "New Tank (Carti)", "Wasted (GTA)"),
                slider("volume", "Громкость", 0.1f, 1f, 0.1f, 1f));
        add("sounds", choice("hit", "Обычный удар", 1, SoundList.names()),
                choice("crit", "Критический удар", 4, SoundList.names()),
                slider("volume", "Громкость", 0.1f, 1f, 0.1f, 0.7f),
                slider("pitch", "Высота тона", 0.5f, 1.6f, 0.1f, 1f),
                toggle("vary", "Разная высота", true));
        add("fakePlayer", toggle("skin", "Мой скин", true),
                toggle("gear", "Мои вещи и броня", true),
                toggle("sound", "Звуки удара", true),
                toggle("info", "Урон и здоровье", true));
        add("swing", choice("view", "Анимация", 0, "Плавный взмах", "Укол", "Вращение", "Удар сверху",
                        "Отведение"),
                slider("power", "Сила движения", 0.3f, 1.5f, 0.1f, 1f));
        add("attackRing", color(), slider("radius", "Радиус", 6, 20, 1, 10),
                slider("thickness", "Толщина", 1, 3, 1, 2));
        hud("reach", toggle("dot", "Точка слева", true));
        add("pet", color(), slider("size", "Размер", 0.6f, 2f, 0.1f, 1f));
        add("targetEsp", choice("view", "Стиль", 0, "Призраки", "Круг", "Квадрат", "Разряд", "Молнии", "Души", "Скобы", "Звёзды", "Цепи", "Стрижи", "Железная пыль", "Рой", "Нимб", "Волны", "Трещины", "Лепестки"),
                choice("palette", "Набор цветов", 0, "По здоровью", "Голубой", "Розовый", "Фиолетовый",
                        "Мятный", "Закат", "Океан", "Золото", "Радуга", "Свой цвет"),
                color(), slider("size", "Размер", 0.6f, 1.6f, 0.1f, 1f),
                slider("speed", "Скорость", 0.4f, 2f, 0.1f, 1f),
                slider("hold", "После удара, сек", 0, 6, 0.5f, 3),
                toggle("players", "Игроки", true),
                toggle("mobs", "Мобы", true));
        add("tntTimer", slider("range", "Дальность", 8, 96, 4, 48), slider("size", "Размер", 0.6f, 2f, 0.1f, 1f),
                toggle("bar", "Полоска", true));
        add("hitRange", color(), slider("radius", "Радиус, блоков", 2f, 6f, 0.25f, 3f),
                slider("range", "Дальность показа", 8, 64, 4, 32),
                toggle("self", "Круг под тобой", false));
        add("customHitBox", color(), slider("width", "Толщина", 1, 6, 1, 2),
                slider("range", "Дальность", 8, 64, 4, 32),
                toggle("eye", "Линия глаз", false),
                toggle("players", "Игроки", true),
                toggle("animals", "Животные", true),
                toggle("hostile", "Враждебные мобы", false));
        add("shaderEsp", choice("view", "Вид", 0, "Огонь", "Каркас", "Стекло"), color(),
                slider("range", "Дальность", 8, 64, 4, 32),
                toggle("halo", "Нимб над головой", true),
                toggle("players", "Игроки", true),
                toggle("mobs", "Мобы", false));
        add("smoothF5", slider("speed", "Скорость", 0.5f, 2f, 0.1f, 1f));
        hud("cooldowns", toggle("bar", "Полоска", true));
        add("bowCharge", color(), toggle("text", "Проценты", true));
        add("arrowTrail", color(), slider("size", "Размер", 0.3f, 2f, 0.1f, 0.8f),
                slider("density", "Длина следа", 1, 12, 1, 5));
        add("critEffect", choice("view", "Фигура", 2, "Кольцо", "Двойное", "Звезда", "Сердце", "Квадрат",
                        "Шестигранник", "Цветок", "Солнце"),
                // по умолчанию оранжевый, чтобы крит выделялся среди обычных ударов
                new Setting("color", "Цвет", Type.COLOR, 0, COLORS.length - 1, 1, 5, COLORS),
                slider("radius", "Размах", 0.4f, 2f, 0.1f, 1f),
                slider("count", "Искры", 4, 40, 2, 16),
                toggle("outline", "Подсветка цели", true),
                toggle("text", "Надпись КРИТ!", true),
                toggle("flash", "Вспышка по краям", true),
                slider("strength", "Яркость вспышки", 0.05f, 0.6f, 0.05f, 0.25f),
                toggle("sound", "Звук", false));
        add("damageNumbers", color(), slider("size", "Размер", 0.8f, 2f, 0.1f, 1.2f),
                slider("life", "Время на экране, сек", 0.6f, 2.5f, 0.1f, 1.2f));
        add("landRing", color(), slider("radius", "Радиус", 0.6f, 2.5f, 0.1f, 1.2f),
                slider("height", "Мин. высота, блоков", 0.5f, 6f, 0.5f, 1f));
        add("footsteps", color(), slider("size", "Размер следа", 0.3f, 1.5f, 0.1f, 0.7f),
                slider("stride", "Длина шага", 0.6f, 2f, 0.1f, 1.1f));
        add("speedLines", color(), slider("threshold", "Порог, блоков в сек", 4f, 20f, 0.5f, 7f),
                slider("count", "Количество линий", 12, 80, 4, 36),
                slider("strength", "Яркость", 0.1f, 1f, 0.05f, 0.5f));
        add("itemPopup", color(), slider("time", "Время на экране, сек", 0.8f, 4f, 0.2f, 1.8f),
                toggle("icon", "Значок предмета", true));
        add("levelUp", color(), toggle("glow", "Кольцо света", true));
        hud("pickupLog", slider("time", "Время на экране, сек", 2, 10, 1, 4));
        extend("pickupLog", slider("rows", "Строк", 1, 8, 1, 4));
        hud("elytraHud", toggle("always", "Показывать и на земле", false));
        hud("freeSlots", toggle("dot", "Точка слева", true));
        hud("netherCoords", toggle("dot", "Точка слева", true));
        hud("dayCycle", toggle("dot", "Точка слева", true));
        hud("saturation", toggle("dot", "Точка слева", true));
        add("alerts", color(), toggle("food", "Голод", true),
                slider("foodLevel", "Порог голода", 4, 16, 1, 8),
                toggle("bag", "Полный инвентарь", true),
                toggle("elytra", "Прочность элитр", true),
                toggle("night", "Скоро ночь", true),
                choice("pause", "Перерыв", 0, "Выкл", "30 мин", "1 час", "2 часа"));
        add("zoom", slider("strength", "Сила приближения", 1.5f, 8f, 0.5f, 4f),
                toggle("smooth", "Плавно", true));
        add("cinema", slider("size", "Высота полос", 8, 50, 1, 22));
        add("colorFilter", color(), slider("strength", "Сила оттенка", 0.02f, 0.3f, 0.02f, 0.08f));
        add("damageFlash", color(), slider("size", "Ширина", 10, 70, 2, 34),
                slider("strength", "Яркость", 0.2f, 0.9f, 0.05f, 0.55f));

        add("freeLook", choice("mode", "Клавиша", 0, "Удерживать", "Переключать"),
                choice("view", "Вид камеры", 0, "Сзади", "Как есть"));
        add("friend", toggle("edit", "Список друзей", false), toggle("tag", "Буква F у ника", true),
                choice("color", "Цвет буквы F", 0, "Зелёный", "Золотой", "Голубой", "Розовый"));
        add("autoCommand", toggle("edit", "Команда", false),
                choice("mode", "Когда вводить", 0, "При входе", "По таймеру", "Вход и таймер"),
                slider("delay", "Задержка после входа, с", 1, 30, 1, 3),
                slider("interval", "Интервал таймера, с", 5, 600, 5, 60),
                toggle("send", "Ввести сейчас", false));
        add("customMenu", choice("theme", "Цвет меню", 6,
                        "Фиолет", "Синий", "Розовый", "Зелёный", "Графит", "Свой", "Чёрное стекло"),
                palette("custom", "Свой цвет меню"),
                slider("size", "Размер меню", 0.85f, 1.1f, 0.05f, 1f),
                slider("veil", "Затемнение фона", 0f, 1f, 0.05f, 0.72f),
                choice("tileFill", "Заливка функций", 0, "Нет", "Тёмная", "Акцент", "Фиолет", "Синий", "Розовый",
                        "Зелёный", "Золотой", "Красный"),
                slider("tileAlpha", "Яркость заливки", 0.05f, 0.9f, 0.05f, 0.35f),
                choice("tileOn", "Цвет включённых", 0, "Акцент", "Фиолет", "Синий", "Розовый", "Зелёный", "Золотой",
                        "Красный", "Белый"),
                slider("opacity", "Плотность карточек", 0.3f, 1f, 0.05f, 0.84f),
                slider("round", "Скругление", 0.3f, 1.6f, 0.1f, 1f),
                toggle("border", "Обводка карточек", true),
                toggle("hudBlack", "HUD в стиле чёрного стекла", true),
                toggle("glow", "Свет за курсором", true),
                slider("glowSize", "Размер света", 40f, 200f, 10f, 110f),
                slider("glowPower", "Яркость света", 0.5f, 4f, 0.5f, 2f),
                toggle("btnAnim", "Анимация кнопок", true),
                slider("btnTilt", "Наклон кнопок (весы)", 0f, 2.5f, 0.1f, 1f),
                toggle("btnSound", "Звук наведения", true),
                slider("btnVol", "Громкость звука кнопок", 0f, 1f, 0.05f, 0.3f));

        add("sky", choice("preset", "Тема неба", 0,
                        "Фиолетовая", "Закат", "Сакура", "Аврора", "Космос", "Свой"),
                palette("custom", "Свой цвет неба"),
                toggle("shimmer", "Перелив цвета", false),
                choice("pattern", "Узор неба", 0, SkyPattern.NAMES),
                slider("strength", "Яркость узора", 0.2f, 1f, 0.05f, 0.85f),
                slider("drift", "Скорость дрейфа", 0f, 1f, 0.05f, 0.15f));
        add("clouds", choice("preset", "Цвет облаков", 1,
                "Белые", "Розовые", "Лиловые", "Золотые", "Тёмные", "Свой"),
                palette("custom", "Свой цвет облаков"));
        add("stars", slider("brightness", "Яркость звёзд", 0.1f, 1f, 0.05f, 0.6f));
        add("dayTime", choice("mode", "Режим", 0, "Стоит на месте", "Идёт время"),
                choice("preset", "Время", 6, "Рассвет", "Утро", "Полдень", "Закат", "Ночь", "Полночь", "Свой час"),
                slider("hour", "Свой час", 0, 23.75f, 0.25f, 18),
                slider("speed", "Скорость хода", 0.5f, 20f, 0.5f, 4f));

        add("crosshair", color(), slider("length", "Длина", 1, 10, 1, 3),
                slider("gap", "Отступ", 0, 8, 1, 3), slider("thickness", "Толщина", 1, 3, 1, 1),
                toggle("dot", "Точка в центре", true),
                choice("style", "Форма", 0, "Крест", "Т-образный", "Диагональный", "Только точка",
                        "Круг", "Квадрат", "Уголки", "Галочка"),
                toggle("outline", "Чёрная обводка", false),
                toggle("dynamic", "Расширяется на ходу", false));
        add("hitParticles", slider("count", "Количество", 4, 60, 1, 18),
                slider("power", "Разлёт", 0.1f, 1f, 0.05f, 0.35f),
                color(), toggle("blocks", "И по блокам", true));
        add("trail", color(), slider("size", "Размер", 0.4f, 2f, 0.1f, 1f),
                slider("density", "Длина следа", 1, 5, 1, 1),
                slider("height", "Высота следа", 0f, 1.8f, 0.05f, 0.15f));
        add("jumpRing", color(), slider("radius", "Радиус", 0.4f, 2f, 0.1f, 0.8f));
        add("aura", color(), slider("radius", "Радиус", 0.4f, 1.5f, 0.1f, 0.7f),
                slider("speed", "Скорость", 0.1f, 1f, 0.05f, 0.35f),
                slider("size", "Размер", 0.3f, 1.5f, 0.1f, 0.6f),
                slider("count", "Огоньков", 1, 6, 1, 2),
                slider("height", "Высота", 0f, 2f, 0.05f, 0.2f));
        add("blockOutline", color(), slider("alpha", "Непрозрачность", 0.2f, 1f, 0.05f, 1f));
    }

    static {
        // «Вид» стоит в начале настроек; первый вариант повторяет прежний облик
        for (String feature : new String[]{"fps", "coords", "armor", "effects", "ping", "clock", "speed",
                "direction", "keys", "cps", "mouse", "item", "watermark", "targetHud", "hitCounter",
                "deathMarker", "supplies", "memory", "biome",
                "gameTime", "session", "light", "server", "xp", "pickupLog", "elytraHud", "freeSlots",
                "netherCoords", "dayCycle", "saturation", "cooldowns", "reach", "betterNear"}) {
            first(feature, choice("style", "Стиль блока", 0,
                    "Стекло", "Плотный", "Цветной", "С полоской", "Без фона"));
        }
        first("targetHud", choice("view", "Вид панели", 0, "Стандарт", "Компактный", "С процентом"));
        first("island", choice("view", "Вид", 0, "Классика", "Только время", "Время и FPS", "Всё сразу"));
        first("hotbar", choice("view", "Вид", 0, "Капсула", "Раздельный", "Подчёркивание", "Без фона"));
        first("hitMarker", choice("view", "Вид", 0, "Крестик", "Плюс", "Круг", "Ромб"));
        first("aura", choice("view", "Вид", 0, "Орбита", "Два кольца", "Спираль", "Нимб", "Атом",
                "Кристаллы", "Бабочки"));
        first("jumpRing", choice("view", "Фигура", 0, "Кольцо", "Двойное", "Звезда", "Сердце", "Квадрат",
                "Шестигранник", "Цветок", "Солнце"));
        first("landRing", choice("view", "Фигура", 0, "Кольцо", "Двойное", "Звезда", "Сердце", "Квадрат",
                "Шестигранник", "Цветок", "Солнце"));
        first("trail", choice("view", "Вид", 0, "Линия", "Две дорожки", "Спираль", "Волна", "Три нити",
                "Косичка"));
        first("damageNumbers", choice("view", "Анимация", 0, "Всплывают", "Падают дугой", "На месте"));
        first("speedLines", choice("view", "Вид", 0, "Штрихи", "Толстые", "Точки"));
        first("hitParticles", choice("anim", "Вид эффекта", 0, "Огоньки", "Звёзды", "Кольца", "Сердечки",
                "Молнии", "Осколки", "Бабочки", "Кубики"));
        first("killEffect", choice("anim", "Вид эффекта", 6, "Столб света", "Взрыв", "Спираль", "Молния",
                "Фейерверк", "Бабочки", "Дух"));
        first("chinaHat", choice("view", "Модель", 0, "Конус", "Нимб", "Корона", "Ушки", "Рожки", "Колпак"));
        first("wings", choice("view", "Модель", 0, "Перья", "Бабочка", "Дракон", "Кристаллы"));
        first("pet", choice("view", "Модель", 0, "Огонёк", "Бабочка", "Кристалл", "Куб", "Призрак"));
        first("footsteps", choice("view", "Вид", 0, "Овалы", "Лапки", "Звёзды", "Сердечки", "Круги"));
    }

    private Settings() {}

    /** Добавляет настройку в начало списка функции. */
    private static void first(String feature, Setting s) {
        Setting full = new Setting(feature + "." + s.key(), s.name(), s.type(),
                s.min(), s.max(), s.step(), s.def(), s.options());
        List<Setting> list = BY_FEATURE.get(feature);
        if (list == null || BY_KEY.containsKey(full.key())) {
            throw new IllegalStateException("Настройка " + full.key());
        }
        list.add(0, full);
        BY_KEY.put(full.key(), full);
    }

    private static Setting slider(String key, String name, float min, float max, float step, float def) {
        return new Setting(key, name, Type.SLIDER, min, max, step, def, null);
    }

    private static Setting toggle(String key, String name, boolean def) {
        return new Setting(key, name, Type.SWITCH, 0, 1, 1, def ? 1 : 0, null);
    }

    private static Setting choice(String key, String name, int def, String... options) {
        return new Setting(key, name, Type.CHOICE, 0, options.length - 1, 1, def, options);
    }

    private static Setting palette(String key, String name) {
        return new Setting(key, name, Type.PALETTE, 0, 1, 1, 0, null);
    }

    private static Setting color() {
        return new Setting("color", "Цвет", Type.COLOR, 0, COLORS.length - 1, 1, 0, COLORS);
    }

    /** У всех блоков HUD есть общие настройки стекла. */
    /** Как hud, но с несколькими своими настройками. */
    private static void hudMany(String feature, Setting... own) {
        List<Setting> all = new ArrayList<>(List.of(color(), slider("tint", "Насыщенность стекла", 0f, 0.6f, 0.05f, 0.1f),
                slider("radius", "Скругление", 0, 10, 1, 8)));
        all.addAll(List.of(own));
        all.add(slider("dim", "Затемнение стекла", 0f, 0.6f, 0.02f, 0.28f));
        all.add(textColorChoice());
        all.add(toggle("shadow", "Тень текста", true));
        all.add(toggle("glow", "Свечение вокруг", false));
        add(feature, all.toArray(new Setting[0]));
    }

    private static void hud(String feature, Setting own) {
        add(feature, color(), slider("tint", "Насыщенность стекла", 0f, 0.6f, 0.05f, 0.1f),
                slider("radius", "Скругление", 0, 10, 1, 8), own,
                slider("dim", "Затемнение стекла", 0f, 0.6f, 0.02f, 0.28f),
                textColorChoice(),
                toggle("shadow", "Тень текста", true),
                toggle("glow", "Свечение вокруг", false));
    }

    private static Setting textColorChoice() {
        return choice("text", "Цвет текста", 0, "Авто", "Как стекло", "Жёлтый", "Мятный", "Розовый");
    }

    private static void add(String feature, Setting... settings) {
        List<Setting> list = new ArrayList<>();
        for (Setting s : settings) {
            Setting full = new Setting(feature + "." + s.key(), s.name(), s.type(),
                    s.min(), s.max(), s.step(), s.def(), s.options());
            list.add(full);
            BY_KEY.put(full.key(), full);
        }
        BY_FEATURE.put(feature, list);
    }

    private static void extend(String feature, Setting... extra) {
        List<Setting> list = BY_FEATURE.get(feature);
        for (Setting s : extra) {
            Setting full = new Setting(feature + "." + s.key(), s.name(), s.type(),
                    s.min(), s.max(), s.step(), s.def(), s.options());
            list.add(full);
            BY_KEY.put(full.key(), full);
        }
    }

    public static List<Setting> of(String feature) {
        // плитки Cosmetics (cape_0, knife_2, car_1, emote_3) делят настройки своей категории
        if (feature.startsWith("cape_")) feature = "capes";
        else if (feature.startsWith("knife_")) feature = "knives";
        else if (feature.startsWith("car_")) feature = "cars";
        else if (feature.startsWith("wing_")) feature = "wings";
        else if (feature.startsWith("hat_")) feature = "hats";
        else if (feature.startsWith("pet_")) feature = "pets";
        else if (feature.startsWith("msword_")) feature = "mswords";
        else if (feature.startsWith("emote_")) feature = "emotes";
        return BY_FEATURE.getOrDefault(feature, List.of());
    }

    public static float get(String key) {
        Setting s = BY_KEY.get(key);
        if (s == null) return 0f; // неизвестная настройка не должна ронять игру
        Float saved = AnonVisual.config.values.get(key);
        if (saved == null || !Float.isFinite(saved)) return s.def();
        return Math.max(s.min(), Math.min(s.max(), saved));
    }

    public static int getInt(String key) {
        return Math.round(get(key));
    }

    public static boolean on(String key) {
        return get(key) > 0.5f;
    }

    public static void set(String key, float value) {
        AnonVisual.config.values.put(key, value);
    }

    public static void reset(String feature) {
        for (Setting s : of(feature)) AnonVisual.config.values.remove(s.key());
        AnonVisual.config.customColors.remove(feature);
    }

    /** Свой цвет функции или общий цвет оформления. */
    public static int color(String feature) {
        int index = getInt(feature + ".color");
        if (index == 0) return AnonVisual.config.accentColor();
        if (index == CUSTOM) {
            return AnonVisual.config.customColors.getOrDefault(feature, AnonVisual.config.accentColor()) & 0xFFFFFF;
        }
        if (index == RAINBOW) {
            // радуга: полный круг оттенков за 6 секунд
            return MathHelper.hsvToRgb(System.currentTimeMillis() % 6000 / 6000f, 0.6f, 1f) & 0xFFFFFF;
        }
        return Config.ACCENTS[index - 1];
    }

    /** Цвет текста функции в формате ARGB. */
    public static int textColor(String feature) {
        return 0xFF000000 | switch (getInt(feature + ".text")) {
            case 1 -> Theme.readable(color(feature));
            case 2 -> Theme.readable(0xFFE27C);
            case 3 -> Theme.readable(0x7CFFC4);
            case 4 -> Theme.readable(0xFF9CCB);
            default -> Theme.text();
        };
    }
}
