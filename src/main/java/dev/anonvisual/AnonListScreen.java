package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;

/** Общий вид «одиночная / сетевая игра»: ряд плиток с плюсом в конце, подробности выбранной и кнопка «Играть». */
public abstract class AnonListScreen extends AnonScreen {
    protected int sel;
    private float scroll;
    private int lastSel = -1;
    private final float[] scale = new float[512];
    private int lastMx = -1, lastMy = -1;

    protected AnonListScreen(String title, int tab, int sel) {
        super(title, tab);
        this.sel = sel;
        java.util.Arrays.fill(scale, 0.78f);
    }

    protected abstract int count();

    protected abstract String title(int i);

    protected abstract UiKit.Tex icon(int i);

    protected abstract void drawDetails(DrawContext c, int i, int x, int y, float a);

    protected abstract String plusLabel();

    protected abstract String plusHint();

    protected abstract void onPlus();

    protected abstract void onPlay(int i);

    /** Подписи дополнительных кнопок рядом с «Играть». */
    protected String[] extras(int i) {
        return new String[0];
    }

    protected void onExtra(int i, int k) {
    }

    private int tileSize() {
        return Math.round(height * 0.17f);
    }

    private int rowY() {
        return 46;
    }

    private float[] xs() {
        int n = count() + 1;
        float[] xs = new float[n];
        float x = 14 - scroll;
        for (int i = 0; i < n; i++) {
            xs[i] = x;
            x += tileSize() * scale[i] + 10;
        }
        return xs;
    }

    private float btnY() {
        return height * 0.72f;
    }

    @Override
    protected void content(DrawContext c, int mx, int my, float in) {
        int n = count();
        sel = Math.max(0, Math.min(n, sel));
        if (mx != lastMx || my != lastMy) {
            lastMx = mx;
            lastMy = my;
            hoverSelect(mx, my);
        }
        if (sel != lastSel) {
            if (lastSel >= 0 && client != null) {
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                        net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK.value(), 1.7f + 0.05f * (sel % 4), 0.45f));
            }
            lastSel = sel;
        }
        for (int i = 0; i <= n; i++) scale[i] = approach(scale[i], i == sel ? 1f : 0.78f, 12f);
        float stride = tileSize() * 0.78f + 10;
        float want = Math.max(0f, 14 + sel * stride + tileSize() - (width - 40));
        scroll = approach(scroll, want, 10f);

        float[] xs = xs();
        int T = tileSize();
        for (int i = 0; i <= n; i++) {
            float size = T * scale[i];
            float a = in * UiKit.ease((age() - 0.05f - Math.min(i, 8) * 0.04f) / 0.4f);
            drawTile(c, i, xs[i], rowY() + (T - size) / 2f, size, a * (i == sel ? 1f : 0.75f));
        }

        int dy = rowY() + T + 26;
        float da = in * UiKit.ease((age() - 0.2f) / 0.4f);
        if (sel < n) {
            UiKit.big(c, textRenderer, UiKit.fit(textRenderer, title(sel), Math.round((width - 40) / 2.2f)), 14, dy, 2.2f, 0xFFFFFF, da);
            drawDetails(c, sel, 14, dy + 28, da);
        } else {
            UiKit.big(c, textRenderer, plusLabel(), 14, dy, 2.2f, 0xFFFFFF, da);
            UiKit.text(c, textRenderer, plusHint(), 14, dy + 28, 0xB9B2D8, da);
        }

        // большая иконка справа
        int big = Math.round(height * 0.30f);
        float bx = width - 14 - big;
        float by = height * 0.40f;
        if (sel < n) drawTile(c, sel, bx, by, big, da);
        else drawTile(c, n, bx, by, big, da);

        // кнопки
        float y = btnY();
        String play = sel < n ? "Играть" : "Добавить";
        int pw = 120;
        boolean over = UiKit.in(mx, my, 14, y, pw, 26);
        UiKit.rr(c, 14, y, pw, 26, 13, 0xFFFFFF, (over ? 1f : 0.92f) * da);
        UiKit.centered(c, textRenderer, play, 14 + pw / 2, Math.round(y + 9), 0x14102A, da);
        if (sel < n) {
            String[] ex = extras(sel);
            float x = 14 + pw + 8;
            for (String label : ex) {
                int w = UiKit.w(textRenderer, label) + 22;
                boolean o = UiKit.in(mx, my, x, y, w, 26);
                UiKit.rr(c, x, y, w, 26, 13, 0xFFFFFF, (o ? 0.22f : 0.1f) * da);
                UiKit.text(c, textRenderer, label, Math.round(x) + 11, Math.round(y) + 9, 0xE9E4FF, da);
                x += w + 6;
            }
        }
        UiKit.text(c, textRenderer, "Наведи курсор на плитку, клик — играть   Esc назад", 14, height - 20, 0x8E86B8, da * 0.8f);
    }

    /** Выбор по курсору: плитка под мышью расширяется, остальные уменьшаются. Расчёт по итоговой раскладке, чтобы не дрожало. */
    private void hoverSelect(int mx, int my) {
        int T = tileSize();
        if (my < rowY() - 6 || my > rowY() + T + 6) return;
        float x = 14 - scroll;
        for (int i = 0; i <= count(); i++) {
            float size = T * (i == sel ? 1f : 0.78f);
            if (mx >= x && mx < x + size + 10) {
                if (mx < x + size) sel = i;
                return;
            }
            x += size + 10;
        }
    }

    private void drawTile(DrawContext c, int i, float x, float y, float size, float a) {
        int n = count();
        float r = size * 0.26f;
        boolean selected = i == sel;
        if (i == n) {
            if (selected) UiKit.rr(c, x - 3, y - 3, size + 6, size + 6, r + 3, 0xC9B6FF, a);
            UiKit.rr(c, x, y, size, size, r, 0x2B1D5A, a * 0.9f);
            float arm = size * 0.34f, th = Math.max(2f, size * 0.06f);
            UiKit.rr(c, x + size / 2 - arm / 2, y + size / 2 - th / 2, arm, th, th / 2, 0xE9E4FF, a);
            UiKit.rr(c, x + size / 2 - th / 2, y + size / 2 - arm / 2, th, arm, th / 2, 0xE9E4FF, a);
            return;
        }
        int col = UiKit.PALETTE[Math.abs(title(i).hashCode()) % UiKit.PALETTE.length];
        int bg = UiKit.mix(col, 0x000000, 0.25f);
        if (selected) UiKit.rr(c, x - 3, y - 3, size + 6, size + 6, r + 3, 0xC9B6FF, a);
        UiKit.rr(c, x, y, size, size, r, bg, a);
        UiKit.Tex tex = icon(i);
        if (tex != null) {
            float pad = size * 0.07f;
            UiKit.drawTexRounded(c, tex, x + pad, y + pad, size - pad * 2, r - pad * 0.6f, bg, a);
        } else {
            String s = title(i).isEmpty() ? "?" : title(i).substring(0, 1).toUpperCase();
            UiKit.bigCentered(c, textRenderer, s, x + size / 2f, y + size / 2f - size / 5.5f, size / 22f, 0xFFFFFF, a);
        }
    }

    @Override
    protected boolean clickContent(double mx, double my, int button) {
        if (button != 0) return false;
        int n = count();
        float[] xs = xs();
        int T = tileSize();
        for (int i = 0; i <= n; i++) {
            float size = T * scale[i];
            if (UiKit.in(mx, my, xs[i], rowY() + (T - size) / 2f, size, size)) {
                if (i == sel) activate();
                else sel = i;
                return true;
            }
        }
        float y = btnY();
        if (UiKit.in(mx, my, 14, y, 120, 26)) {
            activate();
            return true;
        }
        if (sel < n) {
            float x = 14 + 120 + 8;
            String[] ex = extras(sel);
            for (int k = 0; k < ex.length; k++) {
                int w = UiKit.w(textRenderer, ex[k]) + 22;
                if (UiKit.in(mx, my, x, y, w, 26)) {
                    onExtra(sel, k);
                    return true;
                }
                x += w + 6;
            }
        }
        return false;
    }

    private void activate() {
        if (sel >= count()) onPlus();
        else onPlay(sel);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        sel = Math.max(0, Math.min(count(), sel - (int) Math.signum(v != 0 ? v : h)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 263) { // влево
            sel = Math.max(0, sel - 1);
            return true;
        }
        if (keyCode == 262) { // вправо
            sel = Math.min(count(), sel + 1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) {
            activate();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
