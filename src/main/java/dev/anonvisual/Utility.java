package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Перезарядка предметов, заряд лука и след своих снарядов. */
public final class Utility {
    private record Cooling(ItemStack icon, float progress, float seconds) {}

    private static final Map<Identifier, CooldownClock> CLOCKS = new HashMap<>();
    private static final List<Cooling> COOLING = new ArrayList<>();
    private static long ticks;

    private Utility() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null) {
                CLOCKS.clear();
                COOLING.clear();
                return;
            }
            if (mc.isPaused()) return;
            ticks++;
            cooldowns(mc);
        });
    }

    private static void cooldowns(MinecraftClient mc) {
        COOLING.clear();
        if (!Extras.on("cooldowns")) {
            CLOCKS.clear();
            return;
        }
        var manager = mc.player.getItemCooldownManager();
        var inventory = mc.player.getInventory();
        Map<Identifier, ItemStack> active = new java.util.LinkedHashMap<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            // предметы одной группы перезаряжаются вместе и показываются одной строкой
            if (!stack.isEmpty() && manager.isCoolingDown(stack)) active.putIfAbsent(manager.getGroup(stack), stack);
        }
        CLOCKS.keySet().retainAll(active.keySet());
        active.forEach((group, stack) -> {
            float progress = manager.getCooldownProgress(stack, 0f);
            float seconds = CLOCKS.computeIfAbsent(group, key -> new CooldownClock()).update(progress, ticks);
            COOLING.add(new Cooling(stack, progress, seconds));
        });
    }

    /** Шкала под прицелом, пока натягивается лук или замахивается трезубец. */
    static void bowCharge(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("bowCharge") || !mc.player.isUsingItem() || !mc.options.getPerspective().isFirstPerson()) {
            return;
        }
        ItemStack using = mc.player.getActiveItem();
        int time = mc.player.getItemUseTime();
        float charge;
        if (using.isOf(Items.BOW)) {
            charge = BowItem.getPullProgress(time);
        } else if (using.isOf(Items.TRIDENT)) {
            charge = Math.min(1f, time / 10f); // трезубец готов к броску через 10 тиков
        } else {
            return;
        }
        boolean full = charge >= 1f;
        int color = Settings.color("bowCharge");
        float x = width / 2f - 20;
        float y = height / 2f + 14;
        Glass.fill(context, x, y, 40, 4, 2, 0x000000, 0.4f);
        if (charge > 0.03f) Glass.fill(context, x, y, 40 * charge, 4, 2, full ? 0xFFFFFF : color, 0.95f);
        if (Settings.on("bowCharge.text")) {
            String text = full ? "Готово" : Math.round(charge * 100) + "%";
            context.drawText(mc.textRenderer, text, width / 2 - mc.textRenderer.getWidth(text) / 2, (int) y + 7,
                    0xFF000000 | (full ? color : 0xFFFFFF), true);
        }
    }

    /** Блок HUD со списком перезаряжающихся предметов. */
    static void hud(DrawContext context, MinecraftClient mc) {
        Hud.element(context, "cooldowns", Extras.on("cooldowns"), () -> {
            if (COOLING.isEmpty()) return;
            int[] p = AnonVisual.config.position("cooldowns");
            int color = Settings.color("cooldowns");
            Hud.panel(context, "cooldowns", p[0], p[1], 84, COOLING.size() * 20 + 4);
            for (int i = 0; i < COOLING.size(); i++) {
                Cooling c = COOLING.get(i);
                int y = p[1] + 4 + i * 20;
                context.drawItem(c.icon(), p[0] + 5, y);
                String left = c.seconds() < 0 ? "..." : String.format("%.1f с", c.seconds());
                Hud.text(context, "cooldowns", left, p[0] + 26, y + 1);
                if (!Settings.on("cooldowns.bar")) continue;
                Glass.fill(context, p[0] + 26, y + 11, 52, 3, 1.5f, Theme.overlay(), 0.2f);
                if (c.progress() > 0.03f) {
                    Glass.fill(context, p[0] + 26, y + 11, 52 * c.progress(), 3, 1.5f, color, 1f);
                }
            }
        });
    }
}
