package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.common.ImmaterialForm;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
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
    private static final int DAMAGE_INTERVAL = 10;
    private static final int SEAL_TICKS = 40;
    private static final String[] PERCEPTION = {"spirit_vision_ability", "danger_premonition_ability", "danger_premonition_divination_ability"};
    private static final DustParticleOptions LIQUID = new DustParticleOptions(new Vector3f(0.45f, 0.35f, 1f), 1.6f);
    private static final DustParticleOptions LIQUID_LIGHT = new DustParticleOptions(new Vector3f(0.85f, 0.9f, 1f), 1.1f);

    public OceanOfLightningAbility(String id) {
        super(id, 15, "explosion", "purification");
        optimalDistance = 15.0f;
        interactionRadius = RADIUS;
        interactionCacheTicks = DURATION;
        canBeImitated = false;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(12, 15));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1800f));

        baseDamage = 6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 1));
    }

    @Override
    public float getSpiritualityCost() {
        return 1330;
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
        EffectManager.playEffect(EffectIds.OCEAN_OF_LIGHTNING, center.getX(), center.getY(), center.getZ(), serverLevel, EffectParams.of(DURATION, radius));

        AABB area = new AABB(center).inflate(radius + 1, 8, radius + 1);
        TyrantWater.addZone(serverLevel, entity, Vec3.atCenterOf(center), radius, DURATION, 0);
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 2, DURATION, () -> {
            tick[0] += 2;
            List<Long> snapshot = new ArrayList<>(cells);
            if (random.nextInt(8) == 0) {
                BlockPos crackle = BlockPos.of(snapshot.get(random.nextInt(snapshot.size())));
                serverLevel.playSound(null, crackle, SoundEvents.BEEHIVE_WORK, SoundSource.WEATHER, 1.5f, 2f);
            }

            boolean pulse = tick[0] % DAMAGE_INTERVAL == 0;
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(entity, serverLevel, Vec3.atCenterOf(center), radius + 2)) {
                if (!victim.getBoundingBox().intersects(area) || AllyUtil.areAllies(entity, victim)) continue;
                ImmaterialForm.Form form = ImmaterialForm.form(victim);
                if (form == ImmaterialForm.Form.INFORMATION || form == ImmaterialForm.Form.SYMBOLIZATION) ImmaterialForm.forceOut(serverLevel, victim);
                BlockPos feet = victim.blockPosition();
                if (!cells.contains(feet.asLong()) && !cells.contains(feet.below().asLong())) continue;
                if (pulse) blindPerception(serverLevel, entity, victim);
                if (pulse) {
                    victim.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHTNING, entity), damage);
                    EffectManager.playEffect(EffectIds.LIGHTNING_DISCHARGE, victim.getX(), victim.getY(), victim.getZ(), serverLevel, EffectParams.ofParams(victim.getBbHeight()));
                    serverLevel.playSound(null, feet, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 2f, 1.3f);
                }
            }
        }, serverLevel);
    }

    private static void blindPerception(ServerLevel level, LivingEntity source, LivingEntity target) {
        for (String id : PERCEPTION) {
            if (LOTMCraft.abilityHandler.getById(id) instanceof ToggleAbility toggle && toggle.isActiveForEntity(target)) toggle.forceCancel(level, target);
            AbilityUtil.sealSpecificTargetAbility(source, target, id, "ocean_of_lightning", SEAL_TICKS);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 40) && NPCAI.worthy(entity);
    }
}
