package de.jakob.lotm.beyonders.abilities.abyss.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.corruption.source.AbilityCorruptionSource;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;


public class SinLordAbility extends PassiveAbility {
    private static final double NEAR_RANGE = 15.0D;
    private static final double LOOK_RANGE = 64.0D;
    private static final double LOOK_COS = Math.cos(Math.toRadians(15.0));

    private static final int INTERVAL_TICKS = 20;
    private static final float CORRUPTION_PER_TICK = 2f;
    private static final String CORRUPTION_PATHWAY = "abyss";
    private static final Set<String> EXEMPT_PATHWAYS = Set.of("sun", "twilight_giant", "abyss");

    public SinLordAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("abyss", 1);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;
        if (entity.tickCount % INTERVAL_TICKS != 0) return;

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(LOOK_RANGE))) {
            if (target == entity || !target.isAlive() || target.isSpectator()) continue;
            if (isExempt(entity, target)) continue;
            if (!AbilityUtil.mayTarget(entity, target)) continue;

            if (isNear(entity, target) || isLookingAt(entity, target)) {
                AbilityCorruptionSource.specificPathway(entity, target, CORRUPTION_PER_TICK, CORRUPTION_PATHWAY);
            }
        }
    }

    private static boolean isNear(LivingEntity monarch, LivingEntity target) {
        return monarch.distanceTo(target) <= NEAR_RANGE;
    }
    private static boolean isLookingAt(LivingEntity monarch, LivingEntity target) {
        if (monarch.distanceTo(target) > LOOK_RANGE) return false;
        Vec3 toMonarch = monarch.getEyePosition().subtract(target.getEyePosition());
        if (toMonarch.lengthSqr() < 1.0E-6) return true;
        if (target.getLookAngle().dot(toMonarch.normalize()) < LOOK_COS) return false;
        return target.hasLineOfSight(monarch);
    }
    private static boolean isExempt(LivingEntity sovereign , LivingEntity target) {
        if (!EXEMPT_PATHWAYS.contains(BeyonderData.getPathway(target))) return false;
        return BeyonderData.getSequence(target) <= BeyonderData.getSequence(sovereign );
    }
}
