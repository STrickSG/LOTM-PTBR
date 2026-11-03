package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.util.helper.AbyssTeleportUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class AbyssGateEntity extends Entity {

    private static final int DURATION = 20 * 20;
    private static final double TELEPORT_RANGE = 1.0;

    public AbyssGateEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();

        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (tickCount >= DURATION) {
            discard();
            return;
        }

        // Portal particles.
        if (tickCount % 5 == 0) {
            ParticleUtil.spawnParticles(
                    serverLevel,
                    ParticleTypes.PORTAL,
                    position().add(0, 1, 0),
                    8,
                    0.4,
                    0.8
            );
        }

        // Find entities entering the doorway.
        for (Entity entity : serverLevel.getEntities(
                this,
                getBoundingBox().inflate(TELEPORT_RANGE),
                e -> e != this && e.isAlive()
        )) {
            teleportEntity(serverLevel, entity);
        }
    }

    private void teleportEntity(ServerLevel source, Entity entity) {

        ServerLevel abyss = source.getServer().getLevel(
                ModDimensions.ABYSS_DIMENSION_KEY
        );

        ServerLevel overworld = source.getServer().overworld();

        if (abyss == null) {
            return;
        }

        // Entering the Abyss.
        if (!source.dimension().equals(ModDimensions.ABYSS_DIMENSION_KEY)) {

            Vec3 destination = AbyssTeleportUtil.findSpotAbove(
                    abyss,
                    entity,
                    entity.getX(),
                    AbyssTeleportUtil.ABYSS_ENTRY_Y,
                    entity.getZ()
            );

            if (destination == null) {
                return;
            }

            entity.teleportTo(
                    abyss,
                    destination.x,
                    destination.y,
                    destination.z,
                    Set.of(),
                    entity.getYRot(),
                    entity.getXRot()
            );

        } else {

            // Leaving the Abyss.
            Vec3 destination = AbyssTeleportUtil.findSurfaceSpot(
                    overworld,
                    entity,
                    entity.getX(),
                    entity.getZ()
            );

            if (destination == null) {
                return;
            }

            entity.teleportTo(
                    overworld,
                    destination.x,
                    destination.y,
                    destination.z,
                    Set.of(),
                    entity.getYRot(),
                    entity.getXRot()
            );
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(
            ServerEntity entity
    ) {
        return new ClientboundAddEntityPacket(this, entity);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096;
    }

    @Override
    protected void readAdditionalSaveData(
            net.minecraft.nbt.CompoundTag tag
    ) {
    }

    @Override
    protected void addAdditionalSaveData(
            net.minecraft.nbt.CompoundTag tag
    ) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }
}