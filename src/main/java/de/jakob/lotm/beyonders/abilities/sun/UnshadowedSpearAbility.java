package de.jakob.lotm.beyonders.abilities.sun;
import de.jakob.lotm.damage.ModDamageTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.custom.projectiles.UnshadowedSpearProjectileEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class UnshadowedSpearAbility extends Ability {
    public UnshadowedSpearAbility(String id) {
        super(id, 1.5f, "purification", "light_source", "light_strong", "light_weak");
        optimalDistance = 12.0f;
        postsUsedAbilityEventManually = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 2, 3, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5000f, 2500f, 1500f, 1000f, 970f));

        baseDamage = 12f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 250;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(3.5f, 6f), random.nextDouble(-.1, .6));
        startPos = VectorUtil.clearSpawn(entity, startPos);
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 1.0f, 1.0f);

        UnshadowedSpearProjectileEntity spear = new UnshadowedSpearProjectileEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity), this);
        spear.setPos(startPos.x, startPos.y, startPos.z); // Set initial position
        spear.shoot(direction.x, direction.y, direction.z, 6.5f, 0);
        level.addFreshEntity(spear);
    }

    public static final double BURST_RADIUS = 8;
    private static final int LIGHT_TICKS = 20 * 8;

    public static void sunBurst(ServerLevel level, LivingEntity owner, Vec3 pos, float damage) {
        sunBurst(level, owner, pos, damage, BURST_RADIUS, "unshadowed_spear_burst");
    }

    public static void sunBurst(ServerLevel level, LivingEntity owner, Vec3 pos, float damage, double radius, String fx) {
        de.jakob.lotm.util.helper.FxHandler.play(level, fx, pos, 1);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), owner.getSoundSource(), 3f, 1.3f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_POWER_SELECT, owner.getSoundSource(), 3f, .6f);
        for (LivingEntity e : AbilityUtil.getNearbyEntities(owner, level, pos, radius)) {
            if (de.jakob.lotm.util.helper.AllyUtil.areAllies(owner, e)) continue;
            double falloff = 1 - Math.min(1, e.position().distanceTo(pos) / radius) * .5;
            e.invulnerableTime = 0;
            e.hurt(ModDamageTypes.source(level, ModDamageTypes.PURIFICATION, owner), (float) (damage * .6 * falloff));
            SunPurity.purify(e, owner, 20 * 5);
            Vec3 push = e.position().subtract(pos).normalize().scale(.9 * falloff);
            e.push(push.x, .35 * falloff, push.z);
            e.hurtMarked = true;
        }
        java.util.List<BlockPos> lights = new java.util.ArrayList<>();
        BlockPos center = BlockPos.containing(pos);
        int r = (int) radius;
        for (int x = -r; x <= r; x += 4) for (int y = -2; y <= 6; y += 4) for (int z = -r; z <= r; z += 4) {
            BlockPos p = center.offset(x, y, z);
            if (p.distSqr(center) <= r * r && level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.LIGHT.defaultBlockState(), 3);
                lights.add(p);
            }
        }
        de.jakob.lotm.util.scheduling.ServerScheduler.scheduleDelayed(LIGHT_TICKS, () -> lights.forEach(p -> {
            if (level.getBlockState(p).is(Blocks.LIGHT)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }), level);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40);
    }
}
