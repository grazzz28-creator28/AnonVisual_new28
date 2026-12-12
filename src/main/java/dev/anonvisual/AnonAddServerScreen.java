package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.text.Text;

/** Окно «Добавить сервер» / «Изменить сервер». */
public class AnonAddServerScreen extends AnonScreen {
    private final ServerList list;
    private final ServerInfo editing;
    private final int sel;
    private TextFieldWidget name, address;

    public AnonAddServerScreen(ServerList list, ServerInfo editing, int sel) {
        super("Сервер", -1);
        this.list = list;
        this.editing = editing;
        this.sel = sel;
    }

    @Override
    protected void init() {
        int w = Math.min(280, width - 40);
        int x = (width - w) / 2;
        int y = height / 2 - 40;
        String oldName = name == null ? (editing == null ? "" : editing.name) : name.getText();
        String oldAddr = address == null ? (editing == null ? "" : editing.address) : address.getText();
        name = new TextFieldWidget(textRenderer, x, y, w, 20, Text.literal("Название"));
        name.setMaxLength(64);
        name.setText(oldName);
        name.setPlaceholder(Text.literal("Название сервера"));
        addDrawableChild(name);
        address = new TextFieldWidget(textRenderer, x, y + 30, w, 20, Text.literal("Адрес"));
        address.setMaxLength(128);
        address.setText(oldAddr);
        address.setPlaceholder(Text.literal("Адрес, например play.example.com"));
        addDrawableChild(address);
        setInitialFocus(name);
        addDrawableChild(ButtonWidget.builder(Text.literal(editing == null ? "Добавить" : "Сохранить"), b -> save())
                .dimensions(x, y + 64, w / 2 - 3, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), b -> close())
                .dimensions(x + w / 2 + 3, y + 64, w / 2 - 3, 20).build());
    }

    private void save() {
        String a = address.getText().trim();
        if (a.isEmpty()) return;
        String n = name.getText().trim();
        if (n.isEmpty()) n = a;
        int index = sel;
        if (editing != null) {
            editing.name = n;
            editing.address = a;
        } else {
            list.add(new ServerInfo(n, a, ServerInfo.ServerType.OTHER), false);
            index = list.size() - 1;
        }
        list.saveFile();
        client.setScreen(new AnonServersScreen(index));
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(new AnonServersScreen(sel));
    }

    @Override
    protected void content(DrawContext c, int mx, int my, float in) {
        int w = Math.min(280, width - 40);
        int x = (width - w) / 2;
        int y = height / 2 - 40;
        UiKit.rr(c, x - 14, y - 44, w + 28, 150, 14, 0x1A1238, 0.9f * in);
        UiKit.bigCentered(c, textRenderer, editing == null ? "Добавить сервер" : "Изменить сервер", width / 2f, y - 32, 1.5f, 0xFFFFFF, in);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
