package de.jakob.lotm.beyonders.abilities.mother.earth;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.mother.MotherUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public abstract class EarthTravelToggle extends ToggleAbility {
    private final Map<UUID, Long> startedAt = new HashMap<>();
    private final Map<UUID, Vec3> startPos = new HashMap<>();
    private final EarthTravel.Mode mode;

    protected EarthTravelToggle(String id, EarthTravel.Mode mode) {
        super(id);
        this.mode = mode;
        this.tickRate = 5;
        canBeUsedByNPC = false;
        canBeShared = false;
        canBeCopied = false;
        hasOptimalDistance = false;
    }

    protected abstract boolean canBegin(Player player);

    protected abstract float emergeDamage(LivingEntity entity);

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!level.isClientSide && !isActiveForEntity(entity)) {
            if (!(entity instanceof Player player) || EarthTravel.isTravelling(player) || !canBegin(player)) return;
        }
        super.onAbilityUse(level, entity);
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        startedAt.put(entity.getUUID(), level.getGameTime());
        startPos.put(entity.getUUID(), entity.position());
        FxHandler.play(serverLevel, mode == EarthTravel.Mode.UNDERGROUND ? "earth_sink" : "nature_merge", entity.position().add(0, 0.05, 0), 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.4f, 0.6f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.2f, 0.5f);
        MotherUtil.msg(entity, mode == EarthTravel.Mode.UNDERGROUND ? "ability.lotmcraft.underground_travel_ability.hint" : "ability.lotmcraft.become_one_with_nature_ability.hint");
        onBegin(serverLevel, entity);
    }

    protected void onBegin(ServerLevel level, LivingEntity entity) {
    }

    protected void onEnd(ServerLevel level, LivingEntity entity) {
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        long since = level.getGameTime() - startedAt.getOrDefault(entity.getUUID(), level.getGameTime());

        if (mode == EarthTravel.Mode.UNDERGROUND && since > 50 && !EarthTravel.submergedInSoil(level, player.getBoundingBox().deflate(0.05))) {
            cancel(serverLevel, entity);
            return;
        }
        if (mode == EarthTravel.Mode.UNDERGROUND) {
            // blind like a mole - vanilla blindness also holds under shader packs that ignore custom fog
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 30, 0, false, false, false));
        }

        if (since % 10 == 0) {
            BlockPos surface = surfaceAbove(level, entity.blockPosition());
            if (surface != null) {
                BlockState top = level.getBlockState(surface);
                Vec3 at = Vec3.atCenterOf(surface).add(0, 0.55, 0);
                FxHandler.play(serverLevel, mode == EarthTravel.Mode.UNDERGROUND ? "earth_trail" : "nature_trail", at, 1);
                serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, top), at.x, at.y, at.z, 8, 0.35, 0.05, 0.35, 0.05);
                level.playSound(null, surface, top.getSoundType().getHitSound(), SoundSource.PLAYERS, 0.6f, 0.6f);
            }
        }
    }

    @Nullable
    private static BlockPos surfaceAbove(Level level, BlockPos from) {
        BlockPos.MutableBlockPos cursor = from.mutable();
        for (int i = 0; i < 10; i++) {
            cursor.move(0, 1, 0);
            if (level.getBlockState(cursor).isAir()) {
                BlockPos below = cursor.below();
                return level.getBlockState(below).isAir() ? null : below.immutable();
            }
        }
        return null;
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        long since = level.getGameTime() - startedAt.getOrDefault(entity.getUUID(), level.getGameTime());
        Vec3 origin = startPos.getOrDefault(entity.getUUID(), entity.position());
        startedAt.remove(entity.getUUID());
        startPos.remove(entity.getUUID());
        onEnd(serverLevel, entity);
        if (mode == EarthTravel.Mode.UNDERGROUND) {
            var blindness = player.getEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
            if (blindness != null && blindness.getDuration() <= 30 && !blindness.isVisible()) player.removeEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
        }

        boolean inside = !level.noCollision(player, player.getBoundingBox().deflate(0.05));
        if (inside) {
            Vec3 spot = EarthTravel.findSurface(player, mode == EarthTravel.Mode.UNDERGROUND ? 12 : 20);
            if (spot == null) spot = origin;
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.teleportTo(spot.x, spot.y, spot.z);
        }
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;

        Vec3 at = player.position();
        FxHandler.play(serverLevel, mode == EarthTravel.Mode.UNDERGROUND ? "earth_emerge" : "nature_emerge", at.add(0, 0.05, 0), 1);
        BlockState ground = level.getBlockState(player.blockPosition().below());
        if (!ground.isAir())
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.3, at.z, 50, 0.9, 0.4, 0.9, 0.15);
        level.playSound(null, player.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.6f, 0.8f);

        if (since >= 20 && inside) {
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
            float damage = emergeDamage(entity);
            for (LivingEntity e : AbilityUtil.getNearbyEntities(entity, serverLevel, at, 3)) {
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.BEYONDER_GENERIC, entity), damage);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
                e.hurtMarked = true;
            }
        }
    }
}
