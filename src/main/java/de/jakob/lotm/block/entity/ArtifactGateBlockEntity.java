package de.jakob.lotm.block.entity;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.beyonders.corruption.source.AbilityCorruptionSource;
import de.jakob.lotm.block.ModBlockEntities;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import de.jakob.lotm.block.custom.ArtifactGateBlock;
import de.jakob.lotm.block.custom.ArtifactBlock;
import de.jakob.lotm.block.custom.SealingCaseBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.FallingBlock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ArtifactGateBlockEntity extends BlockEntity {
    public static final int MAX_WIDTH = 20;
    public static final int MAX_HEIGHT = 10;
    public static final int MIN_CASE_SPACING = 1;
    private static final int SCAN_INTERVAL = 200;
    private static final double DRAIN_RADIUS = 100;
    private static final float DRAIN_FRACTION_PER_TICK = 0.00025f;
    private static final float ROOM_CORRUPTION = 0.5f;
    private static final float[] COST_PER_SECOND = {60f, 55f, 50f, 35f, 25f, 20f, 15f, 10f, 5f, 3f};

    private static final Set<ArtifactGateBlockEntity> LOADED = ConcurrentHashMap.newKeySet();

    private UUID owner;
    private int sequence = SealingCaseBlockEntity.UNATTUNED;
    private String pathway = "";
    private float stored = 0f;
    private float total = 0f;
    private float consumption = 0f;
    private boolean powered = false;
    private final Set<Long> room = new HashSet<>();
    private final List<BlockPos> cases = new ArrayList<>();
    private final List<BlockPos> artifacts = new ArrayList<>();
    private boolean roomValid = false;

    public ArtifactGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARTIFACT_GATE_BE.get(), pos, state);
    }

    public static float sealingCost(int artifactSequence) {
        return COST_PER_SECOND[Math.max(0, Math.min(9, artifactSequence))];
    }

    public boolean attuned() {
        return owner != null;
    }

    public UUID owner() {
        return owner;
    }

    public int sequence() {
        return sequence;
    }

    public boolean powered() {
        return powered && roomValid && attuned();
    }

    public boolean roomValid() {
        return roomValid;
    }

    public float stored() {
        return stored;
    }

    public float total() {
        return total;
    }

    public float consumption() {
        return consumption;
    }

    public boolean roomContains(BlockPos pos) {
        return roomValid && room.contains(pos.asLong());
    }

    public void charge(float amount) {
        stored += amount;
        total += amount;
        setChanged();
    }

    public List<BlockPos> cases() {
        return cases;
    }

    public static ArtifactGateBlockEntity gateFor(Level level, BlockPos pos) {
        for (ArtifactGateBlockEntity gate : LOADED) {
            if (gate.getLevel() == level && !gate.isRemoved() && gate.roomContains(pos)) return gate;
        }
        return null;
    }

    public void attune(Player player) {
        owner = player.getUUID();
        sequence = BeyonderData.getSequence(player);
        pathway = BeyonderData.getPathway(player);
        setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        LOADED.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
    }

    private static boolean wall(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ArtifactGateBlock) return true;
        if (state.getBlock() instanceof SealingCaseBlock || state.getBlock() instanceof ArtifactBlock) return false;
        return state.isCollisionShapeFullBlock(level, pos) && !(state.getBlock() instanceof FallingBlock) && !state.is(BlockTags.DIRT);
    }

    private void scanRoom(ServerLevel level) {
        room.clear();
        cases.clear();
        artifacts.clear();
        roomValid = false;
        BlockState gateState = getBlockState();
        if (!(gateState.getBlock() instanceof ArtifactGateBlock)) return;
        Direction facing = gateState.getValue(ArtifactGateBlock.FACING);
        List<BlockPos> starts = new ArrayList<>();
        for (int part = 0; part < ArtifactGateBlock.WIDTH * ArtifactGateBlock.HEIGHT; part++) {
            BlockPos partPos = worldPosition.relative(facing.getClockWise(), part % ArtifactGateBlock.WIDTH).above(part / ArtifactGateBlock.WIDTH);
            starts.add(partPos.relative(facing));
            starts.add(partPos.relative(facing.getOpposite()));
        }
        Set<Long> tried = new HashSet<>();
        for (BlockPos start : starts) {
            if (tried.contains(start.asLong()) || wall(level, start)) continue;
            Set<Long> visited = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            visited.add(start.asLong());
            boolean enclosed = true;
            int minX = start.getX(), minY = start.getY(), minZ = start.getZ(), maxX = minX, maxY = minY, maxZ = minZ;
            while (!queue.isEmpty()) {
                BlockPos pos = queue.poll();
                minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
                minY = Math.min(minY, pos.getY()); maxY = Math.max(maxY, pos.getY());
                minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
                if (!level.isLoaded(pos) || maxX - minX + 1 > MAX_WIDTH || maxZ - minZ + 1 > MAX_WIDTH || maxY - minY + 1 > MAX_HEIGHT) {
                    enclosed = false;
                    break;
                }
                for (Direction step : Direction.values()) {
                    BlockPos next = pos.relative(step);
                    if (visited.contains(next.asLong()) || wall(level, next)) continue;
                    visited.add(next.asLong());
                    queue.add(next);
                }
            }
            tried.addAll(visited);
            if (!enclosed) continue;
            room.addAll(visited);
            roomValid = true;
            for (long packed : visited) {
                BlockPos pos = BlockPos.of(packed);
                if (level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing) {
                    cases.add(pos);
                    if (owner != null && !worldPosition.equals(sealing.gatePos())) {
                        boolean locked = sealing.locked();
                        sealing.attuneToGate(this);
                        sealing.setLocked(locked);
                    }
                }
                if (level.getBlockEntity(pos) instanceof ArtifactBlockEntity) artifacts.add(pos);
            }
            return;
        }
    }

    public void serverTick(ServerLevel level) {
        if (level.getGameTime() % SCAN_INTERVAL == 0) scanRoom(level);
        if (level.getGameTime() % 20 != 0 || !attuned() || !roomValid) {
            if (!roomValid) powered = false;
            return;
        }
        AABB area = new AABB(worldPosition).inflate(DRAIN_RADIUS);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area,
                living -> BeyonderData.isBeyonder(living) && BeyonderData.getSequence(living) >= sequence
                        && living.distanceToSqr(worldPosition.getCenter()) <= DRAIN_RADIUS * DRAIN_RADIUS)) {
            float max = entity instanceof Player player ? BeyonderData.getMaxSpirituality(player)
                    : BeyonderData.getMaxSpirituality(BeyonderData.getPathway(entity), BeyonderData.getSequence(entity));
            float amount = Math.min(BeyonderData.getSpirituality(entity), max * DRAIN_FRACTION_PER_TICK * 20);
            if (amount <= 0) continue;
            BeyonderData.reduceSpirituality(entity, amount);
            stored += amount;
            total += amount;
        }
        if (!pathway.isEmpty()) {
            AbilityCorruptionSource corruption = new AbilityCorruptionSource(ROOM_CORRUPTION, CorruptionTarget.SPECIFIC_PATHWAY, pathway, pathway, OptionalInt.of(sequence));
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, roomBounds(), living -> roomContains(living.blockPosition()))) {
                CorruptionManager.applyCorruption(entity, corruption, false);
            }
        }
        consumption = 0f;
        for (BlockPos pos : cases) {
            if (level.getBlockEntity(pos) instanceof SealingCaseBlockEntity sealing && worldPosition.equals(sealing.gatePos())) consumption += sealing.gateCost();
        }
        for (BlockPos pos : artifacts) {
            if (level.getBlockEntity(pos) instanceof ArtifactBlockEntity artifact) consumption += artifact.gateCost(this);
        }
        powered = stored >= consumption;
        if (powered) stored -= consumption;
        setChanged();
    }

    private AABB roomBounds() {
        if (room.isEmpty()) return new AABB(worldPosition);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long packed : room) {
            BlockPos pos = BlockPos.of(packed);
            minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
            minY = Math.min(minY, pos.getY()); maxY = Math.max(maxY, pos.getY());
            minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
        }
        return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putInt("sequence", sequence);
        tag.putString("pathway", pathway);
        tag.putFloat("stored", stored);
        tag.putFloat("total", total);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        sequence = tag.contains("sequence") ? tag.getInt("sequence") : SealingCaseBlockEntity.UNATTUNED;
        pathway = tag.getString("pathway");
        stored = tag.getFloat("stored");
        total = tag.getFloat("total");
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ArtifactGateBlockEntity entity) {
        if (level instanceof ServerLevel serverLevel) entity.serverTick(serverLevel);
    }
}
