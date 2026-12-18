package dev.anonvisual.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Доступ к размерам и положению окон с предметами. */
@Mixin(HandledScreen.class)
public interface HandledScreenAccess {
    @Accessor("x")
    int anonvisual$x();

    @Accessor("y")
    int anonvisual$y();

    @Accessor("backgroundWidth")
    int anonvisual$width();

    @Accessor("backgroundHeight")
    int anonvisual$height();

    @Accessor("titleX")
    int anonvisual$titleX();

    @Accessor("titleY")
    int anonvisual$titleY();

    @Accessor("playerInventoryTitleX")
    int anonvisual$invTitleX();

    @Accessor("playerInventoryTitleY")
    int anonvisual$invTitleY();

    @Accessor("handler")
    ScreenHandler anonvisual$handler();

    @Accessor("focusedSlot")
    net.minecraft.screen.slot.Slot anonvisual$focused();
}
