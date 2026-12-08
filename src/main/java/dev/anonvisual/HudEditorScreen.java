package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Редактор HUD: перемещение и размер каждого блока прямо на игровом экране. */
public class HudEditorScreen extends Screen {
    private static final int BAR_W = 260;
    private static final int BAR_H = 58;
    private static final int SNAP = 5;
    private static final int MARGIN = 6;

    private final Config c = AnonVisual.config;
    private String selected;
    private int mode; // 0 = ничего, 1 = перемещение, 2 = изменение размера
    private double startMouseX, startMouseY;
    private int startX, startY, startBoxX, startBoxY, startBoxW;
    private float startScale;
    private boolean snappedX, snappedY;

    public HudEditorScreen() {
        super(Text.literal("AnonVisual HUD"));
    }

    @Override
    protected void init() {
        Hud.editing = true;
    }

    @Override
    public void removed() {
        Hud.editing = false;
        c.save();
    }

    @Override
    public void close() {
        client.setScreen(new MenuScreen()); // назад в меню
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int barX() {
        return (width - BAR_W) / 2;
    }

    private int barY() {
        return height / 2 + 14;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Hud.Box box(String id) {
        for (Hud.Box b : Hud.BOXES) {
            if (b.id().equals(id)) return b;
        }
        return null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400); // рамки поверх предметов
        int accent = c.accentColor();

        // направляющие при прилипании к центру
        if (mode == 1 && snappedX) context.fill(width / 2, 0, width / 2 + 1, height, 0x99000000 | accent);
        if (mode == 1 && snappedY) context.fill(0, height / 2, width, height / 2 + 1, 0x99000000 | accent);

        for (Hud.Box b : Hud.BOXES) {
            boolean active = b.id().equals(selected);
            boolean hover = b.contains(mouseX, mouseY);
            int color = active ? 0xFF000000 | accent : hover ? 0xCCFFFFFF : 0x66FFFFFF;
            context.drawBorder(b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, color);
            if (active) {
                // уголок для изменения размера
                context.fill(b.x() + b.w() - 2, b.y() + b.h() - 2, b.x() + b.w() + 5, b.y() + b.h() + 5, 0xFFFFFFFF);
                context.fill(b.x() + b.w() - 1, b.y() + b.h() - 1, b.x() + b.w() + 4, b.y() + b.h() + 4, 0xFF000000 | accent);
            }
        }

        // панель управления
        int x = barX();
        int y = barY();
        Glass.capture(context);
        Glass.panel(context, x, y, BAR_W, BAR_H, 14, accent, 0.08f);
        String title = Hud.BOXES.isEmpty() ? "Сначала включи функции HUD в меню"
                : selected == null ? "Нажми на блок и перетащи его"
                : Hud.name(selected) + ": " + Math.round(c.scale(selected) * 100) + "%";
        centered(context, title, x, BAR_W, y + 9);
        button(context, "-", x + 10, y + 28, 30, mouseX, mouseY);
        button(context, "+", x + 44, y + 28, 30, mouseX, mouseY);
        button(context, "Сбросить всё", x + 80, y + 28, 100, mouseX, mouseY);
        button(context, "Готово", x + 184, y + 28, 66, mouseX, mouseY);
        centered(context, "Колесо: размер   Стрелки: сдвиг   ПКМ: сброс", 0, width, y + BAR_H + 6);
        context.getMatrices().pop();
    }

    private void centered(DrawContext context, String s, int x, int w, int y) {
        context.drawText(textRenderer, s, x + (w - textRenderer.getWidth(s)) / 2, y,
                0xFF000000 | Theme.text(), Theme.shadow(true));
    }

    private void button(DrawContext context, String label, int x, int y, int w, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 20);
        Glass.fill(context, x, y, w, 20, 9, Theme.overlay(), hover ? 0.28f : 0.13f);
        centered(context, label, x, w, y + 6);
    }

    /** Меняет размер блока и не даёт ему уйти за край экрана. */
    private void resize(String id, float scale) {
        Hud.Box b = box(id);
        float old = c.scale(id);
        c.setScale(id, scale);
        if (b != null) {
            float ratio = c.scale(id) / old;
            keepOnScreen(id, Math.round(b.w() * ratio), Math.round(b.h() * ratio));
        }
    }

    private void keepOnScreen(String id, int w, int h) {
        int[] p = c.position(id);
        c.positions.put(id, new int[]{
                Math.max(0, Math.min(width - w, p[0])),
                Math.max(0, Math.min(height - h, p[1]))});
    }

    private void select(Hud.Box b) {
        selected = b.id();
        // начинаем от того места, где блок виден на экране
        c.positions.put(selected, new int[]{b.x(), b.y()});
        startX = b.x();
        startY = b.y();
        startBoxX = b.x();
        startBoxY = b.y();
        startBoxW = Math.max(1, b.w());
        startScale = c.scale(selected);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = barX();
        int y = barY();
        if (inside(mx, my, x, y, BAR_W, BAR_H)) {
            if (button == 0) {
                if (selected != null && inside(mx, my, x + 10, y + 28, 30, 20)) resize(selected, c.scale(selected) - 0.1f);
                if (selected != null && inside(mx, my, x + 44, y + 28, 30, 20)) resize(selected, c.scale(selected) + 0.1f);
                if (inside(mx, my, x + 80, y + 28, 100, 20)) {
                    c.resetHud();
                    selected = null;
                }
                if (inside(mx, my, x + 184, y + 28, 66, 20)) close();
            }
            return true;
        }

        // уголок выбранного блока важнее соседних блоков
        Hud.Box current = selected == null ? null : box(selected);
        if (button == 0 && current != null
                && inside(mx, my, current.x() + current.w() - 4, current.y() + current.h() - 4, 11, 11)) {
            select(current);
            mode = 2;
            return true;
        }

        for (int i = Hud.BOXES.size() - 1; i >= 0; i--) {
            Hud.Box b = Hud.BOXES.get(i);
            if (!b.contains(mx, my)) continue;
            if (button == 1) {
                c.positions.remove(b.id());
                c.scales.remove(b.id());
                selected = b.id();
            } else if (button == 0) {
                select(b);
                startMouseX = mx;
                startMouseY = my;
                mode = 1;
            }
            return true;
        }
        selected = null;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (selected == null || mode == 0) return false;
        if (mode == 2) {
            float wanted = startScale * (float) (mx - startBoxX) / startBoxW;
            // растим только до краёв экрана
            Hud.Box b = box(selected);
            if (b != null) {
                float now = c.scale(selected);
                float limit = Math.min((width - startBoxX) * now / Math.max(1, b.w()),
                        (height - startBoxY) * now / Math.max(1, b.h()));
                wanted = Math.min(wanted, limit);
            }
            c.setScale(selected, wanted);
            return true;
        }

        Hud.Box b = box(selected);
        int w = b == null ? 20 : b.w();
        int h = b == null ? 18 : b.h();
        int nx = startX + (int) Math.round(mx - startMouseX);
        int ny = startY + (int) Math.round(my - startMouseY);
        snappedX = false;
        snappedY = false;
        if (!hasShiftDown()) { // Shift отключает прилипание
            if (Math.abs(nx + w / 2 - width / 2) <= SNAP) {
                nx = width / 2 - w / 2;
                snappedX = true;
            } else if (Math.abs(nx - MARGIN) <= SNAP) {
                nx = MARGIN;
            } else if (Math.abs(nx + w - (width - MARGIN)) <= SNAP) {
                nx = width - MARGIN - w;
            }
            if (Math.abs(ny + h / 2 - height / 2) <= SNAP) {
                ny = height / 2 - h / 2;
                snappedY = true;
            } else if (Math.abs(ny - MARGIN) <= SNAP) {
                ny = MARGIN;
            } else if (Math.abs(ny + h - (height - MARGIN)) <= SNAP) {
                ny = height - MARGIN - h;
            }
        }
        c.positions.put(selected, new int[]{
                Math.max(0, Math.min(width - w, nx)),
                Math.max(0, Math.min(height - h, ny))});
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        mode = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (vertical == 0 || mode != 0) return false;
        for (int i = Hud.BOXES.size() - 1; i >= 0; i--) {
            if (Hud.BOXES.get(i).contains(mx, my)) {
                selected = Hud.BOXES.get(i).id();
                break;
            }
        }
        if (selected == null) return false;
        resize(selected, c.scale(selected) + 0.05f * (float) Math.signum(vertical));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (selected != null) {
            int dx = keyCode == GLFW.GLFW_KEY_LEFT ? -1 : keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
            int dy = keyCode == GLFW.GLFW_KEY_UP ? -1 : keyCode == GLFW.GLFW_KEY_DOWN ? 1 : 0;
            Hud.Box b = box(selected);
            if ((dx != 0 || dy != 0) && b != null) {
                c.positions.put(selected, new int[]{b.x() + dx, b.y() + dy});
                keepOnScreen(selected, b.w(), b.h());
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
