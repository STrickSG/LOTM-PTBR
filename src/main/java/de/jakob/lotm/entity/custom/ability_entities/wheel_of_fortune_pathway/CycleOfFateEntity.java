package de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway;

import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.CycleOfFateAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncCycleVeilPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.block.custom.ArtifactBlock;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Cycle of Fate Entity - Records and restores a region of the world
 *
 * Features:
 * - Records all blocks, blockstates, and block entities in an 80x80x80 radius
 * - Records all entities with their complete state (health, effects, inventory, etc.)
 * - Only spawnable via code
 * - Non-persistent (doesn't save)
 * - Disappears when owner is offline, in different dimension, or >100 blocks away
 * - Prevents overlapping instances
 * - Can restore the recorded state via trigger() method
 * - Prevents entities from leaving the recorded area
 */
public class CycleOfFateEntity extends Entity {
    private static final int RECORD_RADIUS = 40; // 80 block diameter = 40 block radius
    private static final int OWNER_MAX_DISTANCE = 100;

    // Track all active Cycle of Fate entities
    private static final Map<Level, Set<CycleOfFateEntity>> ACTIVE_ENTITIES = new WeakHashMap<>();

    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(CycleOfFateEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> MARKED =
            SynchedEntityData.defineId(CycleOfFateEntity.class, EntityDataSerializers.BOOLEAN);

    // Recorded world state
    private final Map<BlockPos, RecordedBlock> recordedBlocks = new HashMap<>();
    private final Map<UUID, RecordedEntity> recordedEntities = new HashMap<>();
    private final Set<UUID> trackedEntityUUIDs = new HashSet<>();
    private BlockPos centerPos;
    private boolean hasRecorded = false;
    private boolean isRestoring = false;
    private int markKind = -1;
    private UUID markId;
    private boolean paused;
    private int rollbackTicker;

    public CycleOfFateEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(MARKED, false);
    }

    /**
     * Sets the owner of this Cycle of Fate
     */
    public void setOwner(@Nullable LivingEntity owner) {
        if (owner != null) {
            this.entityData.set(OWNER_UUID, Optional.of(owner.getUUID()));
        } else {
            this.entityData.set(OWNER_UUID, Optional.empty());
        }
    }

    /**
     * Gets the owner entity if present
     */
    @Nullable
    public LivingEntity getOwner() {
        Optional<UUID> ownerUUID = this.entityData.get(OWNER_UUID);
        if (ownerUUID.isPresent() && this.level() instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(ownerUUID.get());
            if (entity instanceof LivingEntity livingEntity) {
                return livingEntity;
            }
        }
        return null;
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER_UUID).orElse(null);
    }

    private boolean isOwner(Entity entity) {
        UUID owner = getOwnerUUID();
        return owner != null && owner.equals(entity.getUUID());
    }

    public void mark(int kind, @Nullable UUID id) {
        this.markKind = kind;
        this.markId = id;
        this.entityData.set(MARKED, true);
    }

    public boolean marked() {
        return this.entityData.get(MARKED);
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean paused() {
        return paused;
    }

    /**
     * Check if another Cycle of Fate would overlap with this position
     */
    public static boolean wouldOverlap(Level level, BlockPos pos) {
        Set<CycleOfFateEntity> entities = ACTIVE_ENTITIES.get(level);
        if (entities == null) return false;

        // Clean up dead entities
        entities.removeIf(Entity::isRemoved);

        for (CycleOfFateEntity existing : entities) {
            if (existing.centerPos != null) {
                double distance = Math.sqrt(pos.distSqr(existing.centerPos));
                // Two circles overlap if distance < radius1 + radius2
                if (distance < RECORD_RADIUS * 2) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean covers(Level level, BlockPos pos) {
        Set<CycleOfFateEntity> entities = ACTIVE_ENTITIES.get(level);
        if (entities == null) return false;
        entities.removeIf(Entity::isRemoved);
        for (CycleOfFateEntity existing : entities) {
            if (existing.centerPos != null && pos.distSqr(existing.centerPos) < (double) RECORD_RADIUS * RECORD_RADIUS) return true;
        }
        return false;
    }

    public static boolean markedOverlap(Level level, BlockPos pos) {
        Set<CycleOfFateEntity> entities = ACTIVE_ENTITIES.get(level);
        if (entities == null) return false;
        entities.removeIf(Entity::isRemoved);
        for (CycleOfFateEntity existing : entities) {
            if (!existing.marked() || existing.centerPos == null) continue;
            if (Math.sqrt(pos.distSqr(existing.centerPos)) < RECORD_RADIUS * 2) return true;
        }
        return false;
    }

    /**
     * Records the current state of the area
     */
    public void recordArea() {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        if (hasRecorded) return;

        this.centerPos = this.blockPosition();

        // Record all blocks in radius
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        for (int x = -RECORD_RADIUS; x <= RECORD_RADIUS; x++) {
            for (int y = -RECORD_RADIUS; y <= RECORD_RADIUS; y++) {
                for (int z = -RECORD_RADIUS; z <= RECORD_RADIUS; z++) {
                    // Check if within spherical radius
                    if (x*x + y*y + z*z <= RECORD_RADIUS * RECORD_RADIUS) {
                        mutablePos.set(centerPos.getX() + x, centerPos.getY() + y, centerPos.getZ() + z);
                        BlockPos immutablePos = mutablePos.immutable();

                        BlockState state = serverLevel.getBlockState(immutablePos);
                        if (state.getBlock() instanceof ArtifactBlock) continue;
                        BlockEntity blockEntity = serverLevel.getBlockEntity(immutablePos);

                        RecordedBlock recordedBlock = new RecordedBlock(
                                state,
                                blockEntity != null ? blockEntity.saveWithFullMetadata(serverLevel.registryAccess()) : null
                        );
                        recordedBlocks.put(immutablePos, recordedBlock);
                    }
                }
            }
        }

        // Record all entities in radius
        AABB boundingBox = new AABB(centerPos).inflate(RECORD_RADIUS);
        List<Entity> entities = serverLevel.getEntities(this, boundingBox, entity ->
                !(entity instanceof CycleOfFateEntity));

        for (Entity entity : entities) {
            if (marked() && isOwner(entity)) continue;
            if (entity.isAlive()) {
                RecordedEntity recordedEntity = RecordedEntity.fromEntity(entity);
                if (recordedEntity != null) {
                    recordedEntities.put(entity.getUUID(), recordedEntity);
                    trackedEntityUUIDs.add(entity.getUUID());
                }
            }
        }

        hasRecorded = true;

        // Register this entity as active
        ACTIVE_ENTITIES.computeIfAbsent(level(), k -> Collections.newSetFromMap(new WeakHashMap<>()))
                .add(this);
        sync(serverLevel.getServer());
    }

    /**
     * Triggers the restoration of the recorded area
     * @param trigger The entity attempting to trigger (must be owner)
     * @return true if restoration was successful
     */
    public boolean trigger(LivingEntity trigger) {
        if (!(this.level() instanceof ServerLevel serverLevel)) return false;
        if (!hasRecorded) return false;
        if (isRestoring) return false;

        // Check if trigger is the owner
        UUID ownerUUID = getOwnerUUID();
        if (ownerUUID == null || !ownerUUID.equals(trigger.getUUID())) {
            return false;
        }

        if (!restore()) return false;
        this.discard();
        return true;
    }

    public boolean restore() {
        if (!(this.level() instanceof ServerLevel serverLevel)) return false;
        if (!hasRecorded || isRestoring || centerPos == null) return false;
        isRestoring = true;

        // Restore all blocks
        for (Map.Entry<BlockPos, RecordedBlock> entry : recordedBlocks.entrySet()) {
            BlockPos pos = entry.getKey();
            RecordedBlock recordedBlock = entry.getValue();

            // Set block state
            serverLevel.setBlock(pos, recordedBlock.state, 3);

            // Restore block entity if it had one
            if (recordedBlock.blockEntityData != null) {
                BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
                if (blockEntity != null) {
                    blockEntity.loadWithComponents(recordedBlock.blockEntityData, serverLevel.registryAccess());
                    blockEntity.setChanged();
                }
            }
        }


        // Remove entities that weren't in the recording
        UUID ownerUUID = getOwnerUUID();
        AABB boundingBox = new AABB(centerPos).inflate(RECORD_RADIUS);
        List<Entity> currentEntities = serverLevel.getEntities(this, boundingBox, entity ->
                !(entity instanceof CycleOfFateEntity) && (ownerUUID == null || !entity.getUUID().equals(ownerUUID)));

        for (Entity entity : currentEntities) {
            if (!trackedEntityUUIDs.contains(entity.getUUID()) && !(entity instanceof Player)) {
                entity.discard();
            }
        }

        for (ItemEntity item : serverLevel.getEntitiesOfClass(ItemEntity.class, boundingBox.inflate(16))) {
            if (!item.isRemoved() && !trackedEntityUUIDs.contains(item.getUUID()) && droppedByMember(item)) {
                item.discard();
            }
        }

        // Undo Marionette Controlling
        List<Player> players = serverLevel.getEntitiesOfClass(Player.class, boundingBox);
        for(Player player : players) {
            if(player instanceof ServerPlayer serverPlayer) {
                ControllingUtils.cancel(serverPlayer, 0, true, false);
            }
        }

        // Restore recorded entities
        for (Map.Entry<UUID, RecordedEntity> entry : recordedEntities.entrySet()) {
            UUID entityUUID = entry.getKey();
            if (marked() && ownerUUID != null && ownerUUID.equals(entityUUID)) continue;
            RecordedEntity recordedEntity = entry.getValue();

            Entity existingEntity = serverLevel.getEntity(entityUUID);

            // Skip if entity has died
            if (existingEntity != null && !existingEntity.isAlive()) {
                continue;
            }

            // Restore or recreate entity
            if (existingEntity != null) {
                recordedEntity.restoreTo(existingEntity, serverLevel);
            } else {
                // Entity was removed, recreate it
                Entity newEntity = recordedEntity.recreate(serverLevel);
                if (newEntity != null) {
                    serverLevel.addFreshEntity(newEntity);
                }
            }
        }

        for (LivingEntity living : serverLevel.getEntitiesOfClass(LivingEntity.class, boundingBox)) {
            TwilightAging.clear(living);
        }
        isRestoring = false;
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        if (marked()) {
            if (!markLives(serverLevel)) {
                this.discard();
                return;
            }
            coil(serverLevel);
            admit(serverLevel);
            seal(serverLevel);
            cutProjectiles(serverLevel);
            holdItems(serverLevel);
            if (!paused && ++rollbackTicker >= 300) {
                rollbackTicker = 0;
                restore();
            }
            return;
        }

        // Check if should be removed
        LivingEntity owner = getOwner();
        if (owner == null || owner.isRemoved() || !owner.isAlive()) {
            this.discard();
            return;
        }

        // Check if owner is in different dimension
        if (!owner.level().equals(this.level())) {
            this.discard();
            return;
        }

        // Check if owner is too far away
        if (owner.distanceToSqr(this) > OWNER_MAX_DISTANCE * OWNER_MAX_DISTANCE) {
            this.discard();
            return;
        }

        if (!hasRecorded || centerPos == null) return;
        seal(serverLevel);
        reject(serverLevel);
        cutProjectiles(serverLevel);
        holdItems(serverLevel);
    }

    private boolean markLives(ServerLevel level) {
        if (markKind == 0) return centerPos != null && !level.getBlockState(centerPos).isAir();
        if (markId == null) return false;
        Entity entity = level.getEntity(markId);
        if (entity == null || entity.isRemoved()) return false;
        if (markKind == 1) return entity instanceof ItemEntity item && !item.getItem().isEmpty();
        return entity instanceof LivingEntity living && living.isAlive();
    }

    private void coil(ServerLevel level) {
        if (tickCount % 4 != 0) return;
        Vec3 center = centerPos == null ? position() : Vec3.atCenterOf(centerPos);
        if (markKind != 0 && markId != null && level.getEntity(markId) != null) {
            Entity mark = level.getEntity(markId);
            center = mark.position().add(0, mark.getBbHeight() * 0.5, 0);
        }
        double angle = (tickCount % 80) / 80.0 * Math.PI * 2;
        for (int i = 0; i < 10; i++) {
            double turn = angle + i * Math.PI * 2 / 10;
            level.sendParticles(ParticleTypes.SOUL, center.x + Math.cos(turn) * 1.1, center.y + Math.sin(turn * 2) * 0.35, center.z + Math.sin(turn) * 1.1, 1, 0, 0, 0, 0);
        }
    }

    private void admit(ServerLevel level) {
        if (centerPos == null) return;
        Vec3 center = Vec3.atCenterOf(centerPos);
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        AABB box = new AABB(centerPos).inflate(RECORD_RADIUS);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!living.isAlive() || isOwner(living) || living.position().distanceToSqr(center) >= limit) continue;
            if (!trackedEntityUUIDs.add(living.getUUID())) continue;
            RecordedEntity recorded = RecordedEntity.fromEntity(living);
            if (recorded == null) {
                trackedEntityUUIDs.remove(living.getUUID());
                continue;
            }
            recordedEntities.put(living.getUUID(), recorded);
            if (living instanceof ServerPlayer player) player.setRespawnPosition(level.dimension(), player.blockPosition(), player.getYRot(), true, false);
        }
    }

    private void seal(ServerLevel level) {
        if (centerPos == null) return;
        Vec3 center = Vec3.atCenterOf(centerPos);
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        for (UUID id : List.copyOf(trackedEntityUUIDs)) {
            if (marked() && id.equals(getOwnerUUID())) continue;
            Entity entity = level.getEntity(id);
            if (entity == null) entity = level.getServer().getPlayerList().getPlayer(id);
            if (entity == null || !entity.isAlive()) continue;
            boolean here = entity.level() == level;
            if (here && entity.position().distanceToSqr(center) < limit) continue;
            Vec3 spot = center;
            if (here) {
                Vec3 direction = entity.position().subtract(center);
                if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0, 0, 1);
                else direction = direction.normalize();
                spot = center.add(direction.scale(RECORD_RADIUS - 1));
            }
            if (entity instanceof ServerPlayer player) player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot());
            else entity.teleportTo(spot.x, spot.y, spot.z);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.fallDistance = 0;
        }
    }

    private void reject(ServerLevel level) {
        if (centerPos == null) return;
        Vec3 center = Vec3.atCenterOf(centerPos);
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        AABB box = new AABB(centerPos).inflate(RECORD_RADIUS);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!living.isAlive() || trackedEntityUUIDs.contains(living.getUUID())) continue;
            if (living.position().distanceToSqr(center) >= limit) continue;
            Vec3 direction = living.position().subtract(center);
            if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0, 0, 1);
            else direction = direction.normalize();
            Vec3 spot = center.add(direction.scale(RECORD_RADIUS + 1));
            if (living instanceof ServerPlayer player) player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot());
            else living.teleportTo(spot.x, spot.y, spot.z);
            living.setDeltaMovement(Vec3.ZERO);
            living.fallDistance = 0;
        }
    }

    private boolean droppedByMember(ItemEntity item) {
        Entity thrower = item.getOwner();
        return thrower != null && trackedEntityUUIDs.contains(thrower.getUUID());
    }

    private void holdItems(ServerLevel level) {
        if (centerPos == null) return;
        Vec3 center = Vec3.atCenterOf(centerPos);
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        AABB box = new AABB(centerPos).inflate(RECORD_RADIUS + 16);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (item.position().distanceToSqr(center) < limit || !droppedByMember(item)) continue;
            Vec3 direction = item.position().subtract(center);
            if (direction.lengthSqr() < 1.0E-4) direction = new Vec3(0, 0, 1);
            else direction = direction.normalize();
            Vec3 spot = center.add(direction.scale(RECORD_RADIUS - 1));
            item.teleportTo(spot.x, spot.y, spot.z);
            item.setDeltaMovement(Vec3.ZERO);
        }
    }

    private void cutProjectiles(ServerLevel level) {
        if (centerPos == null) return;
        Vec3 center = Vec3.atCenterOf(centerPos);
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        AABB box = new AABB(centerPos).inflate(RECORD_RADIUS + 16);
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, box)) {
            Entity shooter = projectile.getOwner();
            boolean projectileInside = projectile.position().distanceToSqr(center) < limit;
            if (shooter == null) {
                if (projectileInside) projectile.discard();
                continue;
            }
            boolean ownerInside = cycleOf(shooter) == this || (shooter.level() == level && shooter.position().distanceToSqr(center) < limit);
            if (ownerInside) {
                double soft = (RECORD_RADIUS + 4.0) * (RECORD_RADIUS + 4.0);
                if (projectile.position().distanceToSqr(center) > soft) projectile.discard();
            } else if (projectileInside) projectile.discard();
        }
    }

    public static void sync(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ArrayList<Double> packed = new ArrayList<>();
            ArrayList<Integer> members = new ArrayList<>();
            Set<CycleOfFateEntity> found = ACTIVE_ENTITIES.get(player.serverLevel());
            if (found != null) {
                for (CycleOfFateEntity cycle : List.copyOf(found)) {
                    if (cycle.isRemoved() || !cycle.hasRecorded || cycle.centerPos == null) continue;
                    Vec3 center = Vec3.atCenterOf(cycle.centerPos);
                    packed.add(center.x);
                    packed.add(center.y);
                    packed.add(center.z);
                    packed.add((double) RECORD_RADIUS);
                    packed.add(cycle.marked() ? 0.0 : 1.0);
                    List<Integer> ids = cycle.memberIds(!cycle.marked());
                    members.add(ids.size());
                    members.addAll(ids);
                }
            }
            CycleOfFateAbility.pack(player.serverLevel(), packed, members);
            PacketHandler.sendToPlayer(player, new SyncCycleVeilPacket(packed, members));
        }
    }

    public static boolean separated(Entity first, Entity second) {
        if (first == null || second == null || first == second) return false;
        if (cycleOf(first) != cycleOf(second)) return true;
        return CycleOfFateAbility.splits(first, second);
    }

    public static boolean inside(Level level, Vec3 pos) {
        return level instanceof ServerLevel serverLevel && cycleAt(serverLevel, pos) != null;
    }

    public static boolean separated(Entity entity, Vec3 pos) {
        if (entity == null || pos == null || !(entity.level() instanceof ServerLevel level)) return false;
        if (cycleOf(entity) != cycleAt(level, pos)) return true;
        return CycleOfFateAbility.splits(entity, pos);
    }

    @Nullable
    private static CycleOfFateEntity cycleOf(Entity entity) {
        CycleOfFateEntity member = memberOf(entity);
        if (member != null) return member;
        CycleOfFateEntity closed = closedMember(entity);
        if (closed != null) return closed;
        if (!(entity.level() instanceof ServerLevel level)) return null;
        return markedCycle(level, entity.position());
    }

    @Nullable
    private static CycleOfFateEntity closedMember(Entity entity) {
        UUID id = entity.getUUID();
        for (Set<CycleOfFateEntity> set : ACTIVE_ENTITIES.values()) {
            for (CycleOfFateEntity cycle : set) {
                if (cycle.isRemoved() || cycle.marked() || !cycle.hasRecorded) continue;
                if (cycle.trackedEntityUUIDs.contains(id)) return cycle;
            }
        }
        return null;
    }

    @Nullable
    private static CycleOfFateEntity cycleAt(ServerLevel level, Vec3 pos) {
        CycleOfFateEntity marked = markedCycle(level, pos);
        if (marked != null) return marked;
        Set<CycleOfFateEntity> found = ACTIVE_ENTITIES.get(level);
        if (found == null) return null;
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        for (CycleOfFateEntity cycle : found) {
            if (cycle.isRemoved() || cycle.marked() || cycle.centerPos == null) continue;
            if (pos.distanceToSqr(Vec3.atCenterOf(cycle.centerPos)) < limit) return cycle;
        }
        return null;
    }

    @Nullable
    private static CycleOfFateEntity memberOf(Entity entity) {
        UUID id = entity.getUUID();
        for (Set<CycleOfFateEntity> set : ACTIVE_ENTITIES.values()) {
            for (CycleOfFateEntity cycle : set) {
                if (cycle.isRemoved() || !cycle.marked() || id.equals(cycle.getOwnerUUID())) continue;
                if (cycle.trackedEntityUUIDs.contains(id)) return cycle;
            }
        }
        return null;
    }

    private List<Integer> memberIds(boolean includeOwner) {
        ArrayList<Integer> ids = new ArrayList<>();
        if (!(level() instanceof ServerLevel level)) return ids;
        for (UUID id : trackedEntityUUIDs) {
            if (!includeOwner && id.equals(getOwnerUUID())) continue;
            Entity entity = level.getEntity(id);
            if (entity == null) entity = level.getServer().getPlayerList().getPlayer(id);
            if (entity != null && entity.level() == level) ids.add(entity.getId());
        }
        return ids;
    }

    @Nullable
    private static CycleOfFateEntity markedCycle(ServerLevel level, Vec3 pos) {
        Set<CycleOfFateEntity> found = ACTIVE_ENTITIES.get(level);
        if (found == null) return null;
        double limit = (double) RECORD_RADIUS * RECORD_RADIUS;
        for (CycleOfFateEntity cycle : found) {
            if (cycle.isRemoved() || !cycle.marked() || cycle.centerPos == null) continue;
            if (pos.distanceToSqr(Vec3.atCenterOf(cycle.centerPos)) < limit) return cycle;
        }
        return null;
    }

    @Override
    public void remove(RemovalReason reason) {
        Level level = this.level();
        super.remove(reason);
        Set<CycleOfFateEntity> entities = ACTIVE_ENTITIES.get(level);
        if (entities != null) entities.remove(this);
        if (level instanceof ServerLevel server) sync(server.getServer());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        // Intentionally empty - entity should not persist
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        // Intentionally empty - entity should not persist
    }

    @Override
    public boolean shouldBeSaved() {
        return false; // Never save this entity
    }

    // Recorded block data
    private static class RecordedBlock {
        final BlockState state;
        final CompoundTag blockEntityData;

        RecordedBlock(BlockState state, @Nullable CompoundTag blockEntityData) {
            this.state = state;
            this.blockEntityData = blockEntityData;
        }
    }

    // Recorded entity data
    private static class RecordedEntity {
        final CompoundTag entityData;
        final Vec3 position;
        final Vec3 motion;
        final float yRot;
        final float xRot;

        // Living entity specific data
        final Integer airSupply;
        final List<MobEffectInstance> effects;
        final CompoundTag inventoryData;
        final Integer foodLevel;
        final Float saturation;
        final Float health;

        private RecordedEntity(CompoundTag entityData, Vec3 position, Vec3 motion,
                               float yRot, float xRot, @Nullable Float health,
                               @Nullable Integer airSupply, @Nullable List<MobEffectInstance> effects,
                               @Nullable CompoundTag inventoryData, @Nullable Integer foodLevel,
                               @Nullable Float saturation) {
            this.entityData = entityData;
            this.position = position;
            this.motion = motion;
            this.yRot = yRot;
            this.xRot = xRot;
            this.health = health;
            this.airSupply = airSupply;
            this.effects = effects;
            this.inventoryData = inventoryData;
            this.foodLevel = foodLevel;
            this.saturation = saturation;
        }

        @Nullable
        static RecordedEntity fromEntity(Entity entity) {
            CompoundTag nbt = new CompoundTag();
            entity.saveWithoutId(nbt);

            Vec3 position = entity.position();
            Vec3 motion = entity.getDeltaMovement();
            float yRot = entity.getYRot();
            float xRot = entity.getXRot();

            Float health = null;
            Integer airSupply = null;
            List<MobEffectInstance> effects = null;
            CompoundTag inventoryData = null;
            Integer foodLevel = null;
            Float saturation = null;

            if (entity instanceof LivingEntity livingEntity) {
                health = livingEntity.getHealth();
                airSupply = livingEntity.getAirSupply();
                effects = new ArrayList<>(livingEntity.getActiveEffects());

                // Save inventory for players and mobs with inventory
                if (entity instanceof Player player) {
                    inventoryData = new CompoundTag();
                    ListTag inventoryList = new ListTag();
                    player.getInventory().save(inventoryList);
                    inventoryData.put("Inventory", inventoryList);

                    foodLevel = player.getFoodData().getFoodLevel();
                    saturation = player.getFoodData().getSaturationLevel();
                } else if (livingEntity instanceof Mob mob) {
                    // Save mob inventory if applicable
                    inventoryData = new CompoundTag();
                    ListTag armorItems = new ListTag();
                    ListTag handItems = new ListTag();

                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        ItemStack itemStack = mob.getItemBySlot(slot);
                        if (!itemStack.isEmpty()) {
                            CompoundTag itemTag = new CompoundTag();
                            itemStack.save(mob.level().registryAccess(), itemTag);
                            if (slot.getType() == EquipmentSlot.Type.HAND) {
                                handItems.add(itemTag);
                            } else if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                                armorItems.add(itemTag);
                            }
                        }
                    }
                    inventoryData.put("ArmorItems", armorItems);
                    inventoryData.put("HandItems", handItems);
                }
            }

            return new RecordedEntity(nbt, position, motion, yRot, xRot, health,
                    airSupply, effects, inventoryData, foodLevel, saturation);
        }

        void restoreTo(Entity entity, ServerLevel level) {
            // Restore position and rotation
            entity.teleportTo(position.x, position.y, position.z);
            entity.setYRot(yRot);
            entity.setXRot(xRot);
            entity.setDeltaMovement(motion);

            // Restore living entity data
            if (entity instanceof LivingEntity livingEntity) {
                if (health != null) livingEntity.setHealth(health);
                if (airSupply != null) {
                    livingEntity.setAirSupply(airSupply);
                }
                if (effects != null) {
                    livingEntity.removeAllEffects();
                    for (MobEffectInstance effect : effects) {
                        livingEntity.addEffect(new MobEffectInstance(effect));
                    }
                }

                // Restore inventory
                if (inventoryData != null) {
                    if (entity instanceof Player player) {
                        if (inventoryData.contains("Inventory")) {
                            ListTag inventoryList = inventoryData.getList("Inventory", 10);
                            player.getInventory().load(inventoryList);
                        }
                        if (foodLevel != null) {
                            player.getFoodData().setFoodLevel(foodLevel);
                        }
                        if (saturation != null) {
                            player.getFoodData().setSaturation(saturation);
                        }
                    } else if (livingEntity instanceof Mob mob) {
                        if (inventoryData.contains("ArmorItems")) {
                            ListTag armorItems = inventoryData.getList("ArmorItems", 10);
                            // Restore armor items
                        }
                        if (inventoryData.contains("HandItems")) {
                            ListTag handItems = inventoryData.getList("HandItems", 10);
                            // Restore hand items
                        }
                    }
                }
            }

            // Restore additional NBT data
            entity.load(entityData);
        }

        @Nullable
        Entity recreate(ServerLevel level) {
            try {
                Optional<EntityType<?>> entityTypeOpt = EntityType.by(entityData);
                if (entityTypeOpt.isPresent()) {
                    Entity entity = entityTypeOpt.get().create(level);
                    if (entity != null) {
                        entity.load(entityData);
                        restoreTo(entity, level);
                        return entity;
                    }
                }
            } catch (Exception e) {
                // Log error if entity recreation fails
                e.printStackTrace();
            }
            return null;
        }
    }
}