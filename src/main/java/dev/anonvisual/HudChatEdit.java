package dev.anonvisual;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

/**
 * Правка плашек HUD прямо в открытом чате: тяни блок мышью, колесом или кнопками меняй размер,
 * выбирай цвет в маленькой панели над блоком. Сохраняется при закрытии чата.
 */
public final class HudChatEdit {
    private static final int[] SWATCH = {1, 2, 3, 4, 5, 6}; // готовые цвета набора, 6 = радуга
    private static final int BTN = 14, SW = 11, GAP = 3;

    private static String selected;
    private static boolean dragging;
    private static double startMx, startMy;
    private static int startX, startY;

    private HudChatEdit() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            selected = null;
            dragging = false;
            ScreenEvents.afterRender(screen).register((s, context, mx, my, delta) -> render(s, context, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> !click(s, mx, my, button));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, mx, my, button) -> {
                if (dragging) {
                    dragging = false;
                    AnonVisual.config.save();
                }
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hor, ver) -> !scroll(s, mx, my, ver));
            ScreenEvents.remove(screen).register(s -> {
                dragging = false;
                AnonVisual.config.save();
            });
        });
    }

    private static Hud.Box box(String id) {
        if (id == null) return null;
        for (Hud.Box b : Hud.BOXES) if (b.id().equals(id)) return b;
        return null;
    }

    private static Hud.Box at(double mx, double my) {
        for (int i = Hud.BOXES.size() - 1; i >= 0; i--) {
            if (Hud.BOXES.get(i).contains(mx, my)) return Hud.BOXES.get(i);
        }
        return null;
    }

    private static boolean hasColor(String id) {
        for (Settings.Setting s : Settings.of(id)) if (s.key().equals(id + ".color")) return true;
        return false;
    }

    /** Левый верхний угол панели над выбранным блоком. */
    private static int[] barPos(Screen s, Hud.Box b, int barW) {
        int x = Math.max(2, Math.min(s.width - barW - 2, b.x()));
        int y = b.y() - BTN - 8;
        if (y < 2) y = b.y() + b.h() + 6;
        return new int[]{x, y};
    }

    private static int barWidth(String id) {
        int w = BTN * 3 + GAP * 3;
        if (hasColor(id)) w += SWATCH.length * (SW + 2) + GAP + 4;
        return w;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void render(Screen s, DrawContext context, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Hud.BOXES.isEmpty()) return;
        // перетаскивание: ведём блок за мышью, пока кнопка зажата
        if (dragging && selected != null) {
            boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            Hud.Box b = box(selected);
            if (!down || b == null) {
                dragging = false;
                AnonVisual.config.save();
            } else {
                int nx = startX + (int) Math.round(mx - startMx);
                int ny = startY + (int) Math.round(my - startMy);
                AnonVisual.config.positions.put(selected, new int[]{
                        Math.max(0, Math.min(s.width - b.w(), nx)), Math.max(0, Math.min(s.height - b.h(), ny))});
            }
        }
        int accent = AnonVisual.config.accentColor();
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 300);
        for (Hud.Box b : Hud.BOXES) {
            boolean active = b.id().equals(selected);
            boolean hover = b.contains(mx, my);
            int color = active ? 0xFF000000 | accent : hover ? 0xCCFFFFFF : 0x44FFFFFF;
            context.drawBorder(b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, color);
        }
        Hud.Box sel = box(selected);
        if (sel != null) {
            int bw = barWidth(sel.id());
            int[] p = barPos(s, sel, bw);
            Glass.fill(context, p[0], p[1], bw, BTN + 4, 8, 0x000000, 0.55f);
            int x = p[0] + GAP, y = p[1] + 2;
            button(context, mc, "-", x, y, mx, my);
            x += BTN + GAP;
            button(context, mc, "+", x, y, mx, my);
            x += BTN + GAP;
            if (hasColor(sel.id())) {
                int current = Settings.getInt(sel.id() + ".color");
                for (int idx : SWATCH) {
                    int col = idx == Settings.RAINBOW
                            ? net.minecraft.util.math.MathHelper.hsvToRgb(System.currentTimeMillis() % 3000 / 3000f, 0.6f, 1f) & 0xFFFFFF
                            : Config.ACCENTS[idx - 1];
                    context.fill(x, y + 1, x + SW, y + 1 + SW, 0xFF000000 | col);
                    if (idx == current) context.drawBorder(x - 1, y, SW + 2, SW + 2, 0xFFFFFFFF);
                    x += SW + 2;
                }
                x += GAP + 4;
            }
            button(context, mc, "R", x, y, mx, my);
            String label = Hud.name(sel.id()) + " " + Math.round(AnonVisual.config.scale(sel.id()) * 100) + "%";
            context.drawText(mc.textRenderer, label, p[0], p[1] - 10 < 0 ? p[1] + BTN + 6 : p[1] - 10, 0xFFFFFFFF, true);
        } else {
            context.drawText(mc.textRenderer, "HUD: нажми на блок, тяни, колесо = размер", 6, s.height - 36, 0xAAFFFFFF, true);
        }
        context.getMatrices().pop();
    }

    private static void button(DrawContext context, MinecraftClient mc, String label, int x, int y, int mx, int my) {
        boolean hover = in(mx, my, x, y, BTN, BTN);
        Glass.fill(context, x, y, BTN, BTN, 6, 0xFFFFFF, hover ? 0.35f : 0.16f);
        context.drawText(mc.textRenderer, label, x + (BTN - mc.textRenderer.getWidth(label)) / 2, y + 3, 0xFFFFFFFF, false);
    }

    private static void resize(Screen s, String id, float scale) {
        Hud.Box b = box(id);
        Config c = AnonVisual.config;
        float old = c.scale(id);
        c.setScale(id, scale);
        if (b != null) {
            float ratio = c.scale(id) / old;
            int w = Math.round(b.w() * ratio), h = Math.round(b.h() * ratio);
            int[] p = c.position(id);
            c.positions.put(id, new int[]{Math.max(0, Math.min(s.width - w, p[0])), Math.max(0, Math.min(s.height - h, p[1]))});
        }
    }

    /** true, если клик обработан и чат его получать не должен. */
    private static boolean click(Screen s, double mx, double my, int button) {
        if (Hud.BOXES.isEmpty()) return false;
        Hud.Box sel = box(selected);
        if (sel != null && button == 0) {
            int bw = barWidth(sel.id());
            int[] p = barPos(s, sel, bw);
            if (in(mx, my, p[0], p[1], bw, BTN + 4)) {
                int x = p[0] + GAP, y = p[1] + 2;
                if (in(mx, my, x, y, BTN, BTN)) resize(s, sel.id(), AnonVisual.config.scale(sel.id()) - 0.1f);
                x += BTN + GAP;
                if (in(mx, my, x, y, BTN, BTN)) resize(s, sel.id(), AnonVisual.config.scale(sel.id()) + 0.1f);
                x += BTN + GAP;
                if (hasColor(sel.id())) {
                    for (int idx : SWATCH) {
                        if (in(mx, my, x, y, SW, SW + 2)) Settings.set(sel.id() + ".color", idx);
                        x += SW + 2;
                    }
                    x += GAP + 4;
                }
                if (in(mx, my, x, y, BTN, BTN)) {
                    AnonVisual.config.positions.remove(sel.id());
                    AnonVisual.config.scales.remove(sel.id());
                }
                AnonVisual.config.save();
                return true;
            }
        }
        Hud.Box b = at(mx, my);
        if (b == null) {
            selected = null;
            return false;
        }
        if (button == 1) {
            AnonVisual.config.positions.remove(b.id());
            AnonVisual.config.scales.remove(b.id());
            selected = b.id();
            return true;
        }
        if (button != 0) return false;
        selected = b.id();
        // начинаем от того места, где блок виден на экране
        AnonVisual.config.positions.put(b.id(), new int[]{b.x(), b.y()});
        startX = b.x();
        startY = b.y();
        startMx = mx;
        startMy = my;
        dragging = true;
        return true;
    }

    private static boolean scroll(Screen s, double mx, double my, double vertical) {
        if (vertical == 0 || Hud.BOXES.isEmpty()) return false;
        Hud.Box b = at(mx, my);
        if (b == null) return false;
        selected = b.id();
        resize(s, b.id(), AnonVisual.config.scale(b.id()) + 0.05f * (float) Math.signum(vertical));
        return true;
    }
}
