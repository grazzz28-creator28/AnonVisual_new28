package dev.anonvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/** Сбрасывает все клавиши игры на стандартные и сохраняет options.txt. */
public final class KeysFix {
    private KeysFix() {}

    public static void reset(MinecraftClient mc) {
        if (mc == null) return;
        for (KeyBinding k : mc.options.allKeys) {
            k.setBoundKey(k.getDefaultKey());
        }
        KeyBinding.updateKeysByCode();
        mc.options.write();
    }
}
