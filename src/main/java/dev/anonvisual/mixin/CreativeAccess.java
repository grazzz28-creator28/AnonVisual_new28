package dev.anonvisual.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.item.ItemGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Доступ к выбранной вкладке и положению полосы прокрутки в творческом инвентаре. */
@Mixin(CreativeInventoryScreen.class)
public interface CreativeAccess {
    @Accessor("selectedTab")
    static ItemGroup anonvisual$tab() {
        throw new AssertionError();
    }

    @Accessor("scrollPosition")
    float anonvisual$scroll();
}
