package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Prediction: линия полёта метательного предмета, который держишь в руке (жемчуг, снежок, яйцо, зелья,
 * пузырёк опыта, трезубец, заряд ветра, лук и арбалет) и метка, куда он упадёт. Только рисунок, ничего не отправляется.
 * Расчёт повторяет обычную физику игры, поэтому на серверах с изменённой физикой может отличаться.
 */
public final class Prediction {
    private Prediction() {}

    /** Параметры полёта: скорость, сила тяжести, сопротивление воздуха и воды, подъём угла броска. */
    private record Shot(double speed, double gravity, double air, double water, float pitchOffset, double radius) {}

    private static Shot shotFor(MinecraftClient mc, ItemStack s) {
        if (s.isEmpty()) return null;
        if (s.isOf(Items.ENDER_PEARL) || s.isOf(Items.SNOWBALL) || s.isOf(Items.EGG))
            return new Shot(1.5, 0.03, 0.99, 0.8, 0f, 0.25);
        if (s.isOf(Items.SPLASH_POTION) || s.isOf(Items.LINGERING_POTION))
            return new Shot(0.5, 0.05, 0.99, 0.8, -20f, 2.0);
        if (s.isOf(Items.EXPERIENCE_BOTTLE)) return new Shot(0.7, 0.07, 0.99, 0.8, -20f, 0.4);
        if (s.isOf(Items.WIND_CHARGE)) return new Shot(1.5, 0.0, 1.0, 1.0, 0f, 0.6);
        if (s.isOf(Items.TRIDENT) && Settings.on("prediction.tridents") && mc.player.isUsingItem()
                && mc.player.getActiveItem() == s)
            return new Shot(2.5, 0.05, 0.99, 0.99, 0f, 0.3);
        if (s.getItem() instanceof BowItem && Settings.on("prediction.arrows") && mc.player.isUsingItem()
                && mc.player.getActiveItem() == s) {
            float pull = BowItem.getPullProgress(mc.player.getItemUseTime());
            if (pull < 0.1f) return null;
            return new Shot(pull * 3.0, 0.05, 0.99, 0.6, 0f, 0.3);
        }
        if (s.getItem() instanceof CrossbowItem && Settings.on("prediction.arrows") && CrossbowItem.isCharged(s))
            return new Shot(3.15, 0.05, 0.99, 0.6, 0f, 0.3);
        return null;
    }

    static void render(Draw d, MinecraftClient mc, long now, float delta) {
        if (!Extras.on("prediction") || mc.world == null || mc.player == null || mc.currentScreen != null) return;
        ItemStack held = mc.player.getMainHandStack();
        Shot shot = shotFor(mc, held);
        if (shot == null) {
            held = mc.player.getOffHandStack();
            shot = shotFor(mc, held);
        }
        if (shot == null) return;

        float yaw = mc.player.getYaw(delta), pitch = mc.player.getPitch(delta);
        // направление так же, как у самой игры
        double fx = -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        double fy = -Math.sin(Math.toRadians(pitch + shot.pitchOffset()));
        double fz = Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        Vec3d dir = new Vec3d(fx, fy, fz).normalize().multiply(shot.speed());
        Vec3d own = mc.player.getVelocity();
        Vec3d vel = dir.add(own.x, mc.player.isOnGround() ? 0 : own.y, own.z);
        Vec3d pos = mc.player.getLerpedPos(delta).add(0, mc.player.getEyeHeight(mc.player.getPose()) - 0.1, 0);

        List<double[]> pts = new ArrayList<>();
        Vec3d hitAt = null;
        BlockHitResult blockHit = null;
        Entity hitEntity = null;
        for (int i = 0; i < 160; i++) {
            Vec3d next = pos.add(vel);
            BlockHitResult br = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, mc.player));
            Vec3d end = br.getType() == HitResult.Type.MISS ? next : br.getPos();
            // живые существа на пути
            Box sweep = new Box(pos, end).expand(1.0);
            double best = Double.MAX_VALUE;
            Entity found = null;
            Vec3d foundAt = null;
            for (Entity e : mc.world.getOtherEntities(mc.player, sweep, x -> x.isAlive() && !x.isSpectator() && x.canHit())) {
                Optional<Vec3d> hit = e.getBoundingBox().expand(0.3).raycast(pos, end);
                if (hit.isPresent()) {
                    double dist = pos.squaredDistanceTo(hit.get());
                    if (dist < best) {
                        best = dist;
                        found = e;
                        foundAt = hit.get();
                    }
                }
            }
            if (found != null) {
                pts.add(new double[]{foundAt.x, foundAt.y, foundAt.z});
                hitAt = foundAt;
                hitEntity = found;
                break;
            }
            pts.add(new double[]{end.x, end.y, end.z});
            if (br.getType() != HitResult.Type.MISS) {
                hitAt = br.getPos();
                blockHit = br;
                break;
            }
            pos = next;
            boolean wet = !mc.world.getFluidState(net.minecraft.util.math.BlockPos.ofFloored(pos)).isEmpty();
            double drag = wet ? shot.water() : shot.air();
            vel = vel.multiply(drag).subtract(0, shot.gravity(), 0);
            if (pos.y < mc.world.getBottomY() - 8) break;
        }
        if (pts.size() < 2) return;

        int rgb = Settings.color("prediction");
        boolean onTarget = hitEntity != null && Settings.on("prediction.entities");
        int col = onTarget ? 0xFF4A4A : rgb;
        double width = Settings.get("prediction.width");
        int style = Settings.getInt("prediction.style");
        // первые точки у самой камеры не рисуем: линия не должна закрывать обзор
        List<double[]> drawn = pts.size() > 3 ? new ArrayList<>(pts.subList(1, pts.size())) : pts;
        if (style == 1) {
            for (int i = 0; i < drawn.size(); i += 2) {
                double[] p = drawn.get(i);
                d.dot(p[0], p[1], p[2], width * 1.3, col, 0.95);
            }
        } else if (style == 2) {
            d.comet(reverse(drawn), width * 1.6, 0.9, col);
        } else {
            d.line(drawn, width, 0.9, col, false);
        }
        if (hitAt != null && Settings.on("prediction.landing")) {
            double pulse = 0.85 + 0.15 * Math.sin(now / 160.0);
            d.orb(hitAt.x, hitAt.y, hitAt.z, 0.16, col, 0.95);
            if (blockHit != null && blockHit.getSide() == net.minecraft.util.math.Direction.UP) {
                d.ground(0, hitAt.x, hitAt.y + 0.03, hitAt.z, shot.radius() * pulse, 0, 0.05, col, 0.85, 0.12);
            } else if (hitEntity != null) {
                Box b = hitEntity.getBoundingBox();
                d.ground(0, hitEntity.getX(), b.minY + 0.03, hitEntity.getZ(), Math.max(0.5, hitEntity.getWidth() * 0.8) * pulse,
                        0, 0.05, 0xFF4A4A, 0.9, 0.14);
            }
        }
    }

    private static List<double[]> reverse(List<double[]> list) {
        List<double[]> out = new ArrayList<>(list);
        java.util.Collections.reverse(out);
        return out;
    }
}
