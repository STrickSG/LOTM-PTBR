package de.jakob.lotm.beyonders.abilities.fool;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class AirBulletAbility extends Ability {
    private static final int CHARGE_TICKS = 40;
    private static final Map<UUID, UUID> CHARGE_FX = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> PENDING = new ConcurrentHashMap<>();
    private static final Set<UUID> FULL = ConcurrentHashMap.newKeySet();

    public AirBulletAbility(String id) {
        super(id, .75f);
        optimalDistance = 12.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4200f, 1400f, 700f, 350f, 270f, 140f, 130f, 120f));

        baseDamage = 15;
        isHoldable(CHARGE_TICKS);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("fool", 7));
    }

    @Override
    public float getSpiritualityCost() {
        return 55;
    }

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        UUID id = entity.getUUID();
        if (ticks <= 1) {
            UUID old = CHARGE_FX.remove(id);
            if (old != null) EffectManager.cancelEffect(old, level);
            FULL.remove(id);
        }
        if (!CHARGE_FX.containsKey(id)) {
            float size = Math.min(2.5f, visualScale(AbilityUtil.getSeqWithArt(entity, this)));
            CHARGE_FX.put(id, EffectManager.playMovableEffect(EffectIds.AIR_BULLET_CHARGE, level, entity, EffectParams.of(600, size, holdTime)));
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BREEZE_INHALE, entity.getSoundSource(), 0.8f, 1.3f);
        }
        if (ticks < holdTime && ticks % 8 == 0) {
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BREEZE_CHARGE, entity.getSoundSource(), 0.5f, 0.8f + 0.9f * ticks / holdTime);
        }
        if (ticks >= holdTime && FULL.add(id)) {
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, entity.getSoundSource(), 1.2f, 1.6f);
            level.playSound(null, entity.getX(), entity.getEyeY(), entity.getZ(), SoundEvents.BREEZE_IDLE_AIR, entity.getSoundSource(), 0.8f, 1.5f);
        }
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        UUID id = entity.getUUID();
        UUID fx = CHARGE_FX.remove(id);
        if (fx != null) EffectManager.cancelEffect(fx, level);
        FULL.remove(id);

        float power = holdTime > 0 ? Math.min(1f, (float) ticks / holdTime) : 0f;
        PENDING.put(id, power);
        if (ticks < holdTime) {
            useAbility(level, entity);
            PENDING.remove(id);
        } else {
            ServerScheduler.scheduleDelayed(2, () -> {
                if (PENDING.containsKey(id) && entity.isAlive()) useAbility(level, entity);
                PENDING.remove(id);
            }, level);
        }
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel))
            return;
        Float stored = PENDING.remove(entity.getUUID());
        float power = stored == null ? 0f : stored;
        Vec3 look = entity.getLookAngle().normalize();
        Vec3 startPos = power > 0.1f
                ? entity.getEyePosition().add(look.scale(0.75)).add(0, -0.38, 0)
                : VectorUtil.getRelativePosition(entity.getEyePosition().add(look), look, 0, random.nextDouble(-.65, .65), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BREEZE_SHOOT, entity.getSoundSource(), 1.0f, 1.4f - 0.5f * power);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.SNOWBALL_THROW, entity.getSoundSource(), 1.0f, 0.6f);
        if (power > 0.5f) {
            level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.WIND_CHARGE_BURST.value(), entity.getSoundSource(), 0.6f + 0.8f * power, 0.6f);
        }

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        if (power > 0.05f) {
            BeyonderData.reduceSpirituality(entity, spiritualityCost(BeyonderData.getSequence(entity)) * power);
        }
        float visualScale = visualScale(entitySeq);
        float radius = 2.5f + 2f * power;

        FxProjectileEntity bullet = new FxProjectileEntity(level, entity, startPos, direction.scale(1.6 + 0.9 * power), "", visualScale)
                .vfx(EffectIds.AIR_BULLET_SHOT, power)
                .maxAge(20 * 6)
                .onEntityHit(pos -> {
                    boolean hit = AbilityUtil.damageNearbyEntities(serverLevel, entity, radius, ModDamageTypes.WIND, baseDamage * (1f + 0.3f * power), pos, true, false, true, 0);
                    if (hit) burst(serverLevel, pos, visualScale, power);
                    return hit;
                })
                .onBlockHit(hit -> {
                    level.playSound(null, hit.getBlockPos(), SoundEvents.WIND_CHARGE_BURST.value(), entity.getSoundSource(), 1.0f + power, 1.2f - 0.5f * power);
                    if (BeyonderData.isGriefingEnabled(entity)) {
                        breakTerrain(serverLevel, entity, hit.getLocation(), getExplosionPowerForSequence(entitySeq) * (1f + 0.3f * power));
                    }
                    burst(serverLevel, hit.getLocation(), visualScale, power);
                });
        level.addFreshEntity(bullet);
    }

    private static void breakTerrain(ServerLevel level, LivingEntity caster, Vec3 pos, float explosionPower) {
        ExplosionDamageCalculator blocksOnly = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity target) {
                return false;
            }

            @Override
            public float getKnockbackMultiplier(Entity target) {
                return 0f;
            }
        };
        level.explode(caster, null, blocksOnly, pos.x, pos.y, pos.z, explosionPower, false, Level.ExplosionInteraction.MOB,
                ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_SMALL, SoundEvents.WIND_CHARGE_BURST);
    }

    private static void burst(ServerLevel level, Vec3 pos, float scale, float power) {
        EffectManager.playEffect(EffectIds.AIR_BULLET_BURST, pos.x, pos.y, pos.z, level, EffectParams.ofParams(scale, power));
    }

    private static float visualScale(int sequence) {
        return Math.max(0.8f, getRadiusForSequence(sequence) * 2.2f);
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
