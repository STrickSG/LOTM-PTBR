package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthoritySupport;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class MajesticAuraAbility extends Ability {

    private static final double BASE_RADIUS  = 10.0;
    private static final double WIDE_RADIUS  = 24.0;
    private static final double ANGEL_RADIUS = 32.0;
    private static final double CROWN_RADIUS = 40.0;
    private static final int    SUB_TICKS = 200;
    private static final float  GAZE_DAMAGE = 4.0f;
    private static final int    GAZE_COOLDOWN = 20;
    private static final String MAJESTY_TAG = "MAJESTY";
    private static final String SUB_TAG      = "MAJESTY_SUB";
    private static final RandomSource RANDOM       = RandomSource.create();
    private static final Map<UUID, Long> GAZE_NEXT = new ConcurrentHashMap<>();

    public static void clearServerState() {
        GAZE_NEXT.clear();
    }

    public MajesticAuraAbility(String id) {
        super(id, 0);
        hasDynamicCooldown = true;
        hasDynamicSpirituality = true;
        canBeCopied = false;
        canBeUsedInArtifact =  false;
        canBeShared = false;

        dynamicSpirituality = new LinkedList<>(List.of(3000f, 1000f, 900f, 600f, 500f, 320f));
        dynamicCooldown = new LinkedList<>(List.of(5, 10, 10, 12, 13, 15));
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof ServerPlayer player)) return;

        double radius = auraRadius(entity);
        spawnAuraWave(serverLevel, player, radius);
        player.getPersistentData().putBoolean(MAJESTY_TAG, true);

        long until = serverLevel.getGameTime()+SUB_TICKS;

        // Per cast, so overlapping casts (or several Black Emperors) never release each other's subordinates
        List<LivingEntity> subordinates = new ArrayList<>();
        Set<LivingEntity> claimed = new HashSet<>();
        for (Entity near : AbilityUtil.getAllNearbyEntities(entity, serverLevel, entity.position(), radius)) {
            if(!(near instanceof LivingEntity e)) continue;
            if(!isWeakerBy2(player, e)) continue;
            if(claimedByOther(player, e)) continue;
            e.getPersistentData().putLong(SUB_TAG, until);
            subordinates.add(e);
            if(!(e instanceof ServerPlayer) && !SubordinateUtils.isSubordinate(e)
                    && SubordinateUtils.turnEntityIntoSubordinate(e, player)) {
                claimed.add(e);
            }
        }

        ServerScheduler.scheduleForDuration(5, 10, 20*20, () -> {
            long now = level.getGameTime();

            for (LivingEntity sub : new ArrayList<>(subordinates)) {
                if(!player.getPersistentData().contains(MAJESTY_TAG)
                        || !sub.isAlive()
                        || sub.isRemoved()
                        || now >= sub.getPersistentData().getLong(SUB_TAG)) {
                    subordinates.remove(sub);
                    sub.getPersistentData().remove(SUB_TAG);
                    if(claimed.remove(sub) && SubordinateUtils.isSubordinateOf(sub, player.getUUID())) {
                        SubordinateUtils.release(sub);
                    }
                    continue;
                }
                if (sub.level() != level) continue;
                if (sub instanceof Mob mob && mob.getTarget() instanceof Player) mob.setTarget(null);
                if(isWeakerBy2(player, sub)) lowerHeadIfLooking(sub, player);
            }

            gazePunish(serverLevel, player, radius);
        }, () -> player.getPersistentData().remove(MAJESTY_TAG), serverLevel);
    }

    @SubscribeEvent
    public static void onAttackPlayer(LivingIncomingDamageEvent event) {
        LivingEntity player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (!player.getPersistentData().getBoolean(MAJESTY_TAG)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == player) return;
        if (attacker.getPersistentData().getLong(SUB_TAG) <= player.level().getGameTime()) return;
        event.setCanceled(true);
        AuthoritySupport.brokenLaw(attacker, player);
    }

    private static double auraRadius(LivingEntity entity) {
        int sequence = BeyonderData.isBeyonder(entity) ? BeyonderData.getSequence(entity) : 10;
        if (sequence <= 0) return CROWN_RADIUS;
        if (sequence <= 1) return ANGEL_RADIUS;
        if (sequence <= 2) return WIDE_RADIUS;
        return BASE_RADIUS;
    }

    private static void gazePunish(ServerLevel level, ServerPlayer emperor, double radius) {
        int emperorSeq = BeyonderData.getSequence(emperor);
        if (emperorSeq > 1) return;
        long now = level.getGameTime();
        AABB box = emperor.getBoundingBox().inflate(radius);
        for (LivingEntity observer : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (observer == emperor || !observer.isAlive()) continue;
            if (observer.position().distanceToSqr(emperor.position()) > radius * radius) continue;
            if (!punishable(emperorSeq, observer)) continue;
            if (!lookingDirectly(observer, emperor)) continue;
            Long next = GAZE_NEXT.get(observer.getUUID());
            if (next != null && now < next) continue;
            GAZE_NEXT.put(observer.getUUID(), now + GAZE_COOLDOWN);
            observer.invulnerableTime = 0;
            observer.hurt(level.damageSources().indirectMagic(observer, emperor), GAZE_DAMAGE);
            observer.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
            forceLookAway(observer);
            FxHandler.playAtHead(level, "majesty_gaze", observer);
            if (observer instanceof ServerPlayer sp) {
                AuthoritySupport.bar(sp, "lotm.black_emperor.majestic.gaze_punished");
            }
        }
    }

    private static boolean punishable(int emperorSeq, LivingEntity observer) {
        int observerSeq = BeyonderData.getSequence(observer);
        if (emperorSeq <= 0) return observerSeq > 0;
        return BeyonderData.isBeyonder(observer) && observerSeq >= emperorSeq + 2;
    }

    private static boolean lookingDirectly(LivingEntity observer, LivingEntity emperor) {
        Vec3 eye = observer.getEyePosition();
        Vec3 to = emperor.getEyePosition().subtract(eye);
        if (to.lengthSqr() < 0.01) return false;
        if (observer.getLookAngle().normalize().dot(to.normalize()) < 0.9) return false;
        return observer.hasLineOfSight(emperor);
    }

    private static void forceLookAway(LivingEntity observer) {
        if (observer instanceof ServerPlayer sp) {
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot() + 90f, -30f);
        } else if (observer instanceof Mob mob) {
            mob.setYRot(mob.getYRot() + 90f);
            mob.setXRot(-30f);
        }
    }

    private static boolean claimedByOther(LivingEntity player, LivingEntity target) {
        UUID controller = SubordinateUtils.getControllerUUID(target);
        return controller != null && !controller.equals(player.getUUID());
    }

    private static boolean isWeakerBy2(LivingEntity player, LivingEntity target) {
        int playerSeq = BeyonderData.isBeyonder(player) ? BeyonderData.getSequence(player) : 10;
        int targetSeq = BeyonderData.isBeyonder(target) ? BeyonderData.getSequence(target) : 10;
        return targetSeq >= playerSeq + 2;
    }

    private static void lowerHeadIfLooking(LivingEntity target, LivingEntity player) {
        Vec3 toPlayer = new Vec3(player.getX() - target.getX(), 0, player.getZ() - target.getZ());
        if (toPlayer.lengthSqr() < 0.01) return;
        toPlayer = toPlayer.normalize();

        Vec3 look = target.getLookAngle();
        Vec3 lookH = new Vec3(look.x, 0, look.z);
        if (lookH.lengthSqr() < 0.01) return;
        lookH = lookH.normalize();

        if (lookH.dot(toPlayer) < 0.5) return;

        if (target instanceof ServerPlayer sp) {
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), 45f);
        } else if (target instanceof Mob mob) {
            mob.setXRot(45f);
        }
    }

    private static void spawnAuraWave(ServerLevel level, LivingEntity player, double radius) {
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.0F);

        FxHandler.playWide(level, "majesty_wave", player.position(), radius, 160.0);
        FxHandler.playAtFeet(level, "majesty_crown", player);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return Map.of("black_emperor", 5);
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return false;
    }
}