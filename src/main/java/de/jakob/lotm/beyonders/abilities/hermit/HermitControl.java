package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class HermitControl {

    public enum Kind { ROOT, PARALYSIS, AMBER }

    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_hold_speed");
    private static final ResourceLocation JUMP_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_hold_jump");
    private static final ResourceLocation FLY_ID = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hermit_hold_fly");

    private static final class Hold {
        final Kind kind;
        final long until;
        final Vec3 anchor;
        float budget;
        final float damageTaken;
        final Consumer<LivingEntity> onBreak;

        Hold(Kind kind, long until, Vec3 anchor, float budget, float damageTaken, Consumer<LivingEntity> onBreak) {
            this.kind = kind;
            this.until = until;
            this.anchor = anchor;
            this.budget = budget;
            this.damageTaken = damageTaken;
            this.onBreak = onBreak;
        }
    }

    private static final Map<UUID, Hold> HOLDS = new ConcurrentHashMap<>();

    private HermitControl() {
    }

    public static void hold(LivingEntity caster, LivingEntity target, Kind kind, int ticks, float budget, float damageTaken,
                            Consumer<LivingEntity> onBreak) {
        if (!(target.level() instanceof ServerLevel level)) return;
        if (AbilityUtil.isTargetSignificantlyStronger(caster, target)) ticks = Math.max(10, ticks / 3);
        release(target, false);
        Hold hold = new Hold(kind, level.getGameTime() + ticks, target.position(), budget, damageTaken, onBreak);
        HOLDS.put(target.getUUID(), hold);
        if (kind == Kind.ROOT) {
            TargetLock.hold(caster, target, () -> HOLDS.get(target.getUUID()) == hold, () -> release(target, true));
        }

        modifier(target, Attributes.MOVEMENT_SPEED, SPEED_ID);
        modifier(target, Attributes.JUMP_STRENGTH, JUMP_ID);
        modifier(target, Attributes.FLYING_SPEED, FLY_ID);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        if (target instanceof Mob mob) mob.getNavigation().stop();
        if (kind != Kind.ROOT) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 9, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 3, false, false, false));
        }
        if (kind == Kind.AMBER) AbilityUtil.sealAllTargetAbilities(caster, target, "starlight_cage", ticks);
    }

    public static void hold(LivingEntity caster, LivingEntity target, Kind kind, int ticks, float budget) {
        hold(caster, target, kind, ticks, budget, 1f, null);
    }

    public static boolean isHeld(LivingEntity entity) {
        return HOLDS.containsKey(entity.getUUID());
    }

    public static boolean isHeld(LivingEntity entity, Kind kind) {
        Hold hold = HOLDS.get(entity.getUUID());
        return hold != null && hold.kind == kind;
    }

    public static void release(LivingEntity target, boolean runBreak) {
        Hold hold = HOLDS.remove(target.getUUID());
        removeModifier(target, Attributes.MOVEMENT_SPEED, SPEED_ID);
        removeModifier(target, Attributes.JUMP_STRENGTH, JUMP_ID);
        removeModifier(target, Attributes.FLYING_SPEED, FLY_ID);
        if (hold != null && hold.kind != Kind.ROOT) {
            target.removeEffect(MobEffects.WEAKNESS);
            target.removeEffect(MobEffects.DIG_SLOWDOWN);
        }
        if (hold != null && runBreak && hold.onBreak != null) hold.onBreak.accept(target);
    }

    private static void modifier(LivingEntity target, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = target.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void removeModifier(LivingEntity target, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = target.getAttribute(attribute);
        if (instance != null) instance.removeModifier(id);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide) return;
        Hold hold = HOLDS.get(entity.getUUID());
        if (hold == null) return;
        if (!entity.isAlive() || entity.level().getGameTime() >= hold.until) {
            release(entity, true);
            return;
        }
        boolean amber = hold.kind == Kind.AMBER;
        double y = amber ? hold.anchor.y : Math.min(entity.getY(), hold.anchor.y);
        double dx = hold.anchor.x - entity.getX(), dz = hold.anchor.z - entity.getZ(), dy = y - entity.getY();
        if (dx * dx + dz * dz + dy * dy > 0.04) entity.teleportTo(hold.anchor.x, y, hold.anchor.z);
        entity.setDeltaMovement(0, amber ? 0 : Math.min(0, entity.getDeltaMovement().y), 0);
        entity.hurtMarked = true;
        if (entity instanceof Mob mob) mob.getNavigation().stop();
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        Hold hold = HOLDS.get(event.getEntity().getUUID());
        if (hold == null) return;
        if (hold.damageTaken != 1f) event.setAmount(event.getAmount() * hold.damageTaken);
        if (hold.budget > 0) {
            hold.budget -= event.getAmount();
            if (hold.budget <= 0) release(event.getEntity(), true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (HOLDS.containsKey(event.getEntity().getUUID())) release(event.getEntity(), true);
    }
}
