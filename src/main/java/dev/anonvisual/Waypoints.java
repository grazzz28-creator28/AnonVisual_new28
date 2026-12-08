package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Метки на координатах. */
public final class Waypoints {
    private static final int[] COLORS = {0x8B7CFF, 0x4FC3FF, 0xFF6FB5, 0x5CF2B0, 0xFFB45C, 0xFF5C6C, 0xFFD93D};

    // матрица и позиция камеры из последнего кадра мира
    private static final Matrix4f matrix = new Matrix4f();
    private static Vec3d camera;

    private Waypoints() {}

    public static void register() {
        KeyBinding add = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.waypoint_add", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.anonvisual"));
        KeyBinding list = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.waypoint_list", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.anonvisual"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null) {
                camera = null;
                return;
            }
            while (add.wasPressed()) {
                if (mc.currentScreen != null) continue;
                Waypoint w = create(mc, nextName(), mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
                mc.player.sendMessage(Text.literal("Поставлена «" + w.name + "»: "
                        + w.x + " " + w.y + " " + w.z), true);
            }
            while (list.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new WaypointScreen());
            }
        });

        WorldRenderEvents.LAST.register(context -> {
            matrix.set(context.projectionMatrix()).mul(context.positionMatrix());
            camera = context.camera().getPos();
        });
    }

    private static String worldKey(MinecraftClient mc) {
        if (mc.getServer() != null) {
            // путь к сохранению различает миры с одинаковыми названиями
            return "save:" + mc.getServer().getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize();
        }
        return mc.getCurrentServerEntry() == null ? "server:?" : "server:" + mc.getCurrentServerEntry().address;
    }

    private static String dimensionKey(MinecraftClient mc) {
        return mc.world.getRegistryKey().getValue().toString();
    }

    /** Метки текущего мира и измерения. */
    public static List<Waypoint> here(MinecraftClient mc) {
        List<Waypoint> result = new ArrayList<>();
        if (mc.world == null) return result;
        String world = worldKey(mc);
        String dimension = dimensionKey(mc);
        for (Waypoint w : AnonVisual.config.waypoints) {
            if (w != null && world.equals(w.world) && dimension.equals(w.dimension)) result.add(w);
        }
        return result;
    }

    public static String nextName() {
        List<Waypoint> list = here(MinecraftClient.getInstance());
        int number = 1;
        while (true) {
            String name = "Метка " + number;
            if (list.stream().noneMatch(w -> name.equals(w.name))) return name;
            number++;
        }
    }

    public static Waypoint create(MinecraftClient mc, String name, int x, int y, int z) {
        Waypoint w = new Waypoint();
        w.name = name;
        w.x = x;
        w.y = y;
        w.z = z;
        w.color = COLORS[here(mc).size() % COLORS.length];
        w.world = worldKey(mc);
        w.dimension = dimensionKey(mc);
        AnonVisual.config.waypoints.add(w);
        AnonVisual.config.extras.put("waypoints", true); // новая метка сразу видна
        AnonVisual.config.save();
        return w;
    }

    public static int nextColor(int color) {
        for (int i = 0; i < COLORS.length; i++) {
            if (COLORS[i] == color) return COLORS[(i + 1) % COLORS.length];
        }
        return COLORS[0];
    }

    public static void render(DrawContext context, MinecraftClient mc) {
        if (!Extras.on("waypoints") || camera == null || Hud.editing) return;
        List<Waypoint> list = here(mc);
        list.removeIf(w -> !w.visible);
        if (list.isEmpty()) return;
        // дальние рисуются первыми, чтобы ближние были сверху
        list.sort(Comparator.comparingDouble((Waypoint w) -> distance(w)).reversed());

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        boolean showDistance = Settings.on("waypoints.distance");
        boolean edge = Settings.on("waypoints.edge");
        float size = Settings.get("waypoints.size");

        Glass.capture(context);
        for (Waypoint w : list) {
            Projection.Point point = Projection.project(matrix,
                    (float) (w.x + 0.5 - camera.x), (float) (w.y + 1.0 - camera.y),
                    (float) (w.z + 0.5 - camera.z), width, height, 24);
            if (point.offscreen() && !edge) continue;

            String label = showDistance ? w.name + "  " + Math.round(distance(w)) + " м" : w.name;
            int boxWidth = mc.textRenderer.getWidth(label) + 14;
            // подпись не выходит за края экрана
            float half = boxWidth * size / 2f;
            float cx = Math.max(half + 2, Math.min(width - half - 2, point.x()));
            float cy = Math.max(24 * size, Math.min(height - 12 * size, point.y()));

            context.getMatrices().push();
            context.getMatrices().translate(cx, cy, 0);
            context.getMatrices().scale(size, size, 1f);
            Glass.panel(context, -boxWidth / 2f, -22, boxWidth, 15, 7, w.color, 0.22f);
            context.drawText(mc.textRenderer, label, -boxWidth / 2 + 7, -18,
                    0xFF000000 | Theme.text(), Theme.shadow(true));
            Glass.fill(context, -5, -5, 10, 10, 5, 0xFFFFFF, 0.9f);
            Glass.fill(context, -3.5f, -3.5f, 7, 7, 3.5f, w.color, 1f);
            context.getMatrices().pop();
        }
        context.draw();
    }

    /** Точка мира на экране или null, если она не видна камере. */
    static Projection.Point screen(double x, double y, double z, int width, int height) {
        if (camera == null) return null;
        Projection.Point point = Projection.project(matrix, (float) (x - camera.x), (float) (y - camera.y),
                (float) (z - camera.z), width, height, 0);
        return point.offscreen() ? null : point;
    }

    public static double distance(Waypoint w) {
        MinecraftClient mc = MinecraftClient.getInstance();
        double dx = w.x + 0.5 - mc.player.getX();
        double dy = w.y - mc.player.getY();
        double dz = w.z + 0.5 - mc.player.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
