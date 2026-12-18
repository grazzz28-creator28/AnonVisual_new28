package dev.anonvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Круговое меню эмоций (PlayerEmotes). */
public final class EmoteWheelScreen extends Screen {
    private static final Style UI = Style.EMPTY.withFont(Identifier.of("anonvisual", "ui"));
    private final long opened = System.currentTimeMillis();
    private final KeyBinding key;
    private float anim;
    private long last = System.nanoTime();

    public EmoteWheelScreen(KeyBinding key) {
        super(Text.literal("Эмоции"));
        this.key = key;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private float radius() {
        return Math.max(52f, Math.min(100f, Math.min(width, height) * 0.27f));
    }

    private int hoverAt(double mx, double my) {
        double dx = mx - width / 2.0, dy = my - height / 2.0;
        if (Math.hypot(dx, dy) < radius() * 0.3) return -1;
        double a = Math.atan2(dx, -dy);
        if (a < 0) a += Math.PI * 2;
        double step = Math.PI * 2 / PlayerEmotes.SLOTS;
        return (int) Math.round(a / step) % PlayerEmotes.SLOTS;
    }

    private Text ui(String s) {
        return Text.literal(s).setStyle(UI);
    }

    private void text(DrawContext c, String s, float cx, float y, float scale, int rgb, float alpha) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
        if (a < 8) return;
        float w = textRenderer.getWidth(ui(s)) * scale;
        c.getMatrices().push();
        c.getMatrices().translate(cx - w / 2f, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(textRenderer, ui(s), 0, 0, a << 24 | rgb, false);
        c.getMatrices().pop();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        anim += (1f - anim) * (1f - (float) Math.exp(-16f * dt));
        BtnFx.frame(dt);
        Glass.capture(c);
        float e = anim;
        c.fillGradient(0, 0, width, height, (int) (0x66 * e) << 24 | 0x05030C, (int) (0x99 * e) << 24 | 0x05030C);
        float cx = width / 2f, cy = height / 2f, R = radius();
        int accent = AnonVisual.config.accentColor();
        int hover = hoverAt(mx, my);
        float disc = R * 1.62f;
        Glass.panel(c, cx - disc, cy - disc, disc * 2, disc * 2, disc, 0x000000, 0.18f * e, 0.2f);
        float sz = Math.max(34f, Math.min(54f, R * 0.64f));
        int playing = Emotes.current();
        for (int i = 0; i < PlayerEmotes.SLOTS; i++) {
            double ang = Math.PI * 2 * i / PlayerEmotes.SLOTS;
            float sx = cx + (float) Math.sin(ang) * R * e;
            float sy = cy - (float) Math.cos(ang) * R * e;
            float x0 = sx - sz / 2f, y0 = sy - sz / 2f;
            int em = PlayerEmotes.slotEmote(i);
            boolean over = i == hover;
            BtnFx.begin(c, "emo." + i, "emo", x0, y0, sz, sz, x0, y0, over, mx, my, 0.13f);
            Glass.fill(c, x0 - 1, y0 - 1, sz + 2, sz + 2, sz / 2f + 1, over ? accent : 0xFFFFFF, (over ? 0.9f : 0.22f) * e);
            Glass.fill(c, x0, y0, sz, sz, sz / 2f, 0x14111F, (em < 0 ? 0.55f : 0.78f) * e);
            if (over) Glass.fill(c, x0, y0, sz, sz, sz / 2f, accent, 0.35f * e);
            if (em >= 0 && em == playing) Glass.fill(c, x0 + sz / 2f - 3, y0 + 4, 6, 6, 3, 0x4CE08A, e);
            if (em >= 0) {
                text(c, Cosmetics.EMOTE_NAMES[em], sx, sy - 4f, sz > 44 ? 0.95f : 0.8f, 0xFFFFFF, e);
                text(c, String.valueOf(i + 1), sx, sy + sz / 2f - 11f, 0.6f, 0xB4B9D0, e * 0.8f);
            } else {
                text(c, "+", sx, sy - 5f, 1.3f, 0xB4B9D0, e * 0.7f);
            }
            BtnFx.end(c);
        }
        // центр
        float cr = R * 0.5f;
        Glass.fill(c, cx - cr, cy - cr, cr * 2, cr * 2, cr, 0xFFFFFF, 0.14f * e);
        Glass.fill(c, cx - cr + 1, cy - cr + 1, cr * 2 - 2, cr * 2 - 2, cr - 1, 0x14111F, 0.82f * e);
        int hov = hover >= 0 ? PlayerEmotes.slotEmote(hover) : -1;
        text(c, hov >= 0 ? Cosmetics.EMOTE_NAMES[hov] : hover >= 0 ? "Пусто" : "Эмоции", cx, cy - 9f, 1.05f, hover >= 0 ? accent : 0xFFFFFF, e);
        text(c, hov >= 0 ? Cosmetics.EMOTE_INFO[hov] : "Выбери слот", cx, cy + 4f, 0.55f, 0xB4B9D0, e * 0.9f);
        text(c, "ЛКМ: сыграть   ПКМ: сменить эмоцию в слоте   1-8: быстро   Esc: закрыть", cx, height - 16f, 0.75f, 0xB4B9D0, e * 0.85f);
    }

    private void choose(int slot) {
        int em = PlayerEmotes.slotEmote(slot);
        if (em < 0) return;
        close();
        PlayerEmotes.play(em);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int h = hoverAt(mx, my);
        if (h < 0) return super.mouseClicked(mx, my, button);
        if (button == 0) choose(h);
        else if (button == 1) PlayerEmotes.cycleSlot(h);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + PlayerEmotes.SLOTS) {
            choose(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Отпустили клавишу открытия: если она держалась, выбираем слот под курсором. */
    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (PlayerEmotes.isKey(keyCode, scanCode) && System.currentTimeMillis() - opened > 260) {
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            int h = hoverAt(mc.mouse.getX() * width / mc.getWindow().getWidth(), mc.mouse.getY() * height / mc.getWindow().getHeight());
            if (h >= 0 && PlayerEmotes.slotEmote(h) >= 0) choose(h);
            else close();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
}
