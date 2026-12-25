package de.jakob.lotm.beyonders.abilities.tyrant;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.core.interaction.InteractionHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.RageHandler;
import de.jakob.lotm.beyonders.abilities.tyrant.handler.TyrantWater;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.WrathPassiveAbility;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.custom.ability_entities.tyrant_pathway.LightningEntity;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
    private static final int CURTAIN_HALF_WIDTH = 2;
    private static final int CURTAIN_HEIGHT = 4;
    private static final int GREAT_CURTAIN_HALF_WIDTH = 4;
    private static final int GREAT_CURTAIN_HEIGHT = 6;
    private static final int WAVE_TICKS = 20 * 10;
    private static final int WAVE_INTERVAL = 2;
    private static final double WAVE_RADIUS = 32;
    private static final double WAVE_PUSH = 0.18;
    private static final double WAVE_MAX_SPEED = 0.9;
    private static final int WAVE_SPEED_AMPLIFIER = 2;
    private static final double DROPLET_RANGE = 40;
    private static final double DROPLET_RADIUS = 16;
    private static final int DROPLET_BUILDUP = 80;
    private static final double DROPLET_BLAST = 3;
    private static final float DROPLET_FACTOR = 1.5f;
    private static final int DROPLET_MAX_STACK = 60;
    private static final int DROPLET_MAX_BLOCKS = 4096;
    private static final int DROPLET_VISUALS = 40;
    private static final double DESICCATE_RANGE = 30;
    private static final float DESICCATE_FACTOR = 4f;
    private static final int DESICCATE_WITHER = 100;
    private static final int DESICCATE_FOOD = 8;
    private static final int BALL_TICKS = 20 * 15;
    private static final double BALL_RADIUS = 2.2;
    private static final double BALL_GROWTH = 1.75;
    private static final float BALL_GROW_CHANCE = 0.2f;
    private static final float BALL_DAMAGE = 0.5f;
    private static final int BALL_INTERVAL = 20;
    private static final int SLICK_TICKS = 20 * 15;
    private static final float SLICK_RADIUS = 12f;
    private static final double RAIN_RADIUS = 5;
    private static final int RAIN_LIGHTNING_INTERVAL = 100;
    private static final float RAIN_LIGHTNING_CHANCE = 0.1f;
    private static final float RAIN_LIGHTNING_DAMAGE = 1.5f;
    private static final int LIGHTNING_COLOR = 0x11A8DD;
    private static final float WATER_DISCOUNT = 0.5f;
    private static final double SLICK_GLIDE = 1.6;
    private static final double SLICK_MAX_SPEED = 0.8;
    private static final DustParticleOptions WATER_DUST = new DustParticleOptions(new Vector3f(30 / 255f, 140 / 255f, 255 / 255f), 1.2f);
    private static final DustParticleOptions SLICK_DUST = new DustParticleOptions(new Vector3f(170 / 255f, 220 / 255f, 255 / 255f), 1.0f);
    private static final List<Curtain> curtains = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Map<UUID, Ball> waterBalls = new java.util.concurrent.ConcurrentHashMap<>();
    private static final List<Slick> slicks = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final List<Snare> snares = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final List<Slick> clientSlicks = new java.util.concurrent.CopyOnWriteArrayList<>();

    private record Ball(long until, double radius, float damage) {
    }

    private record Curtain(Level level, AABB box, long until) {
    }

    private record Slick(Level level, Vec3 center, float radius, long until, UUID owner) {
    }

    private record Snare(Level level, UUID target, UUID owner, long until, double radius, float damage) {
    }

    public WaterMasteryAbility(String id) {
        super(id, 5f, "water", "water_strong");
        optimalDistance = 8.0f;
        interactionRadius = 30;
        interactionCacheTicks = 20 * 30;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 670f, 330f, 260f, 130f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 2, 2, 3, 4, 4));

        baseDamage = 5.3f;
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
        return 130;
    }

    @Override
    public float getInflatedSpiritualityCost(LivingEntity entity, ServerLevel level, int seq) {
        float cost = super.getInflatedSpiritualityCost(entity, level, seq);
        return TyrantWater.nearWater(level, entity) ? cost * WATER_DISCOUNT : cost;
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
                "ability.lotmcraft.water_mastery.wave_manipulation",
                "ability.lotmcraft.water_mastery.destructive_droplet",
                "ability.lotmcraft.water_mastery.desiccate",
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 3 ? all : sequence <= 4 ? Arrays.copyOf(all, 7) : Arrays.copyOf(all, 4);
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
            case 6 -> waveManipulation((ServerLevel) level, entity);
            case 7 -> destructiveDroplet((ServerLevel) level, entity);
            case 8 -> desiccate((ServerLevel) level, entity);
        }
    }

    private void waveManipulation(ServerLevel level, LivingEntity entity) {
        Vec3[] last = {entity.position()};
        ServerScheduler.scheduleForDuration(0, WAVE_INTERVAL, WAVE_TICKS, () -> {
            if (!entity.isAlive() || entity.level() != level) return;
            Vec3 look = entity.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1.0E-4) return;
            Vec3 direction = look.normalize();
            Vec3 moved = entity.position().subtract(last[0]).multiply(1, 0, 1);
            last[0] = entity.position();
            if (moved.lengthSqr() > 1.0E-4 && moved.normalize().dot(direction) > 0.5) entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12, WAVE_SPEED_AMPLIFIER, false, false, true));
            for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, entity.position(), WAVE_RADIUS, true, true)) {
                if (!TyrantWater.inWater(target) && !onWater(level, target)) continue;
                Vec3 motion = target.getDeltaMovement();
                Vec3 horizontal = motion.multiply(1, 0, 1).add(direction.scale(WAVE_PUSH));
                if (horizontal.length() > WAVE_MAX_SPEED) horizontal = horizontal.normalize().scale(WAVE_MAX_SPEED);
                target.setDeltaMovement(horizontal.x, motion.y, horizontal.z);
                target.hurtMarked = true;
                if (random.nextInt(4) == 0) level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 0.2, target.getZ(), 6, 0.4, 0.1, 0.4, 0.1);
            }
        }, level);
        level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), entity.getSoundSource(), 1.5f, 0.8f);
        level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 2.0f, 0.6f);
    }

    private void destructiveDroplet(ServerLevel level, LivingEntity entity) {
        Vec3 center = AbilityUtil.getTargetLocation(entity, 40, 2);
        List<Vec3> sources = new ArrayList<>(TyrantWater.sourcesNear(level, center, DROPLET_RADIUS, 2));
        List<BlockPos> waterBlocks = new ArrayList<>();
        BlockPos origin = BlockPos.containing(center);
        int r = (int) DROPLET_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (waterBlocks.size() >= DROPLET_MAX_BLOCKS) break;
            if (pos.distSqr(origin) > DROPLET_RADIUS * DROPLET_RADIUS || !level.getFluidState(pos).is(FluidTags.WATER)) continue;
            waterBlocks.add(pos.immutable());
            sources.add(Vec3.atCenterOf(pos));
        }
        AABB area = new AABB(center, center).inflate(DROPLET_RADIUS);
        for (Curtain curtain : curtains) {
            if (curtain.level != level || !curtain.box.intersects(area)) continue;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(curtain.box.minX, curtain.box.minY, curtain.box.minZ), BlockPos.containing(curtain.box.maxX - 0.01, curtain.box.maxY - 0.01, curtain.box.maxZ - 0.01))) {
                sources.add(Vec3.atCenterOf(pos));
            }
        }
        for (Map.Entry<UUID, Ball> entry : waterBalls.entrySet()) {
            if (level.getEntity(entry.getKey()) instanceof LivingEntity holder && holder.position().distanceToSqr(center) <= DROPLET_RADIUS * DROPLET_RADIUS) {
                sources.addAll(spherePoints(holder.position().add(0, holder.getBbHeight() / 2, 0), entry.getValue().radius));
            }
        }
        for (Snare snare : snares) {
            if (snare.level == level && level.getEntity(snare.target) instanceof LivingEntity holder && holder.position().distanceToSqr(center) <= DROPLET_RADIUS * DROPLET_RADIUS) {
                sources.addAll(spherePoints(holder.position().add(0, holder.getBbHeight() / 2, 0), snare.radius));
            }
        }
        if (sources.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.water_mastery.no_water").withColor(0x456bd6));
            return;
        }

        float damage = baseDamage * DROPLET_FACTOR;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        List<Vec3> glowing = new ArrayList<>(sources);
        Collections.shuffle(glowing);
        List<Vec3> shown = glowing.subList(0, Math.min(glowing.size(), 120));
        int[] tick = {0};
        ServerScheduler.scheduleForDuration(0, 4, DROPLET_BUILDUP, () -> {
            tick[0] += 4;
            float progress = tick[0] / (float) DROPLET_BUILDUP;
            for (Vec3 point : shown) {
                if (random.nextFloat() > 0.25f + progress * 0.5f) continue;
                level.sendParticles(ParticleTypes.GLOW, point.x, point.y, point.z, 1, 0.3, 0.3, 0.3, 0.02);
                level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, point.x, point.y, point.z, 1, 0.2, 0.2, 0.2, 0.05);
                if (progress > 0.5f) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y + 0.3, point.z, 1, 0.2, 0.2, 0.2, 0.05);
            }
            if (tick[0] % 20 == 0) level.playSound(null, origin, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 4f, 0.5f + progress);
            if (tick[0] % 8 == 0) level.playSound(null, origin, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.PLAYERS, 3f, 0.6f + progress);
        }, () -> detonate(level, entity, center, sources, waterBlocks, damage, griefing), level);
        level.playSound(null, origin, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 4f, 0.5f);
    }

    private static List<Vec3> spherePoints(Vec3 middle, double radius) {
        List<Vec3> points = new ArrayList<>();
        for (double x = -radius; x <= radius; x++) {
            for (double y = -radius; y <= radius; y++) {
                for (double z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z <= radius * radius) points.add(middle.add(x, y, z));
                }
            }
        }
        return points;
    }

    private void detonate(ServerLevel level, LivingEntity entity, Vec3 center, List<Vec3> sources, List<BlockPos> waterBlocks, float damage, boolean griefing) {
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, DROPLET_RADIUS + DROPLET_BLAST)) {
            if (!AbilityUtil.mayDamage(entity, target)) continue;
            Vec3 middle = target.position().add(0, target.getBbHeight() / 2, 0);
            int stack = 0;
            for (Vec3 point : sources) {
                if (point.distanceToSqr(middle) <= DROPLET_BLAST * DROPLET_BLAST) {
                    if (++stack >= DROPLET_MAX_STACK) break;
                }
            }
            if (stack == 0) continue;
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().explosion(entity, entity), damage * stack);
        }
        List<Vec3> blasts = new ArrayList<>(sources);
        Collections.shuffle(blasts);
        for (Vec3 point : blasts.subList(0, Math.min(blasts.size(), DROPLET_VISUALS))) {
            FxHandler.play(level, "explosion", point, 0.6);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.CLOUD, point.x, point.y, point.z, 8, 0.6, 0.6, 0.6, 0.1);
        }
        BlockPos origin = BlockPos.containing(center);
        level.playSound(null, origin, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 8f, 0.5f);
        level.playSound(null, origin, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 6f, 0.4f);
        TyrantWater.drainNear(level, center, DROPLET_RADIUS);
        AABB area = new AABB(center, center).inflate(DROPLET_RADIUS);
        curtains.removeIf(curtain -> curtain.level == level && curtain.box.intersects(area));
        waterBalls.keySet().removeIf(id -> level.getEntity(id) instanceof LivingEntity holder && holder.position().distanceToSqr(center) <= DROPLET_RADIUS * DROPLET_RADIUS);
        snares.removeIf(snare -> snare.level == level && level.getEntity(snare.target) instanceof LivingEntity holder && holder.position().distanceToSqr(center) <= DROPLET_RADIUS * DROPLET_RADIUS);
        if (griefing) {
            for (BlockPos pos : waterBlocks) {
                if (level.getFluidState(pos).is(FluidTags.WATER)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private void desiccate(ServerLevel level, LivingEntity entity) {
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 30, 2);
        if (target == null) {
            AbilityUtil.sendActionBar(entity, Component.translatable("lotmcraft.no_target").withColor(0x456bd6));
            return;
        }
        target.hurt(ModDamageTypes.source(level, ModDamageTypes.NATURE_BASED, entity), baseDamage * DESICCATE_FACTOR);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, DESICCATE_WITHER, 1, false, true, true));
        if (target instanceof Player player) {
            player.getFoodData().setFoodLevel(Math.max(0, player.getFoodData().getFoodLevel() - DESICCATE_FOOD));
            player.getFoodData().setSaturation(0);
        }
        Vec3 from = target.position().add(0, target.getBbHeight() / 2, 0);
        Vec3 to = entity.position().add(0, entity.getBbHeight() / 2, 0);
        Vec3 step = to.subtract(from);
        for (int i = 0; i <= 20; i++) {
            Vec3 point = from.add(step.scale(i / 20.0));
            level.sendParticles(ParticleTypes.DRIPPING_WATER, point.x, point.y, point.z, 2, 0.15, 0.15, 0.15, 0);
            level.sendParticles(WATER_DUST, point.x, point.y, point.z, 1, 0.1, 0.1, 0.1, 0);
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, from.x, from.y, from.z, 30, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.FIRE_EXTINGUISH, entity.getSoundSource(), 1.5f, 0.6f);
        if (WrathPassiveAbility.active(entity) && RageHandler.reachedThresholds(entity) >= 1) {
            RageHandler.spend(entity, RageHandler.THRESHOLD);
            snares.add(new Snare(level, target.getUUID(), entity.getUUID(), level.getGameTime() + BALL_TICKS, BALL_RADIUS, baseDamage * BALL_DAMAGE));
            level.playSound(null, target.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, entity.getSoundSource(), 1.5f, 1.0f);
        }
    }

    private static boolean onWater(ServerLevel level, LivingEntity entity) {
        return level.getFluidState(entity.blockPosition().below()).is(FluidTags.WATER);
    }

    private void waterCurtain(ServerLevel level, LivingEntity entity) {
        boolean great = AbilityUtil.getSeqWithArt(entity, this) <= 4;
        int halfWidth = great ? GREAT_CURTAIN_HALF_WIDTH : CURTAIN_HALF_WIDTH;
        int height = great ? GREAT_CURTAIN_HEIGHT : CURTAIN_HEIGHT;
        Direction facing = entity.getDirection();
        Direction side = facing.getClockWise();
        Vec3 forward = new Vec3(facing.getStepX(), 0, facing.getStepZ());
        Vec3 center = entity.position().add(forward.scale(CURTAIN_DISTANCE));
        BlockPos base = BlockPos.containing(center);
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        List<BlockPos> barriers = new ArrayList<>();
        for (int w = -halfWidth; w <= halfWidth; w++) {
            for (int h = 0; h < height; h++) {
                BlockPos pos = base.relative(side, w).above(h);
                if (!level.getBlockState(pos).isAir()) continue;
                if (h == 0 && griefing) level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                else {
                    level.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
                    barriers.add(pos.immutable());
                }
            }
        }
        AABB box = AABB.encapsulatingFullBlocks(base.relative(side, -halfWidth), base.relative(side, halfWidth).above(height - 1));
        curtains.add(new Curtain(level, box, level.getGameTime() + CURTAIN_TICKS));
        ServerScheduler.scheduleDelayed(CURTAIN_TICKS, () -> {
            for (BlockPos pos : barriers) {
                if (level.getBlockState(pos).is(Blocks.BARRIER)) level.removeBlock(pos, false);
            }
            level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 1.0f, 1.2f);
        }, level);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, entity.getSoundSource(), 2.0f, 1.0f);
    }

    private void waterBall(ServerLevel level, LivingEntity entity) {
        int thresholds = WrathPassiveAbility.active(entity) ? RageHandler.reachedThresholds(entity) : 0;
        double radius = random.nextFloat() < BALL_GROW_CHANCE * thresholds ? BALL_RADIUS * BALL_GROWTH : BALL_RADIUS;
        waterBalls.put(entity.getUUID(), new Ball(level.getGameTime() + BALL_TICKS, radius, baseDamage * BALL_DAMAGE));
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

    private static void ballParticles(ServerLevel level, Vec3 middle, double radius) {
        RandomSource random = level.getRandom();
        int count = (int) (26 * radius / BALL_RADIUS);
        for (int i = 0; i < count; i++) {
            double theta = random.nextDouble() * Math.PI * 2;
            double phi = Math.acos(random.nextDouble() * 2 - 1);
            double x = middle.x + Math.sin(phi) * Math.cos(theta) * radius;
            double y = middle.y + Math.cos(phi) * radius;
            double z = middle.z + Math.sin(phi) * Math.sin(theta) * radius;
            level.sendParticles(WATER_DUST, x, y, z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.DRIPPING_WATER, middle.x, middle.y + radius, middle.z, 2, radius * 0.6, 0, radius * 0.6, 0);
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
            for (Map.Entry<UUID, Ball> entry : waterBalls.entrySet()) {
                if (!(level.getEntity(entry.getKey()) instanceof LivingEntity owner)) continue;
                Ball ball = entry.getValue();
                if (ball.until < now || !owner.isAlive()) {
                    waterBalls.remove(entry.getKey());
                    continue;
                }
                owner.clearFire();
                owner.setAirSupply(owner.getMaxAirSupply());
                Vec3 middle = owner.position().add(0, owner.getBbHeight() / 2, 0);
                for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(ball.radius))) {
                    if (projectile.getOwner() == owner || projectile.position().distanceTo(middle) > ball.radius) continue;
                    level.sendParticles(ParticleTypes.SPLASH, projectile.getX(), projectile.getY(), projectile.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
                    projectile.discard();
                }
                if (now % BALL_INTERVAL == 0) {
                    for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, middle, ball.radius)) {
                        if (!AbilityUtil.mayDamage(owner, target)) continue;
                        target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, owner), ball.damage);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, true, true));
                    }
                }
                if (now % 2 == 0) ballParticles(level, middle, ball.radius);
            }
        }
        if (!snares.isEmpty()) {
            for (Snare snare : snares) {
                if (snare.level != level) continue;
                if (snare.until < now || !(level.getEntity(snare.target) instanceof LivingEntity holder) || !holder.isAlive()) {
                    snares.remove(snare);
                    continue;
                }
                LivingEntity owner = level.getEntity(snare.owner) instanceof LivingEntity living ? living : null;
                Vec3 middle = holder.position().add(0, holder.getBbHeight() / 2, 0);
                if (now % BALL_INTERVAL == 0 && owner != null) {
                    for (LivingEntity target : AbilityUtil.getNearbyEntities(owner, level, middle, snare.radius)) {
                        if (!AbilityUtil.mayDamage(owner, target)) continue;
                        target.hurt(ModDamageTypes.source(level, ModDamageTypes.CORROSION, owner), snare.damage);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, true, true));
                    }
                }
                if (now % 2 == 0) ballParticles(level, middle, snare.radius);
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
            AbilityUtil.damageNearbyEntities((ServerLevel) level, entity, 5, ModDamageTypes.CORROSION, damage, startPos, true, false, true, 0);
        }, (ServerLevel) level);

        float lightningDamage = baseDamage * RAIN_LIGHTNING_DAMAGE;
        ServerScheduler.scheduleForDuration(RAIN_LIGHTNING_INTERVAL, RAIN_LIGHTNING_INTERVAL, 20 * 15, () -> rainLightning((ServerLevel) level, entity, startPos, lightningDamage), (ServerLevel) level);
    }

    private void rainLightning(ServerLevel level, LivingEntity entity, Vec3 center, float damage) {
        if (!WrathPassiveAbility.active(entity)) return;
        boolean griefing = BeyonderData.isGriefingEnabled(entity);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(entity, level, center, RAIN_RADIUS)) {
            if (random.nextFloat() >= RAIN_LIGHTNING_CHANCE) continue;
            level.addFreshEntity(new LightningEntity(level, entity, target.position(), 50, 2, damage, griefing, 0, 200, LIGHTNING_COLOR));
        }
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
