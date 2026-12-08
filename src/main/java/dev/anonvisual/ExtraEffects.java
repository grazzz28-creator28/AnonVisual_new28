package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;

/** Следит за твоими ударами: маркер попадания и эффект победы. */
public final class ExtraEffects {
    public static long lastHit;
    private static LivingEntity victim;

    private ExtraEffects() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) {
                lastHit = System.currentTimeMillis();
                victim = entity instanceof LivingEntity living && living.isAlive() ? living : null;
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (victim == null) return;
            // эффект только если цель погибла вскоре после твоего удара
            if (mc.player == null || mc.world == null || System.currentTimeMillis() - lastHit > 3000
                    || victim.getWorld() != mc.world) {
                victim = null;
                return;
            }
            if (mc.isPaused() || !victim.isDead()) return;
            if (Extras.on("killEffect")) SmoothFx.victory(victim);
            victim = null;
        });
    }
}
