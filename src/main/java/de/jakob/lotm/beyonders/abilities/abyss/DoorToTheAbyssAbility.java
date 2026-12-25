
package de.jakob.lotm.beyonders.abilities.abyss;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DoorToTheAbyssAbility extends SelectableAbility {

    private static final Map<UUID, ChargingData> CHARGING_PLAYERS = new HashMap<>();

    private static final int GATE_LIFETIME = 20 * 20;

    private static class ChargingData {
        final Vec3 startPosition;
        final ResourceLocation dimension;
        final int requiredTicks;
        int elapsedTicks;

        ChargingData(LivingEntity entity, int requiredTicks) {
            this.startPosition = entity.position();
            this.dimension = entity.level().dimension().location();
            this.requiredTicks = requiredTicks;
        }
    }

    public DoorToTheAbyssAbility(String id) {
        super(id, 20);
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeImitated = false;
    }
    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("abyss", 2);
    }
    @Override
    protected float getSpiritualityCost() {
        return 2000;
    }
    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.door_to_abyss.open",
                "ability.lotmcraft.door_to_abyss.warp"
        };
    }
    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        return switch (sequence) {
            case 2,1 ->  new String[]{"ability.lotmcraft.door_to_abyss.open"};
            default -> getAllAbilityNames();
        };
    }
    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        if (abilityIndex < 0 || abilityIndex >= getSequenceDependantAbilityNames(listSequence(entity)).length) return;
        switch (abilityIndex) {
            case 0 -> startCharging(serverLevel, entity);
            case 1 -> openWarp(entity);
        }
    }
    private void startCharging(ServerLevel level, LivingEntity caster) {
        if (CHARGING_PLAYERS.containsKey(caster.getUUID())) return;
        int sequence = AbilityUtil.getSeqWithArt(caster,this);
        int chargeTicks = 15 * sequence * 20;
        ChargingData data = new ChargingData(caster, chargeTicks);
        CHARGING_PLAYERS.put(caster.getUUID(), data);
        if (chargeTicks == 0) {
            finishCharging(level, caster);
            return;
        }
        ServerScheduler.scheduleForDuration(0, 1, chargeTicks, () -> {
                    if (!caster.isAlive() || !caster.level().dimension().location().equals(data.dimension) || caster.position().distanceToSqr(data.startPosition) > 0.0025 || CHARGING_PLAYERS.get(caster.getUUID()) != data) {
                        cancelCharging(caster);
                        return;
                    }
                    data.elapsedTicks++;
                    if (data.elapsedTicks % 20 == 0) ParticleUtil.spawnParticles(level, ParticleTypes.SMOKE, caster.position().add(0, 1, 0), 5, 0.3, 0.2);
                    if (data.elapsedTicks >= data.requiredTicks) finishCharging(level, caster);
                },
                () -> cancelCharging(caster),
                level
        );
    }
    private void finishCharging(ServerLevel level, LivingEntity caster) {
        CHARGING_PLAYERS.remove(caster.getUUID());
        if (!caster.isAlive()) return;
        Vec3 target = AbilityUtil.getTargetBlock(caster, 5, true).getBottomCenter();
        BlockPos targetPos = BlockPos.containing(target);
        BlockPos gatePos = targetPos.above();
        if (!level.getBlockState(gatePos).getCollisionShape(level, gatePos).isEmpty()) return;
        Vec3 facing = caster.getLookAngle().normalize().scale(-1);
        Entity gate = ModEntities.ABYSS_GATE.get().create(level);
        if (gate == null) return;
        gate.moveTo(target.x, target.y, target.z, (float) Math.toDegrees(Math.atan2(-facing.x, facing.z)), 0);
        level.addFreshEntity(gate);
        level.playSound(null, targetPos, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 1.5f, 0.6f);
        ServerScheduler.scheduleDelayed(GATE_LIFETIME, () -> {
            if (gate.isAlive()) gate.discard();
        });
    }
    private void cancelCharging(LivingEntity caster) {
        CHARGING_PLAYERS.remove(caster.getUUID());
    }
    private void openWarp(LivingEntity ignoredPlayer) {
    }
}
