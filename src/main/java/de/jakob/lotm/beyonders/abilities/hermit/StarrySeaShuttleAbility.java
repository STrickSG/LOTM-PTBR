package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.particle.ModParticles;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StarrySeaShuttleAbility extends ToggleAbility {

    private static final double SPEED = 1.15;
    private static final Map<UUID, UUID> VESSELS = new java.util.concurrent.ConcurrentHashMap<>();

    public StarrySeaShuttleAbility(String id) {
        super(id);
        tickRate = 1;
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 5));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0.4f;
    }

    @Override
    public void start(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Entity vessel = entity.getVehicle();
        if (vessel == null) {
            HermitUtil.warn(entity, "lotm.hermit.shuttle_no_vessel");
            // cancelled a tick later so the client sees the start before the stop
            de.jakob.lotm.util.scheduling.ServerScheduler.scheduleDelayed(1, () -> forceCancel(serverLevel, entity), serverLevel);
            return;
        }
        VESSELS.put(entity.getUUID(), vessel.getUUID());
        vessel.setNoGravity(true);
        FxHandler.play(serverLevel, "hermit_shuttle_lift", vessel.position(), Math.max(1, vessel.getBbWidth()));
        level.playSound(null, vessel.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.6f, 0.8f);
        level.playSound(null, vessel.blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 1.6f, 0.7f);
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Entity vessel = entity.getVehicle();
        if (vessel == null) {
            cancel(serverLevel, entity);
            return;
        }
        UUID previous = VESSELS.put(entity.getUUID(), vessel.getUUID());
        if (previous != null && !previous.equals(vessel.getUUID()) && serverLevel.getEntity(previous) instanceof Entity old) old.setNoGravity(false);
        vessel.setNoGravity(true);
        Vec3 look = entity.getLookAngle();
        boolean hold = entity instanceof Player p && p.isShiftKeyDown();
        Vec3 want = hold ? Vec3.ZERO : look.scale(SPEED);
        Vec3 v = vessel.getDeltaMovement().lerp(want, 0.12);
        vessel.setDeltaMovement(v);
        vessel.hurtMarked = true;
        vessel.fallDistance = 0;
        if (vessel instanceof Boat boat) boat.setYRot(entity.getYRot());
        for (Entity passenger : vessel.getPassengers()) passenger.fallDistance = 0;

        Vec3 under = vessel.position().subtract(v.scale(0.6));
        serverLevel.sendParticles(ModParticles.STAR.get(), under.x, under.y + 0.1, under.z, 3, vessel.getBbWidth() * 0.4, 0.05, vessel.getBbWidth() * 0.4, 0.01);
        if (entity.tickCount % 10 == 0) FxHandler.play(serverLevel, "hermit_shuttle_wake", under, Math.max(1, vessel.getBbWidth()));
    }

    @Override
    public void stop(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        UUID id = VESSELS.remove(entity.getUUID());
        Entity vessel = id == null ? entity.getVehicle() : serverLevel.getEntity(id);
        if (vessel == null) return;
        vessel.setNoGravity(false);
        FxHandler.play(serverLevel, "hermit_star_fade", vessel.position(), 1);
    }
}
