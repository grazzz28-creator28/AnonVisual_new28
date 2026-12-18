package dev.anonvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class AnonVisual implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anonvisual.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.anonvisual"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context));
        Effects.register();
        Targets.register();
        Optimization.register();
        ExtraEffects.register();
        Fx.register();
        Crit.register();
        Utility.register();
        Qol.register();
        Binds.register();
        Waypoints.register();
        KnifeInspect.register();
        TargetEsp.register();
        CombatHud.register();
        FullBright.register();
        Sprint.register();
        ClickPearl.register();
        AutoTpAccept.register();
        HudChatEdit.register();
        SmoothFx.register();
        Sounds.register();
        DeathSound.register();
        AutoCommand.register();
        FreeLook.register();
        Emotes.register();
        PlayerEmotes.register();
        ShulkerView.register();
        AltManager.register();
        FakePlayer.register(); // строго после остальных обработчиков удара
    }
}
