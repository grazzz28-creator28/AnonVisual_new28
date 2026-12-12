package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/** Сетевая игра: серверы плитками, плюс добавляет новый. */
public class AnonServersScreen extends AnonListScreen {
    private ServerList list;
    private MultiplayerServerListPinger pinger;
    private final Map<String, UiKit.Tex> icons = new HashMap<>();
    private final Map<String, byte[]> iconSource = new HashMap<>();

    public AnonServersScreen() {
        this(0);
    }

    public AnonServersScreen(int sel) {
        super("Сетевая игра", 1, sel);
    }

    @Override
    protected void init() {
        if (list != null) return;
        list = new ServerList(client);
        list.loadFile();
        pinger = new MultiplayerServerListPinger();
        for (int i = 0; i < list.size(); i++) {
            ServerInfo info = list.get(i);
            try {
                info.setStatus(ServerInfo.Status.PINGING);
                info.label = net.minecraft.text.Text.empty();
                info.playerCountLabel = net.minecraft.text.Text.empty();
                pinger.add(info, () -> client.execute(list::saveFile), () -> {});
            } catch (Exception e) {
                info.setStatus(ServerInfo.Status.UNREACHABLE);
            }
        }
    }

    @Override
    public void tick() {
        if (pinger != null) pinger.tick();
    }

    @Override
    public void removed() {
        if (pinger != null) pinger.cancel();
    }

    @Override
    protected int count() {
        return list == null ? 0 : list.size();
    }

    @Override
    protected String title(int i) {
        return list.get(i).name;
    }

    @Override
    protected UiKit.Tex icon(int i) {
        ServerInfo info = list.get(i);
        byte[] bytes = info.getFavicon();
        if (bytes == null) return null;
        String key = info.address;
        if (iconSource.get(key) != bytes) {
            UiKit.Tex tex = UiKit.register(Identifier.of("anonvisual", "srv_" + Integer.toHexString(key.hashCode())),
                    new ByteArrayInputStream(bytes));
            icons.put(key, tex);
            iconSource.put(key, bytes);
        }
        return icons.get(key);
    }

    @Override
    protected void drawDetails(DrawContext c, int i, int x, int y, float a) {
        ServerInfo info = list.get(i);
        UiKit.text(c, textRenderer, info.address, x, y, 0xB9B2D8, a);
        ServerInfo.Status st = info.getStatus();
        int dot;
        String status;
        if (st == ServerInfo.Status.SUCCESSFUL) {
            dot = 0x4CE08A;
            status = "Онлайн  " + info.playerCountLabel.getString() + "  " + info.ping + " мс";
        } else if (st == ServerInfo.Status.UNREACHABLE) {
            dot = 0xFF5C6C;
            status = "Недоступен";
        } else if (st == ServerInfo.Status.INCOMPATIBLE) {
            dot = 0xFFB347;
            status = "Другая версия: " + info.version.getString();
        } else {
            dot = 0x9AA0B8;
            status = "Проверка...";
        }
        int w = UiKit.w(textRenderer, status) + 26;
        UiKit.rr(c, x, y + 16, w, 20, 10, 0xFFFFFF, 0.1f * a);
        UiKit.circle(c, x + 11, y + 26, 3.5f, dot, a);
        UiKit.text(c, textRenderer, status, x + 20, y + 21, 0xE9E4FF, a);
        String motd = info.label == null ? "" : info.label.getString().replace('\n', ' ');
        if (!motd.isEmpty()) {
            UiKit.text(c, textRenderer, UiKit.fit(textRenderer, motd, width / 2), x, y + 44, 0x8E86B8, a);
        }
    }

    @Override
    protected String plusLabel() {
        return "Добавить сервер";
    }

    @Override
    protected String plusHint() {
        return "Название и адрес, например play.example.com";
    }

    @Override
    protected void onPlus() {
        client.setScreen(new AnonAddServerScreen(list, null, sel));
    }

    @Override
    protected void onPlay(int i) {
        ServerInfo info = list.get(i);
        ConnectScreen.connect(this, client, ServerAddress.parse(info.address), info, false, null);
    }

    @Override
    protected String[] extras(int i) {
        return new String[]{"Изменить", "Удалить"};
    }

    @Override
    protected void onExtra(int i, int k) {
        ServerInfo info = list.get(i);
        if (k == 0) {
            client.setScreen(new AnonAddServerScreen(list, info, i));
        } else {
            list.remove(info);
            list.saveFile();
            sel = Math.max(0, i - 1);
        }
    }
}
