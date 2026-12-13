package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.option.OptionsScreen;

/** Главный экран: приветствие и три круглые кнопки (настройки, одиночная игра, сетевая игра). */
public class AnonTitleScreen extends AnonScreen {
    private final float[] hover = new float[3];
    private static final String[] LABELS = {"Настройки", "Одиночная игра", "Сетевая игра"};

    public AnonTitleScreen() {
        super("AnonVisual", -1);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private float cx(int i) {
        return width / 2f + (i - 1) * height * 0.24f;
    }

    private float cy() {
        return height * 0.55f;
    }

    private float rad(int i) {
        return height * (i == 1 ? 0.085f : 0.07f);
    }

    @Override
    protected void content(DrawContext c, int mx, int my, float in) {
        float slide = (1f - in) * 14f;
        String clock = UiKit.clock();
        UiKit.text(c, textRenderer, clock, width - 14 - UiKit.w(textRenderer, clock), 12, 0xB9B2D8, in);

        UiKit.bigCentered(c, textRenderer, "Добро пожаловать в AnonVisual", width / 2f, height * 0.34f + slide, 1.9f, 0xFFFFFF, in);
        UiKit.centered(c, textRenderer, "Выбери режим игры", width / 2, Math.round(height * 0.34f + 30 + slide), 0xB9B2D8, in * 0.8f);

        for (int i = 0; i < 3; i++) {
            float ease = UiKit.ease((age() - 0.15f - i * 0.08f) / 0.5f);
            boolean over = UiKit.in(mx, my, cx(i) - rad(i), cy() - rad(i), rad(i) * 2, rad(i) * 2);
            hover[i] = approach(hover[i], over ? 1f : 0f, 14f);
            float r = rad(i) * (1f + 0.08f * hover[i]);
            float y = cy() + (1f - ease) * 16f;
            float a = ease;
            if (i == 1) UiKit.circle(c, cx(i), y, r + 6, 0x8B5CFF, 0.14f * a);
            UiKit.circle(c, cx(i), y, r, i == 1 ? 0x6D4DD6 : 0x2B1D5A, (i == 1 ? 0.85f : 0.7f) * a + 0.15f * hover[i] * a);
            UiKit.circle(c, cx(i), y, r - 2, i == 1 ? 0x7C5CE8 : 0x241850, 0.55f * a);
            icon(c, i, cx(i), y, r, a);
            UiKit.centered(c, textRenderer, LABELS[i], Math.round(cx(i)), Math.round(y + r + 8), 0xE9E4FF, a * (0.7f + 0.3f * hover[i]));
        }

        UiKit.text(c, textRenderer, "AnonVisual", 14, height - 20, 0x8E86B8, in * 0.8f);
        // вкладка Custom в углу
        String custom = "Custom";
        int cw = UiKit.w(textRenderer, custom) + 30;
        boolean co = UiKit.in(mx, my, 14, 10, cw, 20);
        UiKit.rr(c, 14, 10, cw, 20, 10, 0xFFFFFF, (co ? 0.2f : 0.09f) * in);
        UiKit.circle(c, 25, 20, 4, AnonVisual.config.menuColor, in);
        UiKit.text(c, textRenderer, custom, 34, 15, 0xE9E4FF, in);
        String quit = "Выход";
        int qw = UiKit.w(textRenderer, quit);
        boolean qo = UiKit.in(mx, my, width - 14 - qw - 8, height - 26, qw + 16, 18);
        UiKit.rr(c, width - 14 - qw - 8, height - 26, qw + 16, 18, 9, 0xFFFFFF, (qo ? 0.18f : 0.07f) * in);
        UiKit.text(c, textRenderer, quit, width - 14 - qw, height - 21, 0xE9E4FF, in);
    }

    private void icon(DrawContext c, int i, float x, float y, float r, float a) {
        if (i == 0) {
            UiKit.gear(c, x, y, r * 0.42f, 0xFFFFFF, a);
        } else if (i == 1) {
            UiKit.circle(c, x, y - r * 0.2f, r * 0.2f, 0xFFFFFF, a);
            UiKit.rr(c, x - r * 0.36f, y + r * 0.08f, r * 0.72f, r * 0.34f, r * 0.17f, 0xFFFFFF, a);
        } else {
            UiKit.circle(c, x, y, r * 0.36f, 0xFFFFFF, a);
            UiKit.circle(c, x, y, r * 0.31f, 0x241850, a);
            UiKit.rr(c, x - 0.5f, y - r * 0.31f, 1.5f, r * 0.62f, 0, 0xFFFFFF, a);
            UiKit.rr(c, x - r * 0.31f, y - 0.5f, r * 0.62f, 1.5f, 0, 0xFFFFFF, a);
            UiKit.rr(c, x - r * 0.16f, y - r * 0.28f, r * 0.32f, r * 0.56f, r * 0.16f, 0xFFFFFF, a * 0.0f);
        }
    }

    @Override
    protected boolean clickContent(double mx, double my, int button) {
        if (button != 0 || client == null) return false;
        for (int i = 0; i < 3; i++) {
            if (UiKit.in(mx, my, cx(i) - rad(i), cy() - rad(i), rad(i) * 2, rad(i) * 2)) {
                if (i == 0) client.setScreen(new OptionsScreen(this, client.options));
                else if (i == 1) client.setScreen(new AnonWorldsScreen());
                else client.setScreen(new AnonServersScreen());
                return true;
            }
        }
        if (UiKit.in(mx, my, 14, 10, UiKit.w(textRenderer, "Custom") + 30, 20)) {
            client.setScreen(new AnonCustomScreen());
            return true;
        }
        String quit = "Выход";
        int qw = UiKit.w(textRenderer, quit);
        if (UiKit.in(mx, my, width - 14 - qw - 8, height - 26, qw + 16, 18)) {
            client.scheduleStop();
            return true;
        }
        return false;
    }
}
