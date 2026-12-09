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
    private record Toggle(String id, String name, String info, BooleanSupplier get, Runnable flip) {}

    private static final int W = 320;
    private static final int H = 254;
    private static final int ROW = 32;
    private static final int LIST_Y = 51;
    private static final int LIST_H = 4 * ROW - 2;
    // прокрутка каждой вкладки запоминается до выхода из игры
    private static final int[] listScroll = new int[10]; // 9 вкладок Visual и страница Models
    private static final int SET_ROW = 28;
    private static final int VISIBLE = 6;
    private static final int THEME_W = 58;
    private static final String[] TABS = {"HUD", "Инфо", "Ввод", "Бой", "Мир", "Экран", "Небо", "Цели", "UI"};
    private static final int TAB_W = (W - 24) / 9;
    private static int tab = 0; // вкладка запоминается до выхода из игры
    private static int section = 0; // боковая вкладка: 0 Visual, 1 Models
    private static final int RAIL_W = 54;
    private static final int RAIL_BTN = 46;
    private static final String[] SECTIONS = {"Visual", "Models"};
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
                    new Toggle("dayTime", "Время суток", "Меняет время только на экране",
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
    /** Вкладки Visual без функций, которые живут на странице Models. */
    private final List<List<Toggle>> shownPages = withoutModels();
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
    private float detail = 0; // 0 = список функций, 1 = настройки
    private Toggle selected;
    private boolean waitingKey; // ждём клавишу для выбранной функции
    private boolean showDetail;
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
        context.drawText(textRenderer, s, x, y, a << 24 | themed, false);
    }

    private void centered(DrawContext context, String s, int x, int w, int y, int rgb, float alpha) {
        text(context, s, x + (w - textRenderer.getWidth(s)) / 2, y, rgb, alpha);
    }

    private void drawSwitch(DrawContext context, int x, int y, float on, int accent, float alpha) {
        Glass.fill(context, x, y, 26, 13, 6.5f, Theme.overlay(), 0.18f * alpha);
        Glass.fill(context, x, y, 26, 13, 6.5f, accent, on * alpha);
        // во время движения кружок слегка вытягивается
        float stretch = 4 * on * (1 - on) * 4;
        Glass.fill(context, x + 1.5f + on * (13 - stretch), y + 1.5f, 10 + stretch, 10, 5, 0xFFFFFF, alpha);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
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
        detail = approach(detail, showDetail ? 1 : 0, 15);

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
        float radius = IslandAnim.lerp(c.island ? Island.H / 2f : 18, 18, IslandAnim.clamp(kh));
        float tint = IslandAnim.lerp(0.1f, 0.08f, IslandAnim.clamp(kh));
        int glassColor = c.island
                ? Theme.mix(Settings.color("island"), c.accentColor(), IslandAnim.clamp(kh))
                : c.accentColor();
        if (c.island || open > 0.5f) {
            Glass.panel(context, panelX, panelY, panelW, panelH, radius, glassColor, tint);
        } else {
            Glass.fill(context, panelX, panelY, panelW, panelH, radius, Theme.overlay(),
                    0.1f * IslandAnim.smooth(open * 2));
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
        if (picker != null) {
            renderPicker(context, x + Math.round((1 - pickerAnim) * 30), y, pickerAnim * show);
        } else {
            float listAlpha = (1 - Math.min(1, detail * 1.8f)) * show;
            float detailAlpha = Math.max(0, detail * 1.8f - 0.8f) * show;
            if (listAlpha > 0.02f) renderList(context, x - Math.round(detail * 36), y, mouseX, mouseY, listAlpha);
            if (selected != null && detailAlpha > 0.02f) {
                renderDetail(context, x + Math.round((1 - detail) * 36), y, mouseX, mouseY, detailAlpha);
            }
        }

        String hint = picker != null ? "ПКМ или Esc: назад"
                : waitingKey ? "Клавиша или боковая кнопка мыши"
                : showDetail ? "Колесо: листать   ПКМ/Esc: назад" : "Колесо: листать  ЛКМ: вкл  ПКМ: настройки";
        String second = "Размер HUD меняется в редакторе";
        if (waitingKey) {
            second = "Esc: отмена   Delete: убрать клавишу";
        } else if (showDetail && picker == null && selected != null && Binds.has(selected.id())) {
            String other = Binds.conflict(selected.id());
            second = other == null ? "ПКМ по кнопке клавиши: убрать"
                    : textRenderer.trimToWidth("Эта клавиша занята: " + other, W - 24);
        }
        centered(context, hint, x, W, y + 231, 0xFFFFFF, 0.85f * show);
        centered(context, second, x, W, y + 242, 0xC4C8DA, show);
        context.disableScissor();
        renderRail(context, mouseX, mouseY, show);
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

    /** Номер функции под курсором или -1. */
    private int rowAt(double mx, double my) {
        int x = left();
        int y = top() + LIST_Y;
        if (!inside(mx, my, x + 8, y, W - 18, LIST_H)) return -1;
        double inner = my - y + listPos * ROW;
        int index = (int) Math.floor(inner / ROW);
        if (inner - index * ROW >= ROW - 3 || index >= page().size()) return -1;
        return index;
    }

    private void renderList(DrawContext context, int x, int y, int mouseX, int mouseY, float alpha) {
        int accent = c.accentColor();
        Glass.fill(context, x + 16, y + 12, 7, 7, 3.5f, accent, alpha);
        text(context, "AnonVisual", x + 28, y + 12, 0xFFFFFF, alpha);

        // переключатель темы
        int themeX = x + W - 12 - THEME_W * 2;
        float themePos = anim("theme", c.lightTheme ? 1 : 0, 16);
        Glass.fill(context, themeX, y + 7, THEME_W * 2, 16, 8, Theme.overlay(), 0.08f * alpha);
        Glass.fill(context, themeX + themePos * THEME_W, y + 7, THEME_W, 16, 8, accent, 0.75f * alpha);
        centered(context, "Тёмная", themeX, THEME_W, y + 11, 0xFFFFFF, alpha);
        centered(context, "Светлая", themeX + THEME_W, THEME_W, y + 11, 0xFFFFFF, alpha);

        // вкладки: подсветка плавно переезжает и тянется в пути
        if (section == 1) {
            // у Models одна страница, вкладки категорий не нужны
            Glass.fill(context, x + 12, y + 27, W - 24, 18, 9, accent, 0.75f * alpha);
            centered(context, "Models: 3D-модели", x, W, y + 32, 0xFFFFFF, alpha);
        } else {
            float travel = Math.min(1, Math.abs(tab - tabPos));
            float stretch = travel * 12;
            Glass.fill(context, x + 12, y + 27, TAB_W * TABS.length, 18, 9, Theme.overlay(), 0.08f * alpha);
            float hx = x + 12 + tabPos * TAB_W - (slideDir > 0 ? stretch : 0);
            Glass.fill(context, hx, y + 27, TAB_W + stretch, 18, 9, accent, 0.75f * alpha);
            for (int i = 0; i < TABS.length; i++) {
                centered(context, TABS[i], x + 12 + i * TAB_W, TAB_W, y + 32, 0xFFFFFF, alpha);
            }
        }

        // функции выезжают по очереди и плавно листаются колесом
        List<Toggle> toggles = page();
        listPos = approach(listPos, listScroll[idx()], 18);
        int first = Math.max(0, (int) listPos);
        context.enableScissor(left(), y + LIST_Y, left() + W, y + LIST_Y + LIST_H);
        for (int i = first; i < Math.min(toggles.size(), first + 5); i++) {
            Toggle t = toggles.get(i);
            float p = easeOut((pageTime - (i - first) * 0.045f) / 0.24f);
            float a = alpha * p;
            if (a < 0.02f) continue;
            int rx = x + Math.round((1 - p) * 30 * slideDir);
            int ry = y + LIST_Y + Math.round((i - listPos) * ROW);
            boolean over = !showDetail && rowAt(mouseX, mouseY) == i;
            float hover = anim("hover." + t.id(), over ? 1 : 0, 18);
            float on = anim("on." + t.id(), t.get().getAsBoolean() ? 1 : 0, 16);

            Glass.fill(context, rx + 8, ry, W - 18, ROW - 3, 9, Theme.overlay(), (0.07f + 0.09f * hover) * a);
            Glass.fill(context, rx + 10, ry + 8, 2, 13, 1, accent, Math.max(on, hover) * a);
            int shift = Math.round(hover * 3);
            text(context, t.name(), rx + 16 + shift, ry + 5, 0xFFFFFF, a);
            if (Binds.has(t.id())) {
                String key = textRenderer.trimToWidth(Binds.label(t.id()), 70);
                int kx = rx + 16 + shift + textRenderer.getWidth(t.name()) + 6;
                int kw = textRenderer.getWidth(key) + 8;
                Glass.fill(context, kx, ry + 3, kw, 12, 4, accent, 0.4f * a);
                text(context, key, kx + 4, ry + 5, 0xFFFFFF, a);
            }
            text(context, t.info(), rx + 16 + shift, ry + 17, 0xC4C8DA, a);
            drawSwitch(context, rx + W - 42, ry + 8, on, accent, a);
        }
        context.disableScissor();

        // полоса прокрутки списка
        if (toggles.size() > 4) {
            float thumb = LIST_H * 4f / toggles.size();
            float offset = (LIST_H - thumb) * listPos / (toggles.size() - 4);
            Glass.fill(context, x + W - 7, y + LIST_Y, 3, LIST_H, 1.5f, Theme.overlay(), 0.12f * alpha);
            Glass.fill(context, x + W - 7, y + LIST_Y + offset, 3, thumb, 1.5f, accent, alpha);
        }

        // разделитель и цвет оформления
        Glass.fill(context, x + 16, y + 180, W - 32, 1, 0.5f, Theme.overlay(), 0.18f * alpha);
        int ay = y + 183;
        text(context, "Цвет", x + 16, ay + 4, 0xFFFFFF, alpha);
        float ring = anim("accent", c.accent, 18);
        Glass.fill(context, x + 58 + ring * 22, ay - 1, 18, 18, 9, Theme.overlay(), 0.9f * alpha);
        for (int i = 0; i < Config.ACCENTS.length; i++) {
            Glass.fill(context, x + 60 + i * 22, ay + 1, 14, 14, 7, Config.ACCENTS[i], alpha);
        }
        int paletteX = x + 60 + Config.ACCENTS.length * 22;
        Glass.fill(context, paletteX, ay + 1, 14, 14, 7, c.customAccent, alpha);
        centered(context, "+", paletteX, 15, ay + 4, 0xFFFFFF, alpha);
        text(context, "Палитра", paletteX + 20, ay + 4, 0xC4C8DA, alpha);

        boolean over = !showDetail && inside(mouseX, mouseY, left() + 12, top() + 206, W - 24, 18);
        float hover = anim("editor", over ? 1 : 0, 18);
        Glass.fill(context, x + 12, y + 206, W - 24, 18, 9, accent, (0.45f + 0.3f * hover) * alpha);
        centered(context, "Редактор HUD: позиции и размер", x, W, y + 211, 0xFFFFFF, alpha);
    }

    private void button(DrawContext context, String label, int x, int y, int mouseX, int mouseY,
                        float alpha, String key, boolean active) {
        boolean over = active && inside(mouseX, mouseY, left() + 12, top() + 206, W - 24, 18);
        float hover = anim(key, over ? 1 : 0, 18);
        Glass.fill(context, x + 12, y + 206, W - 24, 18, 9, Theme.overlay(), (0.11f + 0.11f * hover) * alpha);
        centered(context, label, x, W, y + 211, 0xFFFFFF, alpha);
    }

    private void renderDetail(DrawContext context, int x, int y, int mouseX, int mouseY, float alpha) {
        int accent = c.accentColor();
        Glass.fill(context, x + 12, y + 9, 18, 18, 9, Theme.overlay(), 0.14f * alpha);
        centered(context, "<", x + 12, 18, y + 14, 0xFFFFFF, alpha);
        text(context, textRenderer.trimToWidth(selected.name(), W - 194), x + 38, y + 14, 0xFFFFFF, alpha);
        boolean overKey = showDetail && inside(mouseX, mouseY, left() + W - 150, top() + 10, 100, 16);
        float keyHover = anim("bindButton", overKey ? 1 : 0, 18);
        // во время ожидания клавиши кнопка мягко пульсирует
        float glow = waitingKey ? 0.55f + 0.3f * (float) Math.sin(System.currentTimeMillis() % 1000 / 1000.0 * Math.PI * 2)
                : 0.14f + 0.12f * keyHover;
        Glass.fill(context, x + W - 150, y + 10, 100, 16, 8, waitingKey ? accent : Theme.overlay(), glow * alpha);
        String keyText = waitingKey ? "Нажми..." : Binds.has(selected.id())
                ? "Клавиша: " + Binds.label(selected.id()) : "Назначить";
        centered(context, textRenderer.trimToWidth(keyText, 96), x + W - 150, 100, y + 14, 0xFFFFFF, alpha);
        float on = anim("on." + selected.id(), selected.get().getAsBoolean() ? 1 : 0, 16);
        drawSwitch(context, x + W - 42, y + 11, on, accent, alpha);

        List<Settings.Setting> list = Settings.of(selected.id());
        // полоса прокрутки, если настроек больше, чем помещается
        if (list.size() > VISIBLE) {
            float track = VISIBLE * SET_ROW - 3;
            float thumb = track * VISIBLE / list.size();
            scrollPos = approach(scrollPos, scroll, 18);
            float top = y + 35 + (track - thumb) * scrollPos / (list.size() - VISIBLE);
            Glass.fill(context, x + W - 6, y + 35, 3, track, 1.5f, Theme.overlay(), 0.12f * alpha);
            Glass.fill(context, x + W - 6, top, 3, thumb, 1.5f, accent, alpha);
        }

        int end = Math.min(list.size(), scroll + VISIBLE);
        for (int i = scroll; i < end; i++) {
            Settings.Setting s = list.get(i);
            int ry = y + 35 + (i - scroll) * SET_ROW;
            float value = Settings.get(s.key());
            Glass.fill(context, x + 8, ry, W - 16, SET_ROW - 3, 9, Theme.overlay(), 0.07f * alpha);

            if (s.key().equals("customSword.editor") || s.key().equals("customInventory.folder")) {
                text(context, s.name(), x + 16, ry + 10, 0xFFFFFF, alpha);
                text(context, "Открыть  >", x + W - 16 - 54, ry + 10, accent, alpha);
            } else if (s.type() == Settings.Type.SWITCH) {
                text(context, s.name(), x + 16, ry + 10, 0xFFFFFF, alpha);
                float k = anim("set." + s.key(), value, 16);
                drawSwitch(context, x + W - 42, ry + 7, k, accent, alpha);
            } else if (s.type() == Settings.Type.COLOR || s.type() == Settings.Type.PALETTE) {
                boolean own = s.type() == Settings.Type.COLOR;
                int shown = own ? Settings.color(selected.id()) : paletteColor(selected.id());
                text(context, s.name(), x + 16, ry + 8, 0xFFFFFF, alpha);
                Glass.fill(context, x + W - 112, ry + 4, 96, 17, 8.5f, Theme.overlay(), 0.14f * alpha);
                Glass.fill(context, x + W - 108, ry + 6.5f, 12, 12, 6, shown, alpha);
                centered(context, own ? s.format(value) : "Палитра", x + W - 96, 78, ry + 9, 0xFFFFFF, alpha);
            } else if (s.type() == Settings.Type.CHOICE) {
                text(context, s.name(), x + 16, ry + 10, 0xFFFFFF, alpha);
                Glass.fill(context, x + W - 112, ry + 5, 96, 17, 8.5f, accent, 0.45f * alpha);
                centered(context, s.format(value), x + W - 112, 96, ry + 10, 0xFFFFFF, alpha);
            } else {
                text(context, s.name(), x + 16, ry + 5, 0xFFFFFF, alpha);
                String shown = s.format(value);
                text(context, shown, x + W - 16 - textRenderer.getWidth(shown), ry + 5, 0xC4C8DA, alpha);
                float k = anim("set." + s.key(), (value - s.min()) / (s.max() - s.min()), 25);
                int tw = W - 32;
                Glass.fill(context, x + 16, ry + 18, tw, 4, 2, Theme.overlay(), 0.2f * alpha);
                Glass.fill(context, x + 16, ry + 18, Math.max(4, tw * k), 4, 2, accent, alpha);
                Glass.fill(context, x + 16 + tw * k - 4, ry + 16, 8, 8, 4, 0xFFFFFF, alpha);
            }
        }

        button(context, "Сбросить настройки функции", x, y, mouseX, mouseY, alpha, "resetFeature", showDetail);
    }

    private static int paletteColor(String feature) {
        return feature.equals("sky") ? Sky.customSky() : Sky.customClouds();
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
            centered(context, "Выбери оттенок или готовый цвет", x, W, y + 211, 0xC4C8DA, alpha);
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
        if (!showDetail) pageTime = 0;
    }

    private void dragPicker(double mx, double my) {
        float u = (float) (mx - left() - SV_X);
        if (pickerDrag == 1) {
            picker.saturation = Math.max(0, Math.min(1, u / (SV_W - 1)));
            picker.value = 1 - Math.max(0, Math.min(1, (float) (my - top() - SV_Y) / (SV_H - 1)));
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
        return section == 1 ? 9 : tab;
    }

    private List<Toggle> page() {
        return section == 1 ? models : shownPages.get(tab);
    }

    /** Страница Models: те же переключатели, что и во вкладках Visual, только про модели. */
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

    private int railX() {
        return Math.max(2, left() - RAIL_W - 8);
    }

    private int railY() {
        return top() + 27;
    }

    private void setSection(int next) {
        if (next == section) return;
        section = next;
        slideDir = next > 0 ? 1 : -1;
        pageTime = 0;
        listPos = listScroll[idx()];
    }

    /** Боковая панель с двумя вкладками: Visual (все функции) и Models. */
    private void renderRail(DrawContext context, int mouseX, int mouseY, float show) {
        float alpha = show * (showDetail || picker != null ? 0.55f : 1f);
        if (alpha < 0.02f) return;
        int accent = c.accentColor();
        int rx = railX();
        int ry = railY();
        int h = RAIL_BTN * 2 + 8;
        Glass.panel(context, rx, ry, RAIL_W, h, 16, c.accentColor(), 0.08f * alpha);
        Glass.fill(context, rx + 4, ry + 4 + sectionPos * RAIL_BTN, RAIL_W - 8, RAIL_BTN, 12, accent, 0.7f * alpha);
        for (int i = 0; i < 2; i++) {
            int by = ry + 4 + i * RAIL_BTN;
            boolean over = !showDetail && picker == null && inside(mouseX, mouseY, rx + 4, by, RAIL_W - 8, RAIL_BTN);
            float hover = anim("rail." + i, over ? 1 : 0, 18);
            if (hover > 0.01f) Glass.fill(context, rx + 4, by, RAIL_W - 8, RAIL_BTN, 12, Theme.overlay(), 0.1f * hover * alpha);
            int cx = rx + RAIL_W / 2;
            if (i == 0) {
                // Visual: кружок с зрачком
                Glass.fill(context, cx - 9, by + 7, 18, 18, 9, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, cx - 4, by + 12, 8, 8, 4, 0x1B1E2B, 0.9f * alpha);
            } else {
                // Models: два кубика
                Glass.fill(context, cx - 9, by + 11, 13, 13, 3, 0xFFFFFF, 0.9f * alpha);
                Glass.fill(context, cx - 2, by + 6, 13, 13, 3, 0xFFFFFF, 0.55f * alpha);
            }
            centered(context, SECTIONS[i], rx + 2, RAIL_W - 4, by + 31, 0xFFFFFF, alpha);
        }
    }

    private void selectTab(int next) {
        if (next == tab) return;
        slideDir = next > tab ? 1 : -1;
        tab = next;
        pageTime = 0;
        listPos = listScroll[idx()];
    }

    private void back() {
        waitingKey = false;
        showDetail = false;
        slider = null;
        slideDir = -1;
        pageTime = 0;
    }

    private void moveSlider(double mx) {
        float k = (float) Math.max(0, Math.min(1, (mx - left() - 16) / (W - 32)));
        float raw = slider.min() + k * (slider.max() - slider.min());
        float value = slider.min() + Math.round((raw - slider.min()) / slider.step()) * slider.step();
        Settings.set(slider.key(), Math.min(slider.max(), value));
    }

    /** Картинку для инвентаря можно просто перетащить в окно меню. */
    @Override
    public void onFilesDropped(List<java.nio.file.Path> paths) {
        if (paths.isEmpty() || client == null) return;
        String message = CustomInventory.accept(paths.get(0));
        if (client.inGameHud != null) client.inGameHud.setOverlayMessage(Text.literal(message), false);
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
        int x = left();
        int y = top();
        if (button == 0 && picker == null && !showDetail) {
            for (int i = 0; i < 2; i++) {
                if (inside(mx, my, railX() + 4, railY() + 4 + i * RAIL_BTN, RAIL_W - 8, RAIL_BTN)) {
                    setSection(i);
                    return true;
                }
            }
        }
        if (inside(mx, my, x, y, W, H)) {
            if (picker != null) clickPicker(mx, my, button, x, y);
            else if (showDetail) clickDetail(mx, my, button, x, y);
            else clickList(mx, my, button, x, y);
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

    private void clickList(double mx, double my, int button, int x, int y) {
        int row = rowAt(mx, my);
        if (row >= 0) {
            Toggle toggle = page().get(row);
            if (button == 0) {
                toggle.flip().run();
            } else if (button == 1) {
                selected = toggle;
                scroll = 0;
                scrollPos = 0;
                showDetail = true;
            }
            return;
        }
        if (button != 0) return;
        for (int i = 0; i < 2; i++) {
            if (inside(mx, my, x + W - 12 - THEME_W * 2 + i * THEME_W, y + 7, THEME_W, 16)) {
                c.lightTheme = i == 1;
            }
        }
        for (int i = 0; section == 0 && i < TABS.length; i++) {
            if (inside(mx, my, x + 12 + i * TAB_W, y + 27, TAB_W, 18)) selectTab(i);
        }
        for (int i = 0; i < Config.ACCENTS.length; i++) {
            if (inside(mx, my, x + 60 + i * 22, y + 183, 14, 16)) c.accent = i;
        }
        if (inside(mx, my, x + 60 + Config.ACCENTS.length * 22, y + 183, 70, 16)) openAccentPicker();
        if (inside(mx, my, x + 12, y + 206, W - 24, 18)) client.setScreen(new HudEditorScreen());
    }

    private void clickDetail(double mx, double my, int button, int x, int y) {
        if (inside(mx, my, x + W - 150, y + 10, 100, 16)) {
            if (button == 0) waitingKey = true;
            if (button == 1) Binds.remove(selected.id());
            return;
        }
        List<Settings.Setting> list = Settings.of(selected.id());
        int end = Math.min(list.size(), scroll + VISIBLE);
        for (int i = scroll; i < end; i++) {
            Settings.Setting s = list.get(i);
            if (!inside(mx, my, x + 8, y + 35 + (i - scroll) * SET_ROW, W - 16, SET_ROW - 3)) continue;
            if (button == 0 && (s.type() == Settings.Type.COLOR || s.type() == Settings.Type.PALETTE)) {
                openFeaturePicker(s);
            } else if (s.type() == Settings.Type.CHOICE && (button == 0 || button == 1)) {
                // ЛКМ: следующий вариант, ПКМ: предыдущий
                int step = button == 0 ? 1 : -1;
                Settings.set(s.key(), Math.floorMod(Settings.getInt(s.key()) + step, s.options().length));
                // выбранный звук сразу проигрывается, чтобы его можно было послушать
                if (s.key().equals("sounds.hit") || s.key().equals("sounds.crit")) {
                    Sounds.play(Settings.getInt(s.key()));
                }
            } else if (button == 1) {
                back();
            } else if (button == 0 && s.key().equals("customInventory.folder")) {
                CustomInventory.openFolder();
            } else if (button == 0 && s.key().equals("customSword.editor")) {
                // это кнопка, а не переключатель: открывает редактор меча и сразу выбирает «Нарисованный»
                Settings.set("customSword.model", java.util.Arrays.asList(ModelList.SWORD_IDS).indexOf(ModelList.PAINT_ID));
                client.setScreen(new SwordEditorScreen(this));
            } else if (button == 0 && s.type() == Settings.Type.SWITCH) {
                Settings.set(s.key(), Settings.on(s.key()) ? 0 : 1);
            } else if (button == 0) {
                slider = s;
                moveSlider(mx);
            }
            return;
        }
        if (button == 1 || (button == 0 && inside(mx, my, x + 12, y + 9, 18, 18))) {
            back();
        } else if (button == 0 && inside(mx, my, x + W - 42, y + 11, 26, 13)) {
            selected.flip().run();
        } else if (button == 0 && inside(mx, my, x + 12, y + 206, W - 24, 18)) {
            Settings.reset(selected.id());
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (closing || waitingKey || picker != null || slider != null || vertical == 0) return false;
        if (!showDetail) {
            if (!inside(mx, my, left(), top(), W, H)) return false;
            int last = Math.max(0, page().size() - 4);
            listScroll[idx()] = Math.max(0, Math.min(last, listScroll[idx()] - (int) Math.signum(vertical)));
            return true;
        }
        if (selected == null) return false;
        int max = Math.max(0, Settings.of(selected.id()).size() - VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        return true;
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
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && showDetail) {
            back();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close(); // та же клавиша закрывает меню
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
