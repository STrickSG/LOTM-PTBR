package de.jakob.lotm.beyonders.abilities.fool;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class AirBulletAbility extends Ability {
    public AirBulletAbility(String id) {
        super(id, .75f);
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(5200f, 2000f, 1400f, 875f, 800f, 475f, 420f, 390f));

        baseDamage = 15;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("fool", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 100;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;
        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(-.65, .65), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BREEZE_SHOOT, entity.getSoundSource(), 1.0f, 1.4f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.SNOWBALL_THROW, entity.getSoundSource(), 1.0f, 0.6f);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float damage = baseDamage;
        float size = getRadiusForSequence(entitySeq);
        float visualScale = Math.max(0.8f, size * 2.2f);

        FxProjectileEntity bullet = new FxProjectileEntity(level, entity, startPos, direction.scale(1.6), "air_bullet", visualScale)
                .impact("air_bullet_hit", visualScale)
                .maxAge(20 * 6)
                .onEntityHit(pos -> AbilityUtil.damageNearbyEntities(serverLevel, entity, 2.5f, ModDamageTypes.WIND, damage, pos, true, false, true, 0))
                .onBlockHit(hit -> level.playSound(null, hit.getBlockPos(), SoundEvents.WIND_CHARGE_BURST.value(), entity.getSoundSource(), 1.0f, 1.2f));
        level.addFreshEntity(bullet);
    }

    private static float getExplosionPowerForSequence(int sequence) {
        return switch (sequence) {
            default -> 1.3f;
            case 6 -> 1.65f;
            case 5 -> 2f;
            case 4 -> 3.25f;
            case 3, 2, 1, 0 -> 5.5f;
        };
    }

    private static float getRadiusForSequence(int sequence) {
        return switch (sequence) {
            default -> .2f;
            case 6 -> .3f;
            case 5 -> .45f;
            case 4 -> 1f;
            case 3 -> 1.25f;
            case 2 -> 1.5f;
            case 1 -> 1.75f;
            case 0 -> 2.25f;
        };
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40);
    }
}
