package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Приближение, подсказки и полезные блоки HUD. */
public final class Qol {
    private static final class Pickup {
        final String name;
        final ItemStack icon;
        int count;
        long time;

        Pickup(String name, ItemStack icon) {
            this.name = name;
            this.icon = icon;
        }
    }

    private static final long TOAST = 3500;
    private static final int[] BREAKS = {0, 30, 60, 120};

    private static KeyBinding zoomKey;
    private static float zoom = 1;
    private static long zoomFrame = System.nanoTime();

    private static final QolLogic.Latch FOOD = new QolLogic.Latch();
    private static final QolLogic.Latch BAG = new QolLogic.Latch();
    private static final QolLogic.Latch WINGS = new QolLogic.Latch();
    private static final QolLogic.Latch NIGHT = new QolLogic.Latch();
    private static final QolLogic.Break BREAK = new QolLogic.Break();
    private static final QolLogic.Pickups PICKUPS = new QolLogic.Pickups();
    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static final List<Pickup> LOG = new ArrayList<>();

    private static String toast;
    private static long toastTime;
    private static long ticks;
    private static int warmup;
    private static Object world;
    private static Object player;

    private Qol() {}

    public static void register() {
        // клавишу можно сменить в настройках управления игры
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(Qol::tick);
    }

    /** Во сколько раз сузить поле зрения. Вызывается камерой каждый кадр. */
    public static float zoomFactor() {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - zoomFrame) / 1_000_000_000f);
        zoomFrame = now;
        boolean held = mc.currentScreen == null && Extras.on("zoom") && zoomHeld(mc);
        zoom = QolLogic.zoom(zoom, held ? Settings.get("zoom.strength") : 1, dt, Settings.on("zoom.smooth"));
        return zoom;
    }

    /**
     * На C в обычной игре уже стоит «Сохранить панель» творческого режима, а при совпадении клавиш
     * игра сообщает о нажатии только одной из них. Поэтому состояние клавиши читается напрямую.
     */
    private static boolean zoomHeld(MinecraftClient mc) {
        if (zoomKey == null) return false;
        InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(zoomKey);
        if (key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() >= 0) {
            return InputUtil.isKeyPressed(mc.getWindow().getHandle(), key.getCode());
        }
        return zoomKey.isPressed(); // кнопка мыши или другой тип ввода
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            world = null;
            player = null;
            LOG.clear();
            QUEUE.clear();
            toast = null;
            return;
        }
        if (world != mc.world || player != mc.player) {
            // после входа в мир и возрождения инвентарь приходит не сразу
            world = mc.world;
            player = mc.player;
            warmup = 60;
            PICKUPS.reset();
        }
        if (mc.isPaused()) return;
        ticks++;

        int minutes = BREAK.tick(Extras.on("alerts") ? BREAKS[Settings.getInt("alerts.pause")] : 0);
        if (minutes > 0) QUEUE.add("Ты играешь " + minutes + " мин. Время размяться");

        if (warmup > 0) {
            warmup--;
            return;
        }
        pickups(mc);
        alerts(mc);
    }

    private static void pickups(MinecraftClient mc) {
        if (!Extras.on("pickupLog")) {
            PICKUPS.reset();
            LOG.clear();
            return;
        }
        Map<String, Integer> counts = new HashMap<>();
        Map<String, ItemStack> icons = new HashMap<>();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            String name = stack.getName().getString();
            counts.merge(name, stack.getCount(), Integer::sum);
            icons.putIfAbsent(name, stack);
        }
        long now = System.currentTimeMillis();
        long life = (long) (Settings.get("pickupLog.time") * 1000);
        LOG.removeIf(entry -> now - entry.time > life);
        PICKUPS.update(counts, mc.currentScreen != null).forEach((name, more) -> {
            Pickup entry = LOG.stream().filter(e -> e.name.equals(name)).findFirst().orElse(null);
            if (entry == null) {
                entry = new Pickup(name, icons.get(name).copy());
                LOG.add(entry);
            }
            entry.count += more;
            entry.time = now;
        });
        while (LOG.size() > 8) LOG.remove(0);
    }

    private static void alerts(MinecraftClient mc) {
        if (!Extras.on("alerts")) {
            QUEUE.clear();
            return;
        }
        boolean survival = !mc.player.isCreative() && !mc.player.isSpectator() && mc.player.isAlive();
        int food = mc.player.getHungerManager().getFoodLevel();
        if (FOOD.update(survival && Settings.on("alerts.food") && food <= Settings.getInt("alerts.foodLevel"),
                ticks, 600)) {
            QUEUE.add("Пора поесть: голод " + food + " из 20");
        }
        if (BAG.update(survival && Settings.on("alerts.bag") && freeSlots(mc) == 0, ticks, 1200)) {
            QUEUE.add("Инвентарь заполнен");
        }
        ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        if (WINGS.update(survival && Settings.on("alerts.elytra") && chest.isOf(Items.ELYTRA)
                && durability(chest) <= 10, ticks, 600)) {
            QUEUE.add("Элитры почти сломаны: " + durability(chest) + "%");
        }
        // при включённой функции «Время суток» настоящее время мира неизвестно
        long time = mc.world.getTimeOfDay();
        boolean soon = Settings.on("alerts.night") && !AnonVisual.config.dayTime
                && mc.world.getRegistryKey() == World.OVERWORLD
                && !QolLogic.night(time) && QolLogic.secondsToChange(time) <= 60;
        if (NIGHT.update(soon, ticks, 2400)) QUEUE.add("Через минуту стемнеет");
        while (QUEUE.size() > 4) QUEUE.removeFirst();
    }

    private static int freeSlots(MinecraftClient mc) {
        int free = 0;
        // первые 36 ячеек: хотбар и основной инвентарь
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).isEmpty()) free++;
        }
        return free;
    }

    private static int durability(ItemStack stack) {
        return Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / Math.max(1, stack.getMaxDamage()));
    }

    /** Подсказка под верхней плашкой. */
    static void render(DrawContext context, MinecraftClient mc) {
        if (Hud.editing || !Extras.on("alerts")) return;
        long now = System.currentTimeMillis();
        if (toast == null || now - toastTime >= TOAST) {
            toast = QUEUE.pollFirst();
            toastTime = now;
        }
        if (toast == null) return;
        float k = FxMath.popup(now - toastTime, TOAST);
        if (k < 0.05f) return;
        int w = mc.textRenderer.getWidth(toast) + 28;
        int top = AnonVisual.config.island ? Island.Y + Island.H + 4 : 6;
        context.getMatrices().push();
        context.getMatrices().translate(context.getScaledWindowWidth() / 2f, top + 9, 400);
        context.getMatrices().scale(k, k, 1f);
        int color = Settings.color("alerts");
        Glass.capture(context);
        Glass.panel(context, -w / 2f, -9, w, 18, 9, color, 0.28f);
        Glass.fill(context, -w / 2f + 8, -2.5f, 5, 5, 2.5f, color, 1f);
        context.drawText(mc.textRenderer, toast, -w / 2 + 19, -4, 0xFF000000 | Theme.text(), Theme.shadow(true));
        context.getMatrices().pop();
        context.draw();
    }

    /** Блоки HUD этой группы. */
    static void hud(DrawContext context, MinecraftClient mc) {
        block(context, "freeSlots", () -> line(context, "freeSlots", "Свободно " + freeSlots(mc) + " / 36"));
        block(context, "netherCoords", () -> {
            int x = mc.player.getBlockX();
            int z = mc.player.getBlockZ();
            if (mc.world.getRegistryKey() == World.OVERWORLD) {
                line(context, "netherCoords", "Незер  " + Math.floorDiv(x, 8) + "  " + Math.floorDiv(z, 8));
            } else if (mc.world.getRegistryKey() == World.NETHER) {
                line(context, "netherCoords", "Верхний мир  " + x * 8 + "  " + z * 8);
            }
        });
        block(context, "dayCycle", () -> {
            if (mc.world.getRegistryKey() != World.OVERWORLD) return;
            if (AnonVisual.config.dayTime) {
                line(context, "dayCycle", "Выключи «Время суток»");
                return;
            }
            long time = mc.world.getTimeOfDay();
            line(context, "dayCycle", (QolLogic.night(time) ? "До утра " : "До ночи ")
                    + QolLogic.clock(QolLogic.secondsToChange(time)));
        });
        block(context, "saturation", () -> line(context, "saturation",
                String.format("Насыщение %.1f", mc.player.getHungerManager().getSaturationLevel())));
        block(context, "elytraHud", () -> {
            ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
            if (!chest.isOf(Items.ELYTRA) || !(mc.player.isGliding() || Settings.on("elytraHud.always"))) return;
            double dx = mc.player.getX() - mc.player.prevX;
            double dy = mc.player.getY() - mc.player.prevY;
            double dz = mc.player.getZ() - mc.player.prevZ;
            Hud.label(context, "elytraHud", String.format("Элитры %d%%   %.0f бл/с   Y %d",
                    durability(chest), Math.sqrt(dx * dx + dy * dy + dz * dz) * 20, mc.player.getBlockY()));
        });
        block(context, "pickupLog", () -> pickupLog(context, mc));
    }

    private static void line(DrawContext context, String id, String text) {
        Hud.label(context, id, text, Settings.on(id + ".dot"));
    }

    private static void block(DrawContext context, String id, Runnable draw) {
        Hud.element(context, id, Extras.on(id), draw);
    }

    private static void pickupLog(DrawContext context, MinecraftClient mc) {
        int rows = Math.min(LOG.size(), Settings.getInt("pickupLog.rows"));
        if (rows == 0) return;
        List<Pickup> shown = LOG.subList(LOG.size() - rows, LOG.size());
        List<String> texts = new ArrayList<>();
        int width = 60;
        for (Pickup entry : shown) {
            String text = "+" + entry.count + "  " + mc.textRenderer.trimToWidth(entry.name, 110);
            texts.add(text);
            width = Math.max(width, mc.textRenderer.getWidth(text) + 32);
        }
        int[] p = AnonVisual.config.position("pickupLog");
        // широкий список сдвигается влево, чтобы не выходить за край экрана
        float scale = AnonVisual.config.scale("pickupLog");
        int overflow = Math.round(p[0] + width * scale) - (context.getScaledWindowWidth() - 2);
        int x = p[0] - (Hud.editing || overflow <= 0 ? 0 : (int) Math.ceil(overflow / scale));
        Hud.panel(context, "pickupLog", x, p[1], width, rows * 18 + 4);
        for (int i = 0; i < rows; i++) {
            context.drawItem(shown.get(i).icon, x + 5, p[1] + 3 + i * 18);
            Hud.text(context, "pickupLog", texts.get(i), x + 25, p[1] + 7 + i * 18);
        }
    }
}
