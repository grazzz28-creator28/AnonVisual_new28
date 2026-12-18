package dev.anonvisual;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/**
 * Плавная отрисовка эффектов в мире: мод рисует их сам на каждом кадре.
 * Проверка глубины остаётся включённой, поэтому сквозь стены ничего не видно.
 */
public final class SmoothFx {
    private static final Scene SCENE = new Scene();
    private static final TrailPath TRAIL = new TrailPath();
    private static final Map<Integer, TrailPath> ARROWS = new HashMap<>();
    private static final Ambient AMBIENT = new Ambient();
    private static final Random RANDOM = new Random();

    private static Object world;
    private static long lastFrame;
    private static Vec3d petAt; // где сейчас спутник

    private SmoothFx() {}

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void register() {
        WorldRenderEvents.LAST.register(SmoothFx::render);
    }

    // ---------- разовые эффекты ----------

    /** Удар по существу: вспышка и разлёт выбранного вида. */
    static void hit(Entity entity) {
        double x = entity.getX(), y = entity.getBodyY(0.6), z = entity.getZ();
        burstOfHit(x, y, z, entity.getWidth() * 0.5, Settings.getInt("hitParticles.count"), 1);
    }

    /** Удар по блоку: тот же эффект, но меньше. */
    static void hitBlock(double x, double y, double z) {
        burstOfHit(x, y, z, 0, Math.max(3, Settings.getInt("hitParticles.count") / 2), 0.55);
    }

    private static void burstOfHit(double x, double y, double z, double depth, int count, double scale) {
        long now = now();
        int color = Settings.color("hitParticles");
        double speed = (1.5 + Settings.get("hitParticles.power") * 6) * scale;
        // 0 огоньки, 1 звёзды, 2 кольца, 3 сердечки, 4 молнии, 5 осколки, 6 бабочки, 7 кубики
        int anim = Settings.getInt("hitParticles.anim");
        if (anim == 2) {
            for (int i = 0; i < 3; i++) {
                SCENE.wave(false, 0, x, y, z, 0, 0.1 * scale,
                        (depth + 0.5 + 0.2 * i) * scale, color, now + i * 90L, 420);
            }
            SCENE.burst(RANDOM, Scene.ORB, count / 3, x, y, z, speed, 3, 0.07 * scale, color, now, 450);
            return;
        }
        if (anim == 4) {
            int bolts = 3 + Math.min(4, count / 10);
            for (int i = 0; i < bolts; i++) {
                double a = Math.PI * 2 * (i + RANDOM.nextDouble() * 0.6) / bolts;
                double reach = (depth + 0.7) * scale;
                SCENE.bolt(new double[]{x, y, z}, new double[]{x + Math.cos(a) * reach,
                                y + (RANDOM.nextDouble() - 0.4) * 1.4 * scale, z + Math.sin(a) * reach},
                        0.13 * scale, 0.07 * scale, RANDOM.nextInt(1000), color, now, 300);
            }
            SCENE.spark(Scene.ORB, x, y, z, 0, 0, 0, 0, 0, (depth + 0.4) * scale, color, now, 200);
            return;
        }
        if (anim == 5) {
            SCENE.burst(RANDOM, Scene.SHARD, Math.min(16, count), x, y, z, speed, 8, 0.11 * scale, color, now, 600);
        } else if (anim == 6) {
            SCENE.burst(RANDOM, Scene.FLUTTER, Math.max(2, Math.min(7, count / 3)), x, y, z, speed * 0.7, -1.8,
                    0.11 * scale, color, now, 1100);
        } else if (anim == 7) {
            SCENE.burst(RANDOM, Scene.CUBE, Math.min(14, count), x, y, z, speed, 8, 0.1 * scale, color, now, 650);
        } else {
            int kind = anim == 1 ? Scene.STAR : anim == 3 ? Scene.HEART : Scene.ORB;
            double size = (anim == 3 ? 0.11 : 0.1) * scale;
            SCENE.burst(RANDOM, kind, count, x, y, z, speed, anim == 3 ? -1.5 : 3.5, size, color, now, 650);
        }
        SCENE.spark(Scene.ORB, x, y, z, 0, 0, 0, 0, 0, (depth + 0.35) * scale, color, now, 220);
    }

    static void jumpRing(double x, double y, double z, double yaw) {
        double radius = Settings.get("jumpRing.radius");
        int view = Settings.getInt("jumpRing.view");
        int color = Settings.color("jumpRing");
        long now = now();
        SCENE.wave(true, view, x, y, z, yaw, radius * 0.25, radius, color, now, 650);
        SCENE.wave(true, view, x, y, z, yaw, radius * 0.15, radius * 0.65, color, now + 130, 560);
    }

    static void landRing(double x, double y, double z, double yaw, double radius) {
        int view = Settings.getInt("landRing.view");
        int color = Settings.color("landRing");
        long now = now();
        SCENE.wave(true, view, x, y, z, yaw, 0.2, radius, color, now, 600);
        SCENE.wave(true, view, x, y + 0.02, z, yaw, 0.1, radius * 0.7, color, now + 110, 560);
        SCENE.burst(RANDOM, Scene.ORB, 10, x, y + 0.1, z, radius * 2.2, 7, 0.07, color, now, 480);
    }

    static void footprint(double x, double y, double z, double dx, double dz) {
        SCENE.print(Settings.getInt("footsteps.view"), x, y, z, dx, dz, Settings.get("footsteps.size"),
                Settings.color("footsteps"), now(), 2600);
    }

    /** Критический удар: фигура вокруг цели, витки света вдоль тела и искры. */
    static void crit(LivingEntity target, double yaw) {
        double x = target.getX(), z = target.getZ();
        double body = target.getWidth() * 0.6 + 0.2;
        double radius = body + Settings.get("critEffect.radius");
        int view = Settings.getInt("critEffect.view");
        int color = Settings.color("critEffect");
        long now = now();
        SCENE.wave(true, view, x, target.getBodyY(0.5), z, yaw, body * 0.5, radius, color, now, 480);
        SCENE.wave(true, view, x, target.getY() + 0.05, z, yaw, body * 0.4, radius * 0.8, color, now + 90, 480);
        if (Settings.on("critEffect.outline")) {
            SCENE.swirl(x, target.getY(), z, body, target.getHeight(), 2, color, now, 550);
        }
        int count = Settings.getInt("critEffect.count");
        SCENE.burst(RANDOM, Scene.STREAK, count, x, target.getBodyY(0.6), z, 7, 10, 0.1, color, now, 420);
        SCENE.burst(RANDOM, Scene.STAR, count / 3, x, target.getBodyY(0.7), z, 3.5, 3, 0.1, color, now, 600);
        SCENE.spark(Scene.ORB, x, target.getBodyY(0.6), z, 0, 0, 0, 0, 0, body + 0.4, color, now, 240);
    }

    /** Победа над целью. */
    static void victory(LivingEntity victim) {
        double x = victim.getX(), y = victim.getY(), z = victim.getZ();
        double middle = victim.getBodyY(0.5);
        int count = Settings.getInt("killEffect.count");
        int color = Settings.color("killEffect");
        // 0 столб света, 1 взрыв, 2 спираль, 3 молния, 4 фейерверк, 5 бабочки, 6 дух
        int anim = Settings.getInt("killEffect.anim");
        long now = now();
        SCENE.wave(true, 0, x, y + 0.05, z, 0, 0.3, 2.2, color, now, 750);
        if (anim == 0) {
            SCENE.beam(x, y, z, 5, 0.9, color, now, 1100);
            for (int i = 0; i < count; i++) {
                SCENE.spark(Scene.ORB, x + (RANDOM.nextDouble() - 0.5) * 0.9, y + RANDOM.nextDouble() * 1.2,
                        z + (RANDOM.nextDouble() - 0.5) * 0.9, 0, 1 + RANDOM.nextDouble() * 2.5, 0,
                        0.8, 0, 0.07, color, now + RANDOM.nextInt(250), 900);
            }
        } else if (anim == 1) {
            SCENE.burst(RANDOM, Scene.STAR, count, x, middle, z, 7, 4, 0.12, color, now, 950);
            SCENE.wave(false, 0, x, middle, z, 0, 0.2, 1.8, color, now, 500);
            SCENE.spark(Scene.ORB, x, middle, z, 0, 0, 0, 0, 0, 1.4, color, now, 300);
        } else if (anim == 2) {
            SCENE.swirl(x, y, z, victim.getWidth() * 0.6 + 0.35, 3.2, 3, color, now, 1300);
            SCENE.burst(RANDOM, Scene.ORB, count / 2, x, middle, z, 2.5, -1.5, 0.08, color, now, 1100);
        } else if (anim == 3) {
            // три удара молнии с неба подряд
            for (int strike = 0; strike < 3; strike++) {
                double[] sky = {x + (RANDOM.nextDouble() - 0.5) * 1.6, y + 8, z + (RANDOM.nextDouble() - 0.5) * 1.6};
                SCENE.bolt(sky, new double[]{x, y + 0.1, z}, 0.45, 0.22 - strike * 0.04,
                        RANDOM.nextInt(1000), color, now + strike * 170L, 260);
            }
            SCENE.burst(RANDOM, Scene.STREAK, count, x, y + 0.2, z, 7, 9, 0.09, color, now, 600);
            SCENE.spark(Scene.ORB, x, middle, z, 0, 0, 0, 0, 0, 1.5, color, now, 350);
        } else if (anim == 4) {
            for (int shot = 0; shot < 3; shot++) {
                double sx = x + (RANDOM.nextDouble() - 0.5) * 2;
                double sy = y + 2.4 + shot * 0.6;
                double sz = z + (RANDOM.nextDouble() - 0.5) * 2;
                // каждый залп своего оттенка: основной, светлый и со сдвигом каналов
                int tint = shot == 0 ? color : shot == 1 ? Draw.whiten(color, 0.45)
                        : (color << 8 & 0xFFFF00) | color >> 16;
                long at = now + shot * 280L;
                SCENE.burst(RANDOM, Scene.STREAK, count / 2 + 8, sx, sy, sz, 6, 4, 0.09, tint, at, 800);
                SCENE.burst(RANDOM, Scene.STAR, count / 6 + 3, sx, sy, sz, 3.5, 2.5, 0.09, tint, at, 950);
                SCENE.spark(Scene.ORB, sx, sy, sz, 0, 0, 0, 0, 0, 0.8, tint, at, 250);
            }
        } else if (anim == 6) {
            spirit(victim, color, count, now);
        } else {
            SCENE.burst(RANDOM, Scene.FLUTTER, Math.max(6, count / 4), x, middle, z, 3, -2.2, 0.13,
                    color, now, 2200);
            SCENE.spark(Scene.ORB, x, middle, z, 0, 0, 0, 0, 0, 1.1, color, now, 300);
        }
    }

    /** Дух: светящаяся душа выходит из цели и неспешно улетает вверх, оставляя хвост. */
    private static void spirit(LivingEntity victim, int color, int count, long now) {
        double x = victim.getX(), z = victim.getZ();
        double from = victim.getBodyY(0.55);
        int pale = Draw.whiten(color, 0.55);
        double sway = RANDOM.nextBoolean() ? 0.22 : -0.22;
        // хвост тянется следом за головой: каждая искра стартует чуть позже и летит так же
        for (int i = 0; i < 12; i++) {
            double fade = 1 - i / 14.0;
            SCENE.spark(Scene.ORB, x, from, z, sway, 2.0, -sway * 0.6, 0, 0,
                    (i == 0 ? 0.62 : 0.42) * fade, i == 0 ? pale : color, now + i * 70L, 1900 - i * 40L);
        }
        // светлое облачко вокруг головы
        SCENE.spark(Scene.ORB, x, from, z, sway, 2.0, -sway * 0.6, 0, 0, 1.1, pale, now, 1900);
        // мерцающие искорки поднимаются вокруг
        for (int i = 0; i < Math.max(6, count / 4); i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2;
            double r = 0.15 + RANDOM.nextDouble() * 0.35;
            SCENE.spark(i % 3 == 0 ? Scene.STAR : Scene.ORB, x + Math.cos(a) * r, from - RANDOM.nextDouble() * 0.5,
                    z + Math.sin(a) * r, sway * 0.7, 1.2 + RANDOM.nextDouble() * 1.4, 0, 0.3, 0,
                    0.07 + RANDOM.nextDouble() * 0.06, pale, now + RANDOM.nextInt(500), 1300);
        }
    }

    // ---------- отрисовка кадра ----------

    private static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        long now = now();
        if (world != mc.world) {
            world = mc.world;
            SCENE.clear();
            TRAIL.clear();
            ARROWS.clear();
            AMBIENT.clear();
            Winter.clear();
            petAt = null;
            TargetEsp.clear();
        }
        double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;

        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Vec3d camera = context.camera().getPos();
        // сначала снег: он рисуется своим слоем с текстурой и светом мира, а уже поверх него частицы и следы
        RenderLayer snowLayer = Winter.layer(mc);
        if (snowLayer != null) {
            Winter.renderSnow(immediate.getBuffer(snowLayer), matrix, camera, mc, now);
            immediate.draw(snowLayer);
        }
        VertexConsumer buffer = immediate.getBuffer(RenderLayer.getDebugQuads());
        Draw draw = new Draw((x, y, z, color) -> buffer.vertex(matrix, x, y, z).color(color),
                camera.x, camera.y, camera.z);
        float delta = context.tickCounter().getTickDelta(true);

        trail(draw, mc, now, delta);
        arrows(draw, mc, now, delta);
        aura(draw, mc, now, delta);
        costume(draw, mc, now, delta);
        pet(draw, mc, now, delta, dt);
        Winter.render(draw, mc, now);
        ambient(draw, mc, now, dt);
        TargetEsp.render(draw, mc, now, delta, dt);
        ShaderEsp.render(draw, mc, now, delta);
        CustomHitBox.render(draw, mc, delta);
        HitRange.render(draw, mc, now, delta);
        Prediction.render(draw, mc, now, delta);
        blockOverlay(draw, mc, now, camera);
        SCENE.draw(draw, now);

        immediate.draw(RenderLayer.getDebugQuads());
    }

    private static BlockPos overlayPos;
    private static long overlayStart;

    /** Заливка блока под прицелом: плавно появляется, когда прицел переходит на другой блок. */
    private static void blockOverlay(Draw draw, MinecraftClient mc, long now, Vec3d camera) {
        if (!Extras.on("blockOverlay") || !(mc.crosshairTarget instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            overlayPos = null;
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (!pos.equals(overlayPos)) {
            overlayPos = pos;
            overlayStart = now;
        }
        VoxelShape shape = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
        if (shape.isEmpty()) return;
        Box box = shape.getBoundingBox();
        double fade = Scene.easeOut(Math.min(1.0, (now - overlayStart) / 180.0));
        BlockOverlay.draw(draw,
                new double[]{pos.getX() + box.minX, pos.getY() + box.minY, pos.getZ() + box.minZ},
                new double[]{pos.getX() + box.maxX, pos.getY() + box.maxY, pos.getZ() + box.maxZ},
                camera.x, camera.y, camera.z, Settings.getInt("blockOverlay.mode"), Settings.color("blockOverlay"),
                Settings.get("blockOverlay.alpha") * fade,
                now / 1000.0 * Settings.get("blockOverlay.speed"));
    }

    private static void trail(Draw draw, MinecraftClient mc, long now, float delta) {
        if (!AnonVisual.config.trail || mc.player.isInvisible()) {
            TRAIL.clear();
            return;
        }
        Vec3d at = mc.player.getLerpedPos(delta);
        if (!mc.isPaused()) TRAIL.add(at.x, at.y, at.z, now);
        // чем больше плотность, тем дольше живёт след
        long life = 500 + 250L * Settings.getInt("trail.density");
        TRAIL.draw(draw, now, life, Settings.getInt("trail.view"), Settings.get("trail.height"),
                0.16 * Settings.get("trail.size"), Settings.color("trail"));
    }

    /** След только за уже летящими своими снарядами. */
    private static void arrows(Draw draw, MinecraftClient mc, long now, float delta) {
        if (!Extras.on("arrowTrail")) {
            ARROWS.clear();
            return;
        }
        if (!mc.isPaused()) {
            for (Entity entity : mc.world.getEntities()) {
                if (!(entity instanceof ProjectileEntity projectile) || entity instanceof FishingBobberEntity
                        || projectile.getOwner() != mc.player || entity.age < 2) continue;
                Vec3d at = entity.getLerpedPos(delta);
                ARROWS.computeIfAbsent(entity.getId(), id -> new TrailPath()).add(at.x, at.y, at.z, now);
            }
        }
        long life = 250 + 80L * Settings.getInt("arrowTrail.density");
        for (Iterator<TrailPath> it = ARROWS.values().iterator(); it.hasNext(); ) {
            TrailPath path = it.next();
            path.draw(draw, now, life, 0, 0.05, 0.16 * Settings.get("arrowTrail.size"),
                    Settings.color("arrowTrail"));
            if (path.finished(now)) it.remove();
        }
    }

    private static void aura(Draw draw, MinecraftClient mc, long now, float delta) {
        if (!AnonVisual.config.aura || mc.player.isInvisible()) return;
        Vec3d at = mc.player.getLerpedPos(delta);
        Orbits.aura(draw, Settings.getInt("aura.view"), at.x, at.y, at.z, Settings.getInt("aura.count"),
                Settings.get("aura.radius"), Settings.get("aura.height"), Settings.get("aura.size"),
                Settings.get("aura.speed"), Settings.color("aura"), now);
    }

    /** Головной убор и крылья видны только от третьего лица. */
    private static void costume(Draw draw, MinecraftClient mc, long now, float delta) {
        if (mc.options.getPerspective().isFirstPerson() || mc.player.isInvisible()) return;
        Vec3d at = mc.player.getLerpedPos(delta);
        if (Extras.on("chinaHat")) {
            // убор поворачивается вместе с головой
            double headYaw = MathHelper.lerpAngleDegrees(delta, mc.player.prevHeadYaw, mc.player.headYaw);
            Models.hat(draw, Settings.getInt("chinaHat.view"), at.x, at.y + mc.player.getHeight() + 0.02,
                    at.z, headYaw, Settings.get("chinaHat.size"), Settings.color("chinaHat"), now);
        }
        if (Extras.on("wings")) {
            double yaw = MathHelper.lerpAngleDegrees(delta, mc.player.prevBodyYaw, mc.player.bodyYaw);
            double flap = Math.sin(now / 250.0) * 0.2;
            Models.wings(draw, Settings.getInt("wings.view"), at.x, at.y, at.z, yaw,
                    Settings.get("wings.size"), flap, Settings.color("wings"), now);
        }
    }

    /** Спутник плавно летит следом за правым плечом. */
    private static void pet(Draw draw, MinecraftClient mc, long now, float delta, double dt) {
        if (!Extras.on("pet") || mc.player.isInvisible()) {
            petAt = null;
            return;
        }
        Vec3d at = mc.player.getLerpedPos(delta);
        double yaw = MathHelper.lerpAngleDegrees(delta, mc.player.prevBodyYaw, mc.player.bodyYaw);
        double[] goal = Models.Frame.yaw(at.x, at.y, at.z, yaw).at(0.85, mc.player.getHeight() + 0.05, -0.25);
        // после телепортации спутник сразу оказывается рядом
        if (petAt == null || petAt.squaredDistanceTo(goal[0], goal[1], goal[2]) > 36) {
            petAt = new Vec3d(goal[0], goal[1], goal[2]);
        } else if (!mc.isPaused()) {
            double k = 1 - Math.exp(-5 * dt);
            petAt = petAt.add((goal[0] - petAt.x) * k, (goal[1] - petAt.y) * k, (goal[2] - petAt.z) * k);
        }
        double y = petAt.y + Math.sin(now / 420.0) * 0.07;
        if (draw.distance(petAt.x, y, petAt.z) < 0.6) return;
        double radians = Math.toRadians(yaw);
        Models.pet(draw, Settings.getInt("pet.view"), petAt.x, y, petAt.z, -Math.sin(radians),
                Math.cos(radians), Settings.get("pet.size"), Settings.color("pet"), now);
    }

    private static void ambient(Draw draw, MinecraftClient mc, long now, double dt) {
        if (!Extras.on("ambient")) {
            AMBIENT.clear();
            return;
        }
        if (!mc.isPaused()) {
            boolean winter = Winter.active();
            int type = winter ? 14 : Settings.getInt("ambient.type");
            // осадки и пыль идут только под открытым небом, под крышей их нет
            boolean weather = type == 7 || type == 8 || type == 9 || type == 12 || type == 14;
            boolean spawn = !weather || mc.world.isSkyVisible(mc.player.getBlockPos());
            AMBIENT.festive = Settings.on("ambient.lights");
            int density = winter ? Settings.getInt("ambient.snow") : Settings.getInt("ambient.density");
            AMBIENT.update(RANDOM, dt, density, Settings.get("ambient.radius"),
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(), now, type, spawn);
        }
        AMBIENT.draw(draw, now, Winter.active() ? 14 : Settings.getInt("ambient.type"));
    }
}
