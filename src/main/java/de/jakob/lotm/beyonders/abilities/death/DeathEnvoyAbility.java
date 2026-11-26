package de.jakob.lotm.beyonders.abilities.death;

import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public class DeathEnvoyAbility extends Ability {

    private static final int RADIUS = 5;
    private static final int DURATION = 20 * 20;
    private static final int SPIRIT_CALLED_DURATION = 20 * 5;


    public DeathEnvoyAbility(String id) {
        super(id, 10);
        optimalDistance = 8.0f;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;
        canBeShared = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("death", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 800;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (level.isClientSide) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        if (InteractionHandler.isInteractionPossibleStrictlyHigher(new Location(entity.position(), serverLevel), "purification", BeyonderData.getSequence(entity), -1)) return;

        Vec3 center = entity.position().add(0, 0.5, 0);

        level.playSound(null, entity.blockPosition(),
                SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 3.0f, 0.5f);
        level.playSound(null, entity.blockPosition(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2.5f, 0.7f);

        FxHandler.play(serverLevel, "death_envoy", entity.position(), 1);

        int casterSeq = BeyonderData.getSequence(entity);

        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, center, RADIUS)) {
            int targetSeq = BeyonderData.getSequence(target);
            if (targetSeq - casterSeq <= -2) continue;

            FxHandler.playAtFeet(serverLevel, "death_envoy_mark", target);

            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                    DURATION, 1, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    DURATION, 2, false, false, false));
            target.setTicksFrozen(target.getTicksRequiredToFreeze() + DURATION);
            target.addEffect(new MobEffectInstance(ModEffects.SPIRIT_CALLED,
                    SPIRIT_CALLED_DURATION, 2, false, false, false));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 15);
    }
}
