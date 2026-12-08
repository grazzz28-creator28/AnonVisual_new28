package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

/** Стеклянный хотбар в форме капсулы с номерами ячеек. */
public final class Hotbar {
    // края подсветки (в номерах ячеек): движутся с разной скоростью
    private static float leftEdge = -1;
    private static float rightEdge = -1;
    private static int previous = -1;
    private static int direction = 1;
    // пружина подъёма для каждой ячейки
    private static final float[] lift = new float[9];
    private static final float[] velocity = new float[9];
    private static long last = System.nanoTime();

    private Hotbar() {}

    private static void animate(int selected, float dt) {
        boolean enabled = AnonVisual.config.hotbarAnim;
        if (!enabled || leftEdge < 0) {
            leftEdge = selected;
            rightEdge = selected;
            previous = selected;
            for (int i = 0; i < 9; i++) {
                lift[i] = 0;
                velocity[i] = 0;
            }
            return;
        }
        if (selected != previous) {
            direction = selected > previous ? 1 : -1;
            previous = selected;
        }

        float speed = Settings.get("hotbarAnim.speed");
        float slow = speed * (1f - 0.65f * Settings.get("hotbarAnim.stretch"));
        leftEdge = approach(leftEdge, selected, direction > 0 ? slow : speed, dt);
        rightEdge = approach(rightEdge, selected, direction > 0 ? speed : slow, dt);
        // при резкой смене направления края не должны меняться местами
        if (rightEdge < leftEdge) {
            float middle = (leftEdge + rightEdge) / 2;
            leftEdge = middle;
            rightEdge = middle;
        }

        // пружина считается мелкими шагами, чтобы не дрожать при низком FPS
        float stiffness = 380f;
        float ratio = 1f - 0.65f * Settings.get("hotbarAnim.bounce");
        float damping = 2f * ratio * (float) Math.sqrt(stiffness);
        float height = Settings.get("hotbarAnim.lift");
        int steps = Math.max(1, (int) Math.ceil(dt * 240));
        float step = dt / steps;
        for (int i = 0; i < 9; i++) {
            float target = i == selected ? height : 0;
            for (int n = 0; n < steps; n++) {
                velocity[i] += ((target - lift[i]) * stiffness - velocity[i] * damping) * step;
                lift[i] += velocity[i] * step;
            }
        }
    }

    private static float approach(float value, float target, float speed, float dt) {
        return value + (target - value) * (1 - (float) Math.exp(-speed * dt));
    }

    public static void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        int center = context.getScaledWindowWidth() / 2;
        int height = context.getScaledWindowHeight();
        int y = height - 23;       // выше края экрана и ниже полосы опыта
        int first = center - 90;   // левый край первой ячейки

        int color = Settings.color("hotbar");
        float tint = Settings.get("hotbar.tint");
        float dim = Settings.get("hotbar.dim");
        float radius = Settings.get("hotbar.radius");

        Glass.capture(context);
        int view = Settings.getInt("hotbar.view"); // 0 капсула, 1 раздельный, 2 подчёркивание, 3 без фона
        if (view == 0 || view == 2) {
            Glass.panel(context, center - 96, y, 192, 22, radius, color, tint, dim);
        } else if (view == 1) {
            for (int i = 0; i < 9; i++) {
                Glass.panel(context, first + i * 20 + 0.75f, y, 18.5f, 22, Math.min(radius, 9), color, tint, dim);
            }
        }

        int selected = mc.player.getInventory().selectedSlot;
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        animate(selected, dt);

        // подсветка тянется в пути и становится чуть тоньше
        float sx = first + leftEdge * 20;
        float sw = (rightEdge - leftEdge) * 20 + 20;
        float squish = Math.min(2.5f, Math.max(0, sw - 20) / 14f);
        float sr = Math.min(radius, 8);
        float strength = Settings.get("hotbar.select");
        if (view == 2) {
            // вместо рамки: светящаяся черта под ячейкой
            if (Settings.on("hotbar.glow")) {
                Glass.fill(context, sx + 2, y + 17.5f, sw - 4, 5, 2.5f, color, 0.4f * strength);
            }
            Glass.fill(context, sx + 3, y + 18.5f, sw - 6, 2.5f, 1.25f, color, Math.min(1, strength + 0.4f));
        } else {
            if (Settings.on("hotbar.glow")) {
                Glass.fill(context, sx - 1, y + squish, sw + 2, 22 - squish * 2, sr + 1, color, 0.4f * strength);
            }
            Glass.fill(context, sx, y + 1 + squish, sw, 20 - squish * 2, sr, 0xFFFFFF, strength);
            Glass.fill(context, sx + 1, y + 2 + squish, sw - 2, 18 - squish * 2, Math.max(0, sr - 1), color, strength);
        }

        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            int ix = first + i * 20 + 2;
            float scale = 1f + 0.18f * lift[i];
            // выбранный предмет увеличивается и приподнимается
            context.getMatrices().push();
            context.getMatrices().translate(ix + 8, y + 11 - 3f * lift[i], 0);
            context.getMatrices().scale(scale, scale, 1f);
            context.getMatrices().translate(-(ix + 8), -(y + 11), 0);
            context.drawItem(stack, ix, y + 3);
            context.drawStackOverlay(mc.textRenderer, stack, ix, y + 3);
            context.getMatrices().pop();
        }

        if (Settings.on("hotbar.numbers")) {
            context.getMatrices().push();
            context.getMatrices().translate(0, 0, 300); // номера поверх предметов
            for (int i = 0; i < 9; i++) {
                context.getMatrices().push();
                context.getMatrices().translate(first + i * 20 + 3, y + 2, 0);
                context.getMatrices().scale(0.65f, 0.65f, 1f);
                context.drawText(mc.textRenderer, String.valueOf(i + 1), 0, 0,
                        i == selected ? 0xFF000000 | Theme.text() : Settings.textColor("hotbar"),
                        Theme.shadow(true));
                context.getMatrices().pop();
            }
            context.getMatrices().pop();
        }

        boolean rightHanded = mc.player.getMainArm() == Arm.RIGHT;

        // ячейка второй руки
        ItemStack offhand = mc.player.getOffHandStack();
        if (!offhand.isEmpty()) {
            int ox = rightHanded ? center - 122 : center + 100;
            if (view != 3) Glass.panel(context, ox, y, 22, 22, radius, color, tint, dim);
            context.drawItem(offhand, ox + 3, y + 3);
            context.drawStackOverlay(mc.textRenderer, offhand, ox + 3, y + 3);
        }

        // индикатор атаки, если в настройках игры выбран вариант «на хотбаре»
        if (mc.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR) {
            float progress = mc.player.getAttackCooldownProgress(0f);
            if (progress < 1f) {
                int ax = rightHanded ? center + 100 : center - 104;
                Glass.fill(context, ax, y + 2, 4, 18, 2, Theme.overlay(), 0.25f);
                Glass.fill(context, ax, y + 2 + 18 * (1 - progress), 4, 18 * progress,
                        Math.min(2, 9 * progress), color, 1f);
            }
        }
        context.draw();
    }
}
