package de.jakob.lotm.beyonders.abilities.mother.earth;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.mother.MotherUtil;
import de.jakob.lotm.util.mixin.LivingEntityJumpAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class EarthTravel {

    public enum Mode {
        NONE(0), UNDERGROUND(3), NATURE(10);

        public final float speedFactor;

        Mode(float speedFactor) {
            this.speedFactor = speedFactor;
        }
    }

    public static final String UNDERGROUND_ID = "underground_travel_ability";
    public static final String NATURE_ID = "become_one_with_nature_ability";

    private static final double WALK_FACTOR = 2.158;
    private static final double SINK_SPEED = 0.16;
    private static final double MAX_STEP = 0.45;

    private EarthTravel() {
    }

    public static Mode mode(LivingEntity entity) {
        if (!(entity instanceof Player) || LOTMCraft.abilityHandler == null) return Mode.NONE;
        if (active(entity, NATURE_ID)) return Mode.NATURE;
        if (active(entity, UNDERGROUND_ID)) return Mode.UNDERGROUND;
        return Mode.NONE;
    }

    public static boolean isTravelling(LivingEntity entity) {
        return mode(entity) != Mode.NONE;
    }

    private static boolean active(LivingEntity entity, String id) {
        Ability ability = LOTMCraft.abilityHandler.getById(id);
        return ability instanceof ToggleAbility toggle && toggle.isActiveForEntity(entity);
    }

    public static boolean passable(Mode mode, Level level, BlockPos pos, BlockState state) {
        if (state.isAir()) return true;
        if (mode == Mode.UNDERGROUND) return MotherUtil.isSoil(state);
        return state.getDestroySpeed(level, pos) >= 0;
    }

    public static boolean submergedInSoil(Level level, AABB box) {
        return forEachBlock(level, box, (pos, state) -> !state.isAir() && MotherUtil.isSoil(state));
    }

    public static boolean clear(Mode mode, Level level, AABB box) {
        return forEachBlock(level, box, (pos, state) -> passable(mode, level, pos, state));
    }

    public static boolean anchored(Level level, AABB box) {
        return !forEachBlock(level, box.inflate(1.0), (pos, state) -> state.isAir() || !state.getFluidState().isEmpty());
    }

    public static final int NATURE_HOVER = 20;

    public static boolean nearLand(Level level, AABB box, int range) {
        if (anchored(level, box)) return true;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = Mth.floor(box.minY);
        for (double x : new double[]{box.minX, (box.minX + box.maxX) / 2, box.maxX}) {
            for (double z : new double[]{box.minZ, (box.minZ + box.maxZ) / 2, box.maxZ}) {
                for (int dy = 1; dy <= range; dy++) {
                    cursor.set(Mth.floor(x), minY - dy, Mth.floor(z));
                    if (cursor.getY() < level.getMinBuildHeight()) break;
                    BlockState state = level.getBlockState(cursor);
                    if (!state.isAir() && state.getFluidState().isEmpty()) return true;
                }
            }
        }
        return false;
    }

    private interface BlockTest {
        boolean test(BlockPos pos, BlockState state);
    }

    private static boolean forEachBlock(Level level, AABB box, BlockTest test) {
        AABB b = box.deflate(1.0E-3);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(b.minX); x <= Mth.floor(b.maxX); x++) {
            for (int y = Mth.floor(b.minY); y <= Mth.floor(b.maxY); y++) {
                for (int z = Mth.floor(b.minZ); z <= Mth.floor(b.maxZ); z++) {
                    cursor.set(x, y, z);
                    if (!test.test(cursor, level.getBlockState(cursor))) return false;
                }
            }
        }
        return true;
    }

    public static void clientTravel(Player player, Vec3 input) {
        Mode mode = mode(player);
        Level level = player.level();
        player.fallDistance = 0;

        if (mode == Mode.UNDERGROUND && !submergedInSoil(level, player.getBoundingBox())) {
            Vec3 down = new Vec3(0, -SINK_SPEED, 0);
            if (clear(mode, level, player.getBoundingBox().move(down))) player.setPos(player.position().add(down));
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 flatLeft = new Vec3(look.z, 0, -look.x).normalize();
        double vertical = (((LivingEntityJumpAccessor) player).lotm$isJumping() ? 1 : 0) - (player.isShiftKeyDown() ? 1 : 0);
        Vec3 wish = look.scale(input.z).add(flatLeft.scale(input.x)).add(0, vertical, 0);
        if (wish.lengthSqr() > 1) wish = wish.normalize();

        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * WALK_FACTOR * mode.speedFactor;
        Vec3 motion = wish.scale(speed);
        Vec3 velocity = player.getDeltaMovement().lerp(motion, 0.45);
        if (velocity.lengthSqr() < 1.0E-5) velocity = Vec3.ZERO;

        Vec3 moved = moveConstrained(player, mode, velocity);
        player.setDeltaMovement(moved);
        player.setOnGround(false);
        player.calculateEntityAnimation(false);
    }

    private static Vec3 moveConstrained(Player player, Mode mode, Vec3 velocity) {
        Level level = player.level();
        int steps = Math.max(1, Mth.ceil(velocity.length() / MAX_STEP));
        Vec3 step = velocity.scale(1.0 / steps);
        Vec3 total = Vec3.ZERO;
        for (int i = 0; i < steps; i++) {
            Vec3 applied = Vec3.ZERO;
            for (Vec3 axis : new Vec3[]{new Vec3(step.x, 0, 0), new Vec3(0, 0, step.z), new Vec3(0, step.y, 0)}) {
                if (axis.lengthSqr() == 0) continue;
                AABB next = player.getBoundingBox().move(axis);
                if (!allowed(mode, level, next)) continue;
                player.setPos(player.position().add(axis));
                applied = applied.add(axis);
            }
            total = total.add(applied);
            if (applied.lengthSqr() == 0) break;
        }
        return total;
    }

    private static boolean allowed(Mode mode, Level level, AABB box) {
        if (mode == Mode.UNDERGROUND) return submergedInSoil(level, box);
        return clear(mode, level, box) && nearLand(level, box, NATURE_HOVER);
    }

    public static boolean canBurrow(Player player) {
        if (!player.onGround()) return false;
        Level level = player.level();
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        for (int i = 0; i < 3; i++) {
            BlockState state = level.getBlockState(feet.below(i));
            if (state.isAir() || !MotherUtil.isSoil(state)) return false;
        }
        return true;
    }

    @Nullable
    public static Vec3 findSurface(Player player, int range) {
        Level level = player.level();
        AABB box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(Vec3.ZERO);
        BlockPos origin = player.blockPosition();
        for (int dy = 0; dy <= range; dy++) {
            Vec3 spot = standable(level, box, origin.above(dy));
            if (spot != null) return spot;
        }
        for (int r = 1; r <= range; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != r) continue;
                        Vec3 spot = standable(level, box, origin.offset(dx, dy, dz));
                        if (spot != null) return spot;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 standable(Level level, AABB playerBox, BlockPos feet) {
        Vec3 spot = Vec3.atBottomCenterOf(feet);
        if (!level.noCollision(playerBox.move(spot))) return null;
        BlockPos below = feet.below();
        if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return null;
        if (!level.getFluidState(feet).isEmpty()) return null;
        return spot;
    }
}
