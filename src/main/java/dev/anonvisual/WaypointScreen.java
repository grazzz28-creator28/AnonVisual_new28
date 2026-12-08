package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Окно меток: добавление по координатам, скрытие и удаление. */
public class WaypointScreen extends Screen {
    private static final int W = 320;
    private static final int H = 246;
    private static final int ROWS = 5;
    private static final int ROW = 22;
    private static final int LIST_Y = 110;

    private TextFieldWidget name, fieldX, fieldY, fieldZ;
    private String message = "";
    private int scroll;

    public WaypointScreen() {
        super(Text.literal("Метки"));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        name = field(x + 14, y + 34, 292, 24, Waypoints.nextName());
        fieldX = field(x + 28, y + 58, 78, 9, "");
        fieldY = field(x + 128, y + 58, 78, 9, "");
        fieldZ = field(x + 228, y + 58, 78, 9, "");
        fillPosition();
    }

    private TextFieldWidget field(int x, int y, int w, int length, String value) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(""));
        field.setMaxLength(length);
        field.setText(value);
        addDrawableChild(field);
        return field;
    }

    private void fillPosition() {
        fieldX.setText(String.valueOf(client.player.getBlockX()));
        fieldY.setText(String.valueOf(client.player.getBlockY()));
        fieldZ.setText(String.valueOf(client.player.getBlockZ()));
    }

    private void addMark() {
        try {
            int x = Integer.parseInt(fieldX.getText().trim());
            int y = Integer.parseInt(fieldY.getText().trim());
            int z = Integer.parseInt(fieldZ.getText().trim());
            if (Math.abs((long) x) > 30_000_000 || Math.abs((long) z) > 30_000_000 || Math.abs((long) y) > 20_000) {
                message = "Слишком большие координаты";
                return;
            }
            String title = name.getText().trim();
            Waypoints.create(client, title.isEmpty() ? Waypoints.nextName() : title, x, y, z);
            name.setText(Waypoints.nextName());
            scroll = Math.max(0, Waypoints.here(client).size() - ROWS);
            message = "Метка добавлена";
        } catch (NumberFormatException e) {
            message = "Координаты должны быть целыми числами";
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // стандартное размытие не нужно: фон рисует стеклянная панель
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        int accent = AnonVisual.config.accentColor();
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400);
        Glass.capture(context);
        Glass.panel(context, x, y, W, H, 18, accent, 0.08f);
        label(context, "Метки", x + 16, y + 12);
        String hint = "B: поставить   N: список";
        label(context, hint, x + W - 16 - textRenderer.getWidth(hint), y + 12);
        label(context, "X", x + 17, y + 63);
        label(context, "Y", x + 117, y + 63);
        label(context, "Z", x + 217, y + 63);
        button(context, "Моя позиция", x + 14, y + 82, 144, mouseX, mouseY, false);
        button(context, "Добавить метку", x + 162, y + 82, 144, mouseX, mouseY, true);

        List<Waypoint> list = Waypoints.here(client);
        scroll = Math.max(0, Math.min(scroll, list.size() - ROWS));
        if (list.isEmpty()) {
            centered(context, "В этом измерении меток пока нет", x, W, y + LIST_Y + 40);
        }
        for (int i = scroll; i < Math.min(list.size(), scroll + ROWS); i++) {
            Waypoint w = list.get(i);
            int ry = y + LIST_Y + (i - scroll) * ROW;
            Glass.fill(context, x + 10, ry, W - 20, ROW - 3, 8, Theme.overlay(), 0.08f);
            Glass.fill(context, x + 16, ry + 4, 11, 11, 5.5f, w.color, 1f);
            String text = textRenderer.trimToWidth(w.name, 90) + "  " + w.x + " " + w.y + " " + w.z;
            label(context, textRenderer.trimToWidth(text, 196), x + 33, ry + 6);
            button(context, w.visible ? "Скрыть" : "Показ.", x + 234, ry + 1, 48, mouseX, mouseY, false);
            button(context, "X", x + 286, ry + 1, 18, mouseX, mouseY, false);
        }
        String bottom = !message.isEmpty() ? message
                : list.size() > ROWS ? "Колесо: листать. Кружок: сменить цвет" : "Нажми на кружок, чтобы сменить цвет";
        centered(context, bottom, x, W, y + H - 16);

        super.render(context, mouseX, mouseY, delta); // поля ввода
        context.getMatrices().pop();
    }

    private void label(DrawContext context, String text, int x, int y) {
        context.drawText(textRenderer, text, x, y, 0xFF000000 | Theme.text(), Theme.shadow(true));
    }

    private void centered(DrawContext context, String text, int x, int w, int y) {
        label(context, text, x + (w - textRenderer.getWidth(text)) / 2, y);
    }

    private void button(DrawContext context, String text, int x, int y, int w, int mouseX, int mouseY,
                        boolean main) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 17);
        Glass.fill(context, x, y, w, 17, 8, main ? AnonVisual.config.accentColor() : Theme.overlay(),
                main ? (hover ? 0.9f : 0.65f) : (hover ? 0.28f : 0.13f));
        centered(context, text, x, w, y + 5);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        if (button == 0) {
            if (inside(mx, my, x + 14, y + 82, 144, 17)) {
                fillPosition();
                return true;
            }
            if (inside(mx, my, x + 162, y + 82, 144, 17)) {
                addMark();
                return true;
            }
            List<Waypoint> list = Waypoints.here(client);
            for (int i = scroll; i < Math.min(list.size(), scroll + ROWS); i++) {
                Waypoint w = list.get(i);
                int ry = y + LIST_Y + (i - scroll) * ROW;
                if (inside(mx, my, x + 14, ry + 2, 15, 15)) {
                    w.color = Waypoints.nextColor(w.color);
                } else if (inside(mx, my, x + 234, ry + 1, 48, 17)) {
                    w.visible = !w.visible;
                } else if (inside(mx, my, x + 286, ry + 1, 18, 17)) {
                    AnonVisual.config.waypoints.remove(w);
                    name.setText(Waypoints.nextName());
                    message = "Метка удалена";
                } else {
                    continue;
                }
                AnonVisual.config.save();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int max = Math.max(0, Waypoints.here(client).size() - ROWS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical)));
        message = "";
        return true;
    }

    @Override
    public void removed() {
        AnonVisual.config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
