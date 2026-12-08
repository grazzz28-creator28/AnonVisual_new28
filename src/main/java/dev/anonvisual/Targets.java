package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/** Цель под прицелом, серия ударов, метка смерти и сердцебиение. */
public final class Targets {
    private static int comboTarget = -1;
    private static int combo;
    private static long comboTime;

    private static BlockPos death;
    private static Object deathWorld; // ключ измерения, где произошла смерть
    private static Object currentWorld;
    private static boolean wasDead;
    private static int heartTicks;

    private Targets() {}

    /** Живое существо под прицелом. Невидимых не показываем. */
    public static LivingEntity looked() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.targetedEntity instanceof LivingEntity living && living.isAlive() && !living.isInvisible()
                ? living : null;
    }

    /** Сколько ударов подряд по одной цели; 0, если серия закончилась. */
    public static int combo() {
        long timeout = (long) (Settings.get("hitCounter.timeout") * 1000);
        return System.currentTimeMillis() - comboTime > timeout ? 0 : combo;
    }

    /** Точка последней смерти в текущем измерении или null. */
    public static BlockPos death() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world != null && mc.world.getRegistryKey().equals(deathWorld) ? death : null;
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity) {
                combo = entity.getId() == comboTarget && combo() > 0 ? combo + 1 : 1;
                comboTarget = entity.getId();
                comboTime = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null) {
                // вышли из мира: старые данные больше не нужны
                currentWorld = null;
                death = null;
                combo = 0;
                wasDead = false;
                return;
            }
            if (mc.isPaused()) return;
            if (currentWorld != mc.world) {
                currentWorld = mc.world;
                combo = 0;
            }
            Config c = AnonVisual.config;

            boolean dead = mc.player.isDead();
            if (dead && !wasDead) {
                death = mc.player.getBlockPos();
                deathWorld = mc.world.getRegistryKey();
            }
            wasDead = dead;

            boolean low = c.lowHealth && Settings.on("lowHealth.heartbeat") && !dead
                    && !mc.player.isCreative() && !mc.player.isSpectator()
                    && mc.player.getHealth() <= Settings.getInt("lowHealth.hearts") * 2;
            if (low && --heartTicks <= 0) {
                mc.player.playSound(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 0.7f, 1f);
                heartTicks = 20;
            }
        });
    }
}
