package dev.anonvisual;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;

/**
 * FakePlayer: неубиваемый манекен для тренировки ударов в одиночном мире.
 * Удары по нему не отправляются серверу.
 */
public final class FakePlayer {
    private static final int ID = -1_946_157; // отрицательный номер не пересекается с настоящими
    private static final int REFILL_TICKS = 60;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private static DummyEntity dummy;
    private static int quietTicks; // сколько тактов по манекену не били
    private static boolean warned;

    private FakePlayer() {}

    /** Вызывать после всех остальных обработчиков удара: иначе эффекты на манекене не сработают. */
    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient || !isDummy(entity)) return ActionResult.PASS;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (player == mc.player && !player.isSpectator()) strike(mc, player);
            return ActionResult.FAIL; // серверу ничего не отправляется
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                world.isClient && isDummy(entity) ? ActionResult.FAIL : ActionResult.PASS);
        ClientTickEvents.END_CLIENT_TICK.register(FakePlayer::tick);
    }

    private static boolean isDummy(Entity entity) {
        return entity instanceof DummyEntity;
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            dummy = null; // мир закрыт вместе с манекеном
            warned = false;
            return;
        }
        // манекен из прошлого мира забываем
        if (dummy != null && (dummy.getWorld() != mc.world || dummy.isRemoved())) dummy = null;
        if (!Extras.on("fakePlayer")) {
            remove(mc);
            warned = false;
            return;
        }
        if (!mc.isIntegratedServerRunning() || mc.getServer() == null) {
            remove(mc);
            if (!warned && mc.currentScreen == null) {
                warned = true;
                mc.player.sendMessage(Text.literal("FakePlayer работает только в своём мире"), true);
            }
            return;
        }
        if (dummy == null) {
            if (mc.player.isAlive()) spawn(mc);
            return;
        }
        if (mc.isPaused()) return;
        if (++quietTicks == REFILL_TICKS) dummy.setHealth(DummyLogic.MAX);
    }

    private static void spawn(MinecraftClient mc) {
        DummyEntity created = new DummyEntity(mc.world);
        created.setId(ID);

        // ставим перед тобой; если там стена, то на твоём месте
        double angle = Math.toRadians(mc.player.getYaw());
        double x = mc.player.getX() - Math.sin(angle) * 2.5;
        double y = mc.player.getY();
        double z = mc.player.getZ() + Math.cos(angle) * 2.5;
        Box box = new Box(x - 0.3, y + 0.01, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
        if (!mc.world.isSpaceEmpty(box)) {
            x = mc.player.getX();
            z = mc.player.getZ();
        }
        float yaw = mc.player.getYaw() + 180f; // лицом к тебе
        created.refreshPositionAndAngles(x, y, z, yaw, 0f);
        created.setHeadYaw(yaw);
        created.setBodyYaw(yaw);
        created.prevYaw = yaw;
        created.prevHeadYaw = yaw;
        created.prevBodyYaw = yaw;

        if (Settings.on("fakePlayer.gear")) {
            for (EquipmentSlot slot : SLOTS) {
                created.equipStack(slot, mc.player.getEquippedStack(slot).copy());
            }
        }
        created.setHealth(DummyLogic.MAX);
        mc.world.addEntity(created);
        dummy = created;
        quietTicks = REFILL_TICKS;
    }

    private static void remove(MinecraftClient mc) {
        if (dummy == null) return;
        mc.world.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        dummy = null;
    }

    private static void strike(MinecraftClient mc, PlayerEntity player) {
        if (dummy == null) return;
        float charge = player.getAttackCooldownProgress(0.5f);
        boolean crit = Crit.predict(player, dummy);

        double[] weapon = {0};
        player.getMainHandStack()
                .getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
                .applyModifiers(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                    if (attribute.equals(EntityAttributes.ATTACK_DAMAGE)
                            && modifier.operation() == EntityAttributeModifier.Operation.ADD_VALUE) {
                        weapon[0] += modifier.value();
                    }
                });
        float damage = DummyLogic.damage(1, weapon[0], level(player.getStatusEffect(StatusEffects.STRENGTH)),
                level(player.getStatusEffect(StatusEffects.WEAKNESS)), charge, crit);

        float health = DummyLogic.after(dummy.getHealth(), damage);
        dummy.setHealth(health);
        quietTicks = 0;

        // красная вспышка и наклон, как при настоящем ударе
        dummy.animateDamage(player.getYaw() - dummy.getYaw());
        if (Settings.on("fakePlayer.sound")) {
            // со включённой функцией Sounds звук удара берётся из неё
            if (!Extras.on("sounds")) {
                player.playSound(crit ? SoundEvents.ENTITY_PLAYER_ATTACK_CRIT
                        : SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.8f, 1f);
            }
            player.playSound(SoundEvents.ENTITY_PLAYER_HURT, 0.6f, 1f);
        }
        if (Settings.on("fakePlayer.info")) {
            player.sendMessage(Text.literal(String.format("Урон ≈ %.1f%s   HP %.1f",
                    damage, crit ? " (крит)" : "", health)), true);
        }
        // игра не обрабатывала этот удар, поэтому перезарядку запускаем сами
        player.resetLastAttackedTicks();
    }

    private static int level(StatusEffectInstance effect) {
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }
}
