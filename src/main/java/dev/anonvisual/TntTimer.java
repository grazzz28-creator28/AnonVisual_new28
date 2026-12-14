package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;

/** TNT Timer: над зажжённым динамитом показывает, сколько секунд осталось до взрыва. */
public final class TntTimer {
    private TntTimer() {}

    static void render(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("tntTimer") || mc.world == null || mc.player == null) return;
        double range = Settings.get("tntTimer.range");
        float size = Settings.get("tntTimer.size");
        boolean bar = Settings.on("tntTimer.bar");
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof TntEntity tnt) || !tnt.isAlive()) continue;
            double dist = mc.player.distanceTo(tnt);
            if (dist > range) continue;
            float ticks = Math.max(0, tnt.getFuse() - mc.getRenderTickCounter().getTickDelta(false));
            double ex = tnt.getX(), ey = tnt.getY() + tnt.getHeight() + 0.55, ez = tnt.getZ();
            Projection.Point p = Waypoints.screen(ex, ey, ez, width, height);
            if (p == null) continue;
            float left = ticks / 20f;
            float k = Math.max(0, Math.min(1, ticks / 80f)); // 4 секунды = полный запас
            int color = mixColor(0xFF4A4A, 0x6BFF8A, k);
            // чем ближе взрыв, тем крупнее и ярче
            float pulse = 1 + (left < 1.5f ? 0.12f * (float) Math.sin(System.nanoTime() / 6e7) : 0f);
            float scale = size * (1 + 0.5f * (1 - k)) * pulse * (float) Math.max(0.6, Math.min(1.4, 14 / Math.max(6, dist)));
            String text = String.format("%.1f", left);
            context.getMatrices().push();
            context.getMatrices().translate(p.x(), p.y(), 0);
            context.getMatrices().scale(scale, scale, 1f);
            context.drawText(mc.textRenderer, text, -mc.textRenderer.getWidth(text) / 2, -4, 0xFF000000 | color, true);
            if (bar) {
                int bw = 24;
                context.fill(-bw / 2, 7, bw / 2, 9, 0x88000000);
                context.fill(-bw / 2, 7, -bw / 2 + Math.round(bw * k), 9, 0xFF000000 | color);
            }
            context.getMatrices().pop();
        }
    }

    private static int mixColor(int from, int to, float k) {
        return EspShapes.mix(from, to, k);
    }
}
