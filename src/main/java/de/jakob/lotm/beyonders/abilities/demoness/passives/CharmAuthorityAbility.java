package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.demoness.common.CharmStacks;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class CharmAuthorityAbility extends PassiveAbility {

    private static final double REACH = 32;

    public CharmAuthorityAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || entity.tickCount % 10 != 0) return;
        for (LivingEntity viewer : AbilityUtil.getNearbyEntities(entity, serverLevel, entity.position(), REACH)) {
            if (isLookingAt(viewer, entity)) CharmStacks.gazeCharm(entity, viewer);
        }
    }

    public static boolean isLookingAt(LivingEntity viewer, LivingEntity target) {
        Vec3 toTarget = target.getEyePosition().subtract(viewer.getEyePosition());
        double distance = toTarget.length();
        if (distance < 0.1) return false;
        double alignment = viewer.getViewVector(1f).dot(toTarget.scale(1 / distance));
        return alignment > 1 - 0.06 / Math.max(1, distance / 8) && viewer.hasLineOfSight(target);
    }
}
