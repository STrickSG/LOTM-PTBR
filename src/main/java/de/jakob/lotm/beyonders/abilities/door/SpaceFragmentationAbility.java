package de.jakob.lotm.beyonders.abilities.door;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.ability_entities.TimeChangeEntity;
import de.jakob.lotm.entity.custom.ability_entities.door_pathway.BlinkAfterimageEntity;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class SpaceFragmentationAbility extends SelectableAbility {

    private static final int COPIES = 9;
    private static final int SHATTER_RADIUS = 15;
    private static final int SHATTER_TICKS = 20 * 10;

    public SpaceFragmentationAbility(String id) {
        super(id, 20);
        optimalDistance = 15.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6750f, 3600f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(5, 15));

        baseDamage = 24f;

        isHoldable(40,0);
        isHoldable(80,1);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("door", 1));
    }

    @Override
    protected float getSpiritualityCost() {
        return 3600;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.space_fragmentation.shatter_space",
                "ability.lotmcraft.space_fragmentation.starfall"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence <= 0) return getAllAbilityNames();
        return new String[]{"ability.lotmcraft.space_fragmentation.shatter_space"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (selectedAbility == 0) shatterSpace(serverLevel, entity, entity.position());
        else                      starfall(serverLevel, entity);
    }
// using this in position authority
    public void shatterSpace(ServerLevel level, LivingEntity entity, Vec3 center) {
        boolean griefing = BeyonderData.isGriefingEnabled(entity);

        List<BlinkAfterimageEntity> copies = new ArrayList<>();
        for (int i = 0; i < COPIES; i++) {
            double angle = Math.PI * 2 * i / COPIES;
            Vec3 pos = center.add(Math.cos(angle) * SHATTER_RADIUS, 1.25, Math.sin(angle) * SHATTER_RADIUS);
            BlinkAfterimageEntity copy = new BlinkAfterimageEntity(level, pos, entity, SHATTER_TICKS);
            float yaw = (float) Math.toDegrees(Math.atan2(center.z - pos.z, center.x - pos.x)) - 90f;
            copy.setYRot(yaw);
            copy.setYHeadRot(yaw);
            copy.setYBodyRot(yaw);
            copy.setNoGravity(true);
            level.addFreshEntity(copy);
            copies.add(copy);
        }

        TimeChangeEntity timeStop = new TimeChangeEntity(ModEntities.TIME_CHANGE.get(), level, SHATTER_TICKS, entity.getUUID(), SHATTER_RADIUS, 0.001f);
        timeStop.setPos(center);
        level.addFreshEntity(timeStop);

        UUID tear = FxHandler.playPersistent(level, "shatter_space", center, 1, null);
        Runnable sealSpace = () -> {
            FxHandler.cancel(level, tear);
            FxHandler.play(level, "shatter_space_end", center, 1);
            level.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.AMBIENT, 2f, 0.5f);
        };
        level.playSound(null, BlockPos.containing(center), SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 1.5f, 0.6f);

        float damage = baseDamage * 2.5f;
        BlockPos below = BlockPos.containing(entity.position().subtract(0, 1, 0));
        AtomicInteger tick = new AtomicInteger();
        UUID[] task = new UUID[1];
        task[0] = ServerScheduler.scheduleForDuration(0, 1, SHATTER_TICKS, () -> {
            int t = tick.incrementAndGet();

            if (copies.stream().filter(LivingEntity::isAlive).count() < (COPIES + 1) / 2) {
                copies.forEach(LivingEntity::discard);
                timeStop.discard();
                sealSpace.run();
                ServerScheduler.cancel(task[0]);
                return;
            }

            if (t % 10 == 0) {
                AbilityUtil.damageNearbyEntities(level, entity, SHATTER_RADIUS, ModDamageTypes.SPACE_DESTRUCTION, damage, center, true, false);
                level.playSound(null, BlockPos.containing(center), SoundEvents.WITHER_SHOOT, SoundSource.AMBIENT, 1.2f, 0.6f + random.nextFloat() * 0.4f);
            }

            AABB ring = new AABB(center, center).inflate(SHATTER_RADIUS + 10);
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, ring)) {
                if (living == entity || copies.contains(living) || !AbilityUtil.mayTarget(entity, living)) continue;
                Vec3 toCenter = center.subtract(living.position());
                double dist = toCenter.length();
                if (dist <= SHATTER_RADIUS || dist > SHATTER_RADIUS + 10) continue;
                living.setDeltaMovement(living.getDeltaMovement().add(toCenter.normalize().scale(0.12)));
                living.hurtMarked = true;
            }

            if (griefing && t % 10 == 0) {
                AbilityUtil.getBlocksInSphereRadius(level, center, SHATTER_RADIUS - 1, true, true, false).forEach(pos -> {
                    if (random.nextInt(30) == 0
                            && !pos.equals(below)
                            && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                });
            }
        }, sealSpace, level);
    }

    private void starfall(ServerLevel level, LivingEntity entity) {
        Vec3 targetLoc =  AbilityUtil.getTargetLocation(entity, (int) (35*multiplier(entity)), 2);

        // The space_fragmentation FX is built with its origin on the ground (the cracks lie 0.2 above it, the planets
        // 16.5). The target is often a mob's body centre, so anchor the visual on the surface below it; damage and
        // grief keep using targetLoc.
        Vec3 fxLoc = groundBelow(level, targetLoc, 6);
        BlockPos blockPos = BlockPos.containing(fxLoc);

        double offsetX = fxLoc.x - (blockPos.getX() + 0.5);
        double offsetY = fxLoc.y - (blockPos.getY() + 0.5);
        double offsetZ = fxLoc.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("space_fragmentation", blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                level, targetLoc, 128
        );

        final int BLOW_TICK = 160;
        final int GRIEF_START = 60;
        final int PHASE2_END = 100;

        float blowDamage = baseDamage * 10;
        float tickDamage = baseDamage;

        AtomicInteger tick = new AtomicInteger(0);
        ServerScheduler.scheduleForDuration(0, 1, BLOW_TICK + 1, () -> {
            int t = tick.get();
            float progress = Math.min(t / (float) BLOW_TICK, 1f);

            if (t == BLOW_TICK) {
                AbilityUtil.damageNearbyEntities(level, entity, 40,
                        blowDamage, targetLoc, true, true);

                if (BeyonderData.isGriefingEnabled(entity)) {
                    blast(level, targetLoc, BlockPos.containing(entity.position().subtract(0, 1, 0)));
                }
                tick.getAndIncrement();
                return;
            }

            if (t % 20 == 0) {
                double dmgRadius = 8 + progress * 22;
                AbilityUtil.damageNearbyEntities(level, entity, dmgRadius,
                        tickDamage, targetLoc, true, true);
            }

            AABB box = new AABB(targetLoc, targetLoc).inflate(40);
            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (living == entity) continue;
                Vec3 toCenter = targetLoc.subtract(living.position());
                double dist = toCenter.length();
                if (dist < 1.5 || dist > 40) continue;

                double strength = 0.10 + 0.05 * progress;       // moderate, slightly stronger over time
                Vec3 motion = living.getDeltaMovement().add(toCenter.normalize().scale(strength));
                if (motion.length() > 0.7) motion = motion.normalize().scale(0.7); // cap speed
                living.setDeltaMovement(motion);
                living.hurtMarked = true;
            }

            if (t >= GRIEF_START && BeyonderData.isGriefingEnabled(entity)) {
                float radius;
                if (t < PHASE2_END) {
                    radius = 3 + 3 * (t - GRIEF_START) / (float) (PHASE2_END - GRIEF_START);
                } else {
                    radius = 7 + 2 * (t - PHASE2_END) / (float) (BLOW_TICK - PHASE2_END);
                }

                AbilityUtil.getBlocksInSphereRadius(level, targetLoc, radius, true, true, false).forEach(pos -> {
                    if (level.random.nextFloat() < 0.3f
                            && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0
                            && !pos.getCenter().equals(BlockPos.containing(entity.position().subtract(0, 1, 0)).getCenter())) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                });
            }

            tick.getAndIncrement();
        }, null, level);
    }

    private static void blast(ServerLevel level, Vec3 center, BlockPos keep) {
        List<BlockPos> blocks = new ArrayList<>(AbilityUtil.getBlocksInSphereRadius(level, center, 37, true, true, false));
        blocks.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(center)));
        int waves = 8;
        int size = (blocks.size() + waves - 1) / waves;
        for (int wave = 0; wave < waves; wave++) {
            int from = wave * size;
            if (from >= blocks.size()) break;

            List<BlockPos> part = blocks.subList(from, Math.min(from + size, blocks.size()));
            ServerScheduler.scheduleDelayed(wave, () -> {
                for (BlockPos pos : part) {
                    if (pos.equals(keep)) continue;
                    double distance = pos.distToCenterSqr(center);
                    if (distance > 32 * 32 && level.random.nextFloat() >= 0.75f) continue;
                    if (level.getBlockState(pos).isAir()) continue;
                    if (level.getBlockState(pos).getDestroySpeed(level, pos) < 0) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), distance < 30 * 30 ? 2 : 3);
                }
            }, level);
        }
    }

    private static Vec3 groundBelow(ServerLevel level, Vec3 pos, int maxDrop) {
        BlockPos.MutableBlockPos p = BlockPos.containing(pos).mutable();
        for (int i = 0; i < 3 && !level.getBlockState(p).getCollisionShape(level, p).isEmpty(); i++) p.move(Direction.UP);
        for (int i = 0; i <= maxDrop; i++) {
            BlockPos below = p.below();
            VoxelShape shape = level.getBlockState(below).getCollisionShape(level, below);
            if (!shape.isEmpty()) return new Vec3(pos.x, below.getY() + shape.max(Direction.Axis.Y), pos.z);
            p.move(Direction.DOWN);
        }
        return pos.add(0, .25, 0);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.worthy(entity)) return -1;
        if (NPCAI.within(entity, 10)) return npcPick(entity, 0, 1);
        return NPCAI.attack(entity, 35) ? npcFirst(entity, 1, 0) : -1;
    }
}
