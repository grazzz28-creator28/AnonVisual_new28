package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Основа экранов меню: фон, верхняя панель с вкладками «Одиночная игра / Сетевая игра», плавное появление. */
public abstract class AnonScreen extends Screen {
    /** -1 без вкладок (главный экран), 0 одиночная игра, 1 сетевая игра. */
    private final int tab;
    protected long born = -1; // время первого кадра: анимация появления начинается, когда экран реально виден
    private long lastFrame = Util.getMeasuringTimeMs();
    protected float dt = 0.016f;
    private float[] tabRect = new float[8];

    protected AnonScreen(String title, int tab) {
        super(Text.literal(title));
        this.tab = tab;
    }

    protected float age() {
        return born < 0 ? 0f : (Util.getMeasuringTimeMs() - born) / 1000f;
    }

    protected float intro() {
        return UiKit.ease(age() / 0.55f);
    }

    protected float approach(float v, float target, float speed) {
        return v + (target - v) * Math.min(1f, dt * speed);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(tab >= 0 ? new AnonTitleScreen() : null);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        if (born < 0) born = now;
        dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        UiKit.bg(context, width, height);
        float in = intro();
        if (tab >= 0) topBar(context, mouseX, mouseY, in);
        content(context, mouseX, mouseY, in);
        super.render(context, mouseX, mouseY, delta);
        // плавное появление из темноты
        float veil = 1f - UiKit.ease(age() / 0.45f);
        if (veil > 0.01f) context.fill(0, 0, width, height, UiKit.argb(0x05040F, veil));
    }

    protected abstract void content(DrawContext c, int mx, int my, float in);

    private void topBar(DrawContext c, int mx, int my, float in) {
        int pad = 14;
        String[] names = {"Одиночная игра", "Сетевая игра"};
        int x = pad;
        for (int i = 0; i < 2; i++) {
            int tw = UiKit.w(textRenderer, names[i]);
            float bx = x;
            float by = 10;
            float bw = tw + 18;
            float bh = 18;
            tabRect[i * 4] = bx;
            tabRect[i * 4 + 1] = by;
            tabRect[i * 4 + 2] = bw;
            tabRect[i * 4 + 3] = bh;
            boolean active = i == tab;
            boolean over = UiKit.in(mx, my, bx, by, bw, bh);
            if (active) UiKit.rr(c, bx, by, bw, bh, 9, 0xFFFFFF, in);
            else if (over) UiKit.rr(c, bx, by, bw, bh, 9, 0xFFFFFF, 0.12f * in);
            UiKit.text(c, textRenderer, names[i], (int) bx + 9, (int) by + 5, active ? 0x14102A : 0xE9E4FF, in);
            x += (int) bw + 8;
        }
        // справа: время и настройки
        String clock = UiKit.clock();
        int cw = UiKit.w(textRenderer, clock);
        UiKit.text(c, textRenderer, clock, width - pad - cw, 15, 0xB9B2D8, in);
        float gx = width - pad - cw - 26;
        boolean gover = UiKit.in(mx, my, gx - 4, 8, 22, 22);
        UiKit.rr(c, gx - 4, 8, 22, 22, 11, 0xFFFFFF, (gover ? 0.2f : 0.08f) * in);
        UiKit.gear(c, gx + 7, 19, 6, 0xFFFFFF, in);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && tab >= 0 && client != null) {
            for (int i = 0; i < 2; i++) {
                if (i != tab && UiKit.in(mx, my, tabRect[i * 4], tabRect[i * 4 + 1], tabRect[i * 4 + 2], tabRect[i * 4 + 3])) {
                    client.setScreen(i == 0 ? new AnonWorldsScreen() : new AnonServersScreen());
                    return true;
                }
            }
            String clock = UiKit.clock();
            float gx = width - 14 - UiKit.w(textRenderer, clock) - 26;
            if (UiKit.in(mx, my, gx - 4, 8, 22, 22)) {
                client.setScreen(new OptionsScreen(this, client.options));
                return true;
            }
        }
        return clickContent(mx, my, button) || super.mouseClicked(mx, my, button);
    }

    protected boolean clickContent(double mx, double my, int button) {
        return false;
    }
}
