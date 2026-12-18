package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Окно AltManager: добавить ник, выбрать из списка, удалить. */
public final class AltScreen extends Screen {
    private static final int ROW = 22, ROWS = 8;
    private final Screen parent;
    private TextFieldWidget field;
    private int scroll;
    private String msg = "";

    public AltScreen(Screen parent) {
        super(Text.literal("Аккаунты"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        field = new TextFieldWidget(textRenderer, cx - 110, 52, 150, 20, Text.literal("Ник"));
        field.setMaxLength(16);
        field.setPlaceholder(Text.literal("Новый ник"));
        addDrawableChild(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Добавить"), b -> addNew()).dimensions(cx + 46, 52, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close()).dimensions(cx - 50, height - 30, 100, 20).build());
    }

    private void addNew() {
        String n = field.getText().trim();
        if (!AltManager.valid(n)) {
            msg = "Ник: 3–16 символов, латиница, цифры и _";
            return;
        }
        AltManager.add(n);
        field.setText("");
        msg = "Добавлен: " + n;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    private int listX() {
        return width / 2 - 110;
    }

    private int listY() {
        return 84;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Аккаунты"), width / 2, 16, 0xFFFFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Сейчас: " + AltManager.current()), width / 2, 30, 0xFF9FE3FF);
        super.render(c, mx, my, delta);
        int x = listX(), y = listY(), w = 220;
        int max = Math.max(0, AltManager.ACCOUNTS.size() - ROWS);
        scroll = Math.max(0, Math.min(scroll, max));
        for (int i = 0; i < ROWS; i++) {
            int idx = i + scroll;
            if (idx >= AltManager.ACCOUNTS.size()) break;
            String n = AltManager.ACCOUNTS.get(idx);
            int ry = y + i * ROW;
            boolean hov = mx >= x && mx < x + w && my >= ry && my < ry + ROW - 2;
            boolean cur = n.equals(AltManager.current());
            c.fill(x, ry, x + w, ry + ROW - 2, cur ? 0xAA2E7D4F : hov ? 0xAA555A66 : 0x88222630);
            c.drawTextWithShadow(textRenderer, n, x + 8, ry + 6, 0xFFFFFFFF);
            boolean xh = mx >= x + w - 18 && mx < x + w && hov;
            c.drawTextWithShadow(textRenderer, "×", x + w - 12, ry + 6, xh ? 0xFFFF6666 : 0xFFAAAAAA);
        }
        if (AltManager.ACCOUNTS.isEmpty()) {
            c.drawCenteredTextWithShadow(textRenderer, Text.literal("Список пуст — добавь ник выше"), width / 2, y + 10, 0xFFAAAAAA);
        }
        if (!msg.isEmpty()) c.drawCenteredTextWithShadow(textRenderer, Text.literal(msg), width / 2, height - 46, 0xFFFFDD88);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int x = listX(), y = listY(), w = 220;
        for (int i = 0; i < ROWS; i++) {
            int idx = i + scroll;
            if (idx >= AltManager.ACCOUNTS.size()) break;
            int ry = y + i * ROW;
            if (mx >= x && mx < x + w && my >= ry && my < ry + ROW - 2) {
                String n = AltManager.ACCOUNTS.get(idx);
                if (mx >= x + w - 18) {
                    AltManager.remove(n);
                } else {
                    AltManager.use(n);
                    msg = "Ник сменён: " + n;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll -= (int) Math.signum(v);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == 257 || key == 335) && field.isFocused()) {
            addNew();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
