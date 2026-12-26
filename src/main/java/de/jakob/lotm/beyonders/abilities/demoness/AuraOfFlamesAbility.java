package de.jakob.lotm.beyonders.abilities.demoness;

import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import de.jakob.lotm.beyonders.abilities.demoness.common.FrostSeal;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.BlackFlame;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class AuraOfFlamesAbility extends ToggleAbility {
    public static final String ID = "aura_of_flames_ability";
    private static final double RADIUS = 3;

    public AuraOfFlamesAbility(String id) {
        super(id);
        tickRate = 20;
        hasOptimalDistance = true;
        optimalDistance = 2;
        canBeImitated = false;
        baseDamage = 5.2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 7));
    }

    @Override
    protected float getSpiritualityCost() {
        return 8;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.5f);
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.aura_of_flames.on");
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (sequence <= 6) {
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, entity.position(), entity, this, new String[]{"burning"}, 1.5, 10));
            if (FrostSeal.isSealed(entity)) FrostSeal.release(entity, true);
            MobEffectInstance slowness = entity.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (slowness != null && slowness.getAmplifier() > 2) {
                entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.max(1, slowness.getDuration() / 2), 2, false, false, false));
            }
        }
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), RADIUS)) {
            BlackFlame.ignite(target, entity, 20 * 4, baseDamage * multiplier(entity), sequence);
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8;
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX() + Math.cos(angle) * RADIUS, entity.getY() + 0.2, entity.getZ() + Math.sin(angle) * RADIUS, 1, 0.05, 0.1, 0.05, 0.01);
        }
        serverLevel.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 1, entity.getZ(), 6, 0.4, 0.6, 0.4, 0.01);
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        DemonessUtil.msg(entity, DemonessUtil.FLAME_COLOR, "ability.lotmcraft.aura_of_flames.off");
    }
}
