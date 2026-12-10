package de.jakob.lotm.beyonders.corruption.effect.demoness;

import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.corruption.CorruptionTier;
import de.jakob.lotm.beyonders.corruption.effect.CorruptionEffectProvider;
import de.jakob.lotm.beyonders.corruption.effect.TriggerTimers;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// Sheet: every 600s, with a 0.62% roll per tick after the cooldown, you catch a disease that has a chance to spread to other people.
public class DemonessNormalEffects implements CorruptionEffectProvider {
    private static final String TIMER = "demoness_plague";
    private static final int COOLDOWN_TICKS = 20 * 600;
    private static final float CHANCE_PER_TICK = 0.0062f;
    private static final int PLAGUE_TICKS = 20 * 20;
    private static final int WITHER_AMPLIFIER = 0;
    private static final double SPREAD_RANGE = 3.0;
    private static final float SPREAD_CHANCE_PER_SECOND = 0.15f;

    private static final Map<UUID, Integer> sick = new ConcurrentHashMap<>();
    private static final AtomicInteger TOKENS = new AtomicInteger();

    @Override public String getPathway() { return "demoness"; }
    @Override public CorruptionTier minimumTier() { return CorruptionTier.NORMAL; }
    @Override public void tick(ServerPlayer player, CorruptionTier tier) { }

    @Override
    public void tickFast(ServerPlayer player, CorruptionTier tier) {
        if (TriggerTimers.roll(player, TIMER, COOLDOWN_TICKS, CHANCE_PER_TICK)) {
            if (infect(player.serverLevel(), player, true)) {
                AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.demoness_normal_effects.you_have_caught_a_plague", "You have caught a plague.").withColor(0xc014c9));
            }
        }
    }

    private static boolean infect(ServerLevel level, LivingEntity entity, boolean carrier) {
        int token = TOKENS.incrementAndGet();
        if (sick.putIfAbsent(entity.getUUID(), token) != null) return false;
        UUID id = entity.getUUID();
        int[] seconds = {0};
        ServerScheduler.scheduleForDuration(0, 20, PLAGUE_TICKS, () -> {
            if (!Integer.valueOf(token).equals(sick.get(id))) return;   // cured / reset
            if (!entity.isAlive()) return;
            Location location = new Location(entity.position(), level);
            int sequence = BeyonderData.getSequence(entity, false, true);
            if (InteractionHandler.isInteractionPossible(location, "purification", sequence) || InteractionHandler.isInteractionPossible(location, "cleansing", sequence)) return;
            entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, WITHER_AMPLIFIER, false, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            if (seconds[0]++ % 4 == 0) entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false, false));
            ParticleUtil.spawnParticles(level, ModParticles.DISEASE.get(), entity.position().add(0, 1, 0), 30, 1.0, 0.02);
            if (carrier) spread(level, entity);
        }, () -> sick.remove(id, token), level);
        return true;
    }

    private static void spread(ServerLevel level, LivingEntity carrier) {
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, carrier.getBoundingBox().inflate(SPREAD_RANGE),
                e -> e != carrier && e.isAlive() && !sick.containsKey(e.getUUID()))) {
            if (other instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) continue;
            if (carrier.getRandom().nextFloat() < SPREAD_CHANCE_PER_SECOND) infect(level, other, false);
        }
    }

    @Override
    public void reset(ServerPlayer player) {
        TriggerTimers.forget(player.getUUID(), TIMER);
        if (sick.remove(player.getUUID()) != null) {
            player.removeEffect(MobEffects.WITHER);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.removeEffect(MobEffects.BLINDNESS);
        }
    }
}