package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Цифры урона, волна приземления, следы, линии скорости и всплывающие плашки. */
public final class Fx {
    /** Цель, за здоровьем которой следим после своего удара. */
    private static final class Watch {
        float health;
        long hit;
        boolean crit; // последний удар был критическим
    }

    private record Number(String text, double x, double y, double z, float drift, long born, boolean crit) {}

    private static final Map<LivingEntity, Watch> WATCHED = new HashMap<>();
    private static final List<Number> NUMBERS = new ArrayList<>();
    private static final FxMath.Landing LANDING = new FxMath.Landing();
    private static final FxMath.Steps STEPS = new FxMath.Steps();
    private static final FxMath.Levels LEVELS = new FxMath.Levels();

    private static Object world;
    private static Object player;

    private static double speed; // блоков в секунду
    private static float lines;  // плавная сила линий скорости
    private static long lastFrame = System.nanoTime();

    private static int slot = -1;
    private static String itemName = "";
    private static ItemStack shownStack = ItemStack.EMPTY;
    private static long itemTime;

    private static int shownLevel;
    private static long levelTime;

    private Fx() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((attacker, w, hand, entity, hit) -> {
            if (w.isClient && Extras.on("damageNumbers") && entity instanceof LivingEntity living && living.isAlive()) {
                Watch watch = WATCHED.computeIfAbsent(living, key -> {
                    Watch created = new Watch();
                    created.health = key.getHealth() + key.getAbsorptionAmount();
                    return created;
                });
                watch.hit = System.currentTimeMillis();
                watch.crit = Extras.on("critEffect") && Crit.predict(attacker, living);
            }
            return net.minecraft.util.ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(Fx::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            clear();
            world = null;
            player = null;
            return;
        }
        // новый мир или возрождение: старые данные не подходят
        if (world != mc.world || player != mc.player) {
            clear();
            world = mc.world;
            player = mc.player;
        }
        if (mc.isPaused()) return;

        double dx = mc.player.getX() - mc.player.prevX;
        double dy = mc.player.getY() - mc.player.prevY;
        double dz = mc.player.getZ() - mc.player.prevZ;
        double moved = Math.sqrt(dx * dx + dy * dy + dz * dz);
        speed = moved > 8 ? 0 : moved * 20;

        damage(mc);
        landing(mc);
        footsteps(mc, dx, dz);
        Winter.track(mc, dx, dz);
        item(mc);

        if (LEVELS.update(mc.player.experienceLevel) && Extras.on("levelUp")) {
            shownLevel = mc.player.experienceLevel;
            levelTime = System.currentTimeMillis();
        }
    }

    private static void clear() {
        WATCHED.clear();
        NUMBERS.clear();
        LANDING.reset();
        LEVELS.reset();
        speed = 0;
        lines = 0;
        slot = -1;
        itemTime = 0;
        levelTime = 0;
    }

    private static void damage(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<LivingEntity, Watch>> iterator = WATCHED.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<LivingEntity, Watch> entry = iterator.next();
            LivingEntity target = entry.getKey();
            Watch watch = entry.getValue();
            if (now - watch.hit > 1500 || target.getWorld() != mc.world) {
                iterator.remove();
                continue;
            }
            float health = target.getHealth() + target.getAbsorptionAmount();
            float lost = watch.health - health;
            watch.health = health;
            // за стенами и у невидимых цифры не показываются
            if (lost > 0.05f && !target.isInvisible() && mc.player.canSee(target)) {
                var random = mc.player.getRandom();
                String text = Math.abs(lost - Math.round(lost)) < 0.05f
                        ? String.valueOf(Math.round(lost)) : String.format("%.1f", lost);
                NUMBERS.add(new Number("-" + text,
                        target.getX(), target.getY() + target.getHeight() + 0.1, target.getZ(),
                        random.nextFloat() * 2 - 1, now, watch.crit));
                watch.crit = false;
            }
        }
        NUMBERS.removeIf(n -> now - n.born() > Settings.get("damageNumbers.life") * 1000);
    }

    private static void landing(MinecraftClient mc) {
        // полёт, элитры, вода и лестницы не считаются падением
        if (mc.player.getAbilities().flying || mc.player.isGliding() || mc.player.isTouchingWater()
                || mc.player.isClimbing() || mc.player.hasVehicle()) {
            LANDING.reset();
        } else {
            double fall = LANDING.update(mc.player.isOnGround(), mc.player.getY());
            if (Extras.on("landRing") && fall >= Settings.get("landRing.height")) {
                // чем выше падение, тем шире волна
                SmoothFx.landRing(mc.player.getX(), mc.player.getY() + 0.05, mc.player.getZ(), mc.player.getYaw(),
                        Settings.get("landRing.radius") * (0.7 + Math.min(1.3, fall / 8)));
            }
        }
    }

    private static void footsteps(MinecraftClient mc, double dx, double dz) {
        if (!Extras.on("footsteps") || !mc.player.isOnGround() || mc.player.isSneaking()
                || mc.player.isInvisible() || mc.player.hasVehicle()) return;
        double flat = Math.sqrt(dx * dx + dz * dz);
        int side = STEPS.update(flat, Settings.get("footsteps.stride"));
        if (side == 0 || flat < 0.001) return;
        // след смещён вбок от направления движения
        double sx = -dz / flat * 0.18 * side;
        double sz = dx / flat * 0.18 * side;
        SmoothFx.footprint(mc.player.getX() + sx, mc.player.getY() + 0.02, mc.player.getZ() + sz,
                dx / flat, dz / flat);
    }

    private static void item(MinecraftClient mc) {
        ItemStack stack = mc.player.getMainHandStack();
        int now = mc.player.getInventory().selectedSlot;
        String name = stack.isEmpty() ? "" : stack.getName().getString();
        if (slot >= 0 && (now != slot || !name.equals(itemName))) {
            itemTime = name.isEmpty() ? 0 : System.currentTimeMillis();
        }
        slot = now;
        itemName = name;
        shownStack = stack;
    }

    /** Рисуется на игровом экране поверх мира. */
    static void render(DrawContext context, MinecraftClient mc) {
        long nanos = System.nanoTime();
        float dt = Math.min(0.05f, (nanos - lastFrame) / 1_000_000_000f);
        lastFrame = nanos;
        if (Hud.editing) return;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        speedLines(context, width, height, dt);
        Crit.render(context, mc, width, height);
        Utility.bowCharge(context, mc, width, height);
        CombatHud.ring(context, mc, width, height);
        Winter.frost(context, width, height);
        numbers(context, mc, width, height);
        TntTimer.render(context, mc, width, height);
        ShulkerView.renderWorld(context, mc, width, height);
        itemPopup(context, mc, width, height);
        levelBanner(context, mc, width, height);
        context.draw();
    }

    private static void speedLines(DrawContext context, int width, int height, float dt) {
        float target = Extras.on("speedLines")
                ? FxMath.speed(speed, Settings.get("speedLines.threshold")) : 0;
        lines += (target - lines) * (1 - (float) Math.exp(-8 * dt));
        if (lines < 0.03f) return;
        int color = Settings.color("speedLines");
        int count = Settings.getInt("speedLines.count");
        float strength = Settings.get("speedLines.strength");
        double reach = Math.hypot(width, height) / 2;
        double time = System.currentTimeMillis() % 100000 / 1000.0;
        for (int i = 0; i < count; i++) {
            // у каждой линии свои угол, скорость и фаза
            double seed = (i * 0.6180339887) % 1;
            double phase = (time * (1.4 + seed) + seed * 7) % 1;
            float angle = (float) (Math.PI * 2 * (i + seed * 0.8) / count);
            int start = (int) (reach * (0.52 + 0.4 * phase));
            int length = (int) (reach * (0.1 + 0.18 * seed));
            int alpha = Math.round((float) (255 * lines * strength * Math.sin(Math.PI * phase)));
            if (alpha < 4) continue;
            context.getMatrices().push();
            context.getMatrices().translate(width / 2f, height / 2f, 0);
            context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(angle));
            int view = Settings.getInt("speedLines.view"); // 0 штрихи, 1 толстые, 2 точки
            if (view == 2) {
                context.fill(start, 0, start + 2, 2, alpha << 24 | color);
            } else {
                context.fill(start, 0, start + length, view == 1 ? 3 : 1, alpha << 24 | color);
            }
            context.getMatrices().pop();
        }
    }

    private static void numbers(DrawContext context, MinecraftClient mc, int width, int height) {
        if (NUMBERS.isEmpty() || !Extras.on("damageNumbers")) return;
        long now = System.currentTimeMillis();
        float life = Settings.get("damageNumbers.life") * 1000;
        float size = Settings.get("damageNumbers.size");
        int color = Settings.color("damageNumbers");
        for (Number n : NUMBERS) {
            float k = (now - n.born()) / life;
            if (k < 0 || k >= 1) continue;
            int view = Settings.getInt("damageNumbers.view"); // 0 всплывают, 1 дугой, 2 на месте
            Projection.Point point = Waypoints.screen(n.x(), n.y() + (view == 0 ? k * 0.7 : 0), n.z(), width, height);
            if (point == null) continue;
            int alpha = Math.round(255 * IslandAnim.smooth((1 - k) * 2.5f));
            if (alpha < 8) continue;
            // в первый миг цифра чуть крупнее и быстро встаёт на место
            float pop = size * (1 + 0.6f * (1 - IslandAnim.smooth(k * 6)));
            if (view == 2) pop *= 1 + 0.5f * IslandAnim.smooth(k);
            // дуга: вылет в сторону, подскок и падение
            float side = view == 2 ? 0 : view == 1 ? n.drift() * 34 * k : n.drift() * 14 * IslandAnim.smooth(k);
            float fall = view == 1 ? -70 * k + 100 * k * k : 0;
            context.getMatrices().push();
            context.getMatrices().translate(point.x() + side, point.y() + fall, 0);
            context.getMatrices().scale(pop, pop, 1f);
            String shown = n.crit() ? n.text() + "!" : n.text();
            if (n.crit()) context.getMatrices().scale(1.25f, 1.25f, 1f);
            context.drawText(mc.textRenderer, shown, -mc.textRenderer.getWidth(shown) / 2, -4,
                    alpha << 24 | (n.crit() ? Settings.color("critEffect") : color), true);
            context.getMatrices().pop();
        }
    }

    private static void itemPopup(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("itemPopup") || shownStack.isEmpty()) return;
        float k = FxMath.popup(System.currentTimeMillis() - itemTime,
                (long) (Settings.get("itemPopup.time") * 1000));
        if (k < 0.05f) return;
        boolean icon = Settings.on("itemPopup.icon");
        String name = mc.textRenderer.trimToWidth(shownStack.getName().getString(), 160);
        int w = mc.textRenderer.getWidth(name) + (icon ? 36 : 18);
        context.getMatrices().push();
        context.getMatrices().translate(width / 2f, height - 66 - 6 * Math.min(1, k), 0);
        context.getMatrices().scale(k, k, 1f);
        Glass.capture(context);
        Glass.panel(context, -w / 2f, -10, w, 20, 10, Settings.color("itemPopup"), 0.14f);
        if (icon) context.drawItem(shownStack, -w / 2 + 7, -8);
        context.drawText(mc.textRenderer, name, -w / 2 + (icon ? 27 : 9), -4,
                0xFF000000 | Theme.text(), Theme.shadow(true));
        context.getMatrices().pop();
    }

    private static void levelBanner(DrawContext context, MinecraftClient mc, int width, int height) {
        if (!Extras.on("levelUp")) return;
        long age = System.currentTimeMillis() - levelTime;
        float k = FxMath.popup(age, 2600);
        if (k < 0.05f) return;
        String title = "Новый уровень";
        String level = String.valueOf(shownLevel);
        int w = Math.max(mc.textRenderer.getWidth(title), mc.textRenderer.getWidth(level) * 2) + 36;
        int color = Settings.color("levelUp");
        context.getMatrices().push();
        context.getMatrices().translate(width / 2f, height / 4f, 0);
        context.getMatrices().scale(k, k, 1f);
        Glass.capture(context);
        // расходящееся кольцо света в начале
        float ring = IslandAnim.clamp(age / 600f);
        if (Settings.on("levelUp.glow") && ring < 1) {
            float grow = 18 * ring;
            Glass.fill(context, -w / 2f - grow, -20 - grow, w + grow * 2, 40 + grow * 2, 16 + grow,
                    color, 0.3f * (1 - ring));
        }
        Glass.panel(context, -w / 2f, -20, w, 40, 16, color, 0.2f);
        context.drawText(mc.textRenderer, title, -mc.textRenderer.getWidth(title) / 2, -15,
                0xFF000000 | Theme.subText(), Theme.shadow(true));
        context.getMatrices().push();
        context.getMatrices().scale(2, 2, 1f);
        context.drawText(mc.textRenderer, level, -mc.textRenderer.getWidth(level) / 2, -1,
                0xFF000000 | Theme.readable(color), Theme.shadow(true));
        context.getMatrices().pop();
        context.getMatrices().pop();
    }
}
