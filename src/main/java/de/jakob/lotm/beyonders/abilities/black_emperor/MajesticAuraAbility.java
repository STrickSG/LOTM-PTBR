package de.jakob.lotm.beyonders.abilities.black_emperor;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class MajesticAuraAbility extends Ability {

    private static final double AURA_RADIUS  = 10.0;
    private static final int    SUB_TICKS = 200;
    private static final String MAJESTY_TAG = "MAJESTY";
    private static final String SUB_TAG      = "MAJESTY_SUB";
    private static final RandomSource RANDOM       = RandomSource.create();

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

        spawnAuraWave(serverLevel, player);
        player.getPersistentData().putBoolean(MAJESTY_TAG, true);

        long until = serverLevel.getGameTime()+SUB_TICKS;

        // Per cast, so overlapping casts (or several Black Emperors) never release each other's subordinates
        List<LivingEntity> subordinates = new ArrayList<>();
        Set<LivingEntity> claimed = new HashSet<>();
        for (Entity near : AbilityUtil.getAllNearbyEntities(entity, serverLevel, entity.position(), AURA_RADIUS)) {
            if(!(near instanceof LivingEntity e)) continue;
            if(!isWeakerBy2(player, e)) continue;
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
        }, () -> player.getPersistentData().remove(MAJESTY_TAG), serverLevel);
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

    private static void spawnAuraWave(ServerLevel level, LivingEntity player) {
        double cx = player.getX();
        double cy = player.getY() + 1.0;
        double cz = player.getZ();

        level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.0F);

        int totalSteps = 20;
        int[] step = { 0 };
        AtomicBoolean cancelled = new AtomicBoolean(false);

        ServerScheduler.scheduleUntil(level, () -> {
            step[0]++;

            if (step[0] > totalSteps || !player.isAlive()) {
                cancelled.set(true);
                return;
            }

            double radius = (AURA_RADIUS / totalSteps) * step[0];
            int points = Math.max(8, (int) (radius * 4));

            for (int i = 0; i < points; i++) {
                double angle = (2.0 * Math.PI * i) / points;
                double px = cx + Math.cos(angle) * radius;
                double pz = cz + Math.sin(angle) * radius;
                double py = cy + (RANDOM.nextDouble() - 0.5) * 0.4;

                level.sendParticles(ParticleTypes.SQUID_INK, px, py, pz, 1, 0, 0, 0, 0);

                if (i % 2 == 0) {
                    level.sendParticles(ParticleTypes.INSTANT_EFFECT, px, py, pz, 1, 0, 0, 0, 0);
                }
            }
        }, 1, null, cancelled);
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