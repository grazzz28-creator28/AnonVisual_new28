package dev.anonvisual.mixin;

import dev.anonvisual.Extras;
import dev.anonvisual.SmoothUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Плавное появление списка игроков (Tab): выезжает сверху и растёт. */
@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void anonvisual$open(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
        context.getMatrices().push();
        if (Extras.on("smoothTab")) {
            double[] a = SmoothUi.tab();
            context.getMatrices().translate(width / 2f, 0f, 0f);
            context.getMatrices().scale((float) a[1], (float) a[1], 1f);
            context.getMatrices().translate(-width / 2f, (float) a[0], 0f);
        }
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void anonvisual$close(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}
