package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Area of boiling blood (the /b_domen command).
 * Server: sounds and lifetime. Client: surface (BloodDomainRenderer) and particles (BloodDomainClient).
 * The terrain is computed with half-block precision (SUB = 2) using real collisions: steps, slabs, fences, etc.
 */
public class BloodDomainEntity extends Entity {
    /** Area radius, in blocks. */
    public static final float RADIUS = 10.0F;
    /** How many ticks the blood takes to spread to the full radius. */
    public static final int GROW_TICKS = 24;
    /** How many ticks the area exists (400 = 20 seconds). */
    public static final int DURATION_TICKS = 20 * 60 * 10;
    /** How many ticks at the end the area melts away over. */
    public static final int FADE_TICKS = 40;
    /** Blood layer thickness at the centre and at the edge (in blocks). */
    public static final float THICK_CENTER = 0.34F;
    public static final float THICK_EDGE = 0.16F;

    /** Half the grid size in blocks: radius + 1 block of margin for the "stain" around the area. */
    public static final int HALF = Mth.ceil(RADIUS) + 1;
    /** Grid size in blocks and in cells of 0.5 block. */
    public static final int BLOCKS = HALF * 2 + 1;
    public static final int SUBS = BLOCKS * 2;

    // terrain cache (on the client): ground top height in each 0.5 x 0.5 cell
    private final float[] heights = new float[SUBS * SUBS];
    private int gridX0;
    private int gridZ0;
    private boolean terrainReady;

    public BloodDomainEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    /** 0..1: fast spreading from the centre to the edge. */
    public float growth(float age) {
        float t = Mth.clamp(age / GROW_TICKS, 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }

    /** 1..0: smooth fade-out at the end of life. */
    public float visibility(float age) {
        return Mth.clamp((DURATION_TICKS - age) / FADE_TICKS, 0.0F, 1.0F);
    }

    /** Blood layer thickness at distance dist from the centre. */
    public static float thickness(double dist) {
        float f = (float) Mth.clamp(dist / RADIUS, 0.0, 1.0);
        return THICK_EDGE + (THICK_CENTER - THICK_EDGE) * (1.0F - f * f);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            if (this.tickCount % 40 == 0) {
                System.out.println("[BloodDomain] Client entity ticking at: " + this.position());
            }
            if (!this.terrainReady || this.tickCount % 20 == 0) {
                refreshTerrain();
            }

            BloodDomainClient.tick(this);
            return;
        }

        if (this.tickCount >= DURATION_TICKS) {
            this.discard();
        }

    }

    // ------------------------------------------------------------------ terrain

    /** Index (in cells of 0.5 block) of the grid start along X / Z. */
    public int subOriginX() {
        return this.gridX0 * 2;
    }

    public int subOriginZ() {
        return this.gridZ0 * 2;
    }

    /** Recomputes the ground top heights around (relative to the entity's Y). */
    public void refreshTerrain() {
        this.gridX0 = Mth.floor(getX()) - HALF;
        this.gridZ0 = Mth.floor(getZ()) - HALF;
        int sx0 = subOriginX();
        int sz0 = subOriginZ();
        for (int j = 0; j < SUBS; j++) {
            for (int i = 0; i < SUBS; i++) {
                double wx = (sx0 + i) * 0.5 + 0.25;     // cell centre
                double wz = (sz0 + j) * 0.5 + 0.25;
                int bx = Mth.floor(wx);
                int bz = Mth.floor(wz);
                this.heights[j * SUBS + i] = sampleHeight(bx, bz, wx - bx, wz - bz);
            }
        }
        this.terrainReady = true;
    }

    /** Top of the surface at point (fx, fz) inside the block of column bx, bz. */
    private float sampleHeight(int bx, int bz, double fx, double fz) {
        Level level = this.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(bx, Mth.floor(getY()) + 1, bz);
        for (int i = 0; i < 11; i++) {
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = shapeTop(shape, fx, fz);
                if (top >= 0.0) {
                    return (float) (pos.getY() + top - getY());
                }
            } else if (!state.getFluidState().isEmpty()) {
                // blood lies on the surface of water/lava
                return (float) (pos.getY() + state.getFluidState().getHeight(level, pos) - getY());
            }
            pos.move(Direction.DOWN);
        }
        return 0.0F; // no ground nearby - the surface is flat at the entity's level
    }

    /** Greatest collision height at point (fx, fz) of the block, or -1 if there is no collision at this point. */
    private static double shapeTop(VoxelShape shape, double fx, double fz) {
        if (shape == Shapes.block()) {
            return 1.0;
        }
        double best = -1.0;
        for (AABB b : shape.toAabbs()) {
            if (fx >= b.minX - 1.0E-6 && fx <= b.maxX + 1.0E-6
                    && fz >= b.minZ - 1.0E-6 && fz <= b.maxZ + 1.0E-6) {
                best = Math.max(best, b.maxY);
            }
        }
        return best;
    }

    /** Ground top height (relative to the entity's Y) in cell (sx, sz) on the absolute 0.5-block grid. */
    public float groundRelSub(int sx, int sz) {
        if (!this.terrainReady) {
            return 0.0F;
        }
        int i = Mth.clamp(sx - subOriginX(), 0, SUBS - 1);
        int j = Mth.clamp(sz - subOriginZ(), 0, SUBS - 1);
        return this.heights[j * SUBS + i];
    }

    /** Absolute Y of the blood's top surface at x, z (for particles). */
    public double surfaceY(double x, double z) {
        double dx = x - getX();
        double dz = z - getZ();
        return getY() + groundRelSub(Mth.floor(x * 2.0), Mth.floor(z * 2.0))
                + thickness(Math.sqrt(dx * dx + dz * dz));
    }
}
