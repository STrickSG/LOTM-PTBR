package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.beyonders.abilities.abyss.passives.MaliceAuthorityAbility;
import de.jakob.lotm.network.packets.toClient.RigidLockPacket;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CharmStacks {

    public static final int MAX_STACKS = 10;
    private static final int STACK_LIFETIME = 20 * 12;
    private static final int FAILURE_MEMORY = 20 * 40;

    public enum Result { CHARMED, ENTHRALLED, SLID_OFF, TOO_STRONG }

    private static final class State {
        final LivingEntity target;
        UUID caster;
        int stacks;
        int uses;
        long lastUse;
        long expires;

        State(LivingEntity target, UUID caster) {
            this.target = target;
            this.caster = caster;
        }
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> NEXT_ABILITY_FAILS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> GAZE_COOLDOWN = new ConcurrentHashMap<>();

    private CharmStacks() {
    }

    private static final Map<UUID, Long> STUNNED = EntityCleanup.track(new ConcurrentHashMap<>());

    public static boolean stunned(LivingEntity target) {
        Long until = STUNNED.get(target.getUUID());
        return until != null && until > target.level().getGameTime();
    }

    private static void stun(LivingEntity target, ServerLevel level) {
        int ticks = 20 * 10;
        STUNNED.put(target.getUUID(), level.getGameTime() + ticks);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 10, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 10, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 10, false, false, false));
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.hurtMarked = true;
        if (target instanceof Mob mob) mob.setTarget(null);
        if (target instanceof ServerPlayer player) PacketHandler.sendToPlayer(player, new RigidLockPacket(ticks));
    }

    @SubscribeEvent
    public static void onStunnedAbility(AbilityUseEvent event) {
        if (stunned(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStunnedAttack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (stunned(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStunnedTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && stunned(event.getEntity())) event.setCanceled(true);
    }

    public static UUID casterOf(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state == null ? null : state.caster;
    }

    public static int stacks(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state == null ? 0 : state.stacks;
    }

    public static double failureChance(LivingEntity target, int casterSeq) {
        State state = STATES.get(target.getUUID());
        long now = target.level().getGameTime();
        int uses = state != null && now - state.lastUse < FAILURE_MEMORY ? state.uses : 0;
        double sequence = AbilityUtil.getSequenceFailureChance(casterSeq, DemonessUtil.sequenceOf(target));
        return Math.min(0.95, 0.05 + uses * 0.09 + sequence);
    }

    public static Result charm(LivingEntity caster, LivingEntity target, int casterSeq, boolean rollSubordinate, boolean countUse) {
        if (!(target.level() instanceof ServerLevel level)) return Result.SLID_OFF;
        if (MaliceAuthorityAbility.isActiveFor(target)) return Result.TOO_STRONG;
        if (DemonessUtil.outclasses(casterSeq, target)) return Result.TOO_STRONG;

        long now = level.getGameTime();
        State state = STATES.computeIfAbsent(target.getUUID(), k -> new State(target, caster.getUUID()));
        if (now - state.lastUse >= FAILURE_MEMORY) state.uses = 0;

        if (countUse) {
            double failure = failureChance(target, casterSeq);
            state.uses++;
            state.lastUse = now;
            if (level.random.nextDouble() < failure) return Result.SLID_OFF;
        }

        state.caster = caster.getUUID();
        state.stacks = Math.min(MAX_STACKS, state.stacks + 1);
        state.expires = now + STACK_LIFETIME;
        applyEffects(state);

        if (caster instanceof ServerPlayer viewer) FxHandler.playAtHeadFor(viewer, "charm", target);
        level.sendParticles(ParticleTypes.HEART, target.getX(), target.getEyeY() + 0.4, target.getZ(), 1 + state.stacks / 3, 0.3, 0.2, 0.3, 0);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8f, 1.2f + state.stacks * 0.05f);

        if (casterSeq <= 0 && DemonessUtil.sequenceOf(target) >= 2) stun(target, level);

        if (rollSubordinate && canBeEnthralled(target, casterSeq) && level.random.nextDouble() < state.stacks * 0.10) {
            if (SubordinateUtils.turnEntityIntoSubordinate(target, caster)) {
                if (target instanceof Mob mob) mob.setTarget(null);
                clear(target);
                FxHandler.playOnBody(level, "charm_linger", target);
                level.playSound(null, target.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.PLAYERS, 1.2f, 0.8f);
                return Result.ENTHRALLED;
            }
        }
        return Result.CHARMED;
    }

    private static boolean canBeEnthralled(LivingEntity target, int casterSeq) {
        if (MaliceAuthorityAbility.isActiveFor(target)) return false;
        if (target instanceof Player || target instanceof EnderDragon || target instanceof WitherBoss) return false;
        if (SubordinateUtils.isSubordinate(target)) return false;
        return !BeyonderData.isBeyonder(target) || BeyonderData.getSequence(target) >= casterSeq;
    }

    private static void applyEffects(State state) {
        LivingEntity target = state.target;
        int s = state.stacks;
        int duration = STACK_LIFETIME + 20;
        target.addEffect(new MobEffectInstance(ModEffects.PLEASURE, duration, s - 1, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, Math.min(4, s / 2), false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, Math.min(3, s / 3), false, false, false));
        if (s >= 4) target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, s / 4, false, false, false));
        if (s >= 6) target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false, false));
        if (s >= 8) target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, false));
    }

    public static void clear(LivingEntity target) {
        if (STATES.remove(target.getUUID()) != null) target.removeEffect(ModEffects.PLEASURE);
    }

    public static void cursePleasure(LivingEntity target, int ticks) {
        if (MaliceAuthorityAbility.isActiveFor(target)) return;
        NEXT_ABILITY_FAILS.put(target.getUUID(), target.level().getGameTime() + ticks);
    }

    public static void gazeCharm(LivingEntity demoness, LivingEntity viewer) {
        gazeCharm(demoness, viewer, 60);
    }

    public static void gazeCharm(LivingEntity demoness, LivingEntity viewer, int cooldown) {
        long now = viewer.level().getGameTime();
        Long next = GAZE_COOLDOWN.get(viewer.getUUID());
        if (next != null && next > now) return;
        GAZE_COOLDOWN.put(viewer.getUUID(), now + cooldown);
        charm(demoness, viewer, 0, false, false);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (STATES.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        Iterator<State> iterator = STATES.values().iterator();
        while (iterator.hasNext()) {
            State state = iterator.next();
            LivingEntity target = state.target;
            if (!target.isAlive() || target.isRemoved()) {
                iterator.remove();
                continue;
            }
            long now = target.level().getGameTime();
            if (now < state.expires) {
                if (state.stacks >= 2) applyEffects(state);
                continue;
            }
            state.stacks--;
            if (state.stacks <= 0) {
                iterator.remove();
                target.removeEffect(ModEffects.PLEASURE);
                continue;
            }
            state.expires = now + STACK_LIFETIME;
            applyEffects(state);
        }
        long now = event.getServer().overworld().getGameTime();
        NEXT_ABILITY_FAILS.values().removeIf(until -> until < now);
        GAZE_COOLDOWN.values().removeIf(until -> until < now);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) return;
        State state = STATES.get(attacker.getUUID());
        if (state == null || state.stacks < 3 || !event.getEntity().getUUID().equals(state.caster)) return;
        float kept = Math.max(0f, 1f - state.stacks * 0.1f);
        event.setAmount(event.getAmount() * kept);
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity user = event.getEntity();
        Long until = NEXT_ABILITY_FAILS.remove(user.getUUID());
        if (until == null || until < user.level().getGameTime() || event.getAbility() instanceof ToggleAbility) return;
        if (user.getRandom().nextBoolean()) {
            event.setCanceled(true);
            DemonessUtil.msg(user, DemonessUtil.CHARM_COLOR, "ability.lotmcraft.charm.ability_fizzled");
            if (user.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HEART, user.getX(), user.getEyeY() + 0.3, user.getZ(), 3, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
