package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Окно списка друзей: добавить ник, удалить ник. */
public class FriendsScreen extends Screen {
    private static final int MAX_ROWS = 8;
    private final Screen parent;
    private TextFieldWidget field;
    private int scroll;

    public FriendsScreen(Screen parent) {
        super(Text.literal("Friend"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearChildren();
        int w = Math.min(260, width - 40);
        int x = (width - w) / 2;
        int y = height / 2 - 90;
        String old = field == null ? "" : field.getText();
        field = new TextFieldWidget(textRenderer, x, y, w - 66, 20, Text.literal("Ник"));
        field.setMaxLength(32);
        field.setText(old);
        field.setPlaceholder(Text.literal("Ник друга"));
        addDrawableChild(field);
        setInitialFocus(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Добавить"), b -> add())
                .dimensions(x + w - 62, y, 62, 20).build());
        List<String> list = new ArrayList<>(AnonVisual.config.friends);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - MAX_ROWS)));
        for (int i = 0; i < MAX_ROWS && scroll + i < list.size(); i++) {
            String name = list.get(scroll + i);
            addDrawableChild(ButtonWidget.builder(Text.literal("×"), b -> {
                Friends.remove(name);
                init();
            }).dimensions(x + w - 20, y + 30 + i * 22, 20, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(x, y + 30 + MAX_ROWS * 22 + 6, w, 20).build());
    }

    private void add() {
        if (Friends.add(field.getText())) field.setText("");
        init();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int w = Math.min(260, width - 40);
        int x = (width - w) / 2;
        int y = height / 2 - 90;
        List<String> list = AnonVisual.config.friends;
        if (list.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "Список пуст", x + 4, y + 36, 0xA0A0A0);
        }
        for (int i = 0; i < MAX_ROWS && scroll + i < list.size(); i++) {
            context.drawTextWithShadow(textRenderer, "F  " + list.get(scroll + i), x + 4, y + 36 + i * 22, 0xFFFFFF);
        }
        context.drawCenteredTextWithShadow(textRenderer, "Друзья", width / 2, y - 14, 0xFFFFFF);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll -= (int) Math.signum(v);
        init();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            add();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
