package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.BigMoonEntity;
import de.jakob.lotm.entity.custom.ability_entities.BigSunEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.GiantLightningEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.FireEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

public class WrathOfNatureAbility extends SelectableAbility {
    public WrathOfNatureAbility(String id) {
        super(id, 3);
        optimalDistance = 12.0f;
        postsUsedAbilityEventManually = true;
        canBeShared = false;
        canBeImitated = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1350f));

        baseDamage = 1; //needed to hook into multiplier only
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 1000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.wrath_of_nature.lightning",
                "ability.lotmcraft.wrath_of_nature.fire",
                "ability.lotmcraft.wrath_of_nature.moon",
                "ability.lotmcraft.wrath_of_nature.sun",
                "ability.lotmcraft.wrath_of_nature.ice"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        switch (selectedAbility) {
            case 0 -> lightning(level, entity);
            case 1 -> fire(level, entity);
            case 2 -> moon(level, entity);
            case 3 -> sun(level, entity);
            case 4 -> ice(level, entity);
        }
    }

    private void sun(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.getEntitiesOfClass(BigSunEntity.class, entity.getBoundingBox().inflate(100)).isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.wrath_of_nature.sun_on_cooldown").withColor(0xF44336));
            return;
        }
        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.5f, true);
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, targetPos, entity, this, new String[]{"burning"}, 25, 20 * 15));
        BigSunEntity sun = new BigSunEntity(serverLevel, baseDamage * 3, BeyonderData.isGriefingEnabled(entity), entity.getUUID(), 20 * 15);
        sun.setPos(targetPos.x, targetPos.y + 25, targetPos.z);
        serverLevel.addFreshEntity(sun);
    }

    private void ice(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Vec3 center = entity.position();
        double radius = 40;
        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, center, entity, this, new String[]{"freezing"}, (int) radius, 20 * 8));
        float damage = baseDamage * 3;
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 3f, 0.4f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.8f, 0.5f);

        ServerScheduler.scheduleForDuration(0, 10, 20 * 6, () -> {
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, serverLevel, center, radius)) {
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4, false, false, true), entity);
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 2, false, false, true), entity);
                target.clearFire();
                target.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.NATURE_WRATH, entity), damage);
            }
            RandomSource random = serverLevel.getRandom();
            for (int i = 0; i < 60; i++) {
                double angle = random.nextDouble() * Math.PI * 2, dist = Math.sqrt(random.nextDouble()) * radius;
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, center.x + Math.cos(angle) * dist, center.y + 1 + random.nextDouble() * 8,
                        center.z + Math.sin(angle) * dist, 1, 0.2, 0.2, 0.2, 0.02);
            }
        }, serverLevel);

        if (!BeyonderData.isGriefingEnabled(entity)) return;
        int reach = (int) (radius * 0.75);
        BlockPos origin = BlockPos.containing(center);
        List<BlockPos> columns = new ArrayList<>();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                if (dx * dx + dz * dz <= reach * reach) columns.add(origin.offset(dx, 0, dz));
        columns.sort(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
        int waves = 20, perWave = Math.max(1, (int) Math.ceil(columns.size() / (double) waves));
        for (int w = 0; w < waves; w++) {
            int from = w * perWave, to = Math.min(columns.size(), from + perWave);
            if (from >= to) break;
            List<BlockPos> wave = columns.subList(from, to);
            ServerScheduler.scheduleDelayed(w, () -> {
                for (BlockPos column : wave) {
                    BlockPos top = serverLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
                    if (Math.abs(top.getY() - origin.getY()) > 12) continue;
                    BlockPos below = top.below();
                    BlockState ground = serverLevel.getBlockState(below);
                    if (ground.is(Blocks.WATER) && ground.getFluidState().isSource()) {
                        serverLevel.setBlockAndUpdate(below, Blocks.ICE.defaultBlockState());
                    } else if (serverLevel.getBlockState(top).isAir() && Blocks.SNOW.defaultBlockState().canSurvive(serverLevel, top)) {
                        serverLevel.setBlockAndUpdate(top, Blocks.SNOW.defaultBlockState());
                    }
                }
            }, serverLevel);
        }
    }

    private void moon(Level level, LivingEntity entity) {
        if(!(level instanceof ServerLevel serverLevel)) {
            return;
        }


        if(!serverLevel.getEntitiesOfClass(BigMoonEntity.class, entity.getBoundingBox().inflate(100)).isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.wrath_of_nature.moon_on_cooldown").withColor(0xF44336));
            return;
        }

        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, baseDistance, 1.5f, true);

        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, targetPos, entity, this, new String[]{"explosion"}, 25, 20 * 30));

        float damage = baseDamage * 3;

        BigMoonEntity moonEntity = new BigMoonEntity(serverLevel, damage, BeyonderData.isGriefingEnabled(entity), entity.getUUID(), 20 * 20);
        moonEntity.setPos(targetPos.x, targetPos.y + 25, targetPos.z);
        serverLevel.addFreshEntity(moonEntity);
    }

    private void fire(Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            Vec3 center = entity.position();

            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, center, entity, this, new String[]{"burning"}, 55, 20 * 15));

            double multiplier = multiplier(entity);
            float damage = baseDamage * 40;
            // Affect entities
            ServerScheduler.scheduleForDuration(0, 4, 20 * 5, () -> {
                AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 55, ModDamageTypes.FIRE, damage, center, true, false, 20 * 8);
            });

            List<BlockPos> affectedBlocks = AbilityUtil.getBlocksInEllipsoid((ServerLevel) level, center, 45, 18, true, false, true)
                    .stream().filter(blockPos -> !level.getBlockState(blockPos).isAir()).map(BlockPos::above).toList();

            // Sort blocks by distance from center for spreading effect
            List<BlockPos> sortedBlocks = affectedBlocks.stream()
                    .sorted(Comparator.comparingDouble(pos -> pos.distSqr(BlockPos.containing(center))))
                    .toList();

            // Group blocks into waves based on distance
            int currentIndex = 0;
            int waveNumber = 0;

            while (currentIndex < sortedBlocks.size()) {
                // Calculate wave size - increases as we go outward
                int waveSize = Math.min(1 + (waveNumber * 2), sortedBlocks.size() - currentIndex);

                // Get blocks for this wave
                List<BlockPos> waveBlocks = new ArrayList<>(sortedBlocks.subList(currentIndex, currentIndex + waveSize));

                // Schedule this wave to turn black
                int delay = waveNumber; // 1 tick per wave
                final int currentWave = waveNumber;

                ServerScheduler.scheduleDelayed(delay, () -> {
                    // Send packet to all players in the level
                    FireEffectPacket packet = new FireEffectPacket(waveBlocks, false, currentWave);
                    PacketHandler.sendToAllPlayersInSameLevel(packet, (ServerLevel) level);
                }, (ServerLevel) level);

                currentIndex += waveSize;
                waveNumber++;
            }

            // Calculate total spread time based on number of waves
            int totalSpreadTime = waveNumber;

            int restorationTime = (20 * 10) + totalSpreadTime;

            ServerScheduler.scheduleDelayed(restorationTime, () -> {
                // Send restoration packet to clients
                FireEffectPacket packet = new FireEffectPacket(sortedBlocks, true, 0);
                PacketHandler.sendToAllPlayersInSameLevel(packet, (ServerLevel) level);

                // Force block updates server-side to ensure sync
                sortedBlocks.forEach(b -> {
                    level.sendBlockUpdated(b, level.getBlockState(b), level.getBlockState(b), Block.UPDATE_ALL);
                });
            }, (ServerLevel) level);
        }
    }

    private void lightning(Level level, LivingEntity entity) {
        Vec3 targetLocFinak = AbilityUtil.getTargetLocation(entity, 70, 2, true);
        double multiplier = (int) Math.max(multiplier(entity)/2,1);

        if(!level.isClientSide)
            NeoForge.EVENT_BUS.post(new AbilityUsedEvent((ServerLevel) level, targetLocFinak, entity, this, new String[]{"explosion"}, 50, 20 * 4));

        float damage = baseDamage * 25;

        ServerScheduler.scheduleForDuration(0, 20, 20 * 4, () -> {
            Vec3 targetLoc = new Vec3(targetLocFinak.x, targetLocFinak.y, targetLocFinak.z);
            for(int i = 0; i < 35; i++) {
                BlockState state = level.getBlockState(BlockPos.containing(targetLoc.subtract(0, 1, 0)));
                if(state.getCollisionShape(level, BlockPos.containing(targetLoc)).isEmpty())
                    targetLoc = targetLoc.subtract(0, 1, 0);
            }

            // the bolt itself only hurts what it touches directly, so the strike carries its own wide blast
            GiantLightningEntity lightning = new GiantLightningEntity(level, entity, targetLoc, 50, 6, damage * 0.25f, BeyonderData.isGriefingEnabled(entity), 0, 200, 0x6522a8);
            level.addFreshEntity(lightning);

            if (level instanceof ServerLevel serverLevel) {
                Vec3 impact = targetLoc;
                ServerScheduler.scheduleDelayed(3, () -> AbilityUtil.damageNearbyEntities(serverLevel, entity, LIGHTNING_RADIUS,
                        ModDamageTypes.LIGHTNING, damage, impact, true, true, true, 0), serverLevel);
            }
        });
    }

    private static final double LIGHTNING_RADIUS = 14;

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        if (!NPCAI.worthy(entity)) return npcFirst(entity, 0);
        return npcPick(entity, 0, 1, 2, 3, 4);
    }
}
