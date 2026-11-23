package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.sounds.SoundEvents;

import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.projectiles.FrostSpearProjectileEntity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

//TODO: Add snow/ice when griefing is enabled
public class FrostAbility extends SelectableAbility {

    public FrostAbility(String id) {
        super(id, 1f, "freezing");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 750f, 360f, 280f, 200f, 150f, 100f, 40f, 40f));

        baseDamage = 7f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "demoness", 7
        ));
    }

    @Override
    protected float getSpiritualityCost() {
        return 30;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.frost.shoot",
                "ability.lotmcraft.frost.spear",
                "ability.lotmcraft.frost.freeze_area"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch (abilityIndex) {
            case 0 -> shoot(level, entity);
            case 1 -> spear(level, entity);
            case 2 -> freezeArea(level, entity);
        }
    }

    private void freezeArea(Level level, LivingEntity entity) {
        if (level.isClientSide)
            return;

        Vec3 startPos = entity.position();
        level.playSound(null, startPos.x, startPos.y, startPos.z, Blocks.ICE.getSoundType(Blocks.ICE.defaultBlockState(), level, BlockPos.containing(startPos.x, startPos.y, startPos.z), null).getBreakSound(), entity.getSoundSource(), 1.0f, 1.0f);

        UUID frostFx = FxHandler.playCancellable((ServerLevel) level, "frost_freeze_area", startPos, 1.0);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_HURT_FREEZE, entity.getSoundSource(), 1.5f, 0.6f);

        AtomicDouble radius = new AtomicDouble(.5);
        float damage = baseDamage;

        final UUID[] taskIdHolder = new UUID[1];
        taskIdHolder[0] = ServerScheduler.scheduleForDuration(0, 2, 20 * 3, () -> {
            Location freezeLoc = new Location(startPos, level);
            int seq = AbilityUtil.getSeqWithArt(entity, this);

            if (InteractionHandler.isInteractionPossible(freezeLoc, "burning", seq)) {
                if (taskIdHolder[0] != null) ServerScheduler.cancel(taskIdHolder[0]);
                FxHandler.cancel((ServerLevel) level, frostFx);
                return;
            }


            AbilityUtil.damageNearbyEntities((ServerLevel) level,
                    entity, radius.get() - .4,
                    radius.get() + .4,
                    damage, startPos,
                    true, false, true, 0, 0,
                    ModDamageTypes.source(level, ModDamageTypes.WATER, entity));

            AbilityUtil.addPotionEffectToNearbyEntities((ServerLevel) level, entity, radius.get(), startPos, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 10, false, false, false));

            if (BeyonderData.isGriefingEnabled(entity)) {
                AbilityUtil.getBlocksInCircleOutline((ServerLevel) level, startPos, radius.get(), 100).forEach(b -> {
                    if (level.getBlockState(b).getDestroySpeed(level, b) < 0)
                        return;
                    if (!level.getBlockState(b).isAir())
                        level.setBlockAndUpdate(b, Blocks.PACKED_ICE.defaultBlockState());
                });
                AbilityUtil.getBlocksInCircleOutline((ServerLevel) level, startPos.add(0, 1, 0), radius.get(), 100).forEach(b -> {
                    if (level.getBlockState(b).getDestroySpeed(level, b) < 0)
                        return;
                    if (!level.getBlockState(b).isAir())
                        level.setBlockAndUpdate(b, Blocks.PACKED_ICE.defaultBlockState());
                });
                AbilityUtil.getBlocksInCircleOutline((ServerLevel) level, startPos.subtract(0, 1, 0), radius.get(), 100).forEach(b -> {
                    if (level.getBlockState(b).getDestroySpeed(level, b) < 0)
                        return;
                    if (!level.getBlockState(b).isAir())
                        level.setBlockAndUpdate(b, Blocks.PACKED_ICE.defaultBlockState());
                });
                AbilityUtil.getBlocksInCircleOutline((ServerLevel) level, startPos.subtract(0, 2, 0), radius.get(), 100).forEach(b -> {
                    if (level.getBlockState(b).getDestroySpeed(level, b) < 0)
                        return;
                    if (!level.getBlockState(b).isAir())
                        level.setBlockAndUpdate(b, Blocks.PACKED_ICE.defaultBlockState());
                });
            }

            radius.addAndGet(.5);
        }, null, (ServerLevel) level, () -> AbilityUtil.getTimeInArea(entity, new Location(entity.position(), level)));

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, startPos, entity, this, interactionFlags, 20, 20 * 3));
    }

    private void spear(Level level, LivingEntity entity) {
        if (level.isClientSide)
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, Blocks.ICE.getSoundType(Blocks.ICE.defaultBlockState(), level, BlockPos.containing(startPos.x, startPos.y, startPos.z), null).getBreakSound(), entity.getSoundSource(), 1.0f, 1.0f);

        FrostSpearProjectileEntity spear = new FrostSpearProjectileEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity));
        spear.setPos(startPos.x, startPos.y, startPos.z); // Set initial position
        spear.shoot(direction.x, direction.y, direction.z, 2f * multiplier(entity), 0);
        level.addFreshEntity(spear);
    }


    private void shoot(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel))
            return;

        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(-.65, .65), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();

        level.playSound(null, startPos.x, startPos.y, startPos.z, Blocks.ICE.getSoundType(Blocks.ICE.defaultBlockState(), level, BlockPos.containing(startPos.x, startPos.y, startPos.z), null).getBreakSound(), SoundSource.BLOCKS, 1.0f, 1.4f);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.8f, 1.6f);

        float damage = baseDamage;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);

        FxProjectileEntity shard = new FxProjectileEntity(level, entity, startPos, direction.scale(1.4), "frost_shard", 1.0f)
                .impact("frost_shard_hit", 1.0)
                .maxAge(20 * 4)
                .onEntityHit(pos -> {
                    if (!AbilityUtil.damageNearbyEntities(serverLevel, entity, 2.5f, damage, pos, true, false, true,
                            0, ModDamageTypes.source(level, ModDamageTypes.WATER, entity)))
                        return false;
                    AbilityUtil.addPotionEffectToNearbyEntities(serverLevel, entity, 2.5f, pos, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 3, 5, false, false, false));
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.5f);
                    return true;
                })
                .onBlockHit(hit -> {
                    BlockPos pos = hit.getBlockPos();
                    level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8f, 1.5f);
                    if (griefing && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0)
                        level.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
                });
        level.addFreshEntity(shard);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 6) && npcHasSub(entity, 2)) return 2;
        return NPCAI.attack(entity, 40) ? npcPick(entity, 0, 1) : -1;
    }
}
