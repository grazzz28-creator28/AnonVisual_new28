package dev.anonvisual;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.Map;

/**
 * Вайб «Зима»: снежный покров на земле вокруг тебя, следы на нём и иней по краям экрана.
 * Снег рисуется только у тебя на экране и мир не меняет. Падающий снег и огни гирлянд делает Ambient.
 */
public final class Winter {
    private static final long PRINT_LIFE = 30000;

    /** Верхняя поверхность каждой колонки блоков вокруг: ключ это координаты X и Z, значение это высота. */
    private static final Map<Long, Integer> TOPS = new HashMap<>();
    private static final Scene PRINTS = new Scene();
    private static final FxMath.Steps STEPS = new FxMath.Steps();
    private static long builtAt;
    private static BlockPos builtFor;

    private Winter() {}

    public static boolean active() {
        return Extras.on("ambient") && Settings.getInt("ambient.vibe") == 1;
    }

    public static void clear() {
        TOPS.clear();
        PRINTS.clear();
        builtFor = null;
    }

    // ---------- снег на земле ----------

    private static long key(int x, int z) {
        return (x & 0xFFFFFFFFL) << 32 | (z & 0xFFFFFFFFL);
    }

    private static void rebuild(MinecraftClient mc, int radius) {
        TOPS.clear();
        ClientWorld world = mc.world;
        BlockPos center = mc.player.getBlockPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;
                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                pos.set(x, top - 1, z);
                BlockState state = world.getBlockState(pos);
                // снег ложится только на целые сплошные блоки: не на воду, листву, плиты и уже снежные места
                if (!state.getFluidState().isEmpty() || state.isOf(Blocks.SNOW_BLOCK)
                        || !state.isSideSolidFullSquare(world, pos, Direction.UP)) continue;
                TOPS.put(key(x, z), top);
            }
        }
        builtAt = System.currentTimeMillis();
        builtFor = center;
    }

    /** Случайное число от 0 до 1 по координатам: даёт неровную, но неподвижную поверхность. */
    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Высота угла снежного слоя: соседние блоки делят угол, поэтому сугробы получаются плавными. */
    private static double corner(int x, int top, int z) {
        return 0.03 + 0.07 * hash(x, top, z);
    }

    private static int shade(int x, int top, int z, double alpha) {
        double k = hash(z, top, x) * 0.1;
        return Draw.argb(Draw.whiten(0xD2E2F6, 1 - k * 2.4), alpha);
    }

    public static void render(Draw d, MinecraftClient mc, long now) {
        PRINTS.draw(d, now);
        if (!active() || !Settings.on("ambient.cover")) return;
        int radius = Math.round(Settings.get("ambient.coverRadius"));
        BlockPos at = mc.player.getBlockPos();
        if (builtFor == null || now - builtAt > 700 || builtFor.getSquaredDistance(at) > 4) rebuild(mc, radius);
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        for (Map.Entry<Long, Integer> e : TOPS.entrySet()) {
            int x = (int) (e.getKey() >> 32);
            int z = (int) (long) e.getKey();
            int top = e.getValue();
            double dist = Math.sqrt((x + 0.5 - px) * (x + 0.5 - px) + (z + 0.5 - pz) * (z + 0.5 - pz));
            double fade = Math.min(1, (radius - dist) / 3.0);
            if (fade <= 0) continue;
            double alpha = 0.94 * fade;
            double[] a = {x, top + corner(x, top, z), z};
            double[] b = {x + 1, top + corner(x + 1, top, z), z};
            double[] c = {x + 1, top + corner(x + 1, top, z + 1), z + 1};
            double[] q = {x, top + corner(x, top, z + 1), z + 1};
            d.quad(a, shade(x, top, z, alpha), b, shade(x + 1, top, z, alpha),
                    c, shade(x + 1, top, z + 1, alpha), q, shade(x, top, z + 1, alpha));
            // редкие искорки на снегу: мерцают на солнце
            if (hash(x, top + 7, z) > 0.965) {
                double twinkle = 0.5 + 0.5 * Math.sin(now / 420.0 + hash(z, 3, x) * 20);
                d.star(x + 0.3 + 0.4 * hash(x, 1, z), top + 0.1, z + 0.3 + 0.4 * hash(z, 1, x), 0.06,
                        now / 2000.0, 0xFFFFFF, twinkle * fade);
            }
        }
    }

    // ---------- следы ----------

    /** Вызывается каждый тик: ставит след на снегу, когда игрок идёт по нему. */
    public static void track(MinecraftClient mc, double dx, double dz) {
        if (!active() || !Settings.on("ambient.cover") || !Settings.on("ambient.tracks")
                || !mc.player.isOnGround() || mc.player.hasVehicle() || mc.player.isInvisible()) return;
        double flat = Math.sqrt(dx * dx + dz * dz);
        int side = STEPS.update(flat, 0.78);
        if (side == 0 || flat < 0.001) return;
        double x = mc.player.getX() - dz / flat * 0.17 * side;
        double z = mc.player.getZ() + dx / flat * 0.17 * side;
        Integer top = TOPS.get(key((int) Math.floor(x), (int) Math.floor(z)));
        if (top == null || Math.abs(mc.player.getY() - top) > 0.6) return;
        PRINTS.print(0, x, top + 0.1, z, dx / flat, dz / flat, 0.75, 0x6F84A8, System.currentTimeMillis(),
                PRINT_LIFE);
        if (Settings.on("ambient.creak")) {
            mc.player.playSound(SoundEvents.BLOCK_SNOW_STEP, 0.3f, 0.8f + 0.3f * (float) Math.random());
        }
    }

    // ---------- иней по краям экрана ----------

    public static void frost(DrawContext context, int width, int height) {
        if (!active() || !Settings.on("ambient.frost")) return;
        double pulse = 0.85 + 0.15 * Math.sin(System.currentTimeMillis() / 1700.0);
        int alpha = (int) Math.round(120 * pulse);
        int solid = alpha << 24 | 0xCFE6FF;
        int clear = 0xCFE6FF;
        int depth = height / 6;
        context.fillGradient(0, 0, width, depth, solid, clear);
        context.fillGradient(0, height - depth, width, height, clear, solid);
        for (int i = 0; i < 10; i++) {
            float part = 1 - i / 10f;
            int side = Math.round(alpha * part * part) << 24 | 0xCFE6FF;
            int from = i * depth / 10;
            int to = (i + 1) * depth / 10;
            context.fill(from, 0, to, height, side);
            context.fill(width - to, 0, width - from, height, side);
        }
    }
}
