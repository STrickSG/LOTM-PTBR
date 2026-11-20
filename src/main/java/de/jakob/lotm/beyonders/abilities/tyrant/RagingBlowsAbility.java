package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class RagingBlowsAbility extends Ability {
    public RagingBlowsAbility(String id) {
        super(id, 1.2f);
        optimalDistance = 2.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(800f, 700f, 600f, 400f, 300f, 200f, 100f, 50f, 25f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 8));
    }

    @Override
    public float getSpiritualityCost() {
        return 14;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!level.isClientSide) {
            double multiplier = multiplier(entity)/1.5;
            float damage = baseDamage;

            ServerScheduler.scheduleForDuration(0, 6, 6 * 9, () -> {
                Vec3 pos = VectorUtil.getRelativePosition(entity.getEyePosition(), entity.getLookAngle().normalize(), random.nextDouble(1, 2), random.nextDouble(-1.5, 1.5), random.nextDouble(-.5, .5));
                FxHandler.play((ServerLevel) level, "raging_blow", pos, 0.9 + random.nextDouble() * 0.3, FxHandler.facing(entity, random.nextFloat() * 30 - 15));

                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_STRONG, entity.getSoundSource(), 1.2f, 0.7f + random.nextFloat() * 0.2f);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), entity.getSoundSource(), .5f, 1.5f);

                AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 2.75f, ModDamageTypes.IMPACT,damage, pos, true, false);
            }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 3.5);
    }
}
