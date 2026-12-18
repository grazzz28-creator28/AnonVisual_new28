package dev.anonvisual;

import java.util.List;

/** Список дополнительных функций. Номера вкладок: 0 HUD, 1 Инфо, 2 Ввод, 3 Бой, 4 Мир, 5 Экран. */
public final class Extras {
    public record Feature(int tab, String id, String name, String info, boolean hud) {}

    public static final List<Feature> ALL = List.of(
            new Feature(1, "betterNear", "Better Near", "Показывает игроков поблизости", true),
            new Feature(0, "supplies", "Запасы", "Тотемы, яблоки, жемчуг, стрелы", true),
            new Feature(0, "pickupLog", "Подобранные вещи", "Список: что и сколько получено", true),
            new Feature(0, "elytraHud", "Панель элитр", "Прочность, скорость и высота", true),
            new Feature(1, "freeSlots", "Свободные ячейки", "Сколько места в инвентаре", true),
            new Feature(1, "netherCoords", "Координаты Незера", "Пересчёт координат для порталов", true),
            new Feature(1, "dayCycle", "День и ночь", "Сколько осталось до смены", true),
            new Feature(1, "saturation", "Насыщение", "Скрытый запас сытости", true),
            new Feature(1, "alerts", "Умные подсказки", "Еда, инвентарь, элитры, ночь", false),
            new Feature(5, "zoom", "Приближение", "Удерживай V (меняется в управлении)", false),
            new Feature(1, "memory", "Память", "Сколько ОЗУ занимает игра", true),
            new Feature(1, "biome", "Биом", "Название местности вокруг", true),
            new Feature(1, "gameTime", "Время в мире", "День и час в Minecraft", true),
            new Feature(1, "session", "Таймер сессии", "Сколько ты уже играешь", true),
            new Feature(1, "light", "Освещённость", "Свет от блоков рядом с тобой", true),
            new Feature(1, "server", "Сервер", "Название сервера из списка", true),
            new Feature(1, "xp", "Опыт", "Уровень и прогресс до нового", true),
            new Feature(2, "freeLook", "Free Look", "Осмотр вокруг по клавише, как в F5", false),
            new Feature(2, "autoCommand", "Auto Command", "Сам вводит в чат заданную команду", false),
            new Feature(3, "hitMarker", "Маркер удара", "Крестик у прицела при атаке", false),
            new Feature(3, "killEffect", "Эффект победы", "Дух улетает вверх, когда цель погибает", false),
            new Feature(0, "cooldowns", "Перезарядка предметов", "Сколько ждать до использования", true),
            new Feature(3, "bowCharge", "Заряд лука", "Шкала натяжения под прицелом", false),
            new Feature(3, "arrowTrail", "След снарядов", "За твоими летящими стрелами", false),
            new Feature(3, "critEffect", "Эффект крита", "Анимация и цвет при крит. ударе", false),
            new Feature(3, "damageNumbers", "Цифры урона", "Всплывают над целью после удара", false),
            new Feature(4, "landRing", "Волна приземления", "Кольцо расходится после прыжка", false),
            new Feature(4, "footsteps", "Следы шагов", "Светящиеся отпечатки за тобой", false),
            new Feature(5, "speedLines", "Линии скорости", "Штрихи по краям при быстром беге", false),
            new Feature(5, "itemPopup", "Название предмета", "Стеклянная капсула при смене", false),
            new Feature(5, "levelUp", "Новый уровень", "Баннер, когда растёт опыт", false),
            new Feature(3, "tntTimer", "TNT Timer", "Время до взрыва над зажжённым динамитом", false),
            new Feature(5, "colorGrade", "Saturation", "Цветокоррекция: вибрантность, насыщенность, контраст, гамма, температура, оттенок", false),
            new Feature(5, "deadEffect", "DeadEffect", "После смерти камера плавно поднимается и быстро улетает вверх", false),
            new Feature(5, "altManager", "AltManager", "Свои ники в главном меню и быстрая смена (офлайн-аккаунты)", false),
            new Feature(5, "shulkerView", "ShulkerView", "Содержимое шалкера в инвентаре и на земле", false),
            new Feature(7, "prediction", "Prediction", "Траектория метательных предметов и место падения", false),
            new Feature(7, "hitRange", "HitRange", "Круг под игроками показывает радиус удара", false),
            new Feature(7, "customHitBox", "CustomHitBox", "Рамки хитбоксов игроков и животных", false),
            new Feature(7, "shaderEsp", "ShaderESP", "Заливка или каркас тел игроков, нимб над головой", false),
            new Feature(7, "targetEsp", "TargetESP", "Маркер на цели под прицелом", false),
            new Feature(5, "fullBright", "FullBright", "Светло везде, только в одиночной", false),
            new Feature(5, "noRender", "NoRender", "Низкий огонь и скрытие лишнего", false),
            new Feature(2, "playerEmotes", "PlayerEmotes", "Круговое меню эмоций по клавише B (ПКМ по слоту меняет эмоцию)", false),
            new Feature(5, "creamyKey", "CreamyKey", "Приятные звуки клавиатуры и мыши при нажатии", false),
            new Feature(2, "clickPearl", "ClickPearl", "Бросок эндер-перла по клавише (назначь в управлении)", false),
            new Feature(5, "smoothTab", "Плавный Tab", "Список игроков плавно выезжает", false),
            new Feature(5, "smoothChat", "Плавный чат", "Сообщения и чат появляются плавно", false),
            new Feature(5, "smoothF5", "Плавный F5", "Камера плавно отъезжает в третье лицо", false),
            new Feature(5, "itemPhysics", "Item Physic", "Предметы на земле лежат плашмя, не крутятся", false),
            new Feature(2, "autoTpAccept", "AutoTP Accept", "Сам принимает телепорт от друзей из списка Friend", false),
            new Feature(2, "sprint", "Sprint", "Бег сам, когда идёшь вперёд", false),
            new Feature(5, "motionBlur", "MotionBlur", "Размытие при повороте камеры", false),
            new Feature(5, "handFx", "Hands", "Эффекты рук: заливка, шейдер, зеркало, свечение, обводка, шлейф", false),
            new Feature(5, "handShader", "HandShader", "Узор на руках и предметах", false),
            new Feature(5, "blockOverlay", "BlockOverlay", "Заливка блока: цвет или узор", false),
            new Feature(5, "aspectRatio", "AspectRatio", "Пропорции картинки: 16:9, 4:3, 21:9...", false),
            new Feature(4, "customModels", "CustomModels", "3D-персонажи: робот, рыцарь, лис, дракон...", false),
            new Feature(8, "classicMenu", "Classic Menu", "Вернуть обычные экраны выбора режима, серверов и миров", false),
            new Feature(8, "classicSplash", "Classic Loading", "Вернуть обычную красную загрузку Mojang", false),
            new Feature(8, "keysFix", "Клавиши Minecraft", "Сбросить клавиши игры на стандартные", false),
            new Feature(8, "customInventory", "CustomInventory", "Цвет, картинка или стекло в инвентаре", false),
            new Feature(3, "deathSound", "DeathSound", "Звук после твоей смерти", false),
            new Feature(3, "sounds", "Sounds", "Свои звуки ударов и критов", false),
            new Feature(3, "fakePlayer", "FakePlayer", "Манекен для тренировки ударов", false),
            new Feature(3, "swing", "Анимации удара", "Новое движение руки при ударе", false),
            new Feature(3, "attackRing", "Шкала атаки", "Кольцо перезарядки у прицела", false),
            new Feature(1, "reach", "Дистанция удара", "Расстояние твоего последнего удара", true),
            new Feature(4, "waypoints", "Метки", "B: поставить, N: список", false),
            new Feature(4, "ambient", "Атмосфера", "Снег, бабочки, пузыри и другое", false),
            new Feature(4, "customSword", "CustomSword", "3D-мечи: кристальный, огненный, катана...", false),
            new Feature(4, "chinaHat", "Головной убор", "6 моделей, от третьего лица", false),
            new Feature(4, "wings", "Крылья", "4 модели, от третьего лица", false),
            new Feature(4, "pet", "Спутник", "Моделька летает рядом с тобой", false),
            new Feature(5, "cinema", "Кино-режим", "Чёрные полосы сверху и снизу", false),
            new Feature(5, "colorFilter", "Цветовой фильтр", "Лёгкий оттенок всего экрана", false),
            new Feature(5, "damageFlash", "Вспышка урона", "Края мигают, когда больно", false));

    private Extras() {}

    public static boolean on(String id) {
        return AnonVisual.config.extras.getOrDefault(id, false);
    }

    public static void flip(String id) {
        AnonVisual.config.extras.put(id, !on(id));
    }

    public static boolean anyHud() {
        for (Feature f : ALL) {
            if (f.hud() && on(f.id())) return true;
        }
        return false;
    }

    public static String name(String id) {
        for (Feature f : ALL) {
            if (f.id().equals(id)) return f.name();
        }
        return id;
    }
}
