package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.Catastrophe;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class StillnessAndStagnationAbility extends Ability {

    private static final double RADIUS = 80;
    private static final int SEAL_TICKS = 20 * 25;

    public StillnessAndStagnationAbility(String id) {
        super(id, 45);
        hasOptimalDistance = false;
        canBeCopied = false;
        canBeShared = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 12000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 center = entity.position();
        int dispelled = Catastrophe.dispelTime(serverLevel, entity, center, RADIUS);
        int silenced = 0;
        for (LivingEntity other : AbilityUtil.getNearbyEntities(entity, serverLevel, center, RADIUS)) {
            Catastrophe.sealTime(entity, other, SEAL_TICKS);
            for (ToggleAbility toggle : ToggleAbility.getActiveAbilitiesForEntity(other)) {
                if (Catastrophe.isTimeAbility(toggle)) {
                    toggle.forceCancel(serverLevel, other);
                    dispelled++;
                }
            }
            silenced++;
        }
        FxHandler.play(serverLevel, "tremble_wave", center.add(0, 0.2, 0), RADIUS / 20);
        serverLevel.sendParticles(ParticleTypes.WHITE_ASH, center.x, center.y + 2, center.z, 200, 12, 3, 12, 0);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 3f, 0.3f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2f, 0.4f);
        DemonessUtil.msg(entity, "ability.lotmcraft.stillness_and_stagnation.cast", dispelled, silenced);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.worthy(entity, 60);
    }
}
