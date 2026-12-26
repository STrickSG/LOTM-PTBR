package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.HermitFieldEntity;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.StarEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class StarPillarAbility extends Ability {

    public StarPillarAbility(String id) {
        super(id, 20f);
        canBeCopied = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        optimalDistance = 16f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 200;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return super.shouldUseAbility(entity) && StarRefinementAbility.stars(entity).size() >= 3;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (StarRefinementAbility.stars(entity).size() < 3) {
            HermitUtil.warn(entity, "lotm.hermit.not_enough_stars", 3, StarRefinementAbility.stars(entity).size());
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        List<StarEntity> stars = StarRefinementAbility.take(entity, -1);
        Vec3 ground = ground(serverLevel, AbilityUtil.getTargetLocation(entity, 30, 1.5f));
        int count = stars.size();
        float power = HermitUtil.power(entity);
        AtomicInteger arrived = new AtomicInteger();
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2f, 0.6f);
        for (int i = 0; i < count; i++) {
            StarEntity star = stars.get(i);
            double angle = Math.PI * 2 * i / count;
            Vec3 above = ground.add(Math.cos(angle) * 1.5, 7 + i * 0.4, Math.sin(angle) * 1.5);
            ServerScheduler.scheduleDelayed(i * 2, () -> star.launch(above, 0.8, s -> {
                s.discard();
                FxHandler.play(serverLevel, "hermit_star_form", s.position(), 0.7);
                if (arrived.incrementAndGet() == count) erupt(serverLevel, entity, ground, count, power, BeyonderData.getSequence(entity) <= 4 && HermitUtil.isHermit(entity));
            }), serverLevel);
        }
    }

    private static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        for (int i = 0; i < 12 && level.getBlockState(pos.below()).isAir(); i++) pos = pos.below();
        return Vec3.atBottomCenterOf(pos);
    }

    private static void erupt(ServerLevel level, LivingEntity caster, Vec3 at, int stars, float power, boolean demigod) {
        double radius = 1.6 + 0.3 * stars;
        int duration = demigod ? 60 : 30;
        FxHandler.play(level, "hermit_star_pillar", at, radius / 3.0);
        if (demigod) {
            ServerScheduler.scheduleDelayed(28, () -> FxHandler.play(level, "hermit_star_pillar", at, radius / 3.0), level);
            HermitFieldEntity.spawn(level, 24, at, (float) radius + 0.5f, duration + 4).owner(caster);
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 3f, 0.5f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 1.6f);
        float total = 3.5f * stars * power * duration / 30f;
        ServerScheduler.scheduleForDuration(4, 5, duration, () -> {
            for (LivingEntity e : AbilityUtil.getNearbyEntities(caster, level, at.add(0, 3, 0), radius + 3)) {
                double dx = e.getX() - at.x, dz = e.getZ() - at.z;
                if (dx * dx + dz * dz > radius * radius || e.getY() < at.y - 2 || e.getY() > at.y + 20) continue;
                if (!AbilityUtil.mayDamage(caster, e)) continue;
                e.invulnerableTime = 0;
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.LIGHT, caster), total / (duration / 5f));

            }
        }, null, level);
        if (BeyonderData.isGriefingEnabled(caster)) {
            ServerScheduler.scheduleDelayed(20, () -> dissolve(level, at, radius), level);
        }
    }

    private static void dissolve(ServerLevel level, Vec3 at, double radius) {
        BlockPos c = BlockPos.containing(at);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 10, r))) {
            double dx = pos.getX() + 0.5 - at.x, dz = pos.getZ() + 0.5 - at.z;
            if (dx * dx + dz * dz > radius * radius) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.hasBlockEntity()) continue;
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness > 3f) continue;
            level.removeBlock(pos, false);
        }
    }
}
