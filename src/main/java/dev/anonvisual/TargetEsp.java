package dev.anonvisual;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

/**
 * TargetESP: маркер на одной цели, под прицелом или только что ударенной.
 * Показывается, только пока цель действительно видна: за стеной и у невидимых его нет.
 */
public final class TargetEsp {
    private static final double RANGE = 32;
    private static final EspTracker<LivingEntity> TRACKER = new EspTracker<>();

    private static LivingEntity hit; // по этой цели только что ударили
    private static long hitTime;
    private static double health = 1; // плавная доля здоровья показанной цели
    private static LivingEntity healthOf;

    private TargetEsp() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, result) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                hit = living;
                hitTime = System.nanoTime() / 1_000_000L;
            }
            return ActionResult.PASS;
        });
    }

    static void clear() {
        TRACKER.clear();
        hit = null;
        healthOf = null;
    }

    private static boolean visible(MinecraftClient mc, LivingEntity target) {
        return target.isAlive() && !target.isRemoved() && target.getWorld() == mc.world
                && !target.isInvisible() && !target.isSpectator() && target != mc.player
                && mc.player.squaredDistanceTo(target) <= RANGE * RANGE && mc.player.canSee(target);
    }

    private static boolean allowed(LivingEntity target) {
        if (target instanceof ArmorStandEntity) return false;
        return Settings.on(target instanceof PlayerEntity ? "targetEsp.players" : "targetEsp.mobs");
    }

    static void render(Draw draw, MinecraftClient mc, long now, float delta, double dt) {
        if (!Extras.on("targetEsp")) {
            clear();
            return;
        }
        long hold = (long) (Settings.get("targetEsp.hold") * 1000);
        LivingEntity looked = Targets.looked();
        if (looked != null && allowed(looked) && visible(mc, looked)) {
            // небольшой запас убирает мигание, когда прицел соскальзывает с цели
            TRACKER.mark(looked, now, 150);
            if (looked == hit && now - hitTime < hold) TRACKER.mark(looked, hitTime, hold);
        } else if (hit != null && hit.isAlive() && now - hitTime < hold && allowed(hit)) {
            TRACKER.mark(hit, hitTime, hold);
        }
        LivingEntity wanted = TRACKER.wanted(now);
        if (wanted != null && wanted.isDead()) {
            TRACKER.release(wanted); // после гибели цели маркер плавно гаснет
        } else if (wanted != null && (!allowed(wanted) || !visible(mc, wanted))) {
            TRACKER.drop(wanted);
            if (wanted == hit) hit = null; // после укрытия маркер сам не вернётся
        }
        LivingEntity target = TRACKER.step(now, dt);
        if (target == null) return;
        // затухающий маркер тоже не должен оставаться на скрывшейся цели
        if (!target.isRemoved() && !target.isDead() && !visible(mc, target)) {
            TRACKER.drop(target);
            return;
        }
        double ratio = target.getMaxHealth() > 0 ? target.getHealth() / target.getMaxHealth() : 0;
        if (healthOf != target) {
            healthOf = target;
            health = ratio;
        } else {
            health += (ratio - health) * (1 - Math.exp(-8 * dt));
        }
        long sinceHit = now - hitTime;
        double pulse = target == hit && sinceHit < 280 ? 1 - sinceHit / 280.0 : 0;
        int[] colors = EspShapes.colors(Settings.getInt("targetEsp.palette"), health,
                now % 6000 / 6000.0, Settings.color("targetEsp"));
        Vec3d at = target.getLerpedPos(delta);
        EspShapes.draw(draw, Settings.getInt("targetEsp.view"), at.x, at.y, at.z, target.getWidth(),
                target.getHeight(), Settings.get("targetEsp.size"),
                now / 1000.0 * Settings.get("targetEsp.speed"), TRACKER.fade(), pulse, colors);
    }
}
