package de.jakob.lotm.beyonders.abilities.twilight_giant.handlers;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.sun.EternalDaytimeData;
import de.jakob.lotm.beyonders.abilities.sun.UnshadowedDomainAbility;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

public final class TwilightDispel {
    private static final String[] LIGHT_TOGGLES = {"solar_envoy_ability"};

    private TwilightDispel() {
    }

    public static void dispel(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        int dispelled = 0;
        EternalDaytimeData daytime = EternalDaytimeData.get(level.getServer());
        for (EternalDaytimeData.Domain domain : new ArrayList<>(daytime.getDomains())) {
            if (!domain.dimension.equals(level.dimension()) || domain.owner.equals(owner.getUUID())) continue;
            double dx = domain.center.x - center.x;
            double dz = domain.center.z - center.z;
            if (Math.sqrt(dx * dx + dz * dz) > radius + domain.radius) continue;
            daytime.removeDomain(level.getServer(), domain.owner);
            dispelled++;
        }
        //dispelled += UnshadowedDomainAbility.dispelIn(level, center, radius);
        for (String id : LIGHT_TOGGLES) {
            if (!(LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle)) continue;
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                    living -> living != owner && living.position().distanceTo(center) <= radius && toggle.isActiveForEntity(living))) {
                toggle.forceCancel(level, entity);
                dispelled++;
            }
        }
        if (dispelled > 0) AbilityUtil.sendActionBar(owner, Component.translatable("ability.lotmcraft.twilight_authority.dispelled").withColor(0xFFE08A3C));
    }
}
