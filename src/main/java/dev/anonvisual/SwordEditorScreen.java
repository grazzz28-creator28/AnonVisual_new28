package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Редактор меча: рисуешь пиксельный меч 32 на 32, он сразу становится 3D-мечом в руке.
 * ЛКМ рисует, ПКМ стирает. Ctrl+Z отменяет. Рисунок сохраняется сам.
 */
public class SwordEditorScreen extends Screen {
    private enum Tool { BRUSH, ERASER, FILL, PICK }

    private static final int N = SwordCanvas.N;
    private static final int RIGHT_W = 188;
    private static final String[] TOOL_NAMES = {"Кисть", "Ластик", "Заливка", "Пипетка"};

    private final Screen parent;
    private final List<Integer> palette = SwordCanvas.palette();
    private Tool tool = Tool.BRUSH;
    private int brushSize = 1;
    private int r = 214, g = 170, b = 64;
    private int cell = 8;
    private int lastX = -1, lastY = -1;
    private int drawButton = -1;
    private int slider = -1;
    private boolean dirty;

    public SwordEditorScreen(Screen parent) {
        super(Text.literal("Редактор меча"));
        this.parent = parent;
    }

    private int panelW() {
        return 16 + N * cell + 16 + RIGHT_W + 14;
    }

    private int panelH() {
        return 40 + N * cell + 30;
    }

    private int left() {
        return (width - panelW()) / 2;
    }

    private int top() {
        return Math.max(2, (height - panelH()) / 2);
    }

    private int canvasX() {
        return left() + 16;
    }

    private int canvasY() {
        return top() + 34;
    }

    private int rightX() {
        return canvasX() + N * cell + 16;
    }

    private int color() {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private void setColor(int argb) {
        r = argb >> 16 & 255;
        g = argb >> 8 & 255;
        b = argb & 255;
    }

    @Override
    protected void init() {
        cell = height >= 420 ? 8 : height >= 340 ? 6 : 4;
        SwordPaint.canvas();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // фон рисует стеклянная панель
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void label(DrawContext context, String text, int x, int y) {
        context.drawText(textRenderer, text, x, y, 0xFF000000 | Theme.text(), Theme.shadow(true));
    }

    private void button(DrawContext context, String text, int x, int y, int w, int mouseX, int mouseY,
                        boolean active) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 17);
        Glass.fill(context, x, y, w, 17, 8, active ? AnonVisual.config.accentColor() : Theme.overlay(),
                active ? (hover ? 0.9f : 0.65f) : (hover ? 0.28f : 0.13f));
        label(context, text, x + (w - textRenderer.getWidth(text)) / 2, y + 5);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        int pw = panelW();
        int ph = panelH();
        int cx = canvasX();
        int cy = canvasY();
        int rx = rightX();
        SwordCanvas canvas = SwordPaint.canvas();

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400);
        Glass.capture(context);
        Glass.panel(context, x, y, pw, ph, 18, AnonVisual.config.accentColor(), 0.08f);
        label(context, "Рисуем свой меч", x + 16, y + 12);
        String hint = "Меч уже в руке";
        label(context, hint, x + pw - 14 - textRenderer.getWidth(hint), y + 12);

        // холст: шахматка показывает прозрачные места
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int base = ((i + j) & 1) == 0 ? 0xFF2A2F3C : 0xFF343A49;
                context.fill(cx + i * cell, cy + j * cell, cx + (i + 1) * cell, cy + (j + 1) * cell, base);
                int p = canvas.get(i, j);
                if ((p >>> 24) != 0) {
                    context.fill(cx + i * cell, cy + j * cell, cx + (i + 1) * cell, cy + (j + 1) * cell, p | 0xFF000000);
                }
            }
        }
        context.drawBorder(cx - 1, cy - 1, N * cell + 2, N * cell + 2, 0x88FFFFFF);
        // подсветка клетки под курсором
        if (inside(mouseX, mouseY, cx, cy, N * cell, N * cell)) {
            int i = (mouseX - cx) / cell;
            int j = (mouseY - cy) / cell;
            int size = tool == Tool.BRUSH || tool == Tool.ERASER ? brushSize : 1;
            int from = size >= 3 ? -1 : 0;
            int to = size >= 3 ? 1 : size - 1;
            for (int dy = from; dy <= to; dy++) {
                for (int dx = from; dx <= to; dx++) {
                    int px = i + dx, py = j + dy;
                    if (SwordCanvas.inside(px, py)) {
                        context.drawBorder(cx + px * cell, cy + py * cell, cell, cell, 0xCCFFFFFF);
                    }
                }
            }
        }

        // инструменты
        for (int t = 0; t < 4; t++) {
            button(context, TOOL_NAMES[t], rx + (t % 2) * 96, y + 34 + (t / 2) * 21, 90, mouseX, mouseY,
                    tool.ordinal() == t);
        }
        label(context, "Размер кисти", rx + 2, y + 82);
        for (int s = 1; s <= 3; s++) {
            button(context, String.valueOf(s), rx + 84 + (s - 1) * 28, y + 78, 24, mouseX, mouseY, brushSize == s);
        }

        // палитра
        int py = y + 102;
        for (int i = 0; i < palette.size(); i++) {
            int sx = rx + (i % 8) * 23;
            int sy = py + (i / 8) * 21;
            context.fill(sx, sy, sx + 20, sy + 18, palette.get(i));
            if ((palette.get(i) & 0xFFFFFF) == (color() & 0xFFFFFF)) {
                context.drawBorder(sx - 1, sy - 1, 22, 20, 0xFFFFFFFF);
            }
        }

        // свой цвет
        int sy = py + 4 * 21 + 4;
        int[] values = {r, g, b};
        String[] names = {"R", "G", "B"};
        int[] tint = {0xFFFF5050, 0xFF50E070, 0xFF5090FF};
        for (int c = 0; c < 3; c++) {
            int by = sy + c * 14;
            label(context, names[c], rx + 2, by + 1);
            context.fill(rx + 14, by + 2, rx + 14 + 120, by + 8, 0xFF1C2030);
            context.fill(rx + 14, by + 2, rx + 14 + Math.round(values[c] * 120 / 255f), by + 8, tint[c]);
            int kx = rx + 14 + Math.round(values[c] * 120 / 255f);
            context.fill(kx - 1, by, kx + 2, by + 10, 0xFFFFFFFF);
        }
        context.fill(rx + 144, sy, rx + 144 + 40, sy + 38, color());
        context.drawBorder(rx + 144, sy, 40, 38, 0xAAFFFFFF);
        label(context, String.format("#%02X%02X%02X", r, g, b), rx + 144, sy + 42);

        // кнопки
        int by = sy + 54;
        button(context, "Отменить", rx, by, 90, mouseX, mouseY, false);
        button(context, "Очистить", rx + 96, by, 90, mouseX, mouseY, false);
        button(context, "Шаблон меча", rx, by + 21, 90, mouseX, mouseY, false);
        button(context, "Готово", rx + 96, by + 21, 90, mouseX, mouseY, true);

        String bottom = "ЛКМ: рисовать   ПКМ: стереть   Ctrl+Z: отмена   Esc: готово";
        label(context, bottom, x + (pw - textRenderer.getWidth(bottom)) / 2, y + ph - 14);
        context.getMatrices().pop();
    }

    private int cellX(double mx) {
        return (int) Math.floor((mx - canvasX()) / cell);
    }

    private int cellY(double my) {
        return (int) Math.floor((my - canvasY()) / cell);
    }

    private void paint(int i, int j, int button) {
        SwordCanvas canvas = SwordPaint.canvas();
        boolean erase = button == 1 || tool == Tool.ERASER;
        int argb = erase ? 0 : color();
        if (lastX >= 0) canvas.line(lastX, lastY, i, j, brushSize, argb);
        else canvas.brush(i, j, brushSize, argb);
        lastX = i;
        lastY = j;
        dirty = true;
        SwordPaint.changed();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left();
        int y = top();
        int rx = rightX();
        SwordCanvas canvas = SwordPaint.canvas();

        if (inside(mx, my, canvasX(), canvasY(), N * cell, N * cell)) {
            int i = cellX(mx);
            int j = cellY(my);
            if (button == 0 && tool == Tool.PICK) {
                int p = canvas.get(i, j);
                if ((p >>> 24) != 0) setColor(p);
                tool = Tool.BRUSH;
            } else if (button == 0 && tool == Tool.FILL) {
                canvas.snapshot();
                canvas.fill(i, j, color());
                dirty = true;
                SwordPaint.changed();
            } else if (button == 0 || button == 1) {
                canvas.snapshot();
                drawButton = button;
                lastX = -1;
                paint(i, j, button);
            }
            return true;
        }
        if (button != 0) return super.mouseClicked(mx, my, button);

        for (int t = 0; t < 4; t++) {
            if (inside(mx, my, rx + (t % 2) * 96, y + 34 + (t / 2) * 21, 90, 17)) {
                tool = Tool.values()[t];
                return true;
            }
        }
        for (int s = 1; s <= 3; s++) {
            if (inside(mx, my, rx + 84 + (s - 1) * 28, y + 78, 24, 17)) {
                brushSize = s;
                return true;
            }
        }
        int py = y + 102;
        for (int i = 0; i < palette.size(); i++) {
            if (inside(mx, my, rx + (i % 8) * 23, py + (i / 8) * 21, 20, 18)) {
                setColor(palette.get(i));
                if (tool == Tool.ERASER) tool = Tool.BRUSH;
                return true;
            }
        }
        int sy = py + 4 * 21 + 4;
        for (int c = 0; c < 3; c++) {
            if (inside(mx, my, rx + 10, sy + c * 14, 128, 12)) {
                slider = c;
                setSlider(mx);
                return true;
            }
        }
        int by = sy + 54;
        if (inside(mx, my, rx, by, 90, 17)) {
            if (canvas.undo()) {
                dirty = true;
                SwordPaint.changed();
            }
            return true;
        }
        if (inside(mx, my, rx + 96, by, 90, 17)) {
            canvas.snapshot();
            canvas.clear();
            dirty = true;
            SwordPaint.changed();
            return true;
        }
        if (inside(mx, my, rx, by + 21, 90, 17)) {
            canvas.snapshot();
            canvas.loadDefault();
            dirty = true;
            SwordPaint.changed();
            return true;
        }
        if (inside(mx, my, rx + 96, by + 21, 90, 17)) {
            close();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void setSlider(double mx) {
        int value = Math.max(0, Math.min(255, Math.round((float) (mx - (rightX() + 14)) * 255f / 120f)));
        if (slider == 0) r = value;
        else if (slider == 1) g = value;
        else if (slider == 2) b = value;
        if (tool == Tool.ERASER) tool = Tool.BRUSH;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (slider >= 0) {
            setSlider(mx);
            return true;
        }
        if (drawButton == button && (tool == Tool.BRUSH || tool == Tool.ERASER || button == 1)) {
            int i = Math.max(0, Math.min(N - 1, cellX(mx)));
            int j = Math.max(0, Math.min(N - 1, cellY(my)));
            paint(i, j, button);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == drawButton) {
            drawButton = -1;
            lastX = -1;
        }
        slider = -1;
        if (dirty) {
            SwordPaint.save();
            dirty = false;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 90 && hasControlDown()) { // Ctrl+Z
            if (SwordPaint.canvas().undo()) {
                SwordPaint.changed();
                SwordPaint.save();
            }
            return true;
        }
        if (!hasControlDown()) {
            switch (keyCode) {
                case 66 -> tool = Tool.BRUSH;   // B
                case 69 -> tool = Tool.ERASER;  // E
                case 71 -> tool = Tool.FILL;    // G
                case 73 -> tool = Tool.PICK;    // I
                default -> {
                    return super.keyPressed(keyCode, scanCode, modifiers);
                }
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        SwordPaint.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
