package dev.anonvisual.mixin;

import dev.anonvisual.AnonVisual;
import dev.anonvisual.Extras;
import dev.anonvisual.Hotbar;
import dev.anonvisual.NoRender;
import dev.anonvisual.Settings;
import dev.anonvisual.Shapes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Заменяет стандартные прицел и хотбар на свои. */
@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void anonvisual$hotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (AnonVisual.config.hotbar) {
            Hotbar.render(context);
            ci.cancel();
        }
    }

    // ---------- NoRender: скрытие лишних элементов экрана ----------

    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noScoreboard(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (NoRender.hides("scoreboard")) ci.cancel();
    }

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noEffectIcons(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (NoRender.hides("effectIcons")
                || (dev.anonvisual.AnonVisual.config.effects && dev.anonvisual.Settings.on("effects.hideVanilla"))) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noPortal(DrawContext context, float strength, CallbackInfo ci) {
        if (NoRender.hides("portal")) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void anonvisual$noVignette(DrawContext context, Entity entity, CallbackInfo ci) {
        if (NoRender.hides("vignette")) ci.cancel();
    }

    /** Своя капсула с названием предмета заменяет стандартную надпись. */
    @Inject(method = "renderHeldItemTooltip", at = @At("HEAD"), cancellable = true)
    private void anonvisual$itemName(DrawContext context, CallbackInfo ci) {
        if (Extras.on("itemPopup")) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void anonvisual$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!AnonVisual.config.crosshair || !mc.options.getPerspective().isFirstPerson()
                || mc.getDebugHud().shouldShowDebugHud()) return;
        int x = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2;
        int color = 0xFF000000 | Settings.color("crosshair");
        int len = Settings.getInt("crosshair.length");
        int gap = Settings.getInt("crosshair.gap");
        int t = Settings.getInt("crosshair.thickness");
        int o = t / 2; // выравнивание толстых линий по центру
        int style = Settings.getInt("crosshair.style");
        if (Settings.on("crosshair.dynamic") && mc.player != null) {
            double speed = mc.player.getVelocity().horizontalLength();
            gap += (int) Math.round(Math.min(5, speed * 25));
        }

        // сначала собираем части прицела, чтобы обводка не закрывала соседние
        List<int[]> parts = new ArrayList<>();
        if (style == 0 || style == 1) {
            parts.add(new int[]{x - o - gap - len, y - o, x - o - gap, y - o + t});
            parts.add(new int[]{x - o + t + gap, y - o, x - o + t + gap + len, y - o + t});
            parts.add(new int[]{x - o, y - o + t + gap, x - o + t, y - o + t + gap + len});
            if (style == 0) parts.add(new int[]{x - o, y - o - gap - len, x - o + t, y - o - gap});
        } else if (style == 2) {
            for (int k = gap + 1; k <= gap + len; k++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        int px = x - o + sx * k;
                        int py = y - o + sy * k;
                        parts.add(new int[]{px, py, px + t, py + t});
                    }
                }
            }
        }
        for (int[] r : Shapes.crosshair(style, gap, len, t)) {
            parts.add(new int[]{x + r[0], y + r[1], x + r[2], y + r[3]});
        }
        boolean onlyDot = style == 3;
        int size = onlyDot ? t + 1 : t;
        int[] dot = onlyDot || Settings.on("crosshair.dot")
                ? new int[]{x - o, y - o, x - o + size, y - o + size} : null;

        if (Settings.on("crosshair.outline")) {
            for (int[] r : parts) context.fill(r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, 0xFF000000);
            if (dot != null) context.fill(dot[0] - 1, dot[1] - 1, dot[2] + 1, dot[3] + 1, 0xFF000000);
        }
        for (int[] r : parts) context.fill(r[0], r[1], r[2], r[3], color);
        if (dot != null) context.fill(dot[0], dot[1], dot[2], dot[3], onlyDot ? color : 0xFFFFFFFF);
        ci.cancel();
    }
}
