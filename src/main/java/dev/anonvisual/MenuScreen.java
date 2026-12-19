package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

public class MenuScreen extends Screen {
    private record Toggle(String id, String name, String info, BooleanSupplier get, Runnable flip) {
        @Override
        public String name() {
            return Names.en(id, name);
        }
    }

    // размеры считаются под экран в layout(): макет вытянут по пропорциям 16:9
    private static int W = 760;
    private static int H = 428;
    // левая панель, центр (категории и функции) и правая панель настроек
    private static int SB_X = 14, SB_Y = 70, SB_W = 118, SB_H = H - 70 - 14;
    private static int CT_X = 140, CT_W = 299;
    private static int CAT_Y = 70, CAT_H = 66;
    private static int FN_Y = 144, FN_H = 270;
    private static int RP_X = 447, RP_Y = 70, RP_W = 299, RP_H = H - 70 - 14;
    private static final int SEARCH_X = 235, SEARCH_W = 200;
    private static int COLS = 3, TILE_H = 70, TILE_GAP = 6;
    private static int TILE_W = 90, ROWS_VIS = 3, TAB_W = 31;
    // прокрутка каждой вкладки запоминается до выхода из игры
    private static final int[] listScroll = new int[24]; // 9 вкладок Visual, страницы Models и CustomMenu
    private static final int SET_ROW = 34;
    private static final int VISIBLE = 6;
    private static final int THEME_W = 50;
    private static final String[] TABS = {"HUD", "Инфо", "Ввод", "Бой", "Мир", "Экран", "Небо", "Цели", "UI"};
    private static int tab = 0; // вкладка запоминается до выхода из игры
    private static int section = 0; // боковая вкладка: 0 Visual, 1 Models, 2 CustomMenu
    private static final String[] SECTIONS = {"Главная", "Models", "CustomMenu", "Friend", "Cosmetics"};
    // функции с 3D-моделями: они же остались и в своих вкладках Visual
    private static final String[] MODEL_IDS = {"customModels", "customSword", "chinaHat", "wings"};

    private final Config c = AnonVisual.config;
    private final List<List<Toggle>> pages = withExtras(List.of(
            List.of(
                    new Toggle("island", "Верхняя плашка", "Название и время; меню из неё",
                            () -> c.island, () -> c.island = !c.island),
                    new Toggle("fps", "Счётчик FPS", "Показывает кадры в секунду",
                            () -> c.fps, () -> c.fps = !c.fps),
                    new Toggle("coords", "Координаты", "Твоя позиция в мире: X, Y, Z",
                            () -> c.coords, () -> c.coords = !c.coords),
                    new Toggle("armor", "Броня", "Надетая броня и её прочность",
                            () -> c.armor, () -> c.armor = !c.armor),
                    new Toggle("effects", "Эффекты зелий", "Активные эффекты и их время",
                            () -> c.effects, () -> c.effects = !c.effects)),
            List.of(
                    new Toggle("ping", "Пинг", "Задержка связи с сервером",
                            () -> c.ping, () -> c.ping = !c.ping),
                    new Toggle("clock", "Часы", "Настоящее время на компьютере",
                            () -> c.clock, () -> c.clock = !c.clock),
                    new Toggle("speed", "Скорость", "Скорость движения по земле",
                            () -> c.speed, () -> c.speed = !c.speed),
                    new Toggle("direction", "Направление", "В какую сторону света смотришь",
                            () -> c.direction, () -> c.direction = !c.direction)),
            List.of(
                    new Toggle("keys", "Клавиши на экране", "Подсвечивает W, A, S, D и пробел",
                            () -> c.keys, () -> c.keys = !c.keys),
                    new Toggle("cps", "Счётчик CPS", "Клики за секунду: ЛКМ и ПКМ",
                            () -> c.cps, () -> c.cps = !c.cps),
                    new Toggle("mouse", "Кнопки мыши", "Подсвечивает ЛКМ и ПКМ",
                            () -> c.mouse, () -> c.mouse = !c.mouse),
                    new Toggle("item", "Предмет в руке", "Прочность или количество",
                            () -> c.item, () -> c.item = !c.item)),
            List.of(
                    new Toggle("crosshair", "Свой прицел", "Прицел в цвет оформления",
                            () -> c.crosshair, () -> c.crosshair = !c.crosshair),
                    new Toggle("hitParticles", "Эффект удара", "Вспышка при ударе по мобу и блоку",
                            () -> c.hitParticles, () -> c.hitParticles = !c.hitParticles)),
            List.of(
                    new Toggle("trail", "След за игроком", "Цветной след, когда ты идёшь",
                            () -> c.trail, () -> c.trail = !c.trail),
                    new Toggle("jumpRing", "Круг при прыжке", "Цветное кольцо под ногами",
                            () -> c.jumpRing, () -> c.jumpRing = !c.jumpRing),
                    new Toggle("aura", "Аура", "Огни кружат вокруг тебя",
                            () -> c.aura, () -> c.aura = !c.aura),
                    new Toggle("blockOutline", "Подсветка блока", "Цветной контур блока под прицелом",
                            () -> c.blockOutline, () -> c.blockOutline = !c.blockOutline)),
            List.of(
                    new Toggle("watermark", "Водяной знак", "Плашка с названием AnonVisual",
                            () -> c.watermark, () -> c.watermark = !c.watermark),
                    new Toggle("vignette", "Виньетка", "Цветное свечение по краям",
                            () -> c.vignette, () -> c.vignette = !c.vignette),
                    new Toggle("lowHealth", "Мало здоровья", "Красные края при низком HP",
                            () -> c.lowHealth, () -> c.lowHealth = !c.lowHealth),
                    new Toggle("durability", "Прочность", "Предупредит о скорой поломке",
                            () -> c.durability, () -> c.durability = !c.durability)),
            List.of(
                    new Toggle("sky", "Своё небо", "Цвет, узоры: облака, туманность, сияние",
                            () -> c.sky, () -> c.sky = !c.sky),
                    new Toggle("clouds", "Цвет облаков", "Перекрашивает облака",
                            () -> c.clouds, () -> c.clouds = !c.clouds),
                    new Toggle("stars", "Звёзды", "Звёзды даже днём",
                            () -> c.stars, () -> c.stars = !c.stars),
                    new Toggle("dayTime", "Время суток", "Своё время: стоит на месте или идёт быстрее, видно только тебе",
                            () -> c.dayTime, () -> c.dayTime = !c.dayTime)),
            List.of(
                    new Toggle("targetHud", "Инфо о цели", "Здоровье и броня под прицелом",
                            () -> c.targetHud, () -> c.targetHud = !c.targetHud),
                    new Toggle("hitCounter", "Серия ударов", "Удары подряд по одной цели",
                            () -> c.hitCounter, () -> c.hitCounter = !c.hitCounter),
                    new Toggle("deathMarker", "Метка смерти", "Где ты погиб в этот раз",
                            () -> c.deathMarker, () -> c.deathMarker = !c.deathMarker)),
            List.of(
                    new Toggle("hotbar", "Стеклянный хотбар", "Прозрачная капсула с номерами",
                            () -> c.hotbar, () -> c.hotbar = !c.hotbar),
                    new Toggle("hotbarAnim", "Анимация ячеек", "Жидкое переключение слотов",
                            () -> c.hotbarAnim, () -> c.hotbarAnim = !c.hotbarAnim),
                    new Toggle("optimization", "Optimization", "Больше FPS после закрытия меню",
                            () -> c.optimization, () -> c.optimization = !c.optimization),
                    new Toggle("hands", "Руки и предметы", "Размер, положение и наклон",
                            () -> c.hands, () -> c.hands = !c.hands))));

    // состояние анимаций
    private final Map<String, Float> anims = new HashMap<>();
    private final List<Toggle> models = buildModels();
    private final List<Toggle> customMenu = List.of(new Toggle("customMenu", "CustomMenu",
            "Цвет, размер и вид самого меню", () -> true, () -> select(this.customMenu.get(0))));
    /** Вкладки Visual без функций, которые живут на странице Models. */
    private final List<List<Toggle>> shownPages = withoutModels();
    private final List<Toggle> friend = List.of(new Toggle("friend", "Friend",
            "Ники друзей: рядом с ником в игре стоит буква F", () -> true, () -> select(this.friend.get(0))));
    private static final String[] COS_TABS = {"Плащи", "Ножи", "Машины", "Эмоции", "Крылья", "Шляпы", "Питомцы", "Мечи"};
    private static int cosTab = 0;
    private float cosPos = cosTab;
    private final List<List<Toggle>> cosmetics = buildCosmetics();
    private float sectionPos = section;
    private long last = System.nanoTime();
    private float dt;
    private float open = 0; // 0 = плашка, 1 = меню
    private boolean closing;
    private float closeOpen, closeW, closeH, closeDrop; // что было на экране в начале закрытия
    private float tabPos = tab;
    private float pageTime = 0;
    private float listPos = listScroll[idx()];
    private int slideDir = 1;
    private float settingsTime = 1;
    private float sliderX, sliderW;
    private Toggle selected;
    private static final net.minecraft.util.Identifier AVATAR =
            net.minecraft.util.Identifier.of("anonvisual", "textures/gui/avatar.png");
    private String query = ""; // строка поиска функций
    private boolean searchFocus;
    private boolean waitingKey; // ждём клавишу для выбранной функции
    private int scroll = 0;
    private float scrollPos = 0;

    private Settings.Setting slider;
    private ColorPicker picker;
    private float pickerAnim = 0;
    private int pickerDrag = 0; // 1 = квадрат, 2 = полоса оттенков

    // разметка палитры относительно панели
    private static final int SV_X = 16, SV_Y = 36, SV_W = 220, SV_H = 112;
    private static final int HUE_Y = 156, HUE_W = 288, HUE_H = 10;
    private static final int[] QUICK = {0xFFFFFF, 0xFF5C6C, 0xFF9F43, 0xFFD93D, 0x7CFF6B, 0x2ED9A5,
            0x35D0FF, 0x4B7BFF, 0x8B7CFF, 0xC56CF0, 0xFF6FB5, 0x1B1E2B};
    private String dragging;
    private int dragDX, dragDY;

    private static MenuScreen catalog;

    /** Добавляет дополнительные функции в конец своих вкладок. */
    private static List<List<Toggle>> withExtras(List<List<Toggle>> base) {
        List<List<Toggle>> result = new ArrayList<>();
        for (int i = 0; i < base.size(); i++) {
            List<Toggle> page = new ArrayList<>(base.get(i));
            for (Extras.Feature f : Extras.ALL) {
                if (f.tab() == i) {
                    page.add(new Toggle(f.id(), f.name(), f.info(),
                            () -> Extras.on(f.id()), () -> Extras.flip(f.id())));
                }
            }
            result.add(page);
        }
        return result;
    }

    /** Названия включённых функций для блока «Список функций». */
    public static List<String> enabledNames() {
        if (catalog == null) catalog = new MenuScreen();
        List<String> names = new ArrayList<>();
        for (List<Toggle> page : catalog.pages) {
            for (Toggle t : page) {
                if (!t.id().equals("moduleList") && t.get().getAsBoolean()) names.add(t.name());
            }
        }
        return names;
    }

    private static Toggle find(String id) {
        if (catalog == null) catalog = new MenuScreen();
        for (List<Toggle> page : catalog.pages) {
            for (Toggle t : page) {
                if (t.id().equals(id)) return t;
            }
        }
        for (List<Toggle> page : catalog.cosmetics) {
            for (Toggle t : page) {
                if (t.id().equals(id)) return t;
            }
        }
        return null;
    }

    /** Переключает функцию по клавише и возвращает сообщение для игрока. */
    static String toggleById(String id) {
        Toggle t = find(id);
        if (t == null) return null;
        t.flip().run();
        return t.name() + (t.get().getAsBoolean() ? ": включено" : ": выключено");
    }

    static String nameById(String id) {
        Toggle t = find(id);
        return t == null ? id : t.name();
    }

    public MenuScreen() {
        super(Text.literal("AnonVisual"));
    }

    /** Раскладка меню под размер окна. */
    private void layout() {
        float size = Settings.get("customMenu.size");
        W = Math.min(Math.round(760 * size), width - 8);
        H = Math.min(Math.round(428 * size), height - 6);
        SB_X = 14;
        SB_Y = 70;
        SB_W = 118;
        SB_H = H - SB_Y - 14;
        CT_X = SB_X + SB_W + 8;
        int rest = W - 2 * SB_X - SB_W - 16;
        CT_W = rest / 2;
        RP_W = rest - CT_W;
        RP_X = CT_X + CT_W + 8;
        RP_Y = SB_Y;
        RP_H = SB_H;
        CAT_Y = SB_Y;
        CAT_H = 54;
        FN_Y = CAT_Y;
        FN_H = SB_H;
        // функции — строчки; во вкладке Cosmetics остаются квадратные плитки с картинками
        boolean grid = section == 4;
        COLS = grid ? 3 : 1;
        TILE_H = grid ? 70 : 32;
        TILE_GAP = grid ? 6 : 4;
        TILE_W = (CT_W - 16 - (COLS - 1) * TILE_GAP) / COLS;
        ROWS_VIS = Math.max(1, (FN_H - 30) / (TILE_H + TILE_GAP));
        TAB_W = (CT_W - 12) / 9;
    }

    @Override
    protected void init() {
        layout();
        if (section == 2 && selected == null) select(customMenu.get(0));
        if (section == 3 && selected == null) select(friend.get(0));
        if (section == 4 && selected == null) select(cosmetics.get(cosTab).get(0));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Плавно ведёт значение к цели независимо от FPS. */
    private float approach(float value, float target, float speed) {
        return value + (target - value) * (1 - (float) Math.exp(-speed * dt));
    }

    private float anim(String key, float target, float speed) {
        float value = approach(anims.getOrDefault(key, target), target, speed);
        anims.put(key, value);
        return value;
    }

    private static float easeOut(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private void text(DrawContext context, String s, int x, int y, int rgb, float alpha) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        if (a < 8) return; // почти прозрачный текст Minecraft рисует непрозрачным
        // базовые цвета меню подстраиваются под тему
        int themed = rgb == 0xFFFFFF ? Theme.text() : rgb == 0xC4C8DA ? Theme.subText() : rgb;
        context.drawText(textRenderer, ui(s), x, y, a << 24 | themed, false);
    }

    private static final net.minecraft.text.Style UI_STYLE = net.minecraft.text.Style.EMPTY
            .withFont(net.minecraft.util.Identifier.of("anonvisual", "ui"));

    /** Ширина строки фирменным шрифтом. */
    private int fw(String s) {
        return textRenderer.getWidth(ui(s));
    }

    private Text ui(String s) {
        return Text.literal(s).setStyle(UI_STYLE);
    }

    /** Текст фирменным шрифтом визуалов (Montserrat). */
    private void ftext(DrawContext context, String s, int x, int y, int rgb, float alpha) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        if (a < 8) return;
        int themed = rgb == 0xFFFFFF ? Theme.text() : rgb == 0xC4C8DA ? Theme.subText() : rgb;
        context.drawText(textRenderer, ui(s), x, y, a << 24 | themed, false);
    }

    private void fcentered(DrawContext context, String s, int x, int w, int y, int rgb, float alpha) {
        ftext(context, s, x + (w - textRenderer.getWidth(ui(s))) / 2, y, rgb, alpha);
    }

    private void fbig(DrawContext context, String s, int x, int y, float scale, int rgb, float alpha) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1f);
        ftext(context, s, 0, 0, rgb, alpha);
        context.getMatrices().pop();
    }

    /** Обрезает строку так, чтобы она с этим шрифтом влезла в ширину. */
    private String fit(String s, int width) {
        while (s.length() > 1 && textRenderer.getWidth(ui(s)) > width) s = s.substring(0, s.length() - 1);
        return s;
    }

    private void centered(DrawContext context, String s, int x, int w, int y, int rgb, float alpha) {
        text(context, s, x + (w - fw(s)) / 2, y, rgb, alpha);
    }

    private void drawSwitch(DrawContext context, int x, int y, float on, int accent, float alpha) {
        Glass.fill(context, x, y, 26, 13, 6.5f, Theme.overlay(), 0.18f * alpha);
        Glass.fill(context, x, y, 26, 13, 6.5f, accent, on * alpha);
        // во время движения кружок слегка вытягивается
        float stretch = 4 * on * (1 - on) * 4;
        Glass.fill(context, x + 1.5f + on * (13 - stretch), y + 1.5f, 10 + stretch, 10, 5, 0xFFFFFF, alpha);
    }

    /** Контур куба, значок категорий. */
    private void cubeIcon(DrawContext context, int x, int y, int s, int color, float alpha) {
        int h = s / 2;
        Glass.fill(context, x + 1, y + 2, s - 2, s - 2, 3, color, 0.9f * alpha);
        Glass.fill(context, x + 3, y + 4, s - 6, s - 6, 2, body(), 0.95f * alpha);
        Glass.fill(context, x + h - 1, y + h - 1, 3, 3, 1.5f, color, alpha);
    }

    /** Звезда: ромб поверх квадрата, повёрнутого на 45 градусов. */
    private void starIcon(DrawContext context, int x, int y, int s, int color, float alpha) {
        float c0 = s / 2f;
        Glass.fill(context, x + c0 - 1.5f, y, 3, s, 1.5f, color, alpha);
        Glass.fill(context, x, y + c0 - 1.5f, s, 3, 1.5f, color, alpha);
        Glass.fill(context, x + 2.5f, y + 2.5f, s - 5, s - 5, 3, color, 0.85f * alpha);
    }

    private int body() {
        return menuBody();
    }

    /** Тёмная карточка с тонкой фиолетовой обводкой, как в макете. */
    private void card(DrawContext context, float x, float y, float w, float h, float r, float a, float glow) {
        r = Math.max(1, r * Settings.get("customMenu.round"));
        float border = Settings.on("customMenu.border") ? 1f : 0f;
        boolean bg = blackGlass();
        // у чёрного стекла обводка светлая и тонкая, а карточки полупрозрачные: через них видно размытие
        Glass.fill(context, x, y, w, h, r, bg ? 0xFFFFFF : c.accentColor(),
                (bg ? 0.12f + 0.3f * glow : 0.32f + 0.5f * glow) * a * border);
        float in = border > 0 ? 1 : 0;
        Glass.fill(context, x + in, y + in, w - 2 * in, h - 2 * in, Math.max(1, r - in), body(),
                (bg ? Math.min(0.5f, Settings.get("customMenu.opacity") * 0.6f) : Settings.get("customMenu.opacity")) * a);
    }

    private int pickerX() {
        return (width - 320) / 2;
    }

    private int pickerY() {
        return Math.max(2, (height - 232) / 2);
    }

    private float glowX = -1, glowY = -1;

    private int accentColor() {
        return AnonVisual.config.accentColor();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        layout();
        long now = System.nanoTime();
        dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        BtnFx.frame(dt);
        // открытие идёт по времени, поэтому одинаково при любом FPS
        float duration = new float[]{0.7f, 0.48f, 0.3f}[Settings.getInt("island.speed")];
        if (closing) {
            open = Math.max(0, open - dt / (duration * 0.75f));
        } else {
            open = Math.min(1, open + dt / duration);
        }
        pageTime += dt;
        tabPos = approach(tabPos, tab, 18);
        sectionPos = approach(sectionPos, section, 18);
        cosPos = approach(cosPos, cosTab, 18);
        settingsTime += dt;

        int x = left();
        int y = top();

        if (slider != null && selected != null && selected.id().equals("hands")) {
            renderHandPreview(context);
            return;
        }

        Glass.capture(context);
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400); // меню поверх предметов в HUD

        // форма стекла: от капсулы вверху до панели меню
        float kw = closing ? IslandAnim.closing(closeW, open, closeOpen) : IslandAnim.width(open);
        float kh = closing ? IslandAnim.closing(closeH, open, closeOpen) : IslandAnim.height(open);
        float kd = closing ? IslandAnim.closing(closeDrop, open, closeOpen) : IslandAnim.drop(open);
        // без плашки меню мягко вырастает из небольшой панели в центре
        int fromW = c.island ? Island.width(textRenderer) : W - 60;
        int fromH = c.island ? Island.H : H - 50;
        int fromY = c.island ? Island.Y : y + 25;
        int panelW = Math.round(IslandAnim.lerp(fromW, W, kw));
        int panelH = Math.round(IslandAnim.lerp(fromH, H, kh));
        int panelX = (width - panelW) / 2;
        int panelY = Math.round(IslandAnim.lerp(fromY, y, kd));
        float radius = IslandAnim.lerp(c.island ? Island.H / 2f : 18, 22, IslandAnim.clamp(kh));
        float tint = IslandAnim.lerp(0.1f, blackGlass() ? 0.2f : 0.06f, IslandAnim.clamp(kh));
        int winColor = c.lightTheme ? 0xDCD2FF : blackGlass() ? 0x000000 : 0x0A0420;
        int glassColor = c.island
                ? Theme.mix(Settings.color("island"), winColor, IslandAnim.clamp(kh))
                : winColor;
        // фон за меню: тёмно-фиолетовая вуаль на весь экран, как на макете
        float veil = IslandAnim.clamp(kh) * IslandAnim.clamp(kh);
        context.fillGradient(0, 0, width, height, argb(c.lightTheme ? 0xD9CCFF : Theme.mix(0x000000, menuBody(), 0.55f), Settings.get("customMenu.veil") * veil * (blackGlass() ? 0.6f : 1f)),
                argb(c.lightTheme ? 0xC4B3FF : 0x030208, Math.min(1f, Settings.get("customMenu.veil") * 1.15f) * veil * (blackGlass() ? 0.6f : 1f)));
        if (c.island || open > 0.5f) {
            Glass.panel(context, panelX, panelY, panelW, panelH, radius, glassColor, tint,
                    blackGlass() ? 0.5f + 0.1f * (1 - veil) : 0.04f + 0.24f * (1 - veil));
        } else {
            Glass.fill(context, panelX, panelY, panelW, panelH, radius, Theme.overlay(),
                    0.1f * IslandAnim.smooth(open * 2));
        }
        if (Settings.on("customMenu.glow") && kh > 0.9f && open > 0.9f) {
            // мягкий свет за курсором: плавно следует за мышью и не выходит за стекло меню
            if (glowX < 0) { glowX = mouseX; glowY = mouseY; }
            float f = Math.min(1f, dt * 12f);
            glowX += (mouseX - glowX) * f;
            glowY += (mouseY - glowY) * f;
            float rad = Settings.get("customMenu.glowSize");
            float str = Settings.get("customMenu.glowPower");
            int glowColor = c.lightTheme ? 0xFFFFFF : blackGlass() ? 0xFFFFFF : accentColor();
            context.enableScissor(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2);
            for (int i = 0; i < 7; i++) {
                float k = 1f - i / 7f;
                float r = rad * k;
                Glass.fill(context, glowX - r, glowY - r, r * 2, r * 2, r, glowColor, 0.018f * str);
            }
            context.disableScissor();
        }
        if (c.island) {
            Island.content(context, textRenderer, panelX + (panelW - fromW) / 2, panelY, fromW, IslandAnim.label(open));
        }

        float show = IslandAnim.content(open);
        if (show <= 0.01f) {
            context.getMatrices().pop();
            // закрываем после отрисовки капсулы, иначе плашка мигнула бы на один кадр
            if (closing && open <= 0) super.close();
            return;
        }
        // содержимое не выходит за края растущего стекла и чуть выезжает сверху
        context.enableScissor(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2);
        y -= Math.round((1 - show) * 10);

        pickerAnim = approach(pickerAnim, picker != null ? 1 : 0, 16);
        boolean live = picker == null && !closing;
        renderHeader(context, x, y, mouseX, mouseY, show, live);
        renderSidebar(context, x, y, mouseX, mouseY, show, live);
        renderFunctions(context, x, y, mouseX, mouseY, show, live);
        renderSettings(context, x, y, mouseX, mouseY, show, live);
        renderFlyout(context, x, y, mouseX, mouseY, show, live);
        context.disableScissor();

        if (pickerAnim > 0.01f) {
            // палитра открывается поверх меню отдельным окном
            float pa = pickerAnim * show;
            context.fill(0, 0, width, height, argb(0, 0.35f * pa));
            int px = pickerX() + Math.round((1 - pickerAnim) * 20);
            int py = pickerY();
            Glass.panel(context, px, py, 320, 232, 18, c.accentColor(), 0.1f * pa);
            if (picker != null) renderPicker(context, px, py, pa);
        }
        context.getMatrices().pop();
    }

    /** Маленькая плашка вместо меню во время настройки рук. */
    private void renderHandPreview(DrawContext context) {
        Glass.capture(context);
        int x = (width - 220) / 2;
        Glass.panel(context, x, 8, 220, 30, 12, c.accentColor(), 0.08f);
        centered(context, slider.name() + ": " + slider.format(Settings.get(slider.key())),
                x, 220, 19, 0xFFFFFF, 1f);
    }

    private void bigText(DrawContext context, String s, int x, int y, float scale, int rgb, float alpha) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1f);
        text(context, s, 0, 0, rgb, alpha);
        context.getMatrices().pop();
    }

    private void renderHeader(DrawContext context, int x, int y, int mx, int my, float alpha, boolean live) {
        int accent = c.accentColor();
        // аватарка визуалов
        Glass.fill(context, x + 6, y + 3, 56, 56, 28, accent, 0.22f * alpha);
        context.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, AVATAR, x + 10, y + 7, 0f, 0f,
                48, 48, 96, 96, 96, 96, argb(0xFFFFFF, alpha));
        fbig(context, "AnonVisual", x + 70, y + 12, 2.3f, 0xFFFFFF, alpha);
        text(context, "Modern Minecraft Visuals", x + 71, y + 36, 0xC4C8DA, alpha);

        // строка поиска по всем функциям
        int sx = x + SEARCH_X;
        boolean overSearch = live && inside(mx, my, left() + SEARCH_X, top() + 17, SEARCH_W, 26);
        float searchHover = anim("search", searchFocus ? 1 : overSearch ? 0.5f : 0, 18);
        card(context, sx, y + 17, SEARCH_W, 26, 13, alpha, searchHover);
        Glass.fill(context, sx + 10, y + 24, 9, 9, 4.5f, 0xFFFFFF, 0.8f * alpha);
        Glass.fill(context, sx + 12, y + 26, 5, 5, 2.5f, body(), alpha);
        Glass.fill(context, sx + 17, y + 32, 5, 2, 1, 0xFFFFFF, 0.8f * alpha);
        if (query.isEmpty() && !searchFocus) {
            text(context, "Поиск функций", sx + 28, y + 26, 0xC4C8DA, alpha);
        } else {
            String shown = fit(query, SEARCH_W - 44);
            text(context, shown, sx + 28, y + 26, 0xFFFFFF, alpha);
            if (searchFocus && System.currentTimeMillis() / 500 % 2 == 0) {
                Glass.fill(context, sx + 28 + fw(shown), y + 24, 1, 11, 0.5f, 0xFFFFFF, alpha);
            }
            if (!query.isEmpty()) {
                centered(context, "x", sx + SEARCH_W - 20, 14, y + 26, 0xC4C8DA, alpha);
            }
        }

        // две квадратные кнопки: «–» переключает тёмную и светлую тему, «x» закрывает меню
        boolean overTheme = live && inside(mx, my, left() + W - 76, top() + 12, 30, 30);
        float themeHover = anim("theme.btn", overTheme ? 1 : 0, 18);
        card(context, x + W - 76, y + 12, 30, 30, 9, alpha, themeHover);
        // солнце: меняет тему меню на светлую и обратно
        int sunColor = c.lightTheme ? 0xFFB020 : 0xFFFFFF;
        float cx0 = x + W - 61, cy0 = y + 27;
        Glass.fill(context, cx0 - 4, cy0 - 4, 8, 8, 4, sunColor, alpha);
        float[][] rays = {{0, -7}, {7, 0}, {0, 7}, {-7, 0}};
        for (float[] ray : rays) {
            Glass.fill(context, cx0 + ray[0] - 1, cy0 + ray[1] - 1, 2, 2, 1, sunColor, alpha);
        }
        for (int i = 0; i < 4; i++) {
            float dx = (i < 2 ? 5 : -5), dy = (i % 2 == 0 ? -5 : 5);
            Glass.fill(context, cx0 + dx - 1, cy0 + dy - 1, 2, 2, 1, sunColor, alpha);
        }
        boolean overClose = live && inside(mx, my, left() + W - 40, top() + 12, 30, 30);
        float hover = anim("close", overClose ? 1 : 0, 18);
        BtnFx.begin(context, "close", "close", x + W - 40, y + 12, 30, 30, left() + W - 40, top() + 12, overClose, mx, my, 0.12f);
        card(context, x + W - 40, y + 12, 30, 30, 9, alpha, hover);
        if (hover > 0.01f) Glass.fill(context, x + W - 39, y + 13, 28, 28, 8, 0xFF5C6C, 0.5f * hover * alpha);
        centered(context, "x", x + W - 40, 30, y + 23, 0xFFFFFF, alpha);
        BtnFx.end(context);
    }

    private void renderSidebar(DrawContext context, int x, int y, int mx, int my, float alpha, boolean live) {
        int accent = c.accentColor();
        int sx = x + SB_X;
        int sy = y + SB_Y;
        card(context, sx, sy, SB_W, SB_H, 14, alpha, 0f);
        Glass.fill(context, sx + 4, sy + 4 + sectionPos * 30, SB_W - 8, 30, 11, 0xFFFFFF, 0.55f * alpha);
        Glass.fill(context, sx + 5, sy + 5 + sectionPos * 30, SB_W - 10, 28, 10, accent, 0.9f * alpha);
        for (int i = 0; i < 5; i++) {
            int by = sy + 6 + i * 30;
            boolean over = live && inside(mx, my, left() + SB_X + 6, top() + SB_Y + 6 + i * 30, SB_W - 12, 28);
            float hover = anim("side." + i, over ? 1 : 0, 18);
            BtnFx.begin(context, "side." + i, "side", sx + 6, by, SB_W - 12, 28, left() + SB_X + 6, top() + SB_Y + 6 + i * 30, over, mx, my, 0.04f);
            if (hover > 0.01f) Glass.fill(context, sx + 6, by, SB_W - 12, 28, 10, Theme.overlay(), 0.1f * hover * alpha);
            int ix = sx + 14;
            if (i == 0) {
                Glass.fill(context, ix, by + 7, 16, 16, 8, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, ix + 4, by + 11, 8, 8, 4, 0x1B1E2B, 0.9f * alpha);
            } else if (i == 1) {
                Glass.fill(context, ix, by + 10, 11, 11, 3, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, ix + 5, by + 6, 11, 11, 3, 0xFFFFFF, 0.55f * alpha);
            } else if (i == 4) {
                Glass.fill(context, ix + 3, by + 6, 10, 10, 3, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, ix + 7, by + 3, 2, 16, 1, 0xFFFFFF, 0.6f * alpha);
                Glass.fill(context, ix, by + 9, 16, 2, 1, 0xFFFFFF, 0.6f * alpha);
            } else if (i == 3) {
                Glass.fill(context, ix + 4, by + 5, 8, 8, 4, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, ix + 1, by + 14, 14, 8, 4, 0xFFFFFF, 0.9f * alpha);
            } else {
                // три ползунка
                for (int k = 0; k < 3; k++) {
                    Glass.fill(context, ix, by + 8 + k * 5, 16, 2, 1, 0xFFFFFF, 0.6f * alpha);
                    Glass.fill(context, ix + (k == 1 ? 9 : k == 0 ? 3 : 11), by + 6 + k * 5, 4, 6, 2, 0xFFFFFF, 0.95f * alpha);
                }
            }
            ftext(context, SECTIONS[i], sx + 38, by + 11, 0xFFFFFF, alpha);
            BtnFx.end(context);
        }

        text(context, "Цвет оформления", sx + 10, sy + 160, 0xC4C8DA, alpha);
        float ring = anim("accent", c.accent, 18);
        float fx = sx + 8 + ring * 16;
        Glass.fill(context, fx, sy + 171, 16, 16, 8, Theme.overlay(), 0.9f * alpha);
        for (int i = 0; i <= Config.ACCENTS.length; i++) {
            int dx = sx + 9 + i * 16;
            int dy = sy + 172;
            if (i < Config.ACCENTS.length) {
                Glass.fill(context, dx, dy, 14, 14, 7, Config.ACCENTS[i], alpha);
            } else {
                Glass.fill(context, dx, dy, 14, 14, 7, c.customAccent, alpha);
                centered(context, "+", dx, 14, dy + 3, 0xFFFFFF, alpha);
            }
        }

        // карточка игрока
        String name = client != null && client.getSession() != null ? client.getSession().getUsername() : "Игрок";
        int py = sy + SB_H - 66;
        Glass.fill(context, sx + 6, py, SB_W - 12, 30, 10, Theme.overlay(), 0.1f * alpha);
        Glass.fill(context, sx + 11, py + 5, 20, 20, 10, accent, 0.8f * alpha);
        centered(context, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(), sx + 11, 20, py + 11, 0xFFFFFF, alpha);
        text(context, fit(name, SB_W - 50), sx + 36, py + 6, 0xFFFFFF, alpha);
        boolean inGame = client != null && client.world != null;
        Glass.fill(context, sx + 36, py + 19, 5, 5, 2.5f, inGame ? 0x4CE08A : 0x9AA0B8, alpha);
        text(context, inGame ? "В игре" : "В меню", sx + 45, py + 17, 0xC4C8DA, alpha);

        boolean over = live && inside(mx, my, left() + SB_X + 6, top() + SB_Y + SB_H - 30, SB_W - 12, 22);
        float hover = anim("editor", over ? 1 : 0, 18);
        BtnFx.begin(context, "editor", "editor", sx + 6, sy + SB_H - 30, SB_W - 12, 22, left() + SB_X + 6, top() + SB_Y + SB_H - 30, over, mx, my, 0.05f);
        Glass.fill(context, sx + 6, sy + SB_H - 30, SB_W - 12, 22, 10, accent, (0.4f + 0.3f * hover) * alpha);
        centered(context, "Редактор HUD", sx + 6, SB_W - 12, sy + SB_H - 23, 0xFFFFFF, alpha);
        BtnFx.end(context);
    }

    private void renderCategories(DrawContext context, int x, int y, float alpha) {
        int accent = c.accentColor();
        int px = x + CT_X;
        int py = y + CAT_Y;
        card(context, px, py, CT_W, CAT_H, 14, alpha, 0f);
        cubeIcon(context, px + 12, py + 7, 12, accent, alpha);
        ftext(context, "Категории", px + 30, py + 9, 0xFFFFFF, alpha);
        if (section == 4) {
            int cw = (CT_W - 12) / COS_TABS.length;
            Glass.fill(context, px + 6 + cosPos * cw, py + 24, cw, 20, 10, accent, 0.9f * alpha);
            for (int i = 0; i < COS_TABS.length; i++) {
                int tw = textRenderer.getWidth(ui(COS_TABS[i]));
                float sc = tw > cw - 2 ? (cw - 2f) / tw : 1f;
                context.getMatrices().push();
                context.getMatrices().translate(px + 6 + i * cw + (cw - tw * sc) / 2f, py + 30 + 3.5f * (1f - sc), 0);
                context.getMatrices().scale(sc, sc, 1f);
                ftext(context, COS_TABS[i], 0, 0, 0xFFFFFF, alpha);
                context.getMatrices().pop();
            }
            return;
        }
        if (section >= 1) {
            Glass.fill(context, px + 6, py + 24, CT_W - 12, 20, 10, accent, 0.75f * alpha);
            centered(context, section == 1 ? "Models: 3D-модели" : section == 3 ? "Friend: друзья" : section == 4 ? "Cosmetics" : "CustomMenu: вид меню", px, CT_W, py + 30, 0xFFFFFF, alpha);
            return;
        }
        float travel = Math.min(1, Math.abs(tab - tabPos));
        float stretch = travel * 12;
        float hx = px + 6 + tabPos * TAB_W - (slideDir > 0 ? stretch : 0);
        Glass.fill(context, hx, py + 24, TAB_W + stretch, 20, 10, accent, 0.9f * alpha);
        for (int i = 0; i < TABS.length; i++) {
            fcentered(context, TABS[i], px + 6 + i * TAB_W, TAB_W, py + 30, 0xFFFFFF, alpha);
        }
    }

    /** Номер функции под курсором или -1. */
    private int tileAt(double mx, double my) {
        int gx = left() + CT_X + 8;
        int gy = top() + FN_Y + 26;
        if (!inside(mx, my, gx, gy, CT_W - 16, FN_H - 29)) return -1;
        double rel = my - gy + listPos * (TILE_H + TILE_GAP);
        int row = (int) Math.floor(rel / (TILE_H + TILE_GAP));
        if (rel - row * (TILE_H + TILE_GAP) >= TILE_H) return -1;
        double rx = mx - gx;
        int col = (int) (rx / (TILE_W + TILE_GAP));
        if (col >= COLS || rx - col * (TILE_W + TILE_GAP) >= TILE_W) return -1;
        int i = row * COLS + col;
        return i >= 0 && i < page().size() ? i : -1;
    }

    private void renderFunctions(DrawContext context, int x, int y, int mx, int my, float alpha, boolean live) {
        int accent = c.accentColor();
        int px = x + CT_X;
        int py = y + FN_Y;
        card(context, px, py, CT_W, FN_H, 14, alpha, 0f);
        starIcon(context, px + 11, py + 7, 13, accent, alpha);
        ftext(context, "Функции · " + catName(), px + 30, py + 9, 0xFFFFFF, alpha);

        List<Toggle> list = page();
        int hovered = live ? tileAt(mx, my) : -1;
        String hint = hovered >= 0 ? list.get(hovered).info() : "ЛКМ: вкл/выкл   ПКМ: настройки";
        hint = fit(hint, CT_W - 150);
        text(context, hint, px + CT_W - 10 - fw(hint), py + 9, 0xC4C8DA, alpha);

        listPos = approach(listPos, listScroll[idx()], 18);
        int first = Math.max(0, (int) Math.floor(listPos));
        context.enableScissor(px, py + 24, px + CT_W, py + FN_H - 3);
        for (int i = 0; i < list.size(); i++) {
            int row = i / COLS;
            int col = i % COLS;
            if (row < first - 1 || row > first + ROWS_VIS) continue;
            Toggle t = list.get(i);
            float p = easeOut((pageTime - Math.max(0, row - first) * 0.05f - col * 0.025f) / 0.24f);
            // плавное появление при прокрутке: у нижнего и верхнего края плитки проявляются и чуть сдвигаются
            float relY = (row - listPos) * (TILE_H + TILE_GAP);
            float viewH = FN_H - 29;
            float edge = (TILE_H + TILE_GAP) * 1.3f;
            float fIn = Math.max(0f, Math.min(1f, (viewH - relY) / edge));
            float fTop = Math.max(0f, Math.min(1f, (relY + TILE_H) / edge));
            float vis = easeOut(Math.min(fIn, fTop));
            float a = alpha * p * vis;
            if (a < 0.02f) continue;
            int tx = px + 8 + col * (TILE_W + TILE_GAP) + Math.round((1 - p) * 24 * slideDir);
            int ty = py + 26 + Math.round(relY) + Math.round((1 - fIn) * 14);
            float hover = anim("hover." + t.id(), i == hovered ? 1 : 0, 18);
            float on = anim("on." + t.id(), t.get().getAsBoolean() ? 1 : 0, 16);
            boolean chosen = selected != null && selected.id().equals(t.id());

            BtnFx.begin(context, "tile." + t.id(), "tile", tx, ty, TILE_W, TILE_H,
                    left() + CT_X + 8 + col * (TILE_W + TILE_GAP), top() + FN_Y + 26 + relY, i == hovered, mx, my, 0.045f);
            card(context, tx, ty, TILE_W, TILE_H, 12, a, Math.max(on, hover * 0.5f));
            int fillIdx = Settings.getInt("customMenu.tileFill");
            if (fillIdx > 0) {
                Glass.fill(context, tx + 1, ty + 1, TILE_W - 2, TILE_H - 2, 11, fillColor(fillIdx, accent),
                        Settings.get("customMenu.tileAlpha") * a);
            }
            if (on > 0.01f) {
                int onColor = fillColor(Settings.getInt("customMenu.tileOn") == 0 ? 2 : Settings.getInt("customMenu.tileOn") + 2, accent);
                Glass.fill(context, tx + 1, ty + 1, TILE_W - 2, TILE_H - 2, 11, onColor, (blackGlass() ? 0.36f : 0.18f) * on * a);
                if (blackGlass()) {
                    Glass.fill(context, tx, ty, TILE_W, 1, 0.5f, onColor, 0.55f * on * a);
                    Glass.fill(context, tx, ty + TILE_H - 1, TILE_W, 1, 0.5f, onColor, 0.55f * on * a);
                }
            }
            if (chosen && section == 4) {
                Glass.fill(context, tx, ty + TILE_H - 3, TILE_W, 3, 1.5f, accent, a);
            }
            if (section != 4) {
                // строчка: название и пояснение слева, переключатель справа
                if (chosen) Glass.fill(context, tx + 3, ty + 7, 3, TILE_H - 14, 1.5f, accent, a);
                ftext(context, fit(t.name(), TILE_W - 100), tx + 14, ty + 6, on > 0.5f ? accent : 0xFFFFFF, a);
                String inf = fit(t.info(), (int) ((TILE_W - 100) / 0.7f));
                bigText(context, inf, tx + 14, ty + 19, 0.7f, 0xB4B9D0, a);
                drawSwitch(context, tx + TILE_W - 38, ty + (TILE_H - 13) / 2, on, accent, a);
                if (Binds.has(t.id())) Glass.fill(context, tx + TILE_W - 50, ty + TILE_H / 2 - 3, 6, 6, 3, 0xFFD93D, 0.9f * a);
                BtnFx.end(context);
                continue;
            }
            // английское название и русское пояснение под ним
            String name = fit(t.name(), TILE_W - 10);
            fcentered(context, name, tx, TILE_W, ty + 8 - Math.round(hover * 1.5f), on > 0.5f ? accent : 0xFFFFFF, a);
            int line = 0;
            if (section == 4) {
                // Cosmetics: вместо пояснения показываем, как это выглядит
                UiKit.Tex prev = preview(t.id());
                if (prev != null) {
                    int ih = TILE_H - 26;
                    int iw = Math.min(TILE_W - 10, Math.round(ih * 160f / 96f));
                    ih = Math.round(iw * 96f / 160f);
                    int ix = tx + (TILE_W - iw) / 2;
                    int iy = ty + 22 + (TILE_H - 26 - ih) / 2 - Math.round(hover * 1.5f);
                    float sc = 1f + 0.06f * hover;
                    int dw = Math.round(iw * sc), dh = Math.round(ih * sc);
                    context.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, prev.id(),
                            ix - (dw - iw) / 2, iy - (dh - ih) / 2, 0f, 0f, dw, dh, prev.w(), prev.h(), prev.w(), prev.h(),
                            UiKit.argb(0xFFFFFF, a));
                }
            }
            for (String part : section == 4 ? List.<String>of() : wrap(t.info(), (TILE_W - 12) / 0.7f, 3)) {
                float pw = fw(part) * 0.7f;
                bigText(context, part, Math.round(tx + (TILE_W - pw) / 2f), ty + 24 + line * 9, 0.7f, 0xB4B9D0, a);
                line++;
            }
            if (Binds.has(t.id())) {
                Glass.fill(context, tx + TILE_W - 12, ty + 5, 6, 6, 3, 0xFFD93D, 0.9f * a);
            }
            BtnFx.end(context);
        }
        context.disableScissor();

        int rows = (list.size() + COLS - 1) / COLS;
        if (rows > ROWS_VIS) {
            float track = FN_H - 34;
            float thumb = track * ROWS_VIS / rows;
            float offset = (track - thumb) * listPos / (rows - ROWS_VIS);
            Glass.fill(context, px + CT_W - 5, py + 26, 3, track, 1.5f, Theme.overlay(), 0.12f * alpha);
            Glass.fill(context, px + CT_W - 5, py + 26 + offset, 3, thumb, 1.5f, accent, alpha);
        }
    }

    private int settingTop(int y) {
        return y + RP_Y + 62;
    }

    private void renderSettings(DrawContext context, int x, int y, int mx, int my, float alpha, boolean live) {
        int accent = c.accentColor();
        int rx = x + RP_X;
        int ry = y + RP_Y;
        card(context, rx, ry, RP_W, RP_H, 14, alpha, selected != null ? 0.3f : 0f);
        if (selected == null) {
            centered(context, "Кастомизация", rx, RP_W, ry + RP_H / 2 - 12, 0xFFFFFF, alpha);
            centered(context, "ПКМ по функции", rx, RP_W, ry + RP_H / 2 + 2, 0xC4C8DA, alpha);
            return;
        }
        float a0 = alpha * easeOut(settingsTime / 0.22f);
        ftext(context, fit(selected.name(), RP_W - 60), rx + 12, ry + 10, 0xFFFFFF, a0);
        text(context, fit(selected.info(), RP_W - 20), rx + 12, ry + 22, 0xC4C8DA, a0);
        float on = anim("on." + selected.id(), selected.get().getAsBoolean() ? 1 : 0, 16);
        drawSwitch(context, rx + RP_W - 38, ry + 9, on, accent, a0);

        boolean overKey = live && inside(mx, my, left() + RP_X + 8, top() + RP_Y + 36, RP_W - 16, 16);
        float keyHover = anim("bindButton", overKey ? 1 : 0, 18);
        float glow = waitingKey ? 0.55f + 0.3f * (float) Math.sin(System.currentTimeMillis() % 1000 / 1000.0 * Math.PI * 2)
                : 0.14f + 0.12f * keyHover;
        Glass.fill(context, rx + 8, ry + 36, RP_W - 16, 16, 8, waitingKey ? accent : Theme.overlay(), glow * a0);
        String keyText = waitingKey ? "Нажми клавишу..." : Binds.has(selected.id())
                ? "Клавиша: " + Binds.label(selected.id()) : "Назначить клавишу";
        centered(context, fit(keyText, RP_W - 24), rx + 8, RP_W - 16, ry + 40, 0xFFFFFF, a0);
        Glass.fill(context, rx + 10, ry + 57, RP_W - 20, 1, 0.5f, Theme.overlay(), 0.18f * a0);

        List<Settings.Setting> list = Settings.of(selected.id());
        if (list.size() > VISIBLE) {
            float track = VISIBLE * SET_ROW - 3;
            float thumb = track * VISIBLE / list.size();
            scrollPos = approach(scrollPos, scroll, 18);
            float top = ry + 62 + (track - thumb) * scrollPos / (list.size() - VISIBLE);
            Glass.fill(context, rx + RP_W - 5, ry + 62, 3, track, 1.5f, Theme.overlay(), 0.12f * a0);
            Glass.fill(context, rx + RP_W - 5, top, 3, thumb, 1.5f, accent, a0);
        }

        int end = Math.min(list.size(), scroll + VISIBLE);
        for (int i = scroll; i < end; i++) {
            Settings.Setting s = list.get(i);
            int sx = rx + 6;
            int sy = ry + 62 + (i - scroll) * SET_ROW;
            int sw = RP_W - 14;
            float value = Settings.get(s.key());
            Glass.fill(context, sx, sy, sw, SET_ROW - 3, 9, Theme.overlay(), 0.07f * a0);
            String label = fit(s.name(), sw - 50);

            if (isAction(s.key())) {
                text(context, label, sx + 8, sy + 11, 0xFFFFFF, a0);
                String go = s.key().equals("keysFix.reset") ? "Сбросить >"
                        : s.key().equals("autoCommand.send") ? "Отправить >" : "Открыть >";
                if (s.key().equals("autoCommand.edit")) {
                    String cmd = c.autoCommand == null || c.autoCommand.isEmpty() ? "не задана" : c.autoCommand;
                    go = fit(cmd, sw - 24 - fw(label)) + " >";
                }
                text(context, go, sx + sw - 8 - fw(go), sy + 11, accent, a0);
            } else if (s.type() == Settings.Type.SWITCH) {
                text(context, label, sx + 8, sy + 11, 0xFFFFFF, a0);
                float k = anim("set." + s.key(), value, 16);
                drawSwitch(context, sx + sw - 34, sy + 9, k, accent, a0);
            } else if (s.type() == Settings.Type.COLOR || s.type() == Settings.Type.PALETTE) {
                boolean own = s.type() == Settings.Type.COLOR;
                int shown = own ? Settings.color(selected.id()) : paletteColor(selected.id());
                text(context, label, sx + 8, sy + 4, 0xFFFFFF, a0);
                Glass.fill(context, sx + 8, sy + 14, sw - 16, 14, 7, Theme.overlay(), 0.14f * a0);
                Glass.fill(context, sx + 12, sy + 16, 10, 10, 5, shown, a0);
                centered(context, own ? s.format(value) : "Палитра", sx + 24, sw - 40, sy + 17, 0xFFFFFF, a0);
            } else if (s.type() == Settings.Type.CHOICE) {
                text(context, label, sx + 8, sy + 4, 0xFFFFFF, a0);
                Glass.fill(context, sx + 8, sy + 14, sw - 16, 14, 7, accent, 0.45f * a0);
                centered(context, fit(s.format(value), sw - 24), sx + 8, sw - 16, sy + 17, 0xFFFFFF, a0);
            } else {
                text(context, fit(s.name(), sw - 60), sx + 8, sy + 4, 0xFFFFFF, a0);
                String shown = s.format(value);
                text(context, shown, sx + sw - 8 - fw(shown), sy + 4, 0xC4C8DA, a0);
                float k = anim("set." + s.key(), (value - s.min()) / (s.max() - s.min()), 25);
                int tw = sw - 16;
                Glass.fill(context, sx + 8, sy + 19, tw, 4, 2, Theme.overlay(), 0.2f * a0);
                Glass.fill(context, sx + 8, sy + 19, Math.max(4, tw * k), 4, 2, accent, a0);
                Glass.fill(context, sx + 8 + tw * k - 4, sy + 17, 8, 8, 4, 0xFFFFFF, a0);
            }
        }

        boolean over = live && ddSetting == null && inside(mx, my, left() + RP_X + 8, top() + RP_Y + RP_H - 22, RP_W - 16, 16);
        float hover = anim("resetFeature", over ? 1 : 0, 18);
        Glass.fill(context, rx + 8, ry + RP_H - 22, RP_W - 16, 16, 8, Theme.overlay(), (0.11f + 0.11f * hover) * a0);
        centered(context, "Сбросить настройки", rx + 8, RP_W - 16, ry + RP_H - 18, 0xFFFFFF, a0);
        renderDropdown(context, rx, ry, mx, my, a0, live);
    }

    private static boolean isAction(String key) {
        return key.equals("customSword.editor") || key.equals("customInventory.folder") || key.equals("keysFix.reset")
                || key.equals("friend.edit") || key.equals("autoCommand.edit") || key.equals("autoCommand.send");
    }

    private static int paletteColor(String feature) {
        if (feature.equals("customMenu")) return c0().customColors.getOrDefault("customMenu", 0x6A3CD0);
        return feature.equals("sky") ? Sky.customSky() : Sky.customClouds();
    }

    private static Config c0() {
        return AnonVisual.config;
    }

    /** Цвет карточек меню по выбранной теме CustomMenu. */
    /** Тёмный ликвид-гласс: почти чёрное прозрачное стекло с размытием и светлой кромкой, как на iPhone. */
    private boolean blackGlass() {
        return !c.lightTheme && Settings.getInt("customMenu.theme") == 6;
    }

    private int menuBody() {
        if (c.lightTheme) return 0xEDE6FF;
        return switch (Settings.getInt("customMenu.theme")) {
            case 1 -> 0x0A1A3A;
            case 2 -> 0x2E0A24;
            case 3 -> 0x0A2A1E;
            case 4 -> 0x15151B;
            case 5 -> Theme.mix(0x000000, c.customColors.getOrDefault("customMenu", 0x6A3CD0), 0.28f);
            case 6 -> 0x050507;
            default -> 0x120A30;
        };
    }

    /** Цвета заливки плиток: 1 тёмная, 2 акцент, 3.. цветные. */
    private static int fillColor(int idx, int accent) {
        return switch (idx) {
            case 1 -> 0x08060F;
            case 2 -> accent;
            case 3 -> 0x6A3CD0;
            case 4 -> 0x2F6BFF;
            case 5 -> 0xFF4FA3;
            case 6 -> 0x2FD08A;
            case 7 -> 0xFFB347;
            case 8 -> 0xFF4D5E;
            default -> 0xFFFFFF;
        };
    }

    private static int argb(int rgb, float alpha) {
        return Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | rgb;
    }

    private void renderPicker(DrawContext context, int x, int y, float alpha) {
        Glass.fill(context, x + 12, y + 9, 18, 18, 9, Theme.overlay(), 0.14f * alpha);
        centered(context, "<", x + 12, 18, y + 14, 0xFFFFFF, alpha);
        text(context, picker.title, x + 38, y + 14, 0xFFFFFF, alpha);

        // квадрат: вправо растёт насыщенность, вниз падает яркость
        for (int i = 0; i < SV_W; i++) {
            int top = ColorPicker.rgb(picker.hue, i / (SV_W - 1f), 1f);
            context.fillGradient(x + SV_X + i, y + SV_Y, x + SV_X + i + 1, y + SV_Y + SV_H,
                    argb(top, alpha), argb(0, alpha));
        }
        // полоса оттенков
        for (int i = 0; i < HUE_W; i++) {
            context.fill(x + SV_X + i, y + HUE_Y, x + SV_X + i + 1, y + HUE_Y + HUE_H,
                    argb(ColorPicker.rgb(i / (float) HUE_W, 0.9f, 1f), alpha));
        }

        // указатели
        float cx = x + SV_X + picker.saturation * (SV_W - 1);
        float cy = y + SV_Y + (1 - picker.value) * (SV_H - 1);
        Glass.fill(context, cx - 6, cy - 6, 12, 12, 6, 0x000000, 0.5f * alpha);
        Glass.fill(context, cx - 5, cy - 5, 10, 10, 5, 0xFFFFFF, alpha);
        Glass.fill(context, cx - 3.5f, cy - 3.5f, 7, 7, 3.5f, picker.rgb(), alpha);
        float hx = x + SV_X + picker.hue * (HUE_W - 1);
        Glass.fill(context, hx - 4, y + HUE_Y - 3, 8, HUE_H + 6, 4, 0x000000, 0.5f * alpha);
        Glass.fill(context, hx - 3, y + HUE_Y - 2, 6, HUE_H + 4, 3, 0xFFFFFF, alpha);

        // образец и код цвета; в режимах «Общий» и «Радуга» показывается действующий цвет
        int current = picker.feature != null ? Settings.color(picker.feature) : picker.rgb();
        Glass.fill(context, x + 248, y + SV_Y, 56, 56, 12, current, alpha);
        centered(context, String.format("#%06X", current), x + 248, 56, y + SV_Y + 64, 0xFFFFFF, alpha);

        for (int i = 0; i < QUICK.length; i++) {
            Glass.fill(context, x + 15 + i * 24, y + 175, 20, 20, 10, Theme.overlay(), 0.35f * alpha);
            Glass.fill(context, x + 17 + i * 24, y + 177, 16, 16, 8, QUICK[i], alpha);
        }

        if (picker.feature != null) {
            int mode = Settings.getInt(picker.feature + ".color");
            String[] names = {"Общий цвет", "Радуга"};
            for (int i = 0; i < 2; i++) {
                boolean active = mode == (i == 0 ? 0 : Settings.RAINBOW);
                int bx = x + 12 + i * 150;
                Glass.fill(context, bx, y + 206, 146, 18, 9, active ? c.accentColor() : Theme.overlay(),
                        (active ? 0.75f : 0.11f) * alpha);
                centered(context, names[i], bx, 146, y + 211, 0xFFFFFF, alpha);
            }
        } else {
            centered(context, "Выбери оттенок или готовый цвет", x, 320, y + 211, 0xC4C8DA, alpha);
        }
    }

    private void openAccentPicker() {
        picker = new ColorPicker("Общий цвет", null, c.accentColor(), rgb -> {
            c.customAccent = rgb;
            c.accent = Config.ACCENTS.length;
        });
        pickerAnim = 0;
    }

    private void openFeaturePicker(Settings.Setting setting) {
        String id = selected.id();
        if (setting.type() == Settings.Type.COLOR) {
            picker = new ColorPicker(selected.name() + ": цвет", id, Settings.color(id), rgb -> {
                c.customColors.put(id, rgb);
                Settings.set(id + ".color", Settings.CUSTOM);
            });
        } else {
            // небо и облака: выбор в палитре включает тему «Свой»
            picker = new ColorPicker(setting.name(), null, paletteColor(id), rgb -> {
                c.customColors.put(id, rgb);
                List<Settings.Setting> own = Settings.of(id);
                Settings.set(id + ".preset", own.get(0).max());
            });
        }
        pickerAnim = 0;
    }

    private void closePicker() {
        picker = null;
        pickerDrag = 0;
        pageTime = 0;
    }

    private void dragPicker(double mx, double my) {
        float u = (float) (mx - pickerX() - SV_X);
        if (pickerDrag == 1) {
            picker.saturation = Math.max(0, Math.min(1, u / (SV_W - 1)));
            picker.value = 1 - Math.max(0, Math.min(1, (float) (my - pickerY() - SV_Y) / (SV_H - 1)));
        } else {
            picker.hue = Math.max(0, Math.min(1, u / (HUE_W - 1))) * 0.999f;
        }
        picker.apply();
    }

    private void clickPicker(double mx, double my, int button, int x, int y) {
        if (button == 1 || (button == 0 && inside(mx, my, x + 12, y + 9, 18, 18))) {
            closePicker();
            return;
        }
        if (button != 0) return;
        if (inside(mx, my, x + SV_X, y + SV_Y, SV_W, SV_H)) {
            pickerDrag = 1;
            dragPicker(mx, my);
        } else if (inside(mx, my, x + SV_X, y + HUE_Y - 3, HUE_W, HUE_H + 6)) {
            pickerDrag = 2;
            dragPicker(mx, my);
        } else {
            for (int i = 0; i < QUICK.length; i++) {
                if (inside(mx, my, x + 15 + i * 24, y + 175, 20, 20)) picker.choose(QUICK[i]);
            }
            if (picker.feature != null) {
                for (int i = 0; i < 2; i++) {
                    if (inside(mx, my, x + 12 + i * 150, y + 206, 146, 18)) {
                        Settings.set(picker.feature + ".color", i == 0 ? 0 : Settings.RAINBOW);
                    }
                }
            }
        }
    }

    private int idx() {
        return section == 1 ? 9 : section == 2 ? 10 : section == 3 ? 11 : section == 4 ? 12 + cosTab : tab;
    }

    private List<Toggle> page() {
        if (!query.isEmpty()) return searchResults();
        return section == 1 ? models : section == 2 ? customMenu : section == 3 ? friend : section == 4 ? cosmetics.get(cosTab) : shownPages.get(tab);
    }

    /** Разбивает пояснение на строки по ширине, лишнее заменяет многоточием. */
    private List<String> wrap(String text, float width, int maxLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        String[] words = text.split(" ");
        for (int i = 0; i < words.length; i++) {
            String next = cur.length() == 0 ? words[i] : cur + " " + words[i];
            if (fw(next) <= width || cur.length() == 0) {
                cur = new StringBuilder(next);
            } else {
                lines.add(cur.toString());
                cur = new StringBuilder(words[i]);
                if (lines.size() == maxLines) break;
            }
        }
        if (lines.size() < maxLines && cur.length() > 0) lines.add(cur.toString());
        if (lines.size() == maxLines) {
            String last = lines.get(maxLines - 1);
            boolean cut = !String.join(" ", lines).equals(text);
            if (cut) lines.set(maxLines - 1, fit(last, (int) width - 6) + "…");
        }
        return lines;
    }

    private List<Toggle> searchResults() {
        String q = query.toLowerCase(java.util.Locale.ROOT);
        List<Toggle> found = new ArrayList<>();
        for (List<Toggle> list : shownPages) {
            for (Toggle t : list) {
                if (t.name().toLowerCase(java.util.Locale.ROOT).contains(q)
                        || t.info().toLowerCase(java.util.Locale.ROOT).contains(q)
                        || t.id().toLowerCase(java.util.Locale.ROOT).contains(q)) found.add(t);
            }
        }
        for (List<Toggle> list : cosmetics) {
            for (Toggle t : list) {
                if (t.name().toLowerCase(java.util.Locale.ROOT).contains(q)
                        || t.info().toLowerCase(java.util.Locale.ROOT).contains(q)) found.add(t);
            }
        }
        for (Toggle t : models) {
            if ((t.name().toLowerCase(java.util.Locale.ROOT).contains(q)
                    || t.info().toLowerCase(java.util.Locale.ROOT).contains(q)) && !found.contains(t)) found.add(t);
        }
        return found;
    }

    private void setQuery(String text) {
        query = text;
        listScroll[idx()] = 0;
        listPos = 0;
        pageTime = 0;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocus && !closing && chr >= 32 && chr != 127 && query.length() < 24) {
            setQuery(query + chr);
            return true;
        }
        // просто начни печатать, и поиск откроется сам
        if (!searchFocus && !closing && !waitingKey && picker == null && slider == null && !ddOpen
                && Character.isLetterOrDigit(chr) && query.length() < 24) {
            searchFocus = true;
            setQuery(query + chr);
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private List<Toggle> buildModels() {
        List<Toggle> list = new ArrayList<>();
        for (String id : MODEL_IDS) {
            for (List<Toggle> page : pages) {
                for (Toggle t : page) {
                    if (t.id().equals(id)) list.add(t);
                }
            }
        }
        return list;
    }

    private static List<Toggle> cosTiles(String key, String idPrefix, String cat, String[] names, String[] infos) {
        List<Toggle> list = new ArrayList<>();
        for (int k = 0; k < names.length; k++) {
            final int n = k;
            list.add(new Toggle(idPrefix + k, names[k], infos[k], () -> Cosmetics.sel(cat) == n,
                    () -> Cosmetics.pick(cat, n)));
        }
        return list;
    }

    private static List<List<Toggle>> buildCosmetics() {
        List<List<Toggle>> r = new ArrayList<>();
        r.add(cosTiles("cape", "cape_", "capes", Cosmetics.CAPE_NAMES, Cosmetics.CAPE_INFO));
        r.add(cosTiles("knife", "knife_", "knives", Cosmetics.KNIFE_NAMES, Cosmetics.KNIFE_INFO));
        r.add(cosTiles("car", "car_", "cars", Cosmetics.CAR_NAMES, Cosmetics.CAR_INFO));
        List<Toggle> emotes = new ArrayList<>();
        for (int k = 0; k < Cosmetics.EMOTE_NAMES.length; k++) {
            final int n = k;
            emotes.add(new Toggle("emote_" + k, Cosmetics.EMOTE_NAMES[k], Cosmetics.EMOTE_INFO[k] + " (смотри от 3-го лица, F5)",
                    () -> Emotes.current() == n, () -> {
                        Emotes.play(n);
                        net.minecraft.client.MinecraftClient.getInstance().setScreen(null);
                    }));
        }
        r.add(emotes);
        r.add(cosTiles("wing", "wing_", "wings", Cosmetics.WING_NAMES, Cosmetics.WING_INFO));
        r.add(cosTiles("hat", "hat_", "hats", Cosmetics.HAT_NAMES, Cosmetics.HAT_INFO));
        r.add(cosTiles("pet", "pet_", "pets", Cosmetics.PET_NAMES, Cosmetics.PET_INFO));
        r.add(cosTiles("msword", "msword_", "mswords", Cosmetics.MSWORD_NAMES, Cosmetics.MSWORD_INFO));
        return r;
    }

    private static final Map<String, UiKit.Tex> PREVIEWS = new HashMap<>();

    /** Картинка «как выглядит» для плитки Cosmetics (assets/anonvisual/textures/gui/cos/ID.png). */
    private static UiKit.Tex preview(String id) {
        if (PREVIEWS.containsKey(id)) return PREVIEWS.get(id);
        UiKit.Tex tex = null;
        try (java.io.InputStream in = MenuScreen.class.getResourceAsStream("/assets/anonvisual/textures/gui/cos/" + id + ".png")) {
            if (in != null) tex = UiKit.register(net.minecraft.util.Identifier.of("anonvisual", "cosprev_" + id), in);
        } catch (Exception ignored) {
        }
        PREVIEWS.put(id, tex);
        return tex;
    }

    private List<List<Toggle>> withoutModels() {
        List<String> ids = java.util.Arrays.asList(MODEL_IDS);
        List<List<Toggle>> result = new ArrayList<>();
        for (List<Toggle> page : pages) {
            List<Toggle> kept = new ArrayList<>();
            for (Toggle t : page) {
                if (!ids.contains(t.id())) kept.add(t);
            }
            result.add(kept);
        }
        return result;
    }

    // выпадающий список вариантов у настроек-выборов («виды»)
    private Settings.Setting ddSetting;
    private boolean ddOpen;
    private float ddAnim;
    private int ddScroll;
    private static final int DD_ROW = 18, DD_MAX = 7;

    /** Прямоугольник списка вариантов: {x, y, w, h, строк, вверх?} в координатах панели настроек (rx, ry). */
    private int[] ddRect(int rx, int ry) {
        if (ddSetting == null || selected == null) return null;
        List<Settings.Setting> list = Settings.of(selected.id());
        int i = -1;
        for (int k = 0; k < list.size(); k++) if (list.get(k).key().equals(ddSetting.key())) i = k;
        if (i < scroll || i >= scroll + VISIBLE) return null;
        int sy = ry + 62 + (i - scroll) * SET_ROW;
        int n = Math.min(ddSetting.options().length, DD_MAX);
        int h = n * DD_ROW + 6;
        int w = RP_W - 14 - 16;
        int px = rx + 6 + 8;
        int py = sy + 30;
        boolean up = false;
        if (py + h > ry + RP_H - 4) {
            py = sy + 12 - h;
            up = true;
        }
        return new int[]{px, py, w, h, n, up ? 1 : 0};
    }

    private void closeDropdown() {
        ddOpen = false;
    }

    private void renderDropdown(DrawContext context, int rx, int ry, int mx, int my, float alpha, boolean live) {
        ddAnim = approach(ddAnim, ddOpen ? 1f : 0f, 16);
        if (!ddOpen && ddAnim < 0.01f) ddSetting = null;
        int[] r = ddRect(rx, ry);
        if (ddSetting == null || r == null) return;
        int[] hit = ddRect(left() + RP_X, top() + RP_Y);
        float p = easeOut(ddAnim);
        int accent = c.accentColor();
        float full = r[3];
        float vis = full * p;
        float off = r[5] == 1 ? (1 - p) * 8 : -(1 - p) * 8;
        if (r[5] == 1) context.enableScissor(r[0] - 2, Math.round(r[1] + full - vis - 2), r[0] + r[2] + 2, r[1] + r[3] + 2);
        else context.enableScissor(r[0] - 2, r[1] - 2, r[0] + r[2] + 2, Math.round(r[1] + vis + 2));
        card(context, r[0], r[1] + off, r[2], r[3], 10, alpha * p, 0.3f);
        String[] opts = ddSetting.options();
        int cur = Settings.getInt(ddSetting.key());
        ddScroll = Math.max(0, Math.min(Math.max(0, opts.length - r[4]), ddScroll));
        for (int k = 0; k < r[4]; k++) {
            int idx = ddScroll + k;
            if (idx >= opts.length) break;
            float ry2 = r[1] + off + 3 + k * DD_ROW;
            boolean over = live && ddOpen && hit != null && inside(mx, my, hit[0], hit[1] + 3 + k * DD_ROW, hit[2], DD_ROW);
            float hv = anim("dd." + ddSetting.key() + "." + idx, over ? 1 : 0, 18);
            if (idx == cur) Glass.fill(context, r[0] + 3, ry2, r[2] - 6, DD_ROW - 2, 8, accent, 0.85f * alpha * p);
            else if (hv > 0.01f) Glass.fill(context, r[0] + 3, ry2, r[2] - 6, DD_ROW - 2, 8, Theme.overlay(), 0.16f * hv * alpha * p);
            fcentered(context, fit(opts[idx], r[2] - 16), r[0] + 3, r[2] - 6, Math.round(ry2) + 4, 0xFFFFFF, alpha * p);
        }
        if (opts.length > r[4]) {
            float track = r[3] - 8;
            float thumb = track * r[4] / opts.length;
            float t0 = (track - thumb) * ddScroll / (opts.length - r[4]);
            Glass.fill(context, r[0] + r[2] - 4, r[1] + off + 4 + t0, 2, thumb, 1, Theme.overlay(), 0.5f * alpha * p);
        }
        context.disableScissor();
    }

    /** Клик, пока список открыт: выбор варианта или закрытие. Всегда поглощает клик. */
    private void clickDropdown(double mx, double my, int button) {
        int[] r = ddRect(left() + RP_X, top() + RP_Y);
        closeDropdown();
        if (r == null || button != 0) return;
        if (inside(mx, my, r[0], r[1] + 3, r[2], r[4] * DD_ROW)) {
            int idx = ddScroll + (int) ((my - r[1] - 3) / DD_ROW);
            if (idx >= 0 && idx < ddSetting.options().length) {
                Settings.set(ddSetting.key(), idx);
                if (ddSetting.key().equals("sounds.hit") || ddSetting.key().equals("sounds.crit")) Sounds.play(idx);
            }
        }
    }

    private int flyOpen = -1;
    private int flyWant = -1;
    private float flyAnim;

    /** Категории раздела: показываются, когда курсор наведён на вкладку слева. */
    private static String[] categories(int sec) {
        return switch (sec) {
            case 0 -> TABS;
            case 1 -> new String[]{"3D-модели"};
            case 2 -> new String[]{"Вид меню"};
            case 3 -> new String[]{"Друзья"};
            default -> COS_TABS;
        };
    }

    private String catName() {
        return section == 0 ? TABS[tab] : section == 4 ? COS_TABS[cosTab] : categories(section)[0];
    }

    private void selectCos(int i) {
        if (i == cosTab) return;
        slideDir = i > cosTab ? 1 : -1;
        cosTab = i;
        pageTime = 0;
        listPos = listScroll[idx()];
        select(cosmetics.get(cosTab).get(0));
    }

    /** Плавно выдвигает список категорий под вкладкой, на которую нажали. */
    private void renderFlyout(DrawContext context, int x, int y, int mx, int my, float alpha, boolean live) {
        int target = live ? flyWant : -1;
        if (target >= 0 && target != flyOpen) {
            if (flyAnim > 0.05f) flyAnim = Math.min(flyAnim, 0.25f);
            flyOpen = target;
        }
        flyAnim = approach(flyAnim, target >= 0 ? 1f : 0f, 14);
        if (flyOpen < 0 || flyAnim < 0.01f) return;
        String[] cats = categories(flyOpen);
        float p = easeOut(flyAnim);
        int accent = c.accentColor();
        int w = SB_W - 8;
        int fx = x + SB_X + 4;
        int fy = y + SB_Y + 6 + flyOpen * 30 + 30;
        int full = cats.length * 22 + 10;
        float vis = full * p;
        context.enableScissor(fx - 2, fy - 2, fx + w + 2, Math.round(fy + vis + 2));
        float off = -(1 - p) * 10;
        card(context, fx, fy + off, w, full, 12, alpha * p, 0.3f);
        int current = flyOpen == 0 ? tab : flyOpen == 4 ? cosTab : 0;
        boolean isSec = flyOpen == section;
        for (int k = 0; k < cats.length; k++) {
            float ry = fy + off + 5 + k * 22;
            boolean over = live && inside(mx, my, left() + SB_X + 8, top() + SB_Y + 6 + flyOpen * 30 + 32 + k * 22, SB_W - 16, 20);
            float hv = anim("cat." + flyOpen + "." + k, over ? 1 : 0, 18);
            if (isSec && k == current) Glass.fill(context, fx + 4, ry, w - 8, 20, 9, accent, 0.9f * alpha * p);
            else if (hv > 0.01f) Glass.fill(context, fx + 4, ry, w - 8, 20, 9, Theme.overlay(), 0.14f * hv * alpha * p);
            fcentered(context, cats[k], fx + 4, w - 8, Math.round(ry) + 6, 0xFFFFFF, alpha * p * (0.75f + 0.25f * Math.max(hv, isSec && k == current ? 1 : 0)));
        }
        context.disableScissor();
    }

    private void selectTab(int next) {
        if (next == tab) return;
        slideDir = next > tab ? 1 : -1;
        tab = next;
        pageTime = 0;
        listPos = listScroll[idx()];
    }

    private void setSection(int next) {
        if (next == section) return;
        slideDir = next > section ? 1 : -1;
        section = next;
        if (next == 3) select(friend.get(0));
        if (next == 4) select(cosmetics.get(cosTab).get(0));
        if (next == 2) select(customMenu.get(0)); // настройки меню сразу открыты справа
        pageTime = 0;
        listPos = listScroll[idx()];
    }

    private void back() {
        waitingKey = false;
        slider = null;
    }

    private void moveSlider(double mx) {
        float k = (float) Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
        float raw = slider.min() + k * (slider.max() - slider.min());
        float value = slider.min() + Math.round((raw - slider.min()) / slider.step()) * slider.step();
        Settings.set(slider.key(), Math.min(slider.max(), value));
    }

    private void select(Toggle t) {
        selected = t;
        ddOpen = false;
        ddSetting = null;
        scroll = 0;
        scrollPos = 0;
        settingsTime = 0;
        waitingKey = false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (closing || open < 0.85f) return true; // пока меню движется, нажатия не принимаются
        if (waitingKey) {
            // левая и правая кнопки отменяют: без них нельзя было бы играть и пользоваться меню
            if (button >= 2) Binds.set(selected.id(), InputUtil.Type.MOUSE.createFromCode(button));
            waitingKey = false;
            return true;
        }
        if (picker != null) {
            int px = pickerX();
            int py = pickerY();
            if (inside(mx, my, px, py, 320, 232)) clickPicker(mx, my, button, px, py);
            else closePicker();
            return true;
        }
        int x = left();
        int y = top();
        if (ddOpen && ddSetting != null) {
            clickDropdown(mx, my, button);
            return true;
        }
        if (inside(mx, my, x, y, W, H)) {
            if (button == 0) clickChrome(mx, my, x, y);
            clickFunctions(mx, my, button);
            clickSettings(mx, my, button, x, y);
            return true;
        }
        if (button != 0) return false;
        for (Hud.Box box : Hud.BOXES) {
            if (box.contains(mx, my)) {
                dragging = box.id();
                dragDX = (int) mx - box.x();
                dragDY = (int) my - box.y();
                return true;
            }
        }
        return false;
    }

    /** Шапка, боковая панель и вкладки категорий. */
    private void clickChrome(double mx, double my, int x, int y) {
        if (inside(mx, my, x + W - 40, y + 12, 30, 30)) {
            close();
            return;
        }
        if (inside(mx, my, x + W - 76, y + 12, 30, 30)) {
            c.lightTheme = !c.lightTheme;
            return;
        }
        if (inside(mx, my, x + SEARCH_X, y + 17, SEARCH_W, 26)) {
            if (!query.isEmpty() && mx > x + SEARCH_X + SEARCH_W - 28) setQuery("");
            searchFocus = true;
            return;
        }
        searchFocus = false;
        if (flyOpen >= 0 && flyAnim > 0.5f) {
            String[] cats = categories(flyOpen);
            for (int k = 0; k < cats.length; k++) {
                if (inside(mx, my, x + SB_X + 8, y + SB_Y + 6 + flyOpen * 30 + 32 + k * 22, SB_W - 16, 20)) {
                    setSection(flyOpen);
                    if (flyOpen == 0) selectTab(k);
                    else if (flyOpen == 4) selectCos(k);
                    return;
                }
            }
            if (inside(mx, my, x + SB_X + 4, y + SB_Y + 6 + flyOpen * 30 + 28, SB_W - 8, cats.length * 22 + 14)) return;
        }
        for (int i = 0; i < 5; i++) {
            if (inside(mx, my, x + SB_X + 6, y + SB_Y + 6 + i * 30, SB_W - 12, 28)) {
                setSection(i);
                flyWant = flyWant == i ? -1 : i;
            }
        }
        for (int i = 0; i <= Config.ACCENTS.length; i++) {
            if (inside(mx, my, x + SB_X + 8 + i * 16, y + SB_Y + 171, 16, 16)) {
                if (i < Config.ACCENTS.length) c.accent = i;
                else openAccentPicker();
            }
        }
        if (inside(mx, my, x + SB_X + 6, y + SB_Y + SB_H - 30, SB_W - 12, 22)) client.setScreen(new HudEditorScreen());
    }

    private void clickFunctions(double mx, double my, int button) {
        int i = tileAt(mx, my);
        if (i < 0) return;
        Toggle t = page().get(i);
        if (button == 0) {
            t.flip().run();
        } else if (button == 1) {
            select(t); // ПКМ открывает настройки справа
        }
    }

    private void clickSettings(double mx, double my, int button, int x, int y) {
        if (selected == null) return;
        int rx = x + RP_X;
        int ry = y + RP_Y;
        if (!inside(mx, my, rx, ry, RP_W, RP_H)) return;
        if (inside(mx, my, rx + 8, ry + 36, RP_W - 16, 16)) {
            if (button == 0) waitingKey = true;
            if (button == 1) Binds.remove(selected.id());
            return;
        }
        if (button == 0 && inside(mx, my, rx + RP_W - 38, ry + 9, 26, 13)) {
            selected.flip().run();
            return;
        }
        if (button == 0 && inside(mx, my, rx + 8, ry + RP_H - 22, RP_W - 16, 16)) {
            Settings.reset(selected.id());
            return;
        }
        List<Settings.Setting> list = Settings.of(selected.id());
        int end = Math.min(list.size(), scroll + VISIBLE);
        for (int i = scroll; i < end; i++) {
            Settings.Setting s = list.get(i);
            if (!inside(mx, my, rx + 6, ry + 62 + (i - scroll) * SET_ROW, RP_W - 14, SET_ROW - 3)) continue;
            if (button == 0 && (s.type() == Settings.Type.COLOR || s.type() == Settings.Type.PALETTE)) {
                openFeaturePicker(s);
            } else if (s.type() == Settings.Type.CHOICE && (button == 0 || button == 1)) {
                // клик открывает список всех вариантов, выбор — кликом по нужному
                ddSetting = s;
                ddOpen = true;
                ddAnim = 0f;
                ddScroll = Math.max(0, Settings.getInt(s.key()) - 3);
            } else if (button != 0) {
                return;
            } else if (s.key().equals("keysFix.reset")) {
                KeysFix.reset(client);
            } else if (s.key().equals("friend.edit")) {
                client.setScreen(new FriendsScreen(this));
            } else if (s.key().equals("autoCommand.edit")) {
                client.setScreen(new AutoCommandScreen(this));
            } else if (s.key().equals("autoCommand.send")) {
                AutoCommand.send(client, true);
            } else if (s.key().equals("customInventory.folder")) {
                CustomInventory.openFolder();
            } else if (s.key().equals("customSword.editor")) {
                // это кнопка, а не переключатель: открывает редактор меча и сразу выбирает «Нарисованный»
                Settings.set("customSword.model", java.util.Arrays.asList(ModelList.SWORD_IDS).indexOf(ModelList.PAINT_ID));
                client.setScreen(new SwordEditorScreen(this));
            } else if (s.type() == Settings.Type.SWITCH) {
                Settings.set(s.key(), Settings.on(s.key()) ? 0 : 1);
            } else {
                slider = s;
                sliderX = rx + 14;
                sliderW = RP_W - 30;
                moveSlider(mx);
            }
            return;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (closing || waitingKey || picker != null || slider != null || vertical == 0) return false;
        int dir = (int) Math.signum(vertical);
        if (ddOpen && ddSetting != null) {
            int[] r = ddRect(left() + RP_X, top() + RP_Y);
            if (r != null && inside(mx, my, r[0], r[1], r[2], r[3])) {
                ddScroll = Math.max(0, Math.min(Math.max(0, ddSetting.options().length - r[4]), ddScroll - dir));
            } else {
                closeDropdown();
            }
            return true;
        }
        if (section == 0 && query.isEmpty() && inside(mx, my, left() + CT_X + 6, top() + FN_Y + 22, CT_W - 12, 24)) {
            selectTab(Math.max(0, Math.min(TABS.length - 1, tab - dir))); // колесо над полосой вкладок листает вкладки
            return true;
        }
        if (selected != null && inside(mx, my, left() + RP_X, top() + RP_Y, RP_W, RP_H)) {
            int max = Math.max(0, Settings.of(selected.id()).size() - VISIBLE);
            scroll = Math.max(0, Math.min(max, scroll - dir));
            return true;
        }
        if (inside(mx, my, left(), top(), W, H)) {
            int rows = (page().size() + COLS - 1) / COLS;
            int last = Math.max(0, rows - ROWS_VIS);
            listScroll[idx()] = Math.max(0, Math.min(last, listScroll[idx()] - dir));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (picker != null && pickerDrag != 0) {
            dragPicker(mx, my);
            return true;
        }
        if (slider != null) {
            moveSlider(mx);
            return true;
        }
        if (dragging == null) return false;
        int nx = Math.max(0, Math.min(width - 20, (int) mx - dragDX));
        int ny = Math.max(0, Math.min(height - 18, (int) my - dragDY));
        c.positions.put(dragging, new int[]{nx, ny});
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        slider = null;
        pickerDrag = 0;
        dragging = null;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (closing) {
            // повторный Esc закрывает сразу, не дожидаясь анимации
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) super.close();
            return true;
        }
        if (searchFocus && picker == null && !waitingKey) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!query.isEmpty()) setQuery(query.substring(0, query.length() - 1));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocus = false;
                return true;
            }
            if (keyCode != GLFW.GLFW_KEY_F3) return true; // пока печатаем, клавиши не закрывают меню
        }
        if (waitingKey) {
            if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                Binds.remove(selected.id());
            } else if (keyCode != GLFW.GLFW_KEY_ESCAPE && keyCode != GLFW.GLFW_KEY_RIGHT_SHIFT
                    && keyCode != GLFW.GLFW_KEY_F3 && keyCode >= 0) {
                // правый Shift открывает меню, F3 нужна игре
                Binds.set(selected.id(), InputUtil.fromKeyCode(keyCode, scanCode));
            }
            waitingKey = false;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && picker != null) {
            closePicker();
            return true;
        }
        boolean free = picker == null && !ddOpen && slider == null;
        if (free && keyCode == GLFW.GLFW_KEY_F && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            searchFocus = true; // Ctrl+F: поиск
            return true;
        }
        if (free && keyCode == GLFW.GLFW_KEY_ESCAPE && !query.isEmpty()) {
            setQuery(""); // первый Esc очищает поиск, второй закрывает меню
            return true;
        }
        if (free && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
            int step = keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1;
            if (section == 0 && query.isEmpty()) selectTab(Math.max(0, Math.min(TABS.length - 1, tab + step)));
            else if (section == 4) selectCos(Math.max(0, Math.min(COS_TABS.length - 1, cosTab + step)));
            return true;
        }
        if (free && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_PAGE_UP || keyCode == GLFW.GLFW_KEY_PAGE_DOWN)) {
            int dir = keyCode == GLFW.GLFW_KEY_UP ? -1 : keyCode == GLFW.GLFW_KEY_DOWN ? 1
                    : keyCode == GLFW.GLFW_KEY_PAGE_UP ? -ROWS_VIS : ROWS_VIS;
            int rows = (page().size() + COLS - 1) / COLS;
            listScroll[idx()] = Math.max(0, Math.min(Math.max(0, rows - ROWS_VIS), listScroll[idx()] + dir));
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close(); // та же клавиша закрывает меню
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Картинку для инвентаря можно просто перетащить в окно меню. */
    @Override
    public void onFilesDropped(List<java.nio.file.Path> paths) {
        if (paths.isEmpty() || client == null) return;
        String message = CustomInventory.accept(paths.get(0));
        if (client.inGameHud != null) client.inGameHud.setOverlayMessage(Text.literal(message), false);
    }

    /** Меню плавно собирается обратно в плашку и только потом закрывается. */
    @Override
    public void close() {
        if (closing) return;
        closing = true;
        waitingKey = false;
        closeOpen = open;
        closeW = IslandAnim.width(open);
        closeH = IslandAnim.height(open);
        closeDrop = IslandAnim.drop(open);
        slider = null;
        dragging = null;
        pickerDrag = 0;
    }

    @Override
    public void removed() {
        c.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
