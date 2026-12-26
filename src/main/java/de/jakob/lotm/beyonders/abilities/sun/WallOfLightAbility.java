package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.sounds.SoundEvents;
import org.joml.Quaternionf;
import java.util.UUID;

import de.jakob.lotm.attachments.BlockExpiryData;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

public class WallOfLightAbility extends Ability {
    public WallOfLightAbility(String id) {
        super(id, 15);
        optimalDistance = 8.0f;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 800f, 440f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 2, 2, 3));

        baseDamage = 7.6f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 440;
    }

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(1f, 185 / 255f, 3 / 255f), 10f);


    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.4f);

        Vec3 perpendicular = VectorUtil.getPerpendicularVector(entity.getLookAngle()).normalize();

        List<BlockPos> blocks = new ArrayList<>();
        for(int i = -2; i < 17; i++) {
            for(int j = -30; j < 31; j++) {
                Vec3 pos = targetPos.add(perpendicular.scale(j)).add(0, i, 0);
                blocks.add(BlockPos.containing(pos));
            }
        }

        ServerLevel server = (ServerLevel) level;
        BlockExpiryData data = BlockExpiryData.get(server);
        int duration = (int) (20 * 15 * multiplier(entity));
        for(BlockPos pos : blocks) {
            BlockState original = server.getBlockState(pos);
            if(original.is(Blocks.BARRIER)) {
                data.extend(server, pos, duration);
            } else if(original.getCollisionShape(server, pos).isEmpty() && !original.hasBlockEntity()
                    && !original.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                server.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
                data.schedule(server, pos, duration, original.isAir() ? null : original);
            }
        }

        Vec3 flatLook = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z);
        if (flatLook.lengthSqr() < 1.0E-4) flatLook = new Vec3(0, 0, 1);
        Quaternionf wallRotation = FxHandler.yawTowards(flatLook.normalize());
        UUID[] wallFxHolder = {null};
        ServerScheduler.scheduleDelayed(2, () -> {
            FxHandler.play((ServerLevel) level, "wall_of_light_rise", targetPos, 1.0, wallRotation);
            wallFxHolder[0] = FxHandler.playCancellable((ServerLevel) level, "wall_of_light", targetPos, 1.0, wallRotation);
        }, (ServerLevel) level);
        level.playSound(null, BlockPos.containing(targetPos), SoundEvents.BEACON_ACTIVATE, entity.getSoundSource(), 4f, 0.6f);
        level.playSound(null, BlockPos.containing(targetPos), SoundEvents.TRIDENT_THUNDER.value(), entity.getSoundSource(), 2f, 1.4f);

        ServerScheduler.scheduleForDuration(0, 7, duration, () -> withScaledDamage(entity, () -> {
            for(BlockPos pos : blocks) {
                AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 1.2f, ModDamageTypes.LIGHT, baseDamage , pos.getCenter(), true, false, false, 15);

                for(LivingEntity target : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, pos.getCenter(), 1f)) {
                    Vec3 knockback = target.position().subtract(pos.getCenter()).normalize().add(0, .2, 0).scale(1.4f);
                    target.setDeltaMovement(knockback);
                }
            }
        }), () -> {
            FxHandler.cancel((ServerLevel) level, wallFxHolder[0]);
            ServerScheduler.scheduleDelayed(1, () -> FxHandler.play((ServerLevel) level, "wall_of_light_end", targetPos, 1.0, wallRotation), (ServerLevel) level);
            level.playSound(null, BlockPos.containing(targetPos), SoundEvents.BEACON_DEACTIVATE, entity.getSoundSource(), 4f, 0.8f);
            for(BlockPos pos : blocks) {
                BlockState state = level.getBlockState(pos);
                if(state.getBlock() == Blocks.BARRIER) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        }, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, NPCAI.castRange(entity)) && (NPCAI.shouldEscape(entity) || NPCAI.chance(entity, 0.5f));
    }
}
