package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class Hud {
    /** Прямоугольник элемента: нужен для перетаскивания мышью. */
    public record Box(String id, int x, int y, int w, int h) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public static final List<Box> BOXES = new ArrayList<>();
    /** true, пока открыт редактор HUD. */
    public static boolean editing;
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter CLOCK_SECONDS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Hud() {}

    private static final long[] REFRESH = {250_000_000L, 500_000_000L, 1_000_000_000L};
    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftWasDown;
    private static boolean rightWasDown;

    public static void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        BOXES.clear();
        if (mc.player == null) return;
        countClicks(mc);
        FpsCounter.frame(System.nanoTime(), REFRESH[Settings.getInt("fps.refresh")]);
        if (!editing && (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud())) return;
        Config c = AnonVisual.config;
        overlays(context, mc);
        ExtraHud.overlays(context, mc);
        Waypoints.render(context, mc);
        Fx.render(context, mc);
        Qol.render(context, mc);
        Island.render(context, mc);
        if (!(Extras.anyHud() || c.targetHud || c.hitCounter || c.deathMarker || c.mouse || c.item || c.watermark || c.durability
                || c.fps || c.coords || c.armor || c.effects || c.ping || c.clock
                || c.speed || c.direction || c.keys || c.cps)) return;
        Glass.capture(context);

        element(context, "fps", c.fps, () -> label(context, "fps", Settings.on("fps.low")
                ? FpsCounter.fps() + " FPS  |  1% " + FpsCounter.low()
                : FpsCounter.fps() + " FPS", Settings.on("fps.dot")));
        element(context, "coords", c.coords, () -> coords(context, mc));
        element(context, "armor", c.armor, () -> armor(context, mc));
        element(context, "effects", c.effects, () -> effects(context, mc));
        element(context, "ping", c.ping, () -> ping(context, mc));
        element(context, "clock", c.clock, () -> label(context, "clock",
                LocalTime.now().format(Settings.on("clock.seconds") ? CLOCK_SECONDS : CLOCK)));
        element(context, "speed", c.speed, () -> speed(context, mc));
        element(context, "direction", c.direction, () -> direction(context, mc));
        element(context, "keys", c.keys, () -> keys(context, mc));
        element(context, "mouse", c.mouse, () -> mouse(context, mc));
        element(context, "item", c.item, () -> heldItem(context, mc));
        element(context, "watermark", c.watermark, () -> label(context, "watermark",
                Settings.on("watermark.fps") ? "AnonVisual  " + FpsCounter.fps() + " FPS" : "AnonVisual"));
        if (c.durability) durabilityWarning(context, mc);
        if (c.targetHud && Settings.on("targetHud.attach") && !editing) targetHud(context, mc);
        else element(context, "targetHud", c.targetHud, () -> targetHud(context, mc));
        element(context, "hitCounter", c.hitCounter, () -> {
            if (Targets.combo() > 0) label(context, "hitCounter", "Серия: " + Targets.combo());
        });
        element(context, "deathMarker", c.deathMarker, () -> deathMarker(context, mc));
        element(context, "cps", c.cps, () -> label(context, "cps", Settings.on("cps.right")
                ? "CPS  " + LEFT.size() + " | " + RIGHT.size() : "CPS  " + LEFT.size()));
        ExtraHud.render(context, mc);
    }

    /** Название блока для редактора. */
    public static String name(String id) {
        return switch (id) {
            case "fps" -> "Счётчик FPS";
            case "coords" -> "Координаты";
            case "armor" -> "Броня";
            case "effects" -> "Эффекты зелий";
            case "ping" -> "Пинг";
            case "clock" -> "Часы";
            case "speed" -> "Скорость";
            case "direction" -> "Направление";
            case "keys" -> "Клавиши";
            case "mouse" -> "Кнопки мыши";
            case "item" -> "Предмет в руке";
            case "watermark" -> "Водяной знак";
            case "targetHud" -> "Инфо о цели";
            case "hitCounter" -> "Серия ударов";
            case "deathMarker" -> "Метка смерти";
            case "cps" -> "Счётчик CPS";
            default -> Extras.name(id);
        };
    }

    /** Рисует блок с его размером; точка привязки: левый верхний угол. */
    static void element(DrawContext context, String id, boolean enabled, Runnable draw) {
        if (!enabled) return;
        int[] p = AnonVisual.config.position(id);
        float scale = AnonVisual.config.scale(id);
        context.getMatrices().push();
        context.getMatrices().translate(p[0], p[1], 0);
        context.getMatrices().scale(scale, scale, 1f);
        context.getMatrices().translate(-p[0], -p[1], 0);
        int before = BOXES.size();
        draw.run();
        // в редакторе пустые блоки показываются заглушкой, чтобы их можно было передвинуть
        if (editing && BOXES.size() == before) label(context, id, name(id));
        context.getMatrices().pop();
    }

    /** Запоминает область блока в координатах экрана. */
    private static void addBox(String id, int x, int y, int w, int h) {
        int[] p = AnonVisual.config.position(id);
        float scale = AnonVisual.config.scale(id);
        BOXES.add(new Box(id, Math.round(p[0] + (x - p[0]) * scale), Math.round(p[1] + (y - p[1]) * scale),
                Math.round(w * scale), Math.round(h * scale)));
    }

    private static void coords(DrawContext context, MinecraftClient mc) {
        String text = Settings.on("coords.height")
                ? String.format("XYZ  %d  %d  %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ())
                : String.format("XZ  %d  %d", mc.player.getBlockX(), mc.player.getBlockZ());
        label(context, "coords", text);
    }

    private static void ping(DrawContext context, MinecraftClient mc) {
        if (mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) {
                int ms = entry.getLatency();
                int textColor = !Settings.on("ping.quality") ? 0xFFFFFF
                        : ms < 80 ? 0x7CFF9B : ms < 180 ? 0xFFE27C : 0xFF7C7C;
                label(context, "ping", "Пинг " + ms + " мс", true, textColor);
            }
        }
    }

    private static void speed(DrawContext context, MinecraftClient mc) {
            double dx = mc.player.getX() - mc.player.prevX;
            double dz = mc.player.getZ() - mc.player.prevZ;
            double perSecond = Math.sqrt(dx * dx + dz * dz) * 20;
            label(context, "speed", Settings.getInt("speed.unit") == 0
                    ? String.format("%.1f бл/с", perSecond)
                    : String.format("%.1f км/ч", perSecond * 3.6));
    }

    private static void direction(DrawContext context, MinecraftClient mc) {
            boolean axis = Settings.on("direction.axis");
            String side = switch (mc.player.getHorizontalFacing()) {
                case NORTH -> axis ? "Север  -Z" : "Север";
                case SOUTH -> axis ? "Юг  +Z" : "Юг";
                case WEST -> axis ? "Запад  -X" : "Запад";
                case EAST -> axis ? "Восток  +X" : "Восток";
                default -> "";
            };
            label(context, "direction", side);
    }

    private static void deathMarker(DrawContext context, MinecraftClient mc) {
            BlockPos pos = Targets.death();
            if (pos != null) {
                String text = "Смерть  " + pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
                if (Settings.on("deathMarker.distance")) {
                    text += "  " + Math.round(Math.sqrt(mc.player.getBlockPos().getSquaredDistance(pos))) + " м";
                }
                label(context, "deathMarker", text);
            }
    }

    /** Цветное свечение по краям экрана. */
    private static void overlays(DrawContext context, MinecraftClient mc) {
        Config c = AnonVisual.config;
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (c.vignette) {
            edges(context, w, h, Settings.getInt("vignette.size"), Settings.color("vignette"),
                    Settings.get("vignette.strength"));
        }
        // в творческом режиме и у погибшего игрока предупреждение не нужно
        if (c.lowHealth && mc.player.isAlive() && !mc.player.isCreative() && !mc.player.isSpectator()
                && mc.player.getHealth() <= Settings.getInt("lowHealth.hearts") * 2) {
            float pulse = Settings.on("lowHealth.pulse")
                    ? 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 160.0) : 1f;
            edges(context, w, h, 40, 0xFF3344, Settings.get("lowHealth.strength") * pulse);
        }
    }

    static void edges(DrawContext context, int w, int h, int size, int color, float strength) {
        for (int i = 0; i < size; i++) {
            float fade = 1f - (float) i / size;
            int argb = Math.round(255 * strength * fade * fade) << 24 | color;
            context.fill(i, i, w - i, i + 1, argb);                 // верх
            context.fill(i, h - i - 1, w - i, h - i, argb);         // низ
            context.fill(i, i + 1, i + 1, h - i - 1, argb);         // слева
            context.fill(w - i - 1, i + 1, w - i, h - i - 1, argb); // справа
        }
    }

    private static void mouse(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("mouse");
        boolean cps = Settings.on("mouse.cps");
        button(context, cps ? "ЛКМ " + LEFT.size() : "ЛКМ", p[0], p[1], mc.options.attackKey);
        button(context, cps ? "ПКМ " + RIGHT.size() : "ПКМ", p[0] + 44, p[1], mc.options.useKey);
        addBox("mouse", p[0], p[1], 86, 20);
    }

    private static void button(DrawContext context, String name, int x, int y, KeyBinding binding) {
        MinecraftClient mc = MinecraftClient.getInstance();
        glass(context, "mouse", x, y, 42, 20, binding.isPressed() ? 0.8f : Settings.get("mouse.tint"));
        text(context, "mouse", name, x + (42 - mc.textRenderer.getWidth(name)) / 2, y + 6);
    }

    private static int durabilityPercent(ItemStack stack) {
        return Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
    }

    /** Предмет в руке: прочность или количество. */
    private static void heldItem(DrawContext context, MinecraftClient mc) {
        ItemStack stack = mc.player.getMainHandStack();
        if (stack.isEmpty()) return;
        String info = stack.isDamageable()
                ? durabilityPercent(stack) + "%"
                : "x" + (Settings.on("item.total")
                        ? mc.player.getInventory().count(stack.getItem()) : stack.getCount());
        int[] p = AnonVisual.config.position("item");
        panel(context, "item", p[0], p[1], mc.textRenderer.getWidth(info) + 34, 24);
        context.drawItem(stack, p[0] + 6, p[1] + 4);
        text(context, "item", info, p[0] + 27, p[1] + 8);
    }

    private static void durabilityWarning(DrawContext context, MinecraftClient mc) {
        int limit = Settings.getInt("durability.percent");
        List<ItemStack> checked = new ArrayList<>();
        checked.add(mc.player.getMainHandStack());
        checked.add(mc.player.getOffHandStack());
        if (Settings.on("durability.armor")) {
            for (EquipmentSlot slot : ARMOR) checked.add(mc.player.getEquippedStack(slot));
        }
        for (ItemStack stack : checked) {
            if (stack.isEmpty() || !stack.isDamageable() || durabilityPercent(stack) > limit) continue;
            String text = "Почти сломано: " + durabilityPercent(stack) + "%";
            int w = mc.textRenderer.getWidth(text) + 36;
            int x = (context.getScaledWindowWidth() - w) / 2;
            int y = context.getScaledWindowHeight() / 2 + 24;
            Glass.panel(context, x, y, w, 24, 9, 0xFF3344, 0.35f);
            context.drawItem(stack, x + 7, y + 4);
            context.drawText(mc.textRenderer, text, x + 29, y + 8, 0xFF000000 | Theme.text(), Theme.shadow(true));
            return; // показываем одно предупреждение
        }
    }

    /** Имя, здоровье и броня существа под прицелом. */
    private static void targetHud(DrawContext context, MinecraftClient mc) {
        LivingEntity target = Targets.looked();
        if (target == null) return;
        String name = mc.textRenderer.trimToWidth(target.getName().getString(), 120);
        String info = String.format("HP %.1f/%.0f  Броня %d",
                target.getHealth(), target.getMaxHealth(), target.getArmor());
        if (Settings.on("targetHud.distance")) {
            info += String.format("  %.1f м", mc.player.distanceTo(target));
        }
        int view = Settings.getInt("targetHud.view");
        float health = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
        String hearts = String.format("%.1f HP", target.getHealth());
        String percent = Math.round(health * 100) + "%";
        int w = Math.max(110, Math.max(mc.textRenderer.getWidth(name), mc.textRenderer.getWidth(info)) + 16);
        if (view == 1) {
            w = Math.max(90, mc.textRenderer.getWidth(name) + mc.textRenderer.getWidth(hearts) + 28);
        } else if (view == 2) {
            w += mc.textRenderer.getWidth("100%") * 2 + 8; // место под крупные проценты
        }
        boolean attach = Settings.on("targetHud.attach") && !editing;
        int[] p = AnonVisual.config.position("targetHud");
        // не даём широкой плашке выйти за правый край
        float zoom = AnonVisual.config.scale("targetHud");
        int overflow = Math.round(p[0] + w * zoom) - (context.getScaledWindowWidth() - 2);
        int x = p[0] - (editing || overflow <= 0 ? 0 : (int) Math.ceil(overflow / zoom));
        int h = view == 1 ? 24 : 38;
        int py = p[1];
        boolean pushed = false;
        if (attach) {
            // плашка прикреплена к цели: сбоку, размер зависит от расстояния
            float dt = mc.getRenderTickCounter().getTickDelta(true);
            net.minecraft.util.math.Vec3d at = target.getLerpedPos(dt);
            int sw = context.getScaledWindowWidth(), sh = context.getScaledWindowHeight();
            Projection.Point top = Waypoints.screen(at.x, at.y + target.getHeight(), at.z, sw, sh);
            Projection.Point bot = Waypoints.screen(at.x, at.y, at.z, sw, sh);
            if (top == null || bot == null) return;
            float bodyH = Math.abs(bot.y() - top.y());
            float dist = (float) mc.player.getPos().distanceTo(at);
            float s = Math.max(0.55f, Math.min(1.25f, 5f / Math.max(1f, dist))) * zoom;
            // сбоку от цели: правее тела, по центру роста; если не помещается справа, то слева
            float side = bodyH * 0.22f + 10f;
            float cx = (top.x() + bot.x()) / 2f;
            boolean left = cx + side + w * s > sw - 2;
            context.getMatrices().push();
            context.getMatrices().translate(left ? cx - side : cx + side, (top.y() + bot.y()) / 2f, 0);
            context.getMatrices().scale(s, s, 1f);
            x = left ? -w : 0;
            py = -h / 2;
            pushed = true;
        }
        if (attach) glass(context, "targetHud", x, py, w, h, Settings.get("targetHud.tint"));
        else panel(context, "targetHud", x, py, w, h);
        text(context, "targetHud", name, x + 8, py + 6);
        if (view == 1) {
            context.drawText(mc.textRenderer, hearts, x + w - 8 - mc.textRenderer.getWidth(hearts), py + 6,
                    0xFF000000 | Theme.subText(), Theme.shadow(true));
        } else {
            context.drawText(mc.textRenderer, info, x + 8, py + 17, 0xFF000000 | Theme.subText(), Theme.shadow(true));
        }
        if (view == 2) {
            context.getMatrices().push();
            context.getMatrices().translate(x + w - 8 - mc.textRenderer.getWidth(percent) * 2, py + 8, 0);
            context.getMatrices().scale(2, 2, 1f);
            context.drawText(mc.textRenderer, percent, 0, 0,
                    0xFF000000 | Theme.readable(Settings.color("targetHud")), Theme.shadow(true));
            context.getMatrices().pop();
        }
        int barY = py + h - 8;
        Glass.fill(context, x + 8, barY, w - 16, 3, 1.5f, Theme.overlay(), 0.2f);
        if (health > 0) {
            Glass.fill(context, x + 8, barY, (w - 16) * health, 3, 1.5f, Settings.color("targetHud"), 1f);
        }
            if (pushed) context.getMatrices().pop();
    }

    /** Считает нажатия кнопок мыши за последнюю секунду (проверка раз в кадр). */
    private static void countClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean left = mc.currentScreen == null && mc.options.attackKey.isPressed();
        boolean right = mc.currentScreen == null && mc.options.useKey.isPressed();
        if (left && !leftWasDown) LEFT.add(now);
        if (right && !rightWasDown) RIGHT.add(now);
        leftWasDown = left;
        rightWasDown = right;
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.removeFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.removeFirst();
    }

    private static void keys(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("keys");
        int x = p[0];
        int y = p[1];
        key(context, "W", x + 22, y, 20, mc.options.forwardKey);
        key(context, "A", x, y + 22, 20, mc.options.leftKey);
        key(context, "S", x + 22, y + 22, 20, mc.options.backKey);
        key(context, "D", x + 44, y + 22, 20, mc.options.rightKey);
        boolean space = Settings.on("keys.space");
        if (space) key(context, "ПРОБЕЛ", x, y + 44, 64, mc.options.jumpKey);
        addBox("keys", x, y, 64, space ? 64 : 42);
    }

    private static void key(DrawContext context, String name, int x, int y, int w, KeyBinding binding) {
        MinecraftClient mc = MinecraftClient.getInstance();
        glass(context, "keys", x, y, w, 20, binding.isPressed() ? 0.8f : Settings.get("keys.tint"));
        text(context, "keys", name, x + (w - mc.textRenderer.getWidth(name)) / 2, y + 6);
    }

    /** Стеклянная подложка с настройками конкретной функции. */
    private static void glass(DrawContext context, String id, int x, int y, int w, int h, float tint) {
        float radius = Settings.get(id + ".radius");
        int color = Settings.color(id);
        if (Settings.on(id + ".glow")) {
            // стекло рисуется поверх, поэтому свечение видно только по краям
            Glass.fill(context, x - 3, y - 3, w + 6, h + 6, radius + 3, color, 0.12f);
            Glass.fill(context, x - 1.5f, y - 1.5f, w + 3, h + 3, radius + 1.5f, color, 0.3f);
        }
        int style = Settings.getInt(id + ".style");
        boolean pressed = tint > 0.79f; // нажатая клавиша подсвечивается в любом стиле
        if (style == 1 || style == 2) {
            // плотная или цветная подложка без размытия
            int base = style == 1 ? Theme.mix(0x10131F, 0xF4F5FC, Theme.blend()) : color;
            Glass.fill(context, x, y, w, h, radius, pressed ? color : base,
                    pressed ? 0.95f : style == 1 ? 0.82f : 0.55f);
        } else if (style == 4) {
            if (pressed) Glass.fill(context, x, y, w, h, radius, color, 0.7f);
        } else {
            if (pressed) Glass.panel(context, x, y, w, h, radius, color, tint, Settings.get(id + ".dim"));
            else Glass.hud(context, x, y, w, h, radius, color, tint, Settings.get(id + ".dim"));
            if (style == 3) Glass.fill(context, x + 1, y + 4, 2.5f, h - 8, 1.25f, color, 1f);
        }
    }

    static void text(DrawContext context, String id, String value, int x, int y) {
        context.drawText(MinecraftClient.getInstance().textRenderer, value, x, y,
                Settings.textColor(id), Theme.shadow(Settings.on(id + ".shadow")));
    }

    static void panel(DrawContext context, String id, int x, int y, int w, int h) {
        glass(context, id, x, y, w, h, Settings.get(id + ".tint"));
        addBox(id, x, y, w, h);
    }

    static void label(DrawContext context, String id, String text) {
        label(context, id, text, true, 0xFFFFFF);
    }

    static void label(DrawContext context, String id, String text, boolean dot) {
        label(context, id, text, dot, 0xFFFFFF);
    }

    static void label(DrawContext context, String id, String text, boolean dot, int textColor) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int[] p = AnonVisual.config.position(id);
        int x = p[0];
        int y = p[1];
        int start = dot ? 15 : 8;
        panel(context, id, x, y, mc.textRenderer.getWidth(text) + start + 7, 18);
        if (dot) Glass.fill(context, x + 7, y + 7, 4, 4, 2, Settings.color(id), 1f);
        context.drawText(mc.textRenderer, text, x + start, y + 5,
                textColor == 0xFFFFFF ? Settings.textColor(id) : 0xFF000000 | Theme.readable(textColor),
                Theme.shadow(Settings.on(id + ".shadow")));
    }

    private static void armor(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("armor");
        int x = p[0];
        int y = p[1];
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        if (items.isEmpty()) return;
        boolean vertical = Settings.on("armor.vertical");
        int w = vertical ? 26 : items.size() * 20 + 6;
        int h = vertical ? items.size() * 20 + 4 : 24;
        panel(context, "armor", x, y, w, h);
        for (int i = 0; i < items.size(); i++) {
            int ix = vertical ? x + 5 : x + 5 + i * 20;
            int iy = vertical ? y + 4 + i * 20 : y + 4;
            context.drawItem(items.get(i), ix, iy);
            context.drawStackOverlay(mc.textRenderer, items.get(i), ix, iy);
        }
    }

    private static final java.util.Map<String, Integer> EFFECT_MAX = new java.util.HashMap<>();

    private static void effects(DrawContext context, MinecraftClient mc) {
        int[] p = AnonVisual.config.position("effects");
        int x = p[0];
        int y = p[1];
        boolean times = Settings.on("effects.time");
        boolean bars = Settings.on("effects.bars");
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty()) { EFFECT_MAX.clear(); return; }
        list.sort((a, b) -> Integer.compare(b.getDuration(), a.getDuration()));
        int rowH = bars ? 24 : 21;
        int width = 0;
        String[] names = new String[list.size()];
        String[] tms = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance e = list.get(i);
            String level = e.getAmplifier() > 0 ? " " + toRoman(e.getAmplifier() + 1) : "";
            names[i] = Text.translatable(e.getTranslationKey()).getString() + level;
            tms[i] = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            int w = 8 + 18 + 6 + mc.textRenderer.getWidth(names[i]) + (times ? 14 + mc.textRenderer.getWidth(tms[i]) : 0) + 8;
            width = Math.max(width, w);
        }
        width = Math.max(width, 96);
        panel(context, "effects", x, y, width, list.size() * rowH + 6);
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance e = list.get(i);
            int ry = y + 3 + i * rowH;
            boolean good = e.getEffectType().value().getCategory() == StatusEffectCategory.BENEFICIAL;
            int accent = good ? 0x6CFFA0 : 0xFF6B6B;
            if (i > 0) Glass.fill(context, x + 8, ry - 0.5f, width - 16, 1, 0.5f, 0xFFFFFF, 0.08f);
            e.getEffectType().getKey().ifPresent(k -> {
                Identifier id = Identifier.of(k.getValue().getNamespace(), "mob_effect/" + k.getValue().getPath());
                context.drawGuiTexture(RenderLayer::getGuiTextured, id, x + 7, ry + 2, 18, 18);
            });
            int ty = ry + (bars ? 3 : 6);
            text(context, "effects", names[i], x + 32, ty);
            if (times) {
                boolean low = !e.isInfinite() && e.getDuration() < 200;
                int tw = mc.textRenderer.getWidth(tms[i]);
                context.drawText(mc.textRenderer, tms[i], x + width - 8 - tw, ty, low ? 0xFF6B6B : 0xB4B9D0, false);
            }
            if (bars) {
                String key = e.getTranslationKey();
                int max = EFFECT_MAX.merge(key, e.getDuration(), Math::max);
                if (e.getDuration() > max) max = e.getDuration();
                float frac = e.isInfinite() ? 1f : Math.max(0f, Math.min(1f, e.getDuration() / (float) Math.max(1, max)));
                Glass.fill(context, x + 32, ry + 15, width - 40, 2, 1, 0xFFFFFF, 0.14f);
                if (frac > 0.01f) Glass.fill(context, x + 32, ry + 15, (width - 40) * frac, 2, 1, accent, 0.95f);
            }
        }
    }

    private static String toRoman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }
}
