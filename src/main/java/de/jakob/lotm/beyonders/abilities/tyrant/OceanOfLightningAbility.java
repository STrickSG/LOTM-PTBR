package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class OceanOfLightningAbility extends Ability {
    private static final int DURATION = 20 * 20;
    private static final int RADIUS = 18;
    private static final int STUN_TICKS = 50;
    private static final DustParticleOptions LIQUID = new DustParticleOptions(new Vector3f(0.45f, 0.35f, 1f), 1.6f);
    private static final DustParticleOptions LIQUID_LIGHT = new DustParticleOptions(new Vector3f(0.85f, 0.9f, 1f), 1.1f);

    public OceanOfLightningAbility(String id) {
        super(id, 15, "explosion", "purification");
        optimalDistance = 15.0f;
        interactionRadius = RADIUS;
        interactionCacheTicks = DURATION;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(12, 15));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(12000f, 6000f));

        baseDamage = 3f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 3000;
    }

    private static BlockPos surface(Level level, BlockPos column, int centerY) {
        for (int y = centerY + 6; y >= centerY - 10; y--) {
            BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return pos.above();
        }
        return null;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Vec3 target = AbilityUtil.getTargetLocation(entity, 40, 2);
        BlockPos center = BlockPos.containing(target);
        int radius = (int) Math.round(RADIUS * multiplier(entity));
        Set<Long> cells = ConcurrentHashMap.newKeySet();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                BlockPos cell = surface(level, center.offset(x, 0, z), center.getY());
                if (cell != null) cells.add(cell.asLong());
            }
        }
        if (cells.isEmpty()) return;

        float damage = baseDamage;
        serverLevel.playSound(null, center, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 8f, 0.6f);
        serverLevel.playSound(null, center, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 5f, 0.8f);
        serverLevel.sendParticles(ParticleTypes.FLASH, target.x, target.y + 1, target.z, 3, radius * 0.3, 0.5, radius * 0.3, 0);

        AABB area = new AABB(center).inflate(radius + 1, 8, radius + 1);
        ServerScheduler.scheduleForDuration(0, 2, DURATION, () -> {
            if (cells.isEmpty()) return;
            List<Long> snapshot = new ArrayList<>(cells);
            for (int i = 0; i < Math.min(220, snapshot.size()); i++) {
                BlockPos cell = BlockPos.of(snapshot.get(random.nextInt(snapshot.size())));
                double x = cell.getX() + random.nextDouble();
                double z = cell.getZ() + random.nextDouble();
                serverLevel.sendParticles(random.nextInt(3) == 0 ? LIQUID_LIGHT : LIQUID, x, cell.getY() + 0.12, z, 1, 0.1, 0.02, 0.1, 0);
                if (random.nextInt(6) == 0) serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, cell.getY() + 0.2, z, 2, 0.15, 0.1, 0.15, 0.08);
            }
            if (random.nextInt(8) == 0) {
                BlockPos crackle = BlockPos.of(snapshot.get(random.nextInt(snapshot.size())));
                serverLevel.playSound(null, crackle, SoundEvents.BEEHIVE_WORK, SoundSource.WEATHER, 1.5f, 2f);
            }

            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, serverLevel, Vec3.atCenterOf(center), radius + 2)) {
                if (!victim.getBoundingBox().intersects(area) || AllyUtil.areAllies(entity, victim)) continue;
                BlockPos feet = victim.blockPosition();
                if (!cells.contains(feet.asLong()) && !cells.contains(feet.below().asLong())) continue;
                victim.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, entity), damage);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, 9, false, true, true));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN_TICKS, 4, false, true, true));
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + victim.getBbHeight() / 2, victim.getZ(), 40, 0.4, 0.6, 0.4, 0.4);
                serverLevel.sendParticles(ParticleTypes.FLASH, victim.getX(), victim.getY() + 0.5, victim.getZ(), 1, 0, 0, 0, 0);
                serverLevel.playSound(null, feet, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 2f, 1.3f);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        cells.remove(feet.offset(dx, 0, dz).asLong());
                    }
                }
            }
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40) && NPCAI.worthy(entity);
    }
}
