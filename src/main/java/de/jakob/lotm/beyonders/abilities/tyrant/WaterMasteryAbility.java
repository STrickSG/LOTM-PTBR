package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.data.Location;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.VectorUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.network.packets.toClient.LubricateZonePacket;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class WaterMasteryAbility extends SelectableAbility {
    private static final int CURTAIN_TICKS = 20 * 10;
    private static final double CURTAIN_DISTANCE = 2.5;
    private static final int BALL_TICKS = 20 * 15;
    private static final double BALL_RADIUS = 2.2;
    private static final int SLICK_TICKS = 20 * 10;
    private static final float SLICK_RADIUS = 6f;
    private static final double SLICK_GLIDE = 1.6;
    private static final double SLICK_MAX_SPEED = 0.8;
    private static final DustParticleOptions WATER_DUST = new DustParticleOptions(new Vector3f(30 / 255f, 140 / 255f, 255 / 255f), 1.2f);
    private static final DustParticleOptions SLICK_DUST = new DustParticleOptions(new Vector3f(170 / 255f, 220 / 255f, 255 / 255f), 1.0f);
    private static final List<Curtain> curtains = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Map<UUID, Long> waterBalls = new java.util.concurrent.ConcurrentHashMap<>();
    private static final List<Slick> slicks = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final List<Slick> clientSlicks = new java.util.concurrent.CopyOnWriteArrayList<>();

    private record Curtain(Level level, AABB box, long until) {
    }

    private record Slick(Level level, Vec3 center, float radius, long until, UUID owner) {
    }

    public WaterMasteryAbility(String id) {
        super(id, 5f, "water", "water_strong");
        optimalDistance = 8.0f;
        interactionRadius = 30;
        interactionCacheTicks = 20 * 30;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 800f, 500f, 480f, 380f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 2, 2, 3, 4, 4));

        baseDamage = 3f;
    }

    private final DustParticleOptions dust = new DustParticleOptions(
            new Vector3f(30 / 255f, 153 / 255f, 255 / 255f),
            20f
    );

    private static final HashSet<ActiveWaterWall> activeWaterWalls = new HashSet<>();
    private final HashSet<UUID> castingCorrosiveRain = new HashSet<>();

    public record ActiveWaterWall(Vec3 position, Vec3 perpendicular, UUID wallId, int halfWidth, int minY, int maxY) {}

    public static HashSet<ActiveWaterWall> getActiveWaterWalls() {
        return new HashSet<>(activeWaterWalls);
    }


    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "tyrant", 5
        ));
    }

    @Override
    public float getSpiritualityCost() {
        return 300;
    }

    @Override
    public String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.water_mastery.corrosive_rain",
                "ability.lotmcraft.water_mastery.water_curtain",
                "ability.lotmcraft.water_mastery.water_ball",
                "ability.lotmcraft.water_mastery.lubricate",
                "ability.lotmcraft.water_mastery.water_wall",
                "ability.lotmcraft.water_mastery.flooding",
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 4 ? all : Arrays.copyOf(all, 4);
    }

    @Override
    public void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(level.isClientSide)
            return;
        if(!(entity instanceof Player))
            abilityIndex = AbilityUtil.getSeqWithArt(entity, this) <= 4 ? 4 : 0;

        switch(abilityIndex) {
            case 0 -> corrosiveRain(level, entity);
            case 1 -> waterCurtain((ServerLevel) level, entity);
            case 2 -> waterBall((ServerLevel) level, entity);
            case 3 -> lubricate((ServerLevel) level, entity);
            case 4 -> waterWall((ServerLevel) level, entity);
            case 5 -> flood((ServerLevel) level, (Player) entity) ;
        }
    }

    private void waterCurtain(ServerLevel level, LivingEntity entity) {
        Direction facing = entity.getDirection();
        Vec3 forward = new Vec3(facing.getStepX(), 0, facing.getStepZ());
        Vec3 center = entity.position().add(forward.scale(CURTAIN_DISTANCE));
        double halfX = facing.getAxis() == Direction.Axis.X ? 0.35 : 1.5;
        double halfZ = facing.getAxis() == Direction.Axis.Z ? 0.35 : 1.5;
        AABB box = new AABB(center.x - halfX, center.y, center.z - halfZ, center.x + halfX, center.y + 3, center.z + halfZ);
        curtains.add(new Curtain(level, box, level.getGameTime() + CURTAIN_TICKS));
        ServerScheduler.scheduleDelayed(CURTAIN_TICKS, () -> {
            level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 1.0f, 1.2f);
        }, level);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, entity.getSoundSource(), 2.0f, 1.0f);
    }

    private void waterBall(ServerLevel level, LivingEntity entity) {
        waterBalls.put(entity.getUUID(), level.getGameTime() + BALL_TICKS);
        level.playSound(null, entity.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, entity.getSoundSource(), 1.5f, 1.0f);
    }

    private void lubricate(ServerLevel level, LivingEntity entity) {
        Vec3 center = entity.position();
        BlockPos feet = entity.blockPosition();
        for (int i = 0; i <= 6; i++) {
            BlockPos below = feet.below(i + 1);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                center = new Vec3(center.x, feet.getY() - i, center.z);
                break;
            }
        }
        slicks.add(new Slick(level, center, SLICK_RADIUS, level.getGameTime() + SLICK_TICKS, entity.getUUID()));
        PacketHandler.sendToNearbyPlayers(new LubricateZonePacket(center.x, center.y, center.z, SLICK_RADIUS, SLICK_TICKS, entity.getUUID()), level, center, 96);
        level.playSound(null, entity.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, entity.getSoundSource(), 1.5f, 0.8f);
    }

    private static void curtainParticles(ServerLevel level, AABB box) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 18; i++) {
            double x = box.minX + random.nextDouble() * (box.maxX - box.minX);
            double y = box.minY + random.nextDouble() * (box.maxY - box.minY);
            double z = box.minZ + random.nextDouble() * (box.maxZ - box.minZ);
            level.sendParticles(WATER_DUST, x, y, z, 1, 0, 0, 0, 0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.FALLING_WATER, x, box.maxY, z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.SPLASH, (box.minX + box.maxX) / 2, box.minY + 0.1, (box.minZ + box.maxZ) / 2, 6, (box.maxX - box.minX) / 2, 0, (box.maxZ - box.minZ) / 2, 0.05);
    }

    private static void ballParticles(ServerLevel level, Vec3 middle) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 26; i++) {
            double theta = random.nextDouble() * Math.PI * 2;
            double phi = Math.acos(random.nextDouble() * 2 - 1);
            double x = middle.x + Math.sin(phi) * Math.cos(theta) * BALL_RADIUS;
            double y = middle.y + Math.cos(phi) * BALL_RADIUS;
            double z = middle.z + Math.sin(phi) * Math.sin(theta) * BALL_RADIUS;
            level.sendParticles(WATER_DUST, x, y, z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.DRIPPING_WATER, middle.x, middle.y + BALL_RADIUS, middle.z, 2, BALL_RADIUS * 0.6, 0, BALL_RADIUS * 0.6, 0);
    }

    private static void slickParticles(ServerLevel level, Slick slick) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double r = slick.radius * Math.sqrt(random.nextDouble());
            double a = random.nextDouble() * Math.PI * 2;
            double x = slick.center.x + Math.cos(a) * r;
            double z = slick.center.z + Math.sin(a) * r;
            level.sendParticles(SLICK_DUST, x, slick.center.y + 0.05, z, 1, 0, 0, 0, 0);
            if (i % 4 == 0) level.sendParticles(ParticleTypes.SPLASH, x, slick.center.y + 0.1, z, 1, 0, 0, 0, 0);
        }
    }

    public static void addClientSlick(Vec3 center, float radius, long until, UUID owner) {
        clientSlicks.add(new Slick(null, center, radius, until, owner));
    }

    private static boolean onSlick(List<Slick> zones, LivingEntity entity, boolean checkLevel) {
        long now = entity.level().getGameTime();
        for (Slick slick : zones) {
            if (slick.until < now) {
                zones.remove(slick);
                continue;
            }
            if (checkLevel && slick.level != entity.level()) continue;
            if (entity.getUUID().equals(slick.owner)) continue;
            Vec3 offset = entity.position().subtract(slick.center);
            if (offset.horizontalDistanceSqr() <= slick.radius * slick.radius && Math.abs(offset.y) <= 2) return true;
        }
        return false;
    }

    private static void glide(LivingEntity entity) {
        if (!entity.onGround()) return;
        Vec3 motion = entity.getDeltaMovement();
        double x = motion.x * SLICK_GLIDE;
        double z = motion.z * SLICK_GLIDE;
        double speed = Math.sqrt(x * x + z * z);
        if (speed > SLICK_MAX_SPEED) {
            x *= SLICK_MAX_SPEED / speed;
            z *= SLICK_MAX_SPEED / speed;
        }
        entity.setDeltaMovement(x, motion.y, z);
    }

    private static boolean blockedByCurtain(Level level, Vec3 from, Vec3 to) {
        long now = level.getGameTime();
        for (Curtain curtain : curtains) {
            if (curtain.until < now) {
                curtains.remove(curtain);
                continue;
            }
            if (curtain.level == level && (curtain.box.contains(from) || curtain.box.clip(from, to).isPresent())) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        Vec3 from = event.getSource().getSourcePosition();
        if (from == null && event.getSource().getEntity() != null) from = event.getSource().getEntity().getEyePosition();
        if (from != null && !curtains.isEmpty() && blockedByCurtain(victim.level(), from, victim.position().add(0, victim.getBbHeight() / 2, 0))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (!curtains.isEmpty()) {
            for (Curtain curtain : curtains) {
                if (curtain.level != level) continue;
                if (curtain.until < now) {
                    curtains.remove(curtain);
                    continue;
                }
                for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, curtain.box.inflate(0.3))) {
                    level.sendParticles(ParticleTypes.SPLASH, projectile.getX(), projectile.getY(), projectile.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
                    projectile.discard();
                }
                if (now % 2 == 0) curtainParticles(level, curtain.box);
            }
        }
        if (!waterBalls.isEmpty()) {
            for (Map.Entry<UUID, Long> ball : waterBalls.entrySet()) {
                if (!(level.getEntity(ball.getKey()) instanceof LivingEntity owner)) continue;
                if (ball.getValue() < now || !owner.isAlive()) {
                    waterBalls.remove(ball.getKey());
                    continue;
                }
                owner.clearFire();
                owner.setAirSupply(owner.getMaxAirSupply());
                Vec3 middle = owner.position().add(0, owner.getBbHeight() / 2, 0);
                for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(BALL_RADIUS))) {
                    if (projectile.getOwner() == owner || projectile.position().distanceTo(middle) > BALL_RADIUS) continue;
                    level.sendParticles(ParticleTypes.SPLASH, projectile.getX(), projectile.getY(), projectile.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
                    projectile.discard();
                }
                if (now % 2 == 0) ballParticles(level, middle);
            }
        }
        if (!slicks.isEmpty()) {
            for (Slick slick : slicks) {
                if (slick.level != level) continue;
                if (slick.until < now) {
                    slicks.remove(slick);
                    continue;
                }
                if (now % 4 == 0) slickParticles(level, slick);
                LivingEntity owner = level.getEntity(slick.owner) instanceof LivingEntity living ? living : null;
                for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, new AABB(slick.center, slick.center).inflate(slick.radius, 2, slick.radius))) {
                    if (living instanceof Player || living.getUUID().equals(slick.owner)) continue;
                    if (owner != null && AllyUtil.areAllies(owner, living)) continue;
                    if (living.position().subtract(slick.center).horizontalDistanceSqr() > slick.radius * slick.radius) continue;
                    glide(living);
                    living.hurtMarked = true;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide || clientSlicks.isEmpty()) return;
        if (onSlick(clientSlicks, player, false)) glide(player);
    }

    private void corrosiveRain(Level level, LivingEntity entity) {
        if (level.isClientSide)
            return;

        if (castingCorrosiveRain.contains(entity.getUUID()))
            return;

        castingCorrosiveRain.add(entity.getUUID());

        Vec3 startPos = AbilityUtil.getTargetLocation(entity, 15, 2);
        Vec3 rainPos = startPos.add(0, 3, 0);

        BlockPos blockPos = BlockPos.containing(startPos);

        double offsetX = startPos.x - (blockPos.getX() + 0.5);
        double offsetY = startPos.y - (blockPos.getY() + 0.5);
        double offsetZ = startPos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("corrosive_rain", blockPos, offsetX, offsetY, offsetZ, 2, null, -1, false, true, null),
                (ServerLevel) level, startPos, 128
        );

        ServerScheduler.scheduleForDuration(0, 4, 20 * 15, () -> {
            level.playSound(null, rainPos.x, rainPos.y, rainPos.z, SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 2, 1);
        }, () -> castingCorrosiveRain.remove(entity.getUUID()), (ServerLevel) level);

        float damage = baseDamage/3;
        ServerScheduler.scheduleForDuration(0, 10, 20 * 15, () -> {
            AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 5, ModDamageTypes.WATER, damage, startPos, true, false, true, 0);
        }, (ServerLevel) level);
    }


    private void flood(ServerLevel level, Player player) {
        if(!BeyonderData.isGriefingEnabled(player)) {
            if(player instanceof ServerPlayer serverPlayer) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatable("lotmcraft.griefing_enabled_required").withColor(0x456bd6));
                serverPlayer.connection.send(packet);
            }
            return;
        }

        AtomicInteger waterLevel = new AtomicInteger(-3);
        Vec3 startPos = player.position();

        ParticleUtil.spawnParticles(level, dust, startPos, 1500, 25, 8, 25, 0);

        ServerScheduler.scheduleForDuration(0, 10, 10 * 14, () -> {
           AbilityUtil.getBlocksInCircle(level, new Vec3(startPos.x, startPos.y + waterLevel.get(), startPos.z), 80).forEach(b -> {
               BlockState state = level.getBlockState(b);
               if(state.getCollisionShape(level, b).isEmpty()) {
                   level.setBlockAndUpdate(b, Blocks.WATER.defaultBlockState());
               }
           });
          waterLevel.getAndIncrement();
        });
    }

    private void waterWall(ServerLevel level, LivingEntity entity) {
        Vec3 targetPos = AbilityUtil.getTargetLocation(entity, (int) (12* multiplier(entity)), 1.4f);

        Vec3 perpendicular = VectorUtil.getPerpendicularVector(entity.getLookAngle()).normalize();

        AtomicBoolean isFrozen = new AtomicBoolean(false);

        UUID wallId = UUID.randomUUID();
        ActiveWaterWall wallData = new ActiveWaterWall(targetPos, perpendicular, wallId, (int) (30), (int) (-2), (int) (17));
        activeWaterWalls.add(wallData);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);

        BlockPos pos2 = BlockPos.containing(targetPos);

        double offsetX = targetPos.x - (pos2.getX() + 0.5);
        double offsetY = targetPos.y - (pos2.getY() + 0.5) + 1.2;
        double offsetZ = targetPos.z - (pos2.getZ() + 0.5);

        Vec3 lookAngle = new Vec3(entity.getLookAngle().x, 0, entity.getLookAngle().z).normalize();
        Quaternionf rotation = new Quaternionf().rotateTo(
                new Vector3f(0, 0, 1),
                new Vector3f((float) lookAngle.x, (float) lookAngle.y, (float) lookAngle.z)
        );

        Vec3 anchor = targetPos.add(0, 1.2, 0);
        Quaternionf wallRotation = FxHandler.yawTowards(lookAngle);
        FxHandler.play(level, "water_wall_rise", anchor, 1.0, wallRotation);
        UUID wallFx = FxHandler.playCancellable(level, "water_wall", anchor, 1.0, wallRotation);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 3.0f, 0.5f);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.TRIDENT_RIPTIDE_3.value(), entity.getSoundSource(), 2.0f, 0.6f);

        double damage = baseDamage;

        ServerScheduler.scheduleForDuration(0, 7, (int) (20 * 30), () -> {
            if(random.nextInt(10) == 0)
                level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 2.0f, 1.0f);

            if(InteractionHandler.isInteractionPossible(new Location(targetPos, level), "freezing", entitySeq)) {
                isFrozen.set(true);
            }

            for(int i = -2; i < 17; i++) {
                for(int j = -36; j < 37; j++) {
                    Vec3 pos = targetPos.add(perpendicular.scale(j)).add(0, i, 0);

                    if(isFrozen.get() && BeyonderData.isGriefingEnabled(entity)) {
                        BlockPos blockPos = BlockPos.containing(pos);
                        if(level.getBlockState(blockPos).getCollisionShape(level, blockPos).isEmpty()) {
                            level.setBlockAndUpdate(blockPos, Blocks.ICE.defaultBlockState());
                        }
                    }

                    AbilityUtil.damageNearbyEntities(level, isFrozen.get() ? null : entity, 1.2f, damage, pos, true, false, false, 15);

                    for(LivingEntity target : AbilityUtil.getNearbyEntities(isFrozen.get() ? null : entity, level, pos, 1f)) {
                        Vec3 knockback = target.position().subtract(pos).normalize().add(0, .2, 0).scale(1.4f);
                        target.setDeltaMovement(knockback);
                    }
                }
            }
        }, () -> {
            activeWaterWalls.remove(wallData);
            FxHandler.cancel(level, wallFx);
            FxHandler.play(level, "water_wall_end", anchor, 1.0, wallRotation);
            level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 3.0f, 0.4f);
        }, level, () -> AbilityUtil.getTimeInArea(entity, new Location(targetPos, level)));
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.attack(entity, 12) && (NPCAI.inDanger(entity) || NPCAI.chance(entity, 0.3f)) ? npcFirst(entity, 4) : -1;
    }
}
