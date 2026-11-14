package de.jakob.lotm.beyonders.abilities.door;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class InvisibleHandAbility extends SelectableAbility {
    public InvisibleHandAbility(String id) {
        super(id, 1.5f);
        optimalDistance = 4.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 2, 2));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f, 2400f, 1500f, 1000f, 975f, 815f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("door", 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 170;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.invisible_hand.push",
                "ability.lotmcraft.invisible_hand.pull"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if(level.isClientSide)
            return;

        LivingEntity target = AbilityUtil.getTargetEntity(entity, baseDistance, 3);
        if(target == null) {
            Vec3 failureParticleLoc = AbilityUtil.getTargetLocation(entity, baseDistance, 3);
            spawnFailureParticles((ServerLevel) level, failureParticleLoc);
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.invisible_hand.no_target").withColor(BeyonderData.pathwayInfos.get("door").color()));
            return;
        }

        float directionMultiplier = selectedAbility == 0 ? 2.25f : -2.25f;
        Vec3 direction = target.position().subtract(entity.position()).normalize().multiply(directionMultiplier, directionMultiplier, directionMultiplier);
        target.setDeltaMovement(direction);
        target.hurtMarked = true;
    }

    private void spawnFailureParticles(ServerLevel level, Vec3 pos) {
        ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, pos, 35, .4, .1);
        ParticleUtil.spawnParticles(level, new DustParticleOptions(
                new Vector3f(99 / 255f, 255 / 255f, 250 / 255f),
                1
        ), pos, 35, .4, .1);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        if (NPCAI.within(entity, 5)) return npcFirst(entity, 0);
        return NPCAI.distance(entity) > 15 && NPCAI.chance(entity, 0.3f) ? npcFirst(entity, 1) : -1;
    }
}
