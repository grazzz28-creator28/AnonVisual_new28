package dev.anonvisual;

import dev.anonvisual.mixin.HandledScreenAccess;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.block.Block;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.DyeColor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ShulkerView: показывает содержимое шалкера. В инвентаре, при наведении, рядом с курсором появляется сетка предметов,
 * а над шалкером, лежащим на земле, висит маленькая панель с его содержимым. Только вид, данные берутся из самого предмета.
 */
public final class ShulkerView {
    private static final int CELL = 18;

    private ShulkerView() {}

    public static void register() {
        // длинный список предметов в обычной подсказке заменяется сеткой
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!Extras.on("shulkerView") || !Settings.on("shulkerView.inventory")) return;
            if (isShulker(stack) && !contents(stack).isEmpty() && lines.size() > 1) {
                Object first = lines.get(0);
                lines.clear();
                lines.add((net.minecraft.text.Text) first);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?>)) return;
            ScreenEvents.afterRender(screen).register((s, context, mx, my, delta) -> renderTooltip(s, context, mx, my));
        });
    }

    static boolean isShulker(ItemStack stack) {
        return !stack.isEmpty() && Block.getBlockFromItem(stack.getItem()) instanceof ShulkerBoxBlock;
    }

    static List<ItemStack> contents(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        ContainerComponent c = stack.get(DataComponentTypes.CONTAINER);
        if (c == null) return out;
        for (ItemStack s : c.iterateNonEmpty()) out.add(s);
        return out;
    }

    private static int colorOf(ItemStack stack) {
        DyeColor dye = stack.getItem() instanceof net.minecraft.item.BlockItem bi
                && bi.getBlock() instanceof ShulkerBoxBlock sb ? sb.getColor() : null;
        return dye == null ? 0x956A95 : dye.getEntityColor() & 0xFFFFFF;
    }

    private static void renderTooltip(Object screen, DrawContext context, int mx, int my) {
        if (!Extras.on("shulkerView") || !Settings.on("shulkerView.inventory")) return;
        if (!(screen instanceof HandledScreen<?> hs)) return;
        Slot slot = ((HandledScreenAccess) hs).anonvisual$focused();
        if (slot == null || !slot.hasStack()) return;
        ItemStack stack = slot.getStack();
        if (!isShulker(stack)) return;
        List<ItemStack> items = contents(stack);
        if (items.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int cols = 9;
        int rows = (items.size() + cols - 1) / cols;
        int w = cols * CELL + 8, h = rows * CELL + 8 + 11;
        int x = mx + 12, y = my + 14;
        int sw = context.getScaledWindowWidth(), sh = context.getScaledWindowHeight();
        if (x + w > sw - 4) x = Math.max(4, mx - w - 8);
        if (y + h > sh - 4) y = Math.max(4, sh - h - 4);
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 450);
        drawPanel(context, mc, items, stack, x, y, w, h, cols);
        context.getMatrices().pop();
    }

    private static void drawPanel(DrawContext context, MinecraftClient mc, List<ItemStack> items, ItemStack stack,
                                  int x, int y, int w, int h, int cols) {
        int accent = 0xFF000000 | colorOf(stack);
        context.fill(x - 1, y - 1, x + w + 1, y + h + 1, accent);
        context.fill(x, y, x + w, y + h, 0xF0121018);
        context.fill(x, y, x + w, y + 11, (accent & 0x00FFFFFF) | 0x66000000);
        int total = 0;
        for (ItemStack s : items) total += s.getCount();
        context.drawText(mc.textRenderer, "Шалкер: " + items.size() + " видов, " + total + " шт.", x + 4, y + 2, 0xFFFFFFFF, false);
        for (int i = 0; i < items.size(); i++) {
            int cx = x + 4 + (i % cols) * CELL;
            int cy = y + 11 + 4 + (i / cols) * CELL;
            context.fill(cx, cy, cx + 17, cy + 17, 0x40FFFFFF);
            context.drawItem(items.get(i), cx + 1, cy + 1);
            context.drawStackOverlay(mc.textRenderer, items.get(i), cx + 1, cy + 1);
        }
    }

    /** Панели над шалкерами на земле. Вызывается из общего рисования HUD. */
    static void renderWorld(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("shulkerView") || !Settings.on("shulkerView.ground") || mc.world == null || mc.player == null) return;
        double range = Settings.get("shulkerView.range");
        float size = Settings.get("shulkerView.size");
        List<ItemEntity> found = new ArrayList<>();
        for (net.minecraft.entity.Entity e : mc.world.getEntities()) {
            if (e instanceof ItemEntity ie && ie.isAlive() && isShulker(ie.getStack())
                    && mc.player.distanceTo(ie) <= range && !contents(ie.getStack()).isEmpty()) found.add(ie);
        }
        found.sort(Comparator.comparingDouble(mc.player::distanceTo));
        for (int n = 0; n < Math.min(3, found.size()); n++) {
            ItemEntity ie = found.get(n);
            Projection.Point p = Waypoints.screen(ie.getX(), ie.getY() + ie.getHeight() + 0.45, ie.getZ(), width, height);
            if (p == null) continue;
            List<ItemStack> items = contents(ie.getStack());
            int cols = 9;
            int rows = (items.size() + cols - 1) / cols;
            int w = cols * CELL + 8, h = rows * CELL + 8 + 11;
            double dist = mc.player.distanceTo(ie);
            float s = size * (float) Math.max(0.45, Math.min(1.2, 9 / Math.max(4, dist)));
            context.getMatrices().push();
            context.getMatrices().translate(p.x(), p.y(), 300);
            context.getMatrices().scale(s, s, 1f);
            drawPanel(context, mc, items, ie.getStack(), -w / 2, -h, w, h, cols);
            context.getMatrices().pop();
        }
    }
}
