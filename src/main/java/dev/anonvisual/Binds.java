package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Свои клавиши для включения и выключения функций. */
public final class Binds {
    private static final KeyEdges EDGES = new KeyEdges();

    private Binds() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (AnonVisual.config.binds.isEmpty()) return;
            // в чате, меню и при сочетаниях с F3 клавиши не действуют
            boolean allowed = mc.player != null && mc.currentScreen == null
                    && !InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_F3);
            boolean changed = false;
            for (String id : EDGES.update(AnonVisual.config.binds, key -> down(mc, key), allowed)) {
                String message = MenuScreen.toggleById(id);
                if (message == null) continue;
                mc.player.sendMessage(Text.literal(message), true);
                changed = true;
            }
            if (changed) AnonVisual.config.save();
        });
    }

    /** Состояние клавиши читается напрямую, поэтому совпадения с настройками игры не мешают. */
    static boolean down(MinecraftClient mc, String name) {
        InputUtil.Key key = parse(name);
        if (key == null || key.getCode() < 0) return false;
        long window = mc.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return key.getCategory() == InputUtil.Type.KEYSYM && InputUtil.isKeyPressed(window, key.getCode());
    }

    private static InputUtil.Key parse(String name) {
        try {
            return InputUtil.fromTranslationKey(name);
        } catch (RuntimeException e) {
            return null; // испорченная запись в файле настроек
        }
    }

    public static boolean has(String id) {
        return AnonVisual.config.binds.get(id) != null;
    }

    public static void set(String id, InputUtil.Key key) {
        AnonVisual.config.binds.put(id, key.getTranslationKey());
        EDGES.hold(key.getTranslationKey());
    }

    public static void remove(String id) {
        AnonVisual.config.binds.remove(id);
    }

    /** Короткое название клавиши для меню или пустая строка. */
    public static String label(String id) {
        InputUtil.Key key = has(id) ? parse(AnonVisual.config.binds.get(id)) : null;
        if (key == null) return "";
        if (key.getCategory() == InputUtil.Type.MOUSE) return "Мышь " + (key.getCode() + 1);
        return key.getLocalizedText().getString().toUpperCase();
    }

    /** Что ещё назначено на эту клавишу: действие игры или другая функция; null, если ничего. */
    public static String conflict(String id) {
        String bound = AnonVisual.config.binds.get(id);
        if (bound == null) return null;
        for (KeyBinding binding : MinecraftClient.getInstance().options.allKeys) {
            if (KeyBindingHelper.getBoundKeyOf(binding).getTranslationKey().equals(bound)) {
                return Text.translatable(binding.getTranslationKey()).getString();
            }
        }
        for (var other : AnonVisual.config.binds.entrySet()) {
            if (!other.getKey().equals(id) && bound.equals(other.getValue())) {
                return MenuScreen.nameById(other.getKey());
            }
        }
        return null;
    }
}
