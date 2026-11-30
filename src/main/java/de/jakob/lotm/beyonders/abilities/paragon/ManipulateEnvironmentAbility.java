package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ManipulateEnvironmentAbility extends ToggleAbility {
    public static final String ID = "manipulate_environment_ability";
    private static final double RADIUS = 16;

    public ManipulateEnvironmentAbility(String id) {
        super(id);
        tickRate = 20;
        hasOptimalDistance = true;
        optimalDistance = 8;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 15;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.8f);
        }
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2, false, false, true));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, false, false, true));
        for (LivingEntity other : serverLevel.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(RADIUS),
                living -> living != entity && living.isAlive() && living.distanceTo(entity) <= RADIUS)) {
            if (AllyUtil.areAllies(entity, other)) {
                other.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2, false, false, true));
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, false, false, true));
            } else {
                other.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1, false, false, true));
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            }
        }
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            serverLevel.sendParticles(ParticleTypes.ENCHANT, entity.getX() + Math.cos(angle) * RADIUS, entity.getY() + 0.3, entity.getZ() + Math.sin(angle) * RADIUS, 1, 0, 0.2, 0, 0);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }
}
