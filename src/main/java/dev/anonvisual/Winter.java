package dev.anonvisual;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Вайб «Зима»: снежный покров на всех прорисованных чанках, следы на нём и иней по краям экрана.
 * Снег рисуется только у тебя на экране и мир не меняет. Падающий снег и огни гирлянд делает Ambient.
 * Снег это настоящая поверхность с текстурой зерна и кристалликов: пологие сугробы, рябь по ветру, тени на
 * склонах и свет мира (днём ярко, ночью темно, у факела тепло). Рядом он детальный, вдали крупными плитами.
 */
public final class Winter {
    private static final int NONE = Integer.MIN_VALUE;
    private static final Identifier TEXTURE = Identifier.of("anonvisual", "snow_cover");
    private static final int TEX_SIZE = 512;
    /** Ширина текстуры в блоках: через столько блоков узор повторяется. */
    private static final double TILE = 8;
    /** Ближе этого расстояния снег идёт по блокам с сугробами, дальше плитами. */
    private static final double NEAR = 40;
    /** Ближе этого расстояния блок делится на четыре части, чтобы сугробы были гладкими. */
    private static final double FINE = 18;
    /** Следы рисуются только рядом: там снег детальный и след лежит точно на поверхности. */
    private static final double PRINT_RANGE = 28;
    private static final long PRINT_LIFE = 60000;
    private static final int MAX_PRINTS = 400;
    private static final int GRID = 33;

    /** Один чанк: высота снежной поверхности каждой колонки, свет, плиты для дальнего вида и сетка сугробов. */
    private static final class Piece {
        final int cx, cz;
        final int[] tops = new int[256];
        final int[] light = new int[256];
        int[] rects = new int[0]; // по пять чисел: x, z, ширина, глубина, высота
        float[] thick;            // толщина снега в узлах сетки через пол-блока
        int[] shade;              // цвет снега в узлах
        float depth = -1;
        long at;

        Piece(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
        }
    }

    private record Print(double x, double z, double dx, double dz, int side, long born) {}

    private static final Map<Long, Piece> PIECES = new HashMap<>();
    private static final ArrayDeque<Print> PRINTS = new ArrayDeque<>();
    private static final FxMath.Steps STEPS = new FxMath.Steps();
    private static NativeImageBackedTexture texture;
    private static long lastCheck;
    private static int gridBudget;

    private Winter() {}

    public static boolean active() {
        return Extras.on("ambient") && Settings.getInt("ambient.vibe") == 1;
    }

    public static void clear() {
        PIECES.clear();
        PRINTS.clear();
        lastCheck = 0;
    }

    private static float depth() {
        return Settings.get("ambient.snowDepth");
    }

    // ---------- данные о земле ----------

    private static long key(int cx, int cz) {
        return (cx & 0xFFFFFFFFL) << 32 | (cz & 0xFFFFFFFFL);
    }

    /** Высота верхнего блока колонки, на которую ложится снег, или NONE, если снега здесь не будет. */
    private static int top(int x, int z) {
        Piece piece = PIECES.get(key(x >> 4, z >> 4));
        return piece == null ? NONE : piece.tops[(z & 15) << 4 | (x & 15)];
    }

    private static void scan(ClientWorld world, Piece piece, long now) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < 256; i++) {
            int x = piece.cx << 4 | i & 15;
            int z = piece.cz << 4 | i >> 4;
            int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
            pos.set(x, top - 1, z);
            BlockState state = world.getBlockState(pos);
            // снег ложится на целые сплошные блоки и листву: не на воду, плиты и уже снежные места
            boolean ground = state.isSideSolidFullSquare(world, pos, Direction.UP) || state.getBlock() instanceof LeavesBlock;
            piece.tops[i] = !state.getFluidState().isEmpty() || state.isOf(Blocks.SNOW_BLOCK) || state.isOf(Blocks.POWDER_SNOW)
                    || !ground ? NONE : top;
            pos.set(x, top, z);
            piece.light[i] = LightmapTextureManager.pack(world.getLightLevel(LightType.BLOCK, pos),
                    world.getLightLevel(LightType.SKY, pos));
        }
        piece.rects = merge(piece.tops);
        piece.at = now;
    }

    /** Склеивает соседние колонки одной высоты в прямоугольники: так вдали рисуется мало плит. */
    static int[] merge(int[] tops) {
        boolean[] used = new boolean[256];
        List<int[]> found = new ArrayList<>();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int top = tops[z << 4 | x];
                if (top == NONE || used[z << 4 | x]) continue;
                int width = 1;
                while (x + width < 16 && tops[z << 4 | x + width] == top && !used[z << 4 | x + width]) width++;
                int depth = 1;
                grow:
                while (z + depth < 16) {
                    for (int i = 0; i < width; i++) {
                        int at = z + depth << 4 | x + i;
                        if (tops[at] != top || used[at]) break grow;
                    }
                    depth++;
                }
                for (int dz = 0; dz < depth; dz++) {
                    for (int dx = 0; dx < width; dx++) used[z + dz << 4 | x + dx] = true;
                }
                found.add(new int[]{x, z, width, depth, top});
            }
        }
        int[] out = new int[found.size() * 5];
        for (int i = 0; i < found.size(); i++) System.arraycopy(found.get(i), 0, out, i * 5, 5);
        return out;
    }

    /** Подгружает данные о чанках вокруг: по два новых или устаревших за кадр, ближние первыми. */
    private static void update(MinecraftClient mc, int radius, long now) {
        ClientWorld world = mc.world;
        int pcx = mc.player.getBlockX() >> 4;
        int pcz = mc.player.getBlockZ() >> 4;
        PIECES.values().removeIf(p -> Math.max(Math.abs(p.cx - pcx), Math.abs(p.cz - pcz)) > radius + 2
                || !world.getChunkManager().isChunkLoaded(p.cx, p.cz));
        if (now - lastCheck < 120) return;
        lastCheck = now;
        Piece best = null;
        Piece second = null;
        double bestScore = Double.MAX_VALUE;
        double secondScore = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = pcx + dx;
                int cz = pcz + dz;
                if (dx * dx + dz * dz > radius * radius || !world.getChunkManager().isChunkLoaded(cx, cz)) continue;
                Piece piece = PIECES.get(key(cx, cz));
                double score;
                if (piece == null) {
                    score = dx * dx + dz * dz;
                } else {
                    long age = now - piece.at;
                    // близкие чанки обновляются часто (поставил или сломал блок), дальние редко
                    long limit = dx * dx + dz * dz <= 9 ? 1500 : 20000;
                    if (age < limit) continue;
                    score = 10000 + dx * dx + dz * dz;
                }
                if (score < bestScore) {
                    second = best;
                    secondScore = bestScore;
                    best = piece == null ? new Piece(cx, cz) : piece;
                    bestScore = score;
                } else if (score < secondScore) {
                    second = piece == null ? new Piece(cx, cz) : piece;
                    secondScore = score;
                }
            }
        }
        for (Piece piece : new Piece[]{best, second}) {
            if (piece == null) continue;
            scan(world, piece, now);
            PIECES.put(key(piece.cx, piece.cz), piece);
        }
    }

    // ---------- вид снега ----------

    private static void ensureTexture(MinecraftClient mc) {
        if (texture != null) return;
        NativeImage image = new NativeImage(TEX_SIZE, TEX_SIZE, true);
        int[] pixels = SnowTexture.generate(TEX_SIZE);
        for (int y = 0; y < TEX_SIZE; y++) {
            for (int x = 0; x < TEX_SIZE; x++) image.setColorArgb(x, y, pixels[y * TEX_SIZE + x]);
        }
        texture = new NativeImageBackedTexture(image);
        texture.setFilter(true, false);
        mc.getTextureManager().registerTexture(TEXTURE, texture);
    }

    /** Слой для рисования снега или null, если вайб выключен. Вызывается до рисования. */
    public static RenderLayer layer(MinecraftClient mc) {
        if (!active() || !Settings.on("ambient.cover") || mc.world.getRegistryKey() != World.OVERWORLD) {
            PRINTS.clear();
            return null;
        }
        try {
            ensureTexture(mc);
        } catch (RuntimeException e) {
            return null; // снег не должен ломать отрисовку мира
        }
        return RenderLayer.getText(TEXTURE);
    }

    /** Строит сетку сугробов чанка: толщина и цвет снега в каждом узле через пол-блока. */
    private static void ensureGrid(Piece piece) {
        float depth = depth();
        if (piece.thick != null && piece.depth == depth) return;
        if (piece.thick == null) {
            piece.thick = new float[GRID * GRID];
            piece.shade = new int[GRID * GRID];
        }
        for (int j = 0; j < GRID; j++) {
            for (int i = 0; i < GRID; i++) {
                double x = piece.cx * 16 + i * 0.5;
                double z = piece.cz * 16 + j * 0.5;
                piece.thick[j * GRID + i] = (float) (SnowField.thickness(x, z) * depth);
                piece.shade[j * GRID + i] = SnowField.color(x, z, depth);
            }
        }
        piece.depth = depth;
    }

    private static double edge(double dist, double max) {
        return Math.max(0, Math.min(1, (max - dist) / 28.0));
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3d cam, double x, double y, double z, int rgb,
                               int alpha, int light) {
        vc.vertex(m, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z))
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha)
                .texture((float) (x / TILE), (float) (z / TILE))
                .light(light);
    }

    /** Фаза 1: сам снег. Рисуется слоем с текстурой и светом мира. */
    public static void renderSnow(VertexConsumer vc, Matrix4f m, Vec3d cam, MinecraftClient mc, long now) {
        int view = mc.options.getViewDistance().getValue();
        int radius = Settings.on("ambient.coverAll") ? view : Math.min(view, Math.round(Settings.get("ambient.coverRadius")));
        update(mc, radius, now);
        gridBudget = 2;

        double px = mc.player.getX();
        double pz = mc.player.getZ();
        Vec3d look = mc.player.getRotationVec(1f);
        double max = radius * 16.0;
        for (Piece piece : PIECES.values()) {
            double mx = piece.cx * 16 + 8 - px;
            double mz = piece.cz * 16 + 8 - pz;
            double dist = Math.sqrt(mx * mx + mz * mz);
            if (dist - 12 > max) continue;
            // чанки далеко за спиной не рисуем
            if (dist > 28 && (mx * look.x + mz * look.z) / dist < -0.35) continue;
            if (dist < NEAR) {
                if (piece.thick == null || piece.depth != depth()) {
                    if (gridBudget <= 0) continue; // сетку строим понемногу, чтобы кадр не подвисал
                    gridBudget--;
                    ensureGrid(piece);
                }
                near(vc, m, cam, piece, px, pz, max);
            } else {
                far(vc, m, cam, piece, dist, max);
            }
        }
    }

    private static void near(VertexConsumer vc, Matrix4f m, Vec3d cam, Piece piece, double px, double pz, double max) {
        float[] th = piece.thick;
        int[] sh = piece.shade;
        for (int i = 0; i < 256; i++) {
            int top = piece.tops[i];
            if (top == NONE) continue;
            int cx = i & 15;
            int cz = i >> 4;
            double wx = piece.cx * 16 + cx + 0.5;
            double wz = piece.cz * 16 + cz + 0.5;
            double dist = Math.sqrt((wx - px) * (wx - px) + (wz - pz) * (wz - pz));
            int alpha = (int) Math.round(250 * edge(dist, max));
            if (alpha <= 8) continue;
            int light = piece.light[i];
            int step = dist < FINE ? 1 : 2; // 1: четыре части на блок, 2: целый блок одной плиткой
            int per = 2 / step;
            for (int a = 0; a < per; a++) {
                for (int b = 0; b < per; b++) {
                    int gi = cx * 2 + a * step;
                    int gj = cz * 2 + b * step;
                    cell(vc, m, cam, piece, top, gi, gj, gi + step, gj + step, alpha, light);
                }
            }
            // боковые стенки снега там, где соседний блок ниже: на склонах и ступенях покров не обрывается
            int x = piece.cx * 16 + cx;
            int z = piece.cz * 16 + cz;
            skirt(vc, m, cam, piece, top, topAt(piece, x, z - 1), cx * 2, cz * 2, 1, 0, step, alpha, light, th, sh, false);
            skirt(vc, m, cam, piece, top, topAt(piece, x, z + 1), cx * 2, cz * 2 + 2, 1, 0, step, alpha, light, th, sh, true);
            skirt(vc, m, cam, piece, top, topAt(piece, x - 1, z), cx * 2, cz * 2, 0, 1, step, alpha, light, th, sh, true);
            skirt(vc, m, cam, piece, top, topAt(piece, x + 1, z), cx * 2 + 2, cz * 2, 0, 1, step, alpha, light, th, sh, false);
        }
    }

    private static int topAt(Piece piece, int x, int z) {
        if (x >> 4 == piece.cx && z >> 4 == piece.cz) return piece.tops[(z & 15) << 4 | (x & 15)];
        return top(x, z);
    }

    private static void cell(VertexConsumer vc, Matrix4f m, Vec3d cam, Piece piece, int top, int i0, int j0, int i1,
                             int j1, int alpha, int light) {
        // грани против часовой стрелки при взгляде сверху: слой может отсекать обратные стороны
        int[][] corners = {{i0, j0}, {i0, j1}, {i1, j1}, {i1, j0}};
        for (int[] c : corners) {
            int index = c[1] * GRID + c[0];
            vertex(vc, m, cam, piece.cx * 16 + c[0] * 0.5, top + piece.thick[index], piece.cz * 16 + c[1] * 0.5,
                    piece.shade[index], alpha, light);
        }
    }

    /**
     * Стенка снега вдоль края блока, если соседний блок ниже. (gi, gj) это первый узел края, (di, dj) направление вдоль него.
     */
    private static void skirt(VertexConsumer vc, Matrix4f m, Vec3d cam, Piece piece, int top, int neighbor, int gi,
                              int gj, int di, int dj, int step, int alpha, int light, float[] th, int[] sh, boolean flip) {
        if (neighbor == NONE || neighbor >= top || top - neighbor > 6) return;
        for (int s = 0; s < 2; s += step) {
            int ai = gi + di * s, aj = gj + dj * s;
            int bi = gi + di * (s + step), bj = gj + dj * (s + step);
            int ia = aj * GRID + ai, ib = bj * GRID + bi;
            double xa = piece.cx * 16 + ai * 0.5, za = piece.cz * 16 + aj * 0.5;
            double xb = piece.cx * 16 + bi * 0.5, zb = piece.cz * 16 + bj * 0.5;
            // стенка темнее верха: она в тени и к тому же вертикальная
            int upper = SnowField.mixColor(sh[ia], 0x9DB6DC, 0.3);
            int upperB = SnowField.mixColor(sh[ib], 0x9DB6DC, 0.3);
            int lower = SnowField.mixColor(0x9DB6DC, 0x7F95B5, 0.6);
            // снег лежит только на верхушке блока: стенка свисает не ниже четверти блока и тает к низу
            double drape = 0.22 + th[ia] * 0.8;
            double lowA = Math.max(neighbor + th[ia], top + th[ia] - drape);
            double lowB = Math.max(neighbor + th[ib], top + th[ib] - drape);
            int fade = 0;
            // порядок вершин зависит от стороны: стенка должна смотреть наружу, в сторону соседнего блока
            if (!flip) {
                vertex(vc, m, cam, xa, top + th[ia], za, upper, alpha, light);
                vertex(vc, m, cam, xb, top + th[ib], zb, upperB, alpha, light);
                vertex(vc, m, cam, xb, lowB, zb, lower, fade, light);
                vertex(vc, m, cam, xa, lowA, za, lower, fade, light);
            } else {
                vertex(vc, m, cam, xa, lowA, za, lower, fade, light);
                vertex(vc, m, cam, xb, lowB, zb, lower, fade, light);
                vertex(vc, m, cam, xb, top + th[ib], zb, upperB, alpha, light);
                vertex(vc, m, cam, xa, top + th[ia], za, upper, alpha, light);
            }
        }
    }

    private static void far(VertexConsumer vc, Matrix4f m, Vec3d cam, Piece piece, double dist, double max) {
        int alpha = (int) Math.round(250 * edge(dist, max));
        if (alpha <= 8) return;
        // вдали плита лежит на средней толщине снега; чем дальше, тем чуть выше, чтобы не мигать вместе с землёй
        double lift = 0.17 * depth() + dist * 0.0007;
        for (int i = 0; i < piece.rects.length; i += 5) {
            int rx = piece.rects[i], rz = piece.rects[i + 1];
            double x0 = piece.cx * 16 + rx;
            double z0 = piece.cz * 16 + rz;
            double x1 = x0 + piece.rects[i + 2];
            double z1 = z0 + piece.rects[i + 3];
            double y = piece.rects[i + 4] + lift;
            int light = piece.light[rz << 4 | rx];
            // вдали зерно всё равно не видно, поэтому плита берёт цвет с одного гладкого места текстуры
            double variant = (Math.floorMod((int) x0 * 31 + (int) z0 * 17, 7)) / 7.0;
            int rgb = SnowField.mixColor(0xDCE8F8, 0xF6FAFF, variant);
            float u = 0.5f, v = 0.5f;
            quadFar(vc, m, cam, x0, y, z0, x1, z1, rgb, alpha, light, u, v);
        }
    }

    private static void quadFar(VertexConsumer vc, Matrix4f m, Vec3d cam, double x0, double y, double z0, double x1,
                                double z1, int rgb, int alpha, int light, float u, float v) {
        double[][] corners = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
        for (double[] c : corners) {
            vc.vertex(m, (float) (c[0] - cam.x), (float) (y - cam.y), (float) (c[1] - cam.z))
                    .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha).texture(u, v).light(light);
        }
    }

    /** Фаза 2: искорки на снегу и следы. Рисуется общим слоем цветных частиц. */
    public static void render(Draw d, MinecraftClient mc, long now) {
        if (!active() || !Settings.on("ambient.cover") || mc.world.getRegistryKey() != World.OVERWORLD) return;
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        sparkles(d, px, pz, now);
        printsDraw(d, mc, now);
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Редкие кристаллики на снегу рядом: вспыхивают на солнце, как настоящая снежная пыль. */
    private static void sparkles(Draw d, double px, double pz, long now) {
        int pcx = (int) Math.floor(px) >> 4;
        int pcz = (int) Math.floor(pz) >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Piece piece = PIECES.get(key(pcx + dx, pcz + dz));
                if (piece == null) continue;
                for (int i = 0; i < 256; i++) {
                    int top = piece.tops[i];
                    if (top == NONE) continue;
                    int x = piece.cx << 4 | i & 15;
                    int z = piece.cz << 4 | i >> 4;
                    if (hash(x, top + 7, z) <= 0.955) continue;
                    double dist = Math.sqrt((x + 0.5 - px) * (x + 0.5 - px) + (z + 0.5 - pz) * (z + 0.5 - pz));
                    if (dist > 22) continue;
                    double sx = x + 0.2 + 0.6 * hash(x, 1, z);
                    double sz = z + 0.2 + 0.6 * hash(z, 1, x);
                    double twinkle = Math.max(0, Math.sin(now / 380.0 + hash(z, 3, x) * 30));
                    if (twinkle < 0.35) continue;
                    d.star(sx, top + SnowField.thickness(sx, sz) * depth() + 0.04, sz, 0.045,
                            now / 2500.0, 0xFFFFFF, twinkle * Math.min(1, (22 - dist) / 6));
                }
            }
        }
    }

    // ---------- следы ----------

    /** Вызывается каждый тик: ставит след на снегу, когда игрок идёт по нему. */
    public static void track(MinecraftClient mc, double dx, double dz) {
        if (!active() || !Settings.on("ambient.cover") || !Settings.on("ambient.tracks")
                || mc.world.getRegistryKey() != World.OVERWORLD
                || !mc.player.isOnGround() || mc.player.hasVehicle() || mc.player.isInvisible()
                || mc.player.isSneaking() || mc.player.isTouchingWater()) return;
        double flat = Math.sqrt(dx * dx + dz * dz);
        int side = STEPS.update(flat, 0.7);
        if (side == 0 || flat < 0.001) return;
        double fx = dx / flat;
        double fz = dz / flat;
        // нога отставлена вбок от линии движения
        double x = mc.player.getX() - fz * 0.12 * side;
        double z = mc.player.getZ() + fx * 0.12 * side;
        int top = top((int) Math.floor(x), (int) Math.floor(z));
        if (top == NONE || Math.abs(mc.player.getY() - top) > 0.7) return;
        PRINTS.addLast(new Print(x, z, fx, fz, side, System.currentTimeMillis()));
        while (PRINTS.size() > MAX_PRINTS) PRINTS.removeFirst();
        if (Settings.on("ambient.creak")) {
            mc.player.playSound(SoundEvents.BLOCK_SNOW_STEP, 0.3f, 0.8f + 0.3f * (float) Math.random());
        }
    }

    private static void printsDraw(Draw d, MinecraftClient mc, long now) {
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        PRINTS.removeIf(p -> now - p.born >= PRINT_LIFE);
        for (Print p : PRINTS) {
            if ((p.x - px) * (p.x - px) + (p.z - pz) * (p.z - pz) > PRINT_RANGE * PRINT_RANGE) continue;
            int top = top((int) Math.floor(p.x), (int) Math.floor(p.z));
            if (top == NONE) continue;
            double age = (now - p.born) / (double) PRINT_LIFE;
            // след сразу чёткий, потом его заметает: последняя четверть жизни это плавное исчезновение
            double alpha = age < 0.75 ? 1 : (1 - age) / 0.25;
            double y = top + SnowField.thickness(p.x, p.z) * depth() + 0.03;
            foot(d, p, y, alpha);
        }
    }

    /** Отпечаток ботинка: пятка и подушечка со смещёнными носком, внутри тёмная вмятина, по краю светлый валик. */
    private static void foot(Draw d, Print p, double y, double alpha) {
        double fx = p.dx;
        double fz = p.dz;
        double rx = -fz;
        double rz = fx;
        double toe = p.side * 0.012;
        ellipse(d, p.x - fx * 0.085 + rx * toe * 0, y, p.z - fz * 0.085, fx, fz, 0.1, 0.075, 0xF2F8FF, alpha * 0.55);
        ellipse(d, p.x + fx * 0.075 + rx * toe, y, p.z + fz * 0.075 + rz * toe, fx, fz, 0.125, 0.09, 0xF2F8FF, alpha * 0.55);
        ellipse(d, p.x - fx * 0.085, y + 0.004, p.z - fz * 0.085, fx, fz, 0.07, 0.052, 0x7189AD, alpha * 0.8);
        ellipse(d, p.x + fx * 0.075 + rx * toe, y + 0.004, p.z + fz * 0.075 + rz * toe, fx, fz, 0.095, 0.066, 0x7189AD,
                alpha * 0.8);
    }

    /** Плоский мягкий овал с тёмной серединой и прозрачным краем. */
    private static void ellipse(Draw d, double x, double y, double z, double fx, double fz, double halfLength,
                                double halfWidth, int rgb, double alpha) {
        int samples = 12;
        double[][] edge = new double[samples][];
        for (int i = 0; i < samples; i++) {
            double a = Math.PI * 2 * i / samples;
            double along = Math.cos(a) * halfLength;
            double across = Math.sin(a) * halfWidth;
            edge[i] = new double[]{x + fx * along - fz * across, y, z + fz * along + fx * across};
        }
        double[] center = {x, y, z};
        int middle = Draw.argb(rgb, alpha);
        int rim = Draw.argb(rgb, alpha * 0.25);
        for (int i = 0; i < samples; i += 2) {
            d.quad(center, middle, edge[i], rim, edge[i + 1], rim, edge[(i + 2) % samples], rim);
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
