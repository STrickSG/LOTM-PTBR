package de.jakob.lotm.entity.custom.ability_entities.door_pathway;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import de.jakob.lotm.util.helper.FxHandler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.dimension.spirit_world.SpiritPassage;
import de.jakob.lotm.dimension.spirit_world.SpiritWorldHandler;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

public class TravelersDoorEntity extends Entity {
    private double destX;
    private double destY;
    private double destZ;
    private int casterSeq;

    /**
     * 0 = coordinates
     * 1 = spectating
     * 2 = spirit world
     */
    private int use;

    private static final double TELEPORT_RANGE = 1.0;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("lotmcraft_travelers_door", Comparator.comparingLong(ChunkPos::toLong), 40);


    public TravelersDoorEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.destX = 0.0;
        this.destY = 0.0;
        this.destZ = 0.0;
        this.use = 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    public TravelersDoorEntity(EntityType<? extends TravelersDoorEntity> type, Level level, Vec3 facing, Vec3 center, int use, int casterSeq) {
        this(type, level);

        Vec3 dir = new Vec3(facing.x, 0.0, facing.z);
        float yaw = yawFromVector(dir);
        float pitch = 0.0F;
        this.casterSeq = casterSeq;

        this.moveTo(center.x, center.y, center.z, yaw, pitch);

        this.use = use;
    }

    public TravelersDoorEntity(EntityType<? extends TravelersDoorEntity> type, Level level, Vec3 facing, Vec3 center, double destX, double destY, double destZ) {
        this(type, level, facing, center, 0, 5);
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;

        while(!level.getBlockState(BlockPos.containing(destX, this.destY, destZ)).getCollisionShape(level, BlockPos.containing(destX, this.destY, destZ)).isEmpty()) {
            this.destY += 1.0;
        }
    }

    private static float yawFromVector(Vec3 dir) {
        if (dir.lengthSqr() < 1.0E-6) return 0.0F;
        return (float)(Math.toDegrees(Math.atan2(-dir.x, dir.z)));
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) return;
        FX fx = FXHelper.getFX(ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "travelers_door_ambient"));
        if (fx == null) return;
        EntityEffectExecutor executor = new EntityEffectExecutor(fx, level(), this, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        executor.setOffset(0, -getEyeHeight(), 0);
        executor.setRotation(FxHandler.yawTowards(getLookAngle()));
        try {
            executor.start();
        } catch (java.util.ConcurrentModificationException ignored) {
        }
    }

    @Override
    public void tick() {
        super.tick();

        if(!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (tickCount == 2) {
            FxHandler.play(serverLevel, "travelers_door_open", position(), 1.0, FxHandler.yawTowards(getLookAngle()));
        }

        if (tickCount % 20 == 1) {
            serverLevel.getChunkSource().addRegionTicket(TICKET, chunkPosition(), 2, chunkPosition());
        }


        if(tickCount > 20 * 6) {
            this.discard();
            return;
        }

        switch(use) {
            case 0 -> teleportNearbyEntities();
            case 2 -> spiritWorldHandling();
        }
    }

    private void spiritWorldHandling() {
        if (de.jakob.lotm.dimension.forsaken_land.ForsakenLand.isIn(this.level())) return;
        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(TELEPORT_RANGE), e -> e != this && e.isAlive())) {
            SpiritPassage.cross(entity, true, () -> {});
        }
    }


    private void teleportNearbyEntities() {
        if (this.level().isClientSide) {
            return;
        }

        ServerLevel level = (ServerLevel) this.level();
        ResourceKey<Level> spiritWorld = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "spirit_world"));
        ServerLevel spiritWorldLevel = level.getServer().getLevel(spiritWorld);
        if (spiritWorldLevel == null) return;

        if(level.dimension().equals(ModDimensions.SPIRIT_WORLD_DIMENSION_KEY)) {
            ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, position().add(0, .5, 0), 35, .4, .1);
            ParticleUtil.spawnParticles(level, new DustParticleOptions(
                    new Vector3f(99 / 255f, 255 / 255f, 250 / 255f),
                    1
            ), position().add(0, .5, 0), 35, .4, .1);
            this.discard();
            return;
        }

        Vec3 spiritWorldPos = SpiritWorldHandler.getCoordinatesInSpiritWorld(this.position(), spiritWorldLevel);
        Vec3 spiritWorldTargetPos = SpiritWorldHandler.getCoordinatesInSpiritWorld(new Vec3(destX, destY, destZ), spiritWorldLevel);

        int dragDuration = (int) (spiritWorldPos.distanceTo(spiritWorldTargetPos));

        Vec3 dir = spiritWorldTargetPos.subtract(spiritWorldPos).normalize();

        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(TELEPORT_RANGE), e -> e != this && e.isAlive())) {
            if(!(entity instanceof LivingEntity living) || casterSeq <= 2) {
                entity.teleportTo(level, destX, destY, destZ, Set.of(), entity.getYRot(), entity.getXRot());
                FxHandler.play(level, "teleport_arrive", new Vec3(destX, destY, destZ), 1.0);
                continue;
            }

            entity.teleportTo(spiritWorldLevel, spiritWorldPos.x(), spiritWorldPos.y(), spiritWorldPos.z(), Set.of(), entity.getYRot(), entity.getXRot());
            Vec3[] currentEntityPos = new Vec3[]{new Vec3(spiritWorldPos.toVector3f())};

            UUID[] taskId = new UUID[1];
            taskId[0] = ServerScheduler.scheduleForDuration(0, 1, dragDuration, () -> {
                if(!entity.isAlive() || ((LivingEntity) entity).isDeadOrDying() || !entity.level().equals(spiritWorldLevel)) {
                    ServerScheduler.cancel(taskId[0]);
                    return;
                }
                living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 5, false, false, false));
                Vec3 nextPos = currentEntityPos[0].add(dir.scale(1.0));
                entity.teleportTo(nextPos.x(), nextPos.y(), nextPos.z());
                currentEntityPos[0] = nextPos;

                ParticleUtil.spawnParticles(level, ParticleTypes.END_ROD, currentEntityPos[0].add(0, .5, 0), 35, .4, .1);
                ParticleUtil.spawnParticles(level, ParticleTypes.PORTAL, currentEntityPos[0].add(0, .5, 0), 35, .7, .1);

            }, () -> {
                entity.teleportTo((ServerLevel) this.level(), destX, destY, destZ, Set.of(), entity.getYRot(), entity.getXRot());
                FxHandler.play((ServerLevel) this.level(), "teleport_arrive", new Vec3(destX, destY, destZ), 1.0);
            }, level);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entity) {
        return new ClientboundAddEntityPacket(this, entity);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {
        if (compoundTag.contains("DestX")) {
            this.destX = compoundTag.getDouble("DestX");
        }
        if (compoundTag.contains("DestY")) {
            this.destY = compoundTag.getDouble("DestY");
        }
        if (compoundTag.contains("DestZ")) {
            this.destZ = compoundTag.getDouble("DestZ");
        }
        if(compoundTag.contains("Use")) {
            this.use = compoundTag.getInt("Use");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {
        compoundTag.putDouble("DestX", this.destX);
        compoundTag.putDouble("DestY", this.destY);
        compoundTag.putDouble("DestZ", this.destZ);
        compoundTag.putInt("Use", this.use);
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

    public double getDestX() {
        return destX;
    }

    public void setDestX(double destX) {
        this.destX = destX;
    }

    public double getDestY() {
        return destY;
    }

    public void setDestY(double destY) {
        this.destY = destY;
    }

    public double getDestZ() {
        return destZ;
    }

    public void setDestZ(double destZ) {
        this.destZ = destZ;
    }

    public void setDestination(double x, double y, double z) {
        this.destX = x;
        this.destY = y;
        this.destZ = z;
    }
}