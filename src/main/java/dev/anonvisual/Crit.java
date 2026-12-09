package dev.anonvisual;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.RotationAxis;

/** Эффект критического удара: анимация вокруг цели, надпись и цветная вспышка. */
public final class Crit {
    private static final long TEXT_TIME = 900;
    private static final long FLASH_TIME = 380;

    private static long started;

    private Crit() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && Extras.on("critEffect") && entity instanceof LivingEntity living
                    && predict(player, living)) {
                started = System.currentTimeMillis();
                if (!living.isInvisible()) SmoothFx.crit(living, player.getYaw());
                if (Settings.on("critEffect.sound") && !Extras.on("sounds")) { // при включённом Sounds звук крита задаёт он
                    player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.5f);
                }
            }
            return ActionResult.PASS;
        });
    }

    /**
     * Будет ли удар критическим. Вызывается до самого удара и повторяет условия игры.
     * Окончательно решает сервер, поэтому изредка возможно расхождение.
     */
    static boolean predict(PlayerEntity player, LivingEntity target) {
        return !player.isSpectator() && target.isAlive()
                && FxMath.critical(player.getAttackCooldownProgress(0.5f), player.fallDistance,
                player.isOnGround(), player.isClimbing(), player.isTouchingWater(),
                player.hasStatusEffect(StatusEffects.BLINDNESS), player.hasVehicle(), player.isSprinting());
    }

    /** Надпись у прицела и мягкая цветная вспышка по краям экрана. */
    static void render(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("critEffect")) return;
        long age = System.currentTimeMillis() - started;
        int color = Settings.color("critEffect");

        if (Settings.on("critEffect.flash") && age < FLASH_TIME) {
            float fade = 1 - IslandAnim.smooth(age / (float) FLASH_TIME);
            int alpha = Math.round(255 * Settings.get("critEffect.strength") * fade);
            if (alpha >= 4) {
                int solid = alpha << 24 | color;
                int clear = color;
                int depth = height / 5;
                context.fillGradient(0, 0, width, depth, solid, clear);
                context.fillGradient(0, height - depth, width, height, clear, solid);
                // боковые края набраны узкими полосками: горизонтального градиента в игре нет
                for (int i = 0; i < 12; i++) {
                    float part = 1 - i / 12f;
                    int side = Math.round(alpha * part * part) << 24 | color;
                    int from = i * depth / 12;
                    int to = (i + 1) * depth / 12;
                    context.fill(from, 0, to, height, side);
                    context.fill(width - to, 0, width - from, height, side);
                }
            }
        }

        if (!Settings.on("critEffect.text")) return;
        float scale = FxMath.popup(age, TEXT_TIME);
        if (scale < 0.05f) return;
        String text = "КРИТ!";
        context.getMatrices().push();
        context.getMatrices().translate(width / 2f + 34, height / 2f - 20 - 8 * IslandAnim.smooth(age / (float) TEXT_TIME), 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-10));
        context.getMatrices().scale(scale * 1.5f, scale * 1.5f, 1f);
        context.drawText(mc.textRenderer, text, -mc.textRenderer.getWidth(text) / 2, -4, 0xFF000000 | color, true);
        context.getMatrices().pop();
    }
}
