package dev.anonvisual;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

/** Какие обычные экраны заменяются: главный, сетевая игра, одиночная игра. */
public final class MenuSwap {
    private MenuSwap() {}

    public static Screen swap(Screen screen) {
        try {
            if (screen == null || Extras.on("classicMenu")) return screen;
            Class<?> k = screen.getClass();
            if (k == TitleScreen.class) return new AnonTitleScreen();
            if (k == MultiplayerScreen.class) return new AnonServersScreen();
            if (k == SelectWorldScreen.class) return new AnonWorldsScreen();
        } catch (Throwable ignored) {
        }
        return screen;
    }
}
