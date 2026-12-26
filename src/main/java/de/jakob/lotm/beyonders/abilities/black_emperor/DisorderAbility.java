package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.events.custom.TargetEntityEvent;
import de.jakob.lotm.events.custom.TargetLocationEvent;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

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
    private static final String DOMAIN_TAG = "DISORDER_DOMAIN";
    private static final String DOMAIN_UNTIL = "DISORDER_DOMAIN_UNTIL";
    private static final String FRENZY_CHARGES = "FRENZY_CHARGES";
    private static final String FRENZIED_TAG = "FRENZIED_ABILITY";
    private static final String FRENZY_OUTCOME = "FRENZY_OUTCOME";

    public static final int PROJECTILE_RANGE = 5;
    private static final double DISTORT_BLEND = 0.5;
    private static final double AWAY_BIAS     = 0.7;

    private static final ResourceLocation GIGANTIFICATION_SCALE_ID =
            ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "gigantification_scale");

    private static double gigantificationScaleOf(LivingEntity entity) {
        var attr = entity.getAttribute(Attributes.SCALE);
        if (attr == null) return 1.0;
        var mod = attr.getModifier(GIGANTIFICATION_SCALE_ID);
        if (mod == null) return 1.0;
        return 1.0 + mod.amount();
    }

    public static final LinkedList<Integer> dynamicDistortCost = new LinkedList<>(List.of(1000, 700, 600, 400, 300, 100, 80));
    public static final LinkedList<Integer> dynamicDomainCost = new LinkedList<>(List.of(600, 200, 150, 90, 60, 25, 15));

    @Override
    public String[] getAllAbilityNames() {
        return new String[] {
                "ability.lotmcraft.disorder.domain",
                "ability.lotmcraft.disorder.cleanse",
                "ability.lotmcraft.disorder.frenzy"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        List<String> list = new ArrayList<>(Arrays.stream(getAllAbilityNames()).toList());
        if(sequence > 3) list.remove("ability.lotmcraft.disorder.frenzy");
        return list.toArray(new String[0]);
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if(!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel sl)) return;
        switch (selectedAbility) {
            case 0 -> domain(sl, player);
            case 1 -> cleanse(player);
            case 2 -> frenzy(sl, player);
        }
    }

    private void frenzy(ServerLevel sl, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 10, 5);
        if(target == null || !BeyonderData.isBeyonder(target)) {
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.no_valid_beyonder_found", "No valid beyonder found").withStyle(ChatFormatting.RED));
            AbilityUtil.refund(player, this);
            return;
        }
        if(MagnifyAbility.cantMagnify(player, target)) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.disorder_ability.target_resists_disorder", "Target resists Disorder.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }
        if(target.getPersistentData().getInt(FRENZY_CHARGES) > 0) {
            AbilityUtil.sendActionBar(player,
                    Component.translatableWithFallback("lotmcraft.msg.disorder_ability.target_already_in_frenzied_state", "Target already in frenzied state.").withColor(0xFF5555));
            AbilityUtil.refund(player, this, true, false);
            return;
        }
        FxHandler.playAtFeet(sl, "disorder_frenzy", target);
        target.getPersistentData().putInt(FRENZY_CHARGES, 3);
    }


    private void cleanse(ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 3, 3, false, true);
        if(target == null) target = player;
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        target.getActiveEffects().forEach(e -> {
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                toRemove.add(e.getEffect());
            }
        });
        toRemove.forEach(target::removeEffect);
        FxHandler.playAtFeet(player.serverLevel(), "disorder_cleanse", target);
        if(BeyonderData.getSequence(player) <= 3) target.heal(target.getMaxHealth() * 0.25f);
        if(target == player) AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.you_cleansed_all_your_harmful_effects", "You cleansed all your harmful effects.").withStyle(ChatFormatting.GREEN));
        else {
            AbilityUtil.sendActionBar(target, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.s_has_cleansed_your_harmful_effects", "%s has cleansed your harmful effects.", player.getDisplayName()).withStyle(ChatFormatting.GREEN));
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.you_cleansed_all_harmful_effects_from", "You cleansed all harmful effects from %s.", target.getDisplayName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private void domain(ServerLevel serverLevel, ServerPlayer player) {

        int ticks = duration[BeyonderData.getSequence(player)]*20;
        player.getPersistentData().remove(DOMAIN_TAG);
        player.getPersistentData().putLong(DOMAIN_UNTIL, serverLevel.getGameTime() + ticks);
        ServerScheduler.scheduleDelayed(ticks, () -> {
            if(player.isRemoved() || inDomain(player)) return;
            player.getPersistentData().remove(DOMAIN_UNTIL);
            AbilityUtil.sendActionBar(player, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.the_disorder_domain_vanished", "The disorder domain vanished.").withStyle(ChatFormatting.GRAY));
        });
        AtomicBoolean stop = new AtomicBoolean(false);
        ServerScheduler.scheduleUntil(serverLevel, () ->  {
            if(player.isRemoved() || !inDomain(player) || !affordDistort(player, dynamicDomainCost.get(BeyonderData.getSequence(player)))) {
                stop.set(true);
                return;
            }
            distortProjectiles(serverLevel, player);
        }, 5, null, stop);
        FxHandler.holdAtFeet(serverLevel, "disorder_domain_hold", player, gigantificationScaleOf(player), 0, ticks, () -> !stop.get());
    }

    private static void distortProjectiles(ServerLevel serverLevel, ServerPlayer player) {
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

    private static boolean inDomain(Entity entity) {
        return entity.getPersistentData().getLong(DOMAIN_UNTIL) > entity.level().getGameTime();
    }

    public static boolean canDistort(LivingEntity entity, LivingEntity target) {
        if(!inDomain(entity)) return false;
        if(!BeyonderData.isBeyonder(target)) return true;
        double chance = entity.getRandom().nextDouble();
        return (chance < BlackEmperorEloquenceAbility.calculateMultiplier(BeyonderData.getSequence(entity), BeyonderData.getSequence(target)));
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
                DisorderAbility::inDomain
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
            double entityScale = gigantificationScaleOf(livingEntity);
            double entityRangeSq = PROJECTILE_RANGE * entityScale;
            entityRangeSq *= entityRangeSq;
            if (entity.position().distanceToSqr(targetPos) <= entityRangeSq) {
                double pushDist = (5.0 + level.random.nextDouble()) * entityScale;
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

            double entityScale = gigantificationScaleOf(livingEntity);
            double entityRangeSq = PROJECTILE_RANGE * entityScale;
            entityRangeSq *= entityRangeSq;
            if (point.distanceToSqr(closest) <= entityRangeSq) {
                double pushDist = (5.0 + level.random.nextDouble()) * entityScale;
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

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity entity = event.getEntity();
        if(entity.level().isClientSide()) return;
        int frenzy = entity.getPersistentData().getInt(FRENZY_CHARGES);
        if(frenzy > 0){
            entity.getPersistentData().putInt(FRENZY_CHARGES, frenzy > 1  ? frenzy - 1: 0);
            entity.getPersistentData().putString(FRENZIED_TAG, "yes");
            double chance = Math.random();
            if(chance < 0.2) {

                entity.getPersistentData().putFloat(FRENZY_OUTCOME, 0.3f);
            }
            else {
                Runnable task = getRandomTask(event, entity);
                task.run();
                entity.getPersistentData().putFloat(FRENZY_OUTCOME, -0.3f);
            }
            if(event.isCanceled()) {
                AbilityUtil.sendActionBar(entity, Component.translatableWithFallback("lotmcraft.msg.disorder_ability.your_ability_has_experienced_corruption_of", "Your ability has experienced corruption of FRENZY").withColor(0xAA77FF));
            }
        } else {

            entity.getPersistentData().remove(FRENZY_CHARGES);
            entity.getPersistentData().remove(FRENZIED_TAG);
            entity.getPersistentData().remove(FRENZY_OUTCOME);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        Entity source = event.getSource().getEntity();
        if(entity.level().isClientSide()) return;
        if(!(source instanceof LivingEntity)) return;
        if(source.getPersistentData().contains(FRENZIED_TAG)){
            float amplifier = source.getPersistentData().getFloat(FRENZY_OUTCOME);

            event.setAmount(event.getAmount()+event.getAmount()*amplifier);

            source.getPersistentData().remove(FRENZIED_TAG);
            entity.getPersistentData().remove(FRENZY_OUTCOME);
        }

    }

    public static void randomTeleport(LivingEntity entity, double radius) {
        if (!(entity.level() instanceof ServerLevel level)) return;

        Vec3 origin = entity.position();
        RandomSource rand = entity.getRandom();

        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            double dist  = Math.sqrt(rand.nextDouble()) * radius;
            double dx    = Math.cos(angle) * dist;
            double dz    = Math.sin(angle) * dist;

            double targetX = origin.x + dx;
            double targetZ = origin.z + dz;
            double targetY = origin.y + (rand.nextInt(7) - 3);

            BlockPos.MutableBlockPos pos = BlockPos.containing(targetX, targetY, targetZ).mutable();
            while (pos.getY() > level.getMinBuildHeight() && !level.getBlockState(pos).isAir()) {
                pos.move(0, -1, 0);
            }
            pos.move(0, 1, 0);

            if (!level.getBlockState(pos).isAir()) continue;
            if (!level.getBlockState(pos.above()).isAir()) continue;
            AABB targetBox = entity.getBoundingBox().move(
                    pos.getX() + 0.5 - entity.getX(),
                    pos.getY()      - entity.getY(),
                    pos.getZ() + 0.5 - entity.getZ()
            );
            if (!level.noCollision(entity, targetBox)) continue;

            entity.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
            entity.fallDistance = 0;
            return;
        }
    }

    private static Runnable getRandomTask(AbilityUseEvent event, LivingEntity entity) {
        Runnable[] tasks = new Runnable[] {
                () -> {
                    event.setCanceled(true);
                    entity.setHealth(entity.getMaxHealth());
                    if (event.getEntity().level() instanceof ServerLevel sl) {
                        FxHandler.playAtFeet(sl, "disorder_cleanse", entity);
                    }
                },
                () -> {
                    entity.teleportTo(entity.getX(), 200, entity.getZ());
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.hurtMarked = true;
                    entity.fallDistance = 0;
                },
                () -> {
                    Random rand = new Random();
                    for (int i = 0; i <= 10 - (BeyonderData.getSequence(entity) + 3); i++) {
                        ItemStack fireworkStack = new ItemStack(Items.FIREWORK_ROCKET);
                        FireworkExplosion explosion = new FireworkExplosion(
                                FireworkExplosion.Shape.LARGE_BALL,
                                IntList.of(0xFF0000, 0x00FF00),
                                IntList.of(0xFFFFFF),
                                false,
                                false
                        );

                        Fireworks fireworks = new Fireworks(-2, List.of(explosion));
                        fireworkStack.set(DataComponents.FIREWORKS, fireworks);

                        double offsetX = (rand.nextDouble() - 0.5) * 6.0;
                        double offsetY = rand.nextDouble() * 3.0;
                        double offsetZ = (rand.nextDouble() - 0.5) * 6.0;

                        FireworkRocketEntity firework = new FireworkRocketEntity(
                                entity.level(),
                                entity.position().x + offsetX,
                                entity.position().y + 1 + offsetY,
                                entity.position().z + offsetZ,
                                fireworkStack
                        );
                        entity.level().addFreshEntity(firework);
                    }
                },
                () -> {
                    event.setCanceled(true);
                    Ability newAbility = LOTMCraft.abilityHandler.getRandomAbility(BeyonderData.getPathway(entity), event.getAbility().getRequirements().get(BeyonderData.getPathway(entity)), new Random(), true, new ArrayList<>(List.of(event.getAbility())));
                    newAbility.useAbility((ServerLevel) event.getEntity().level(), event.getEntity());
                    entity.getPersistentData().putString(FRENZIED_TAG, newAbility.getId());
                    },
                () -> event.getEntity().level().explode(null, entity.position().x, entity.position().y+1, entity.position().z, 3, Level.ExplosionInteraction.NONE),
                () -> {
                    if(AbilityUtil.getTargetEntity(entity, 15, 3) instanceof LivingEntity target) entity.teleportTo(target.position().x+2, target.position().y, target.position().z+3);
                    else randomTeleport(entity, 10);
                },
                () -> {
                    AABB area = entity.getBoundingBox().inflate(8.0);
                    for (LivingEntity e : event.getEntity().level().getEntitiesOfClass(LivingEntity.class, area, e -> e != entity)) {
                        Vec3 away = e.position().subtract(entity.position());
                        if (away.lengthSqr() < 0.01) continue;
                        away = away.normalize();
                        e.push(away.x * 2.0, 0.8, away.z * 2.0);
                        e.hurtMarked = true;
                    }
                    event.setCanceled(true);

                },
                () -> {
                    if (!(event.getEntity().level() instanceof ServerLevel sl)) return;
                    EntityType<?>[] pool = { EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER, EntityType.WITHER_SKELETON, EntityType.PILLAGER, EntityType.PARROT, EntityType.CREEPER, EntityType.GUARDIAN, EntityType.ENDERMAN};
                    Random rand = new Random();

                    for(int i = 0; i < 5; i++){
                        EntityType<?> type = pool[new Random().nextInt(pool.length)];
                        Entity spawned = type.create(sl);
                        if (spawned != null) {
                            double offsetX = (rand.nextDouble() - 0.5) * 6.0;
                            double offsetZ = (rand.nextDouble() - 0.5) * 6.0;
                            spawned.moveTo(entity.position().x + offsetX, entity.getY(), entity.position().z + offsetZ);
                            sl.addFreshEntity(spawned);
                        }
                    }

                    event.setCanceled(true);
                },
                () -> {
                    if (!(event.getEntity().level() instanceof ServerLevel sl)) return;
                    BlockPos origin = entity.blockPosition();
                    for (int i = 0; i < 20; i++) {
                        int dx = new Random().nextInt(7) - 3;
                        int dz = new Random().nextInt(7) - 3;
                        BlockPos pos = origin.offset(dx, 0, dz);
                        if (sl.getBlockState(pos).isAir()
                                && sl.getBlockState(pos.below()).isSolid()) {
                            sl.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                        }
                    }
                    event.setCanceled(true);
                },
                () -> {
                    if (entity instanceof ServerPlayer sp && BeyonderData.isBeyonder(sp)) {
                        float current = BeyonderData.getSpirituality(sp);
                        BeyonderData.setSpirituality(sp, current * 0.5f);
                    }
                },
                () -> {
                    if (entity instanceof ServerPlayer sp && BeyonderData.isBeyonder(sp)) {
                        float max = BeyonderData.getMaxSpirituality(sp);
                        BeyonderData.setSpirituality(sp, max);
                        event.setCanceled(true);
                    }
                }
        };

        Random random = new Random();
        int randomIndex = random.nextInt(tasks.length);
//        randomIndex = 2;

        return tasks[randomIndex];
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return -1;
    }
}
