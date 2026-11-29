package de.jakob.lotm.beyonders.abilities.paragon;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class DissociationAbility extends ToggleAbility {
    private static final int RANGE = 48;
    private static final double HIT_RADIUS = 1.6;
    private static final int BLOCK_RADIUS = 1;
    private static final int BLOCK_INTERVAL = 5;
    private static final int SOUND_INTERVAL = 10;
    private static final int BURN_SECONDS = 8;

    public DissociationAbility(String id) {
        super(id, "explosion");
        postsUsedAbilityEventManually = true;
        tickRate = 1;
        baseDamage = 20f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("paragon", 3));
    }

    @Override
    protected float getSpiritualityCost() {
        return 50;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, RANGE, 2);
        Vec3 targetPos = target != null ? target.getEyePosition() : AbilityUtil.getTargetLocation(entity, RANGE, 2);
        Vec3 startPos = entity.getEyePosition().add(entity.getLookAngle().normalize().scale(1.5));

        EffectManager.playDirectionalEffect(EffectIds.HOLY_BEAM,
                startPos.x, startPos.y, startPos.z,
                targetPos.x, targetPos.y, targetPos.z,
                2, serverLevel, entity);
        EffectManager.playEffect(EffectIds.HOLY_IMPACT, targetPos.x, targetPos.y, targetPos.z, serverLevel, entity);
        ParticleUtil.drawParticleLine(serverLevel, ParticleTypes.FLAME, startPos, targetPos, 0.8, 1, 0.1);

        Vec3 direction = targetPos.subtract(startPos);
        double length = direction.length();
        if (length < 0.01) return;
        direction = direction.normalize();
        boolean breakBlocks = BeyonderData.isGriefingEnabled(entity) && entity.tickCount % BLOCK_INTERVAL == 0;
        Set<LivingEntity> hit = new HashSet<>();
        Set<BlockPos> checked = new HashSet<>();
        for (double travelled = 0; travelled <= length + 1; travelled += 1) {
            Vec3 point = startPos.add(direction.scale(travelled));
            if (!breakBlocks) continue;
            BlockPos center = BlockPos.containing(point);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-BLOCK_RADIUS, -BLOCK_RADIUS, -BLOCK_RADIUS), center.offset(BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS))) {
                if (!checked.add(pos.immutable())) continue;
                BlockState state = serverLevel.getBlockState(pos);
                if (state.isAir() || state.getDestroySpeed(serverLevel, pos) < 0) continue;
                serverLevel.destroyBlock(pos, false, entity);
            }
        }
        Vec3 endPos = startPos.add(direction.scale(length + 1));
        AABB beam = new AABB(startPos, endPos).inflate(HIT_RADIUS);
        for (LivingEntity candidate : serverLevel.getEntitiesOfClass(LivingEntity.class, beam, other -> other != entity && other.isAlive())) {
            if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            if (!AbilityUtil.mayTarget(entity, candidate)) continue;
            AABB box = candidate.getBoundingBox().inflate(HIT_RADIUS / 2);
            if (box.contains(startPos) || box.clip(startPos, endPos).isPresent()) hit.add(candidate);
        }
        for (LivingEntity victim : hit) {
            victim.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.FIRE, entity), baseDamage);
            victim.igniteForSeconds(BURN_SECONDS);
        }
        if (entity.tickCount % SOUND_INTERVAL == 0) {
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 0.6f);
        }
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, entity.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2f, 0.5f);
        }
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
    }
}
