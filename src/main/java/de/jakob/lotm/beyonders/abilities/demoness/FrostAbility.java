package de.jakob.lotm.beyonders.abilities.demoness;

import de.jakob.lotm.entity.custom.projectiles.FrostSpearProjectileEntity;
import de.jakob.lotm.LOTMCraft;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.phys.AABB;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.common.Frostbite;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.entity.custom.projectiles.FxProjectileEntity;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.sounds.SoundEvents;

import com.google.common.util.concurrent.AtomicDouble;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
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

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class FrostAbility extends SelectableAbility {

    public FrostAbility(String id) {
        super(id, 1f, "freezing");
        optimalDistance = 10.0f;
        postsUsedAbilityEventManually = true;

        canBeImitated = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 2, 2, 3, 3, 3));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(625f, 250f, 187.5f, 90f, 70f, 50f, 37.5f, 25f, 10f, 10f));

        baseDamage = 14.6f;
        isHoldable(20 * 60 * 10, 4);
        hideHoldBar(4);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "demoness", 7
        ));
    }

    @Override
    protected float getSpiritualityCost() {
        return 7.5f;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.frost.shoot",
                "ability.lotmcraft.frost.freeze_area",
                "ability.lotmcraft.frost_manipulation.spear",
                "ability.lotmcraft.frost_manipulation.forest",
                "ability.lotmcraft.frost.ice_age"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        int count = sequence <= 3 ? 5 : sequence <= 4 ? 4 : sequence <= 6 ? 3 : 2;
        return java.util.Arrays.copyOf(all, count);
    }

    private static final Map<UUID, double[]> ICE_AGE = new HashMap<>();
    private static final Set<UUID> ICE_AGE_BROKEN = new HashSet<>();

    @Override
    public void onHolding(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 4 || AbilityUtil.getSeqWithArt(entity, this) > 3) return;
        UUID id = entity.getUUID();
        long now = level.getGameTime();
        double[] state = ICE_AGE.get(id);
        if (state == null || now - (long) state[1] > 5) {
            ICE_AGE_BROKEN.remove(id);
            state = new double[]{10, now, entity.getX(), entity.getY(), entity.getZ()};
            ICE_AGE.put(id, state);
            DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost.ice_age_start");
        }
        state[1] = now;
        if (ICE_AGE_BROKEN.contains(id)) return;
        if (!entity.hasInfiniteMaterials() && entity instanceof net.minecraft.world.entity.player.Player) {
            if (BeyonderData.getSpirituality(entity) < 120f) {
                ICE_AGE_BROKEN.add(id);
                DemonessUtil.msg(entity, DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost.ice_age_drained");
                return;
            }
            BeyonderData.reduceSpirituality(entity, 120f);
        }
        entity.teleportTo(state[2], state[3], state[4]);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        if (now % 20 != 0) return;
        state[0] = Math.min(3000, state[0] + 50);
        double radius = state[0];
        Vec3 center = new Vec3(state[2], state[3], state[4]);
        AABB box = new AABB(center, center).inflate(radius, 64, radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box, living -> living != entity && living.isAlive()
                && !de.jakob.lotm.util.helper.AllyUtil.areAllies(entity, living) && living.position().distanceToSqr(center.x, living.getY(), center.z) <= radius * radius)) {
            Frostbite.add(victim, 1);
            if (victim instanceof net.minecraft.server.level.ServerPlayer player) {
                level.sendParticles(player, ParticleTypes.SNOWFLAKE, true, player.getX(), player.getY() + 3, player.getZ(), 40, 6, 2, 6, 0.01);
                if (BeyonderData.isGriefingEnabled(entity)) {
                    BlockPos feet = player.blockPosition();
                    for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, -2, -6), feet.offset(6, 1, 6))) {
                        if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource() && level.getBlockState(pos.above()).isAir()) {
                            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
                        }
                    }
                }
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1, center.z, 60, 3, 2, 3, 0.05);
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            AbilityUtil.sendActionBar(player, net.minecraft.network.chat.Component.translatable("ability.lotmcraft.frost.ice_age_radius", (int) radius).withColor(DemonessUtil.FROST_COLOR));
        }
    }

    @Override
    public void onRelease(ServerLevel level, LivingEntity entity, int subIndex, int ticks, int holdTime) {
        if (subIndex != 4) return;
        ICE_AGE.remove(entity.getUUID());
        ICE_AGE_BROKEN.remove(entity.getUUID());
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onIceAgeHit(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && ICE_AGE.containsKey(event.getEntity().getUUID()) && ICE_AGE_BROKEN.add(event.getEntity().getUUID())) {
            DemonessUtil.msg(event.getEntity(), DemonessUtil.FROST_COLOR, "ability.lotmcraft.frost.ice_age_broken");
        }
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        switch (abilityIndex) {
            case 0 -> shoot(level, entity);
            case 1 -> freezeArea(level, entity);
            case 2 -> { if (level instanceof ServerLevel serverLevel) spear(serverLevel, entity); }
            case 3 -> { if (level instanceof ServerLevel serverLevel) forest(serverLevel, entity); }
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


            double ring = radius.get();
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, startPos, ring + .4)) {
                if (target.position().distanceTo(startPos) < ring - .4) continue;
                Frostbite.add(target, 1);
                if (seq <= 5) {
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().freeze(), 1.5f);
                }
            }

            boolean fullFreeze = seq <= 3;
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, startPos, radius.get())) {
                // Lower sequence = higher number (weaker). Non-beyonders count as weaker.
                boolean targetIsWeaker = BeyonderData.getSequence(target) > seq;
                int amplifier = (fullFreeze && targetIsWeaker) ? 10 : 1; // 10 = movement cancel, 1 = Slowness II
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, amplifier, false, false, false));
            }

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
                    for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, pos, 2.5f)) Frostbite.add(target, 1);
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

    private void spear(ServerLevel level, LivingEntity entity) {
        Vec3 startPos = VectorUtil.getRelativePosition(entity.getEyePosition().add(entity.getLookAngle().normalize()), entity.getLookAngle().normalize(), 0, random.nextDouble(1, 2.85f), random.nextDouble(-.1, .6));
        Vec3 direction = AbilityUtil.getTargetLocation(entity, AbilityUtil.PROJECTILE_AIM_DISTANCE, 1.4f).subtract(startPos).normalize();
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.GLASS_BREAK, entity.getSoundSource(), 1.0f, 1.0f);
        FrostSpearProjectileEntity spear = new FrostSpearProjectileEntity(level, entity, baseDamage, BeyonderData.isGriefingEnabled(entity));
        spear.setPos(startPos.x, startPos.y, startPos.z);
        spear.shoot(direction.x, direction.y, direction.z, 3f, 0);
        level.addFreshEntity(spear);
    }

    private void forest(ServerLevel level, LivingEntity entity) {
        Vec3 look = entity.getLookAngle().normalize();
        Vec3 start = entity.getEyePosition().add(look);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        for (int i = 0; i < 7; i++) {
            Vec3 direction = look.add(random.nextGaussian() * 0.12, random.nextGaussian() * 0.08, random.nextGaussian() * 0.12).normalize();
            FrostSpearProjectileEntity spear = new FrostSpearProjectileEntity(level, entity, baseDamage * 0.6, griefing).spiked();
            spear.setPos(start.x, start.y, start.z);
            spear.shoot(direction.x, direction.y, direction.z, 1.8f * multiplier(entity), 0);
            level.addFreshEntity(spear);
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, entity.getSoundSource(), 1.2f, 0.7f);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.hasTarget(entity)) return -1;
        if (NPCAI.within(entity, 6) && npcHasSub(entity, 1)) return 1;
        if (NPCAI.attack(entity, 40) && npcHasSub(entity, 2) && random.nextBoolean()) return 2;
        return NPCAI.attack(entity, 40) ? npcFirst(entity, 0) : -1;
    }
}
