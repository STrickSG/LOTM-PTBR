package de.jakob.lotm.beyonders.abilities.demoness.common;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.abyss.TheCorroderAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class PetrifyStacks {

    public static final int MAX_STACKS = 7;
    private static final ResourceLocation LOCKED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "petrifying_locked");
    private static final int FORGET_TICKS = 20 * 3;
    private static final float CORRODER_DECAY_MULT = 2f;

    private static final Map<String, Double> PATHWAY_RESISTANCE = Map.of(
            "demoness", 0.35,
            "twilight_giant", 0.3,
            "death", 0.2,
            "mother", 0.2,
            "abyss",0.2,
            "sun", 0.15,
            "black_emperor", 0.1);
    private static final Set<String> WARDING_FLAGS = Set.of("purification", "purification_holy", "light_strong", "petrification");

    private static final class State {
        final LivingEntity target;
        UUID caster;
        float progress;
        int shown;
        long lastAdded;

        State(LivingEntity target) {
            this.target = target;
        }
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private PetrifyStacks() {
    }

    public static float regenFactor(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        if (state == null || state.caster == null || !(target.level() instanceof net.minecraft.server.level.ServerLevel level)) return 1f;
        if (!(level.getEntity(state.caster) instanceof LivingEntity caster) || !DemonessUtil.isDemoness(caster, 0)) return 1f;
        return Math.max(0f, 1f - state.progress / MAX_STACKS);
    }

    public static int stacks(LivingEntity target) {
        State state = STATES.get(target.getUUID());
        return state == null ? 0 : (int) state.progress;
    }

    public static double resistance(int casterSeq, LivingEntity target) {
        double total = AbilityUtil.getSequenceResistanceFactor(casterSeq, DemonessUtil.sequenceOf(target));
        if (BeyonderData.isBeyonder(target)) total += PATHWAY_RESISTANCE.getOrDefault(BeyonderData.getPathway(target), 0.0);
        if (target.level() instanceof ServerLevel level) {
            Location location = new Location(target.position(), level);
            if (InteractionHandler.isInteractionPossible(location, "purification", casterSeq)) total += 0.25;
        }
        for (ToggleAbility toggle : ToggleAbility.getActiveAbilitiesForEntity(target)) {
            for (String flag : toggle.getInteractionFlags()) {
                if (WARDING_FLAGS.contains(flag)) {
                    total += 0.2;
                    break;
                }
            }
        }
        if (target.hasEffect(MobEffects.DAMAGE_RESISTANCE)) total += 0.1;
        return Math.min(1.0, total);
    }

    public static void add(LivingEntity caster, LivingEntity target, int casterSeq, float amount) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) return;
        if (TheCorroderAbility.isCorroding(target.getUUID())) {
            State held = STATES.get(target.getUUID());
            if (held != null) held.lastAdded = level.getGameTime();
            return;
        }
        if (target.hasEffect(ModEffects.PETRIFICATION) && stacks(target) >= 6) return;
        float gained = (float) (amount * (1 - resistance(casterSeq, target)));
        if (gained <= 0.001f) return;
        State state = STATES.computeIfAbsent(target.getUUID(), k -> new State(target));
        state.caster = caster.getUUID();
        state.progress = Math.min(MAX_STACKS + 0.99f, state.progress + gained);
        state.lastAdded = level.getGameTime();
        refresh(state, level);
    }

    private static void refresh(State state, ServerLevel level) {
        LivingEntity target = state.target;
        int stacks = (int) state.progress;
        if (stacks > state.shown) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    target.getX(), target.getY() + target.getBbHeight() * 0.4, target.getZ(), 12 + stacks * 3,
                    target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.05);
            level.playSound(null, target.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 0.8f, 0.6f + stacks * 0.05f);
            if (stacks >= 6) level.playSound(null, target.blockPosition(), SoundEvents.DEEPSLATE_PLACE, SoundSource.HOSTILE, 1.4f, 0.5f);
        }
        if (stacks != state.shown) {
            state.shown = stacks;
            if (stacks <= 0) DemonessStatus.clear(target, DemonessStatus.Kind.PETRIFY);
            else DemonessStatus.set(target, DemonessStatus.Kind.PETRIFY, 20 * 60, stacks);
        }
        applyEffects(target, stacks);
    }

    private static void applyEffects(LivingEntity target, int stacks) {
        if (stacks <= 0) {
            unlock(target);
            target.removeEffect(ModEffects.PETRIFYING);
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.PETRIFYING, 60, stacks - 1, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, Math.min(3, stacks), false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, Math.min(3, stacks / 2 + 1), false, false, false));
        if (stacks >= 3) lock(target);
        else unlock(target);
        if (stacks >= 6) target.addEffect(new MobEffectInstance(ModEffects.PETRIFICATION, 50, 9, false, false, true));
    }

    private static void lock(LivingEntity target) {
        for (AttributeInstance attribute : new AttributeInstance[]{target.getAttribute(Attributes.MOVEMENT_SPEED), target.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute == null || attribute.hasModifier(LOCKED)) continue;
            attribute.addTransientModifier(new AttributeModifier(LOCKED, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void unlock(LivingEntity target) {
        for (AttributeInstance attribute : new AttributeInstance[]{target.getAttribute(Attributes.MOVEMENT_SPEED), target.getAttribute(Attributes.JUMP_STRENGTH)}) {
            if (attribute != null) attribute.removeModifier(LOCKED);
        }
    }

    public static void clear(LivingEntity target) {
        State state = STATES.remove(target.getUUID());
        if (state == null) return;
        unlock(target);
        target.removeEffect(ModEffects.PETRIFYING);
        target.removeEffect(ModEffects.PETRIFICATION);
        DemonessStatus.clear(target, DemonessStatus.Kind.PETRIFY);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (STATES.isEmpty() || event.getServer().getTickCount() % 10 != 0) return;
        Iterator<State> iterator = STATES.values().iterator();
        while (iterator.hasNext()) {
            State state = iterator.next();
            LivingEntity target = state.target;
            if (!target.isAlive() || target.isRemoved() || !(target.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            long now = level.getGameTime();
            if (now - state.lastAdded > FORGET_TICKS) {
                float decay = (state.progress >= 6 ? 0.12f : 0.25f) * (TheCorroderAbility.isCorroding(target.getUUID()) ? CORRODER_DECAY_MULT : 1f);
                state.progress -= decay;
                if (state.progress <= 0) {
                    iterator.remove();
                    unlock(target);
                    target.removeEffect(ModEffects.PETRIFYING);
                    DemonessStatus.clear(target, DemonessStatus.Kind.PETRIFY);
                    continue;
                }
            }
            refresh(state, level);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        STATES.remove(entity.getUUID());
        unlock(entity);
        entity.removeEffect(ModEffects.PETRIFYING);
        entity.removeEffect(ModEffects.PETRIFICATION);
        if (DemonessStatus.has(entity, DemonessStatus.Kind.PETRIFY)) DemonessStatus.clear(entity, DemonessStatus.Kind.PETRIFY);
    }
}
