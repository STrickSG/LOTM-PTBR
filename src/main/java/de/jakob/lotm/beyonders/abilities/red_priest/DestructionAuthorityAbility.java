package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.red_priest.hunt.WeakSpots;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.rendering.effectRendering.EffectIds;
import de.jakob.lotm.rendering.effectRendering.EffectManager;
import de.jakob.lotm.rendering.effectRendering.EffectParams;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class DestructionAuthorityAbility extends Ability {

    private static final int RANGE = 80;
    private static final double AREA_RADIUS = 14;
    private static final int CRUSH_TICKS = 20 * 6;
    private static final int CRUSH_INTERVAL = 4;
    private static final int CRUSH_ABOVE = 20, CRUSH_BELOW = 6;
    private static final int BLOCKS_PER_STEP = 600;

    public DestructionAuthorityAbility(String id) {
        super(id, 60, "destruction");
        canBeShared = false;
        canBeImitated = false;
        optimalDistance = 30f;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(9600f));
        baseDamage = 30f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 9600;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, RANGE, 1.5f);
        if (target != null) shatterTarget(serverLevel, entity, target);
        else shatterArea(serverLevel, entity, AbilityUtil.getTargetLocation(entity, RANGE, 1.5f));
    }

    private void shatterTarget(ServerLevel level, LivingEntity caster, LivingEntity target) {
        boolean weakPoint = false;
        if (caster instanceof ServerPlayer player && WeaknessInvestigationAbility.isActive(player)) {
            WeakSpots.Spot spot = WeakSpots.get(player, target);
            weakPoint = spot != null && WeakSpots.rayHits(target, spot, player.getEyePosition(), player.getLookAngle(), RANGE + 4);
        }

        Vec3 center = target.getBoundingBox().getCenter();
        Vec3 facing = caster.getEyePosition().subtract(center).multiply(1, 0, 1);
        if (facing.lengthSqr() < 1.0e-4) facing = new Vec3(0, 0, 1);
        facing = facing.normalize();
        float size = (float) Math.max(2.2, target.getBbHeight() * 1.4);
        EffectManager.playEffect(EffectIds.SHATTERED_GLASS, center.x, center.y, center.z, level,
                EffectParams.ofParams(size, 0, weakPoint ? 1 : 0, (float) facing.x, (float) facing.z));
        level.playSound(null, BlockPos.containing(center), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3f, 0.4f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2f, 0.6f);

        if (!AbilityUtil.mayDamage(caster, target)) return;
        boolean peer = BeyonderData.isBeyonder(target) && BeyonderData.getSequence(target) <= 0;
        if (weakPoint && !(peer && random.nextBoolean())) {
            ModDamageTypes.trueDamage(target, target.getHealth() + target.getMaxHealth(), level, caster);
            AbilityUtil.sendActionBar(caster, Component.translatable("ability.lotmcraft.destruction_authority.weak_point").withColor(0xFFe8e8f0));
        } else {
            ModDamageTypes.trueDamage(target, target.getMaxHealth() * 0.5f, level, caster);
        }
    }

    private void shatterArea(ServerLevel level, LivingEntity caster, Vec3 center) {
        double radius = AREA_RADIUS * Math.min(1.5, Math.max(1, multiplier(caster)));
        boolean griefing = BeyonderData.isGriefingEnabled(caster);
        EffectManager.playEffect(EffectIds.SHATTERED_GLASS, center.x, center.y, center.z, level,
                EffectParams.ofParams((float) radius, 1, 0, 0, 0));
        level.playSound(null, BlockPos.containing(center), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 5f, 0.3f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 4f, 0.4f);

        int top = (int) Math.floor(center.y) + CRUSH_ABOVE, bottom = (int) Math.floor(center.y) - CRUSH_BELOW;
        AtomicInteger step = new AtomicInteger();
        int steps = CRUSH_TICKS / CRUSH_INTERVAL;
        float damage = baseDamage * multiplier(caster);

        ServerScheduler.scheduleForDuration(10, CRUSH_INTERVAL, CRUSH_TICKS, () -> {
            int s = step.incrementAndGet();
            int plane = top - Math.round((top - bottom) * Math.min(1f, s / (float) steps));
            if (s % 3 == 0) level.playSound(null, BlockPos.containing(center), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2.5f, 0.4f);

            for (LivingEntity victim : AbilityUtil.getNearbyEntities(caster, level, center, radius + 2)) {
                if (Math.hypot(victim.getX() - center.x, victim.getZ() - center.z) > radius || victim.getY() > top + 4) continue;
                victim.setDeltaMovement(victim.getDeltaMovement().x * 0.4, -1.4, victim.getDeltaMovement().z * 0.4);
                victim.hurtMarked = true;
                if (s % 3 == 0) victim.hurt(Destruction.source(level, ModDamageTypes.SPACE_DESTRUCTION, caster, victim), damage);

            }
            if (griefing) crush(level, center, radius, plane, top);
        }, null, level);
    }

    private void crush(ServerLevel level, Vec3 center, double radius, int plane, int top) {
        int budget = BLOCKS_PER_STEP;
        int r = (int) Math.ceil(radius);
        int cx = (int) Math.floor(center.x), cz = (int) Math.floor(center.z);
        for (int y = top; y >= plane && budget > 0; y--) {
            for (int dx = -r; dx <= r && budget > 0; dx++) {
                for (int dz = -r; dz <= r && budget > 0; dz++) {
                    if (dx * dx + dz * dz > radius * radius) continue;
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
                    budget--;
                    if (random.nextInt(40) == 0 && state.getFluidState().isEmpty()) {
                        FallingBlockEntity debris = FallingBlockEntity.fall(level, pos, state);
                        debris.setDeltaMovement(0, -1.2, 0);
                        debris.disableDrop();
                    } else {
                        level.removeBlock(pos, false);
                    }
                }
            }
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return de.jakob.lotm.entity.goals.NPCAI.worthy(entity, 60);
    }
}
