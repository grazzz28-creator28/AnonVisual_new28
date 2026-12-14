package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/**
 * ClickPearl: по клавише берёт эндер-перл из хотбара, бросает один раз и возвращает прежний слот.
 * Клавиша назначается в управлении (по умолчанию не назначена). Один бросок на нажатие, как руками.
 */
public final class ClickPearl {
    private static int back = -1;
    private static int wait;

    private ClickPearl() {}

    public static void register() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.click_pearl", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.anonvisual"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            PlayerEntity p = mc.player;
            if (p == null || mc.interactionManager == null) {
                back = -1;
                return;
            }
            if (back >= 0 && --wait <= 0) {
                p.getInventory().selectedSlot = back;
                back = -1;
            }
            while (key.wasPressed()) {
                if (!Extras.on("clickPearl") || mc.currentScreen != null || back >= 0) continue;
                throwPearl(mc, p);
            }
        });
    }

    private static void throwPearl(MinecraftClient mc, PlayerEntity p) {
        if (p.getItemCooldownManager().isCoolingDown(Items.ENDER_PEARL.getDefaultStack())) return;
        if (p.getMainHandStack().isOf(Items.ENDER_PEARL)) {
            mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
            return;
        }
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            if (p.getOffHandStack().isOf(Items.ENDER_PEARL)) mc.interactionManager.interactItem(p, Hand.OFF_HAND);
            else p.sendMessage(net.minecraft.text.Text.literal("ClickPearl: нет эндер-перла в хотбаре"), true);
            return;
        }
        back = p.getInventory().selectedSlot;
        wait = 2;
        p.getInventory().selectedSlot = slot;
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
    }
}
