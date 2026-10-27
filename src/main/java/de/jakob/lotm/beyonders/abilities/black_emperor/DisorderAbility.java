package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetLocationEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber
public class DisorderAbility extends SelectableAbility {
    public DisorderAbility(String id) {
        super(id, 0);
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1300f, 1000f, 600f, 500f, 350f, 300f));
        dynamicCooldown = new LinkedList<>(List.of(5, 6, 6, 7, 7, 8));
    }
    private final int[] duration = new int[] {9, 7, 7, 6, 6, 5};
    public static final String DOMAIN_TAG = "DISORDER_DOMAIN";
    private static final String DISTANCE_TAG = "DISORDER_DISTANCE";

    public static final int PROJECTILE_RANGE = 5;
    private static final double DISTORT_BLEND = 0.5;
    private static final double AWAY_BIAS     = 0.7;

    private static final double DISTORT_CIRCLE_RADIUS = 7.0;
    private static final int    DISTORT_CIRCLE_POINTS = 24;

    public static final LinkedList<Integer> dynamicDistortCost = new LinkedList<>(List.of(1000, 700, 600, 400, 300, 100, 80));
    public static final LinkedList<Integer> dynamicDomainCost = new LinkedList<>(List.of(600, 200, 150, 90, 60, 25, 15));

//    String[] abilities =
    @Override
    public String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.disorder.domain",
                "ability.lotmcraft.disorder.cleanse",
                "ability.lotmcraft.disorder.distance",
                "ability.lotmcraft.disorder.frenzy",
                "ability.lotmcraft.disorder.entropy"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        List<String> list = new ArrayList<>(Arrays.stream(getAllAbilityNames()).toList());
        if(sequence > 3) list.remove("ability.lotmcraft.disorder.frenzy");
        if(sequence > 2) list.remove("ability.lotmcraft.disorder.entropy");
        return list.toArray(new String[0]);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if(!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel sl)) return;
        switch (selectedAbility) {
            case 0 -> domain(sl, player);
            case 1 -> cleanse(player);
            case 2 -> distance(sl, player);
        }
    }


    private static final int    COOLDOWN_TICKS = 20;
    private static final int    DASH_TICKS     = 5;
    private static final double DASH_DISTANCE  = 6.0;

    private void distance(ServerLevel sl, ServerPlayer player) {
        player.getPersistentData().putInt(DISTANCE_TAG, 3);

        int[]    dashRemain = { 0 };
        double[] stepX      = { 0 };
        double[] stepZ      = { 0 };
        Vec3[]   lastPos    = { player.position() };
        long[]   lastJump   = { 0L };
        AtomicBoolean cancelled = new AtomicBoolean(false);

        ServerScheduler.scheduleUntil(sl, () -> {
            if (!player.isAlive() || player.hasDisconnected()) {
                cancelled.set(true);
                return;
            }

            if (dashRemain[0] > 0) {
                Vec3 from = player.position();
                Vec3 to   = from.add(stepX[0], 0, stepZ[0]);

                if (wallBetween(sl, player, from, to)) {
                    dashRemain[0] = 0;
                    return;
                }

                player.teleportTo(to.x, to.y, to.z);
                dashRemain[0]--;
                lastPos[0] = to;
                return;
            }

            if (player.getPersistentData().getInt(DISTANCE_TAG) <= 0) {
                cancelled.set(true);
                return;
            }

            if (!player.onGround()) return;

            Vec3 current = player.position();
            Vec3 delta   = current.subtract(lastPos[0]);
            lastPos[0]   = current;

            if (delta.horizontalDistanceSqr() < 0.01) return;

            long now = sl.getGameTime();
            if (now - lastJump[0] < COOLDOWN_TICKS) return;

            Vec3 dir = new Vec3(delta.x, 0, delta.z).normalize();

            double dist = wallDistance(sl, player, dir);
            if (dist < 0.6) return;

            stepX[0]      = dir.x * dist / DASH_TICKS;
            stepZ[0]      = dir.z * dist / DASH_TICKS;
            dashRemain[0] = DASH_TICKS;

            player.getPersistentData().putInt(DISTANCE_TAG,
                    player.getPersistentData().getInt(DISTANCE_TAG) - 1);
            lastJump[0] = now;
        }, 1, null, cancelled);
    }

    private void cleanse(ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 3, 3);
        if(target == null) target = player;
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        target.getActiveEffects().forEach(e -> {
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(e.getEffect());
            }
        });
        toRemove.forEach(target::removeEffect);
        if(target == player) target.sendSystemMessage(Component.literal("You cleansed all your harmful effects.").withStyle(ChatFormatting.GREEN));
        else {
            target.sendSystemMessage(Component.literal(player.getDisplayName().getString()+" has cleansed your harmful effects.").withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.literal("You cleansed all harmful effects from "+ target.getDisplayName().getString()+".").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private void domain(ServerLevel serverLevel, ServerPlayer player) {

        player.getPersistentData().putBoolean(DOMAIN_TAG, true);
        ServerScheduler.scheduleDelayed(duration[BeyonderData.getSequence(player)]*20, () -> {
            player.getPersistentData().putBoolean(DOMAIN_TAG, false);
            player.sendSystemMessage(Component.literal("The disorder domain vanished.").withStyle(ChatFormatting.GRAY));
        });
        AtomicBoolean stop = new AtomicBoolean(false);
        ServerScheduler.scheduleUntil(serverLevel, () ->  {
            if(!player.getPersistentData().getBoolean(DOMAIN_TAG) || !affordDistort(player, dynamicDomainCost.get(BeyonderData.getSequence(player)))) stop.set(true);
            spawnDisorderCircle(serverLevel, player);
        }, 5, null, stop);
        Vec3 playerPos = player.position();
        Vec3 eyePos    = player.getEyePosition();

        // Distort Projectiles
        double rangeSq = PROJECTILE_RANGE * PROJECTILE_RANGE;
        for (Entity e : AbilityUtil.getAllNearbyEntities(player, serverLevel, eyePos, PROJECTILE_RANGE)) {
            if (e instanceof Projectile projectile) {
                attemptProjectileDistort(player, projectile, playerPos, rangeSq);
            }
        }

    }


    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 5);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }


    public static boolean affordDistort(LivingEntity entity, int cost){
        if(BeyonderData.getSpirituality(entity) >= cost) {
            BeyonderData.reduceSpirituality(entity, cost);
            return true;
        }
        return false;
    }

    private static void attemptProjectileDistort(ServerPlayer player, Projectile projectile, Vec3 playerPos, double rangeSq) {
        if(!(projectile.getOwner() instanceof LivingEntity owner)) return;
        if (projectile.getOwner() == player) return;
        if (!canDistort(player, owner)) return;
        if (projectile.position().distanceToSqr(playerPos) > rangeSq) return;

        Vec3 motion = projectile.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.01) return;

        long seed = projectile.getUUID().getMostSignificantBits()
                ^ projectile.getUUID().getLeastSignificantBits();
        RandomSource projRand = RandomSource.create(seed);
        Vec3 randomDir = new Vec3(
                projRand.nextGaussian(),
                projRand.nextGaussian(),
                projRand.nextGaussian()
        ).normalize();

        Vec3 away = projectile.position().subtract(playerPos);
        if (away.lengthSqr() < 0.01) return;
        away = away.normalize();

        Vec3 targetDir = randomDir.scale(1 - AWAY_BIAS)
                .add(away.scale(AWAY_BIAS));
        if (targetDir.lengthSqr() < 1.0E-4) targetDir = away;
        targetDir = targetDir.normalize();

        Vec3 blended = motion.normalize().scale(1 - DISTORT_BLEND)
                .add(targetDir.scale(DISTORT_BLEND));
        Vec3 newDir = blended.lengthSqr() < 1.0E-4 ? targetDir : blended.normalize();

        projectile.setDeltaMovement(newDir.scale(speed));
        projectile.hurtMarked = true;
    }




    private static boolean attemptDistort(LivingEntity entity, LivingEntity target) {
        if (target instanceof ServerPlayer || target instanceof BeyonderNPCEntity) {
            return canDistort(entity, target) && affordDistort(entity, dynamicDistortCost.get(BeyonderData.getSequence(entity)));
        }
        return false;
    }

    public static boolean canDistort(LivingEntity entity, LivingEntity target) {
        RandomSource random = RandomSource.create();
        if(!entity.getPersistentData().getBoolean(DOMAIN_TAG)) return false;
        if(!BeyonderData.isBeyonder(target)) return true;
        double chance = random.nextDouble();
        return (chance < EloquenceAbility.calculateMultiplier(BeyonderData.getSequence(entity), BeyonderData.getSequence(target)));
    }


    private static double wallDistance(ServerLevel level, ServerPlayer player, Vec3 dir) {
        Vec3 eye = player.getEyePosition();
        Vec3 target = eye.add(dir.scale(DASH_DISTANCE));
        ClipContext ctx = new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        BlockHitResult hit = level.clip(ctx);
        if (hit.getType() == HitResult.Type.MISS) return DASH_DISTANCE;
        return Math.max(0, eye.distanceTo(hit.getLocation()) - 0.5);
    }

    private static boolean wallBetween(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        Vec3 chest = from.add(0, 0.9, 0);
        Vec3 target = new Vec3(to.x, chest.y, to.z);
        ClipContext ctx = new ClipContext(chest, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return level.clip(ctx).getType() != HitResult.Type.MISS;
    }

    private static void spawnDisorderCircle(ServerLevel level, ServerPlayer player) {
        double cx = player.getX();
        double cy = player.getY() + 0.1;
        double cz = player.getZ();

        SimpleParticleType particle = ParticleTypes.INSTANT_EFFECT;
        int height = 2;
        for (int layer = 0; layer < 3; layer++) {
            double layerY = cy + layer * height;
            double layerRadius = DISTORT_CIRCLE_RADIUS * (1.0 - layer * 0.3);

            for (int i = 0; i < DISTORT_CIRCLE_POINTS; i++) {
                double angle = (2.0 * Math.PI * i) / DISTORT_CIRCLE_POINTS;
                double px = cx + Math.cos(angle) * layerRadius;
                double pz = cz + Math.sin(angle) * layerRadius;

                level.sendParticles(particle, px, layerY, pz, 1, 0, 0, 0, 0);
            }
        }

        if (!player.onGround()) {
            for (int layer = 1; layer <= 2; layer++) {
                double layerY = cy - layer * height;
                double layerRadius = DISTORT_CIRCLE_RADIUS * (1.0 - layer * 0.3);

                for (int i = 0; i < DISTORT_CIRCLE_POINTS; i++) {
                    double angle = (2.0 * Math.PI * i) / DISTORT_CIRCLE_POINTS;
                    double px = cx + Math.cos(angle) * layerRadius;
                    double pz = cz + Math.sin(angle) * layerRadius;

                    level.sendParticles(particle, px, layerY, pz, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLocation(TargetLocationEvent event) {
        Vec3 startPos  = event.getSourceEntity().position();
        Vec3 targetPos = event.getTargetLocation();

        if (!(event.getSourceEntity().level() instanceof ServerLevel level)) return;

        double rangeSq = PROJECTILE_RANGE * PROJECTILE_RANGE;

        AABB searchBox = new AABB(startPos, targetPos).inflate(PROJECTILE_RANGE);
        List<Entity> entities = level.getEntities(
                event.getSourceEntity(),
                searchBox,
                e -> e.getPersistentData().getBoolean(DOMAIN_TAG)
        );
        if (entities.isEmpty()) return;

        Vec3 pathVec    = targetPos.subtract(startPos);
        double pathLenSq = pathVec.lengthSqr();
        if (pathLenSq < 1.0E-6) return;

        Vec3 pathDir = pathVec.normalize();

        Vec3 up = new Vec3(0, 1, 0);
        Vec3 right   = pathDir.cross(up);
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1, 0, 0);
        }
        right = right.normalize();
        Vec3 left = right.scale(-1);

        Vec3 deflectDir = switch (level.random.nextInt(3)) {
            case 0 -> left;
            case 1 -> right;
            default -> up;
        };

        for (Entity entity : entities) {
            if(!(entity instanceof LivingEntity livingEntity)) return;
            if (entity.position().distanceToSqr(targetPos) <= rangeSq) {
                double pushDist = 5.0 + level.random.nextDouble();
                if(attemptDistort(livingEntity, event.getSourceEntity())) event.setTargetLocation(entity.position().add(deflectDir.scale(pushDist)));
                return;
            }
        }

        for (Entity entity : entities) {
            if(!(entity instanceof LivingEntity livingEntity)) return;
            Vec3 point = entity.position();

            double t = point.subtract(startPos).dot(pathVec) / pathLenSq;
            t = Mth.clamp(t, 0.0, 1.0);
            Vec3 closest = startPos.add(pathVec.scale(t));

            if (point.distanceToSqr(closest) <= rangeSq) {
                double pushDist = 5.0 + level.random.nextDouble();
                if(attemptDistort(livingEntity, event.getSourceEntity())) event.setTargetLocation(entity.position().add(deflectDir.scale(pushDist)));
                return;
            }
        }
    }



    @SubscribeEvent
    public static void onPlayerTarget(TargetEntityEvent event) {
        if(!(event.getTargetEntity() instanceof ServerPlayer)) return;
        if(canDistort(event.getTargetEntity(), event.getTargetEntity())) event.setTargetEntity(null);
    }
}
