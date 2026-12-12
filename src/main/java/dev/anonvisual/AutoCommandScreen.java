package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Окно для ввода команды, которую функция Auto Command вводит сама. */
public class AutoCommandScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;

    public AutoCommandScreen(Screen parent) {
        super(Text.literal("Auto Command"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = Math.min(300, width - 40);
        int x = (width - w) / 2;
        int y = height / 2 - 20;
        field = new TextFieldWidget(textRenderer, x, y, w, 20, Text.literal("Команда"));
        field.setMaxLength(256);
        field.setText(AnonVisual.config.autoCommand == null ? "" : AnonVisual.config.autoCommand);
        field.setPlaceholder(Text.literal("/home или любое сообщение"));
        addDrawableChild(field);
        setInitialFocus(field);
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), b -> save())
                .dimensions(x, y + 30, w / 2 - 3, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), b -> close())
                .dimensions(x + w / 2 + 3, y + 30, w / 2 - 3, 20).build());
    }

    private void save() {
        AnonVisual.config.autoCommand = field.getText().trim();
        AnonVisual.config.save();
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Команда для Auto Command", width / 2, height / 2 - 40, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, "Начни с «/», чтобы ввести команду. Без «/» это обычное сообщение.",
                width / 2, height / 2 + 62, 0xA0A0A0);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
