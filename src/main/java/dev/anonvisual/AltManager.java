package dev.anonvisual;

import dev.anonvisual.mixin.SessionAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * AltManager: список своих ников в главном меню и быстрая смена ника.
 * Работает с «пиратскими» (офлайн) аккаунтами: меняется имя и офлайн-UUID. Токены не хранятся.
 */
public final class AltManager {
    public static final List<String> ACCOUNTS = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("anonvisual_accounts.txt");

    private AltManager() {}

    public static void register() {
        load();
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof TitleScreen) || !Extras.on("altManager") || !Settings.on("altManager.button")) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Аккаунты: " + current()),
                    b -> client.setScreen(new AltScreen(screen))).dimensions(6, 6, 130, 20).build());
        });
    }

    public static String current() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    public static boolean valid(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{3,16}");
    }

    public static void add(String name) {
        if (valid(name) && !ACCOUNTS.contains(name)) {
            ACCOUNTS.add(name);
            save();
        }
    }

    public static void remove(String name) {
        if (ACCOUNTS.remove(name)) save();
    }

    public static void use(String name) {
        if (!valid(name)) return;
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        Session s = new Session(name, id, "0", Optional.empty(), Optional.empty(), Session.AccountType.MOJANG);
        ((SessionAccess) MinecraftClient.getInstance()).anonvisual$setSession(s);
    }

    private static void load() {
        try {
            if (Files.exists(FILE)) {
                for (String l : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                    l = l.trim();
                    if (valid(l) && !ACCOUNTS.contains(l)) ACCOUNTS.add(l);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        try {
            Files.write(FILE, ACCOUNTS, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
