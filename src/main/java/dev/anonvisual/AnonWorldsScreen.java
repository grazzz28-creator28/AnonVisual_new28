package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.util.Identifier;
import net.minecraft.world.level.storage.LevelSummary;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Одиночная игра: миры плитками, плюс создаёт новый. */
public class AnonWorldsScreen extends AnonListScreen {
    private volatile List<LevelSummary> levels = new ArrayList<>();
    private volatile boolean loaded;
    private boolean started;
    private final Map<String, UiKit.Tex> icons = new HashMap<>();
    private final java.util.Set<String> tried = new java.util.HashSet<>();

    public AnonWorldsScreen() {
        super("Одиночная игра", 0, 0);
    }

    @Override
    protected void init() {
        if (started) return;
        started = true;
        try {
            client.getLevelStorage().loadSummaries(client.getLevelStorage().getLevelList()).thenAccept(found -> {
                List<LevelSummary> copy = new ArrayList<>(found);
                java.util.Collections.sort(copy);
                client.execute(() -> {
                    levels = copy;
                    loaded = true;
                });
            }).exceptionally(e -> {
                loaded = true;
                return null;
            });
        } catch (Exception e) {
            loaded = true;
        }
    }

    @Override
    protected int count() {
        return levels.size();
    }

    @Override
    protected String title(int i) {
        return levels.get(i).getDisplayName();
    }

    @Override
    protected UiKit.Tex icon(int i) {
        LevelSummary s = levels.get(i);
        String key = s.getName();
        if (tried.add(key)) {
            try {
                Path p = s.getIconPath();
                if (p != null && Files.isRegularFile(p)) {
                    try (java.io.InputStream in = Files.newInputStream(p)) {
                        icons.put(key, UiKit.register(Identifier.of("anonvisual", "world_" + Integer.toHexString(key.hashCode())), in));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return icons.get(key);
    }

    private static String mode(LevelSummary s) {
        if (s.isHardcore()) return "Хардкор";
        String m = s.getGameMode().getName();
        return switch (m) {
            case "survival" -> "Выживание";
            case "creative" -> "Творческий";
            case "adventure" -> "Приключение";
            case "spectator" -> "Наблюдатель";
            default -> m;
        };
    }

    @Override
    protected void drawDetails(DrawContext c, int i, int x, int y, float a) {
        LevelSummary s = levels.get(i);
        String when = s.getLastPlayed() > 0
                ? new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(s.getLastPlayed()))
                : "ещё не играли";
        UiKit.text(c, textRenderer, s.getName() + "  ·  " + when, x, y, 0xB9B2D8, a);
        String status = mode(s) + (s.hasCheats() ? "  ·  читы" : "");
        int w = UiKit.w(textRenderer, status) + 26;
        UiKit.rr(c, x, y + 16, w, 20, 10, 0xFFFFFF, 0.1f * a);
        UiKit.circle(c, x + 11, y + 26, 3.5f, s.isHardcore() ? 0xFF5C6C : 0x4CE08A, a);
        UiKit.text(c, textRenderer, status, x + 20, y + 21, 0xE9E4FF, a);
        String ver = s.getVersion().getString();
        UiKit.text(c, textRenderer, UiKit.fit(textRenderer, ver, width / 2), x, y + 44,
                s.isSelectable() ? 0x8E86B8 : 0xFF8A94, a);
    }

    @Override
    protected String plusLabel() {
        return "Создать мир";
    }

    @Override
    protected String plusHint() {
        return loaded ? "Новый мир: режим, сид и настройки" : "Загрузка списка миров...";
    }

    @Override
    protected void onPlus() {
        CreateWorldScreen.show(client, this);
    }

    @Override
    protected void onPlay(int i) {
        LevelSummary s = levels.get(i);
        if (!s.isSelectable()) return;
        client.createIntegratedServerLoader().start(s.getName(), () -> client.setScreen(new AnonWorldsScreen()));
    }
}
