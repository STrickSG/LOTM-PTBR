package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class WhirlpoolAbility extends Ability {
    private static final int DURATION = 20 * 10;
    private static final double RADIUS = 22;
    private static final double CORE_RADIUS = 3;
    private static final double WATER_PULL = 0.14;
    private static final double AIR_PULL = 0.035;
    private static final double SWIRL = 0.6;

    public WhirlpoolAbility(String id) {
        super(id, 18, "water", "water_strong");
        optimalDistance = 12.0f;
        interactionRadius = RADIUS;
        interactionCacheTicks = DURATION;
        canBeShared = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(14, 16, 18, 20));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9000f, 4500f, 2600f, 1800f));

        baseDamage = 4f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("tyrant", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 1800;
    }

    private static Vec3 findWater(Level level, Vec3 around) {
        BlockPos origin = BlockPos.containing(around);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-8, -6, -8), origin.offset(8, 6, 8))) {
            if (!level.getFluidState(pos).is(FluidTags.WATER)) continue;
            double distance = pos.distSqr(origin);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        if (best == null) return null;
        BlockPos surface = best;
        while (level.getFluidState(surface.above()).is(FluidTags.WATER) && surface.getY() < best.getY() + 32) surface = surface.above();
        return Vec3.atBottomCenterOf(surface).add(0, 0.9, 0);
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Vec3 center = findWater(level, AbilityUtil.getTargetLocation(entity, 30, 2));
        if (center == null && entity.isInWater()) center = findWater(level, entity.position());
        if (center == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.whirlpool.no_water").withColor(0xFF1e78ff));
            return;
        }

        Vec3 whirl = center;
        float damage = baseDamage;
        EffectManager.playEffect(EffectIds.WHIRLPOOL, whirl.x, whirl.y, whirl.z, serverLevel, EffectParams.of(DURATION, (float) (RADIUS * 0.6)));
        serverLevel.playSound(null, BlockPos.containing(whirl), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 4f, 0.5f);

        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 2, DURATION, () -> {
            tick[0] += 2;
            if (tick[0] % 4 == 0) serverLevel.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, whirl.x, whirl.y - 1.5, whirl.z, 4, CORE_RADIUS * 0.4, 1, CORE_RADIUS * 0.4, 0.05);
            if (tick[0] % 20 == 0) serverLevel.playSound(null, BlockPos.containing(whirl), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, SoundSource.PLAYERS, 3f, 0.6f);

            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, whirl, RADIUS)) {
                if (AllyUtil.areAllies(entity, target)) continue;
                if (!level.getBlockState(target.blockPosition()).is(Blocks.WATER)) return;
                Vec3 offset = whirl.subtract(target.position());
                double distance = offset.length();
                if (distance < 1.0E-3) continue;
                Vec3 inward = offset.normalize();
                Vec3 tangent = new Vec3(-inward.z, 0, inward.x);
                if (target.isInWater()) {
                    Vec3 motion = inward.scale(WATER_PULL * Math.min(distance, 10)).add(tangent.scale(SWIRL)).add(0, -0.08, 0);
                    target.setDeltaMovement(motion);
                    if (target instanceof Player player && player.getAbilities().flying) {
                        player.getAbilities().flying = false;
                        player.onUpdateAbilities();
                    }
                }
                else {
                    target.setDeltaMovement(target.getDeltaMovement().add(inward.scale(AIR_PULL * Math.min(distance, 10))).add(tangent.scale(SWIRL * 0.2)));
                }
                target.hurtMarked = true;
                if (distance <= CORE_RADIUS && tick[0] % 10 == 0) {
                    target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, entity), damage);
                    target.setAirSupply(Math.max(0, target.getAirSupply() - 30));
                }
            }
        }, serverLevel);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 25);
    }
}
