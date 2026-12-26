package de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway;

import de.jakob.lotm.beyonders.abilities.red_priest.weaponize.Payload;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ThrownWeaponEntity extends ThrowableItemProjectile {

    public enum Mode {
        CANNONBALL, AUGMENTED, ARTILLERY;

        static Mode byId(int id) {
            Mode[] values = values();
            return id >= 0 && id < values.length ? values[id] : CANNONBALL;
        }
    }

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(ThrownWeaponEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAME = SynchedEntityData.defineId(ThrownWeaponEntity.class, EntityDataSerializers.INT);

    private static final int MAX_LIFE = 20 * 20;
    private static final float AUGMENTED_BREAKABLE = 9f;

    private float charge = 1f;
    private float damage = 10f;
    private boolean griefing;
    private int blockBudget;
    private int entityBudget;
    private long forcedChunk = Long.MIN_VALUE;
    private final Set<UUID> struck = new HashSet<>();

    public ThrownWeaponEntity(EntityType<? extends ThrownWeaponEntity> type, Level level) {
        super(type, level);
    }

    public ThrownWeaponEntity(Level level, LivingEntity owner, ItemStack item, Mode mode, float charge, float damage) {
        super(ModEntities.THROWN_WEAPON.get(), owner, level);
        setItem(item.copyWithCount(1));
        entityData.set(MODE, mode.ordinal());
        entityData.set(FLAME, BeyonderData.getSequence(owner));
        this.charge = charge;
        this.damage = damage;
        this.griefing = BeyonderData.isGriefingEnabled(owner);
        Payload payload = payload();
        this.blockBudget = switch (mode) {
            case AUGMENTED -> 40;
            case ARTILLERY -> payload == Payload.DENSE || payload == Payload.ARROW ? 5 : 0;
            case CANNONBALL -> switch (payload) {
                case ARROW -> 2 + Math.round(5 * charge);
                case DENSE -> 1 + Math.round(3 * charge);
                default -> 0;
            };
        };
        this.entityBudget = payload == Payload.ARROW ? 4 : payload == Payload.DENSE ? 2 : 0;
    }

    public void forceChunk(ServerLevel level) {
        int cx = BlockPos.containing(position()).getX() >> 4, cz = BlockPos.containing(position()).getZ() >> 4;
        level.setChunkForced(cx, cz, true);
        forcedChunk = net.minecraft.world.level.ChunkPos.asLong(cx, cz);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, 0);
        builder.define(FLAME, 8);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return Items.STONE;
    }

    public Mode mode() {
        return Mode.byId(entityData.get(MODE));
    }

    public int flameSequence() {
        return entityData.get(FLAME);
    }

    public Payload payload() {
        return Payload.of(getItem());
    }

    @Override
    protected double getDefaultGravity() {
        return switch (mode()) {
            case AUGMENTED -> 0.02;
            case ARTILLERY -> 0.08;
            case CANNONBALL -> payload().gravity();
        };
    }

    @Nullable
    private LivingEntity thrower() {
        return getOwner() instanceof LivingEntity living ? living : null;
    }

    private float powerBoost() {
        return mode() == Mode.ARTILLERY ? 1.6f : 1f;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        if (tickCount > MAX_LIFE) {
            land(level, position());
            return;
        }
        if (mode() == Mode.AUGMENTED) {
            if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 3, 0.15, 0.15, 0.15, 0.01);
            LivingEntity owner = thrower();
            for (LivingEntity victim : AbilityUtil.getNearbyEntities(owner, level, position(), 1.6)) {
                if (struck.add(victim.getUUID())) burn(level, victim, owner);
            }
        } else if (mode() == Mode.ARTILLERY && tickCount % 2 == 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 2, 0.1, 0.3, 0.1, 0.0);
        }
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        if (!super.canHitEntity(target) || struck.contains(target.getUUID())) return false;
        LivingEntity owner = thrower();
        return owner == null || !(target instanceof LivingEntity living) || !AllyUtil.areAllies(owner, living);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (!(level() instanceof ServerLevel level) || !(result.getEntity() instanceof LivingEntity victim)) return;
        if (!struck.add(victim.getUUID())) return;
        LivingEntity owner = thrower();
        if (mode() == Mode.AUGMENTED) {
            burn(level, victim, owner);
            return;
        }
        Payload payload = payload();
        float hit = damage * (payload == Payload.ARROW ? 1.3f : 1f);
        victim.hurt(Destruction.source(level, ModDamageTypes.IMPACT, owner == null ? this : owner, victim), hit);
        Vec3 push = getDeltaMovement().normalize().scale(0.35 + 0.4 * charge);
        victim.push(push.x, 0.15, push.z);

        if ((payload == Payload.ARROW || payload == Payload.DENSE) && entityBudget-- > 0) {
            setDeltaMovement(getDeltaMovement().scale(0.85));
            return;
        }
        land(level, result.getLocation());
    }

    private void burn(ServerLevel level, LivingEntity victim, @Nullable LivingEntity owner) {
        victim.hurt(Destruction.source(level, ModDamageTypes.FIRE, owner == null ? this : owner, victim), damage);
        victim.igniteForSeconds(8);
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        if (!(level() instanceof ServerLevel level)) return;
        BlockPos pos = result.getBlockPos();
        BlockState state = level.getBlockState(pos);

        if (mode() == Mode.AUGMENTED) {
            if (griefing && blockBudget > 0 && breakable(state, level, pos, AUGMENTED_BREAKABLE)) {
                blockBudget--;
                level.destroyBlock(pos, false, this);
                LivingEntity owner = thrower();
                level.explode(owner == null ? this : owner, ModDamageTypes.source(level, ModDamageTypes.FIRE, owner), null,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.6f, true, Level.ExplosionInteraction.MOB);
                return;
            }
            land(level, result.getLocation());
            return;
        }

        Payload payload = payload();
        if (griefing && blockBudget > 0 && (payload == Payload.ARROW || payload == Payload.DENSE) && breakable(state, level, pos, 6f)) {
            blockBudget--;
            level.destroyBlock(pos, true, this);
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        land(level, result.getLocation().add(Vec3.atLowerCornerOf(result.getDirection().getNormal()).scale(0.2)), result.getDirection());
    }

    private static boolean breakable(BlockState state, ServerLevel level, BlockPos pos, float maxResistance) {
        float hardness = state.getDestroySpeed(level, pos);
        return !state.isAir() && hardness >= 0 && state.getBlock().getExplosionResistance() < maxResistance;
    }

    private void land(ServerLevel level, Vec3 at) {
        land(level, at, Direction.UP);
    }

    private void land(ServerLevel level, Vec3 at, Direction face) {
        if (isRemoved()) return;
        LivingEntity owner = thrower();
        Entity source = owner == null ? this : owner;
        float boost = powerBoost();
        Level.ExplosionInteraction breaking = griefing ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;

        if (mode() == Mode.AUGMENTED) {
            level.explode(source, ModDamageTypes.source(level, ModDamageTypes.FIRE, owner), null, at.x, at.y, at.z,
                    3f + 2f * charge, griefing, breaking);
            igniteAround(level, at, 4.5, owner);
            discard();
            return;
        }

        switch (payload()) {
            case TNT -> level.explode(source, at.x, at.y, at.z, 4f * (0.75f + 0.5f * charge) * boost, breaking);
            case LAVA -> {
                BlockPos spill = BlockPos.containing(at);
                if (griefing && level.getBlockState(spill).canBeReplaced()) {
                    level.setBlockAndUpdate(spill, Blocks.LAVA.defaultBlockState());
                } else {
                    igniteAround(level, at, 3.5, owner);
                }
                level.playSound(null, spill, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.2f, 0.8f);
                drop(level, at, new ItemStack(Items.BUCKET));
            }
            case FIRE_CHARGE -> {
                level.explode(source, ModDamageTypes.source(level, ModDamageTypes.FIRE, owner), null, at.x, at.y, at.z,
                        2.5f * boost, griefing, griefing ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
                igniteAround(level, at, 4.5 * boost, owner);
                if (griefing) scatterFire(level, at, 3.5 * boost);
            }
            case ARROW -> {
                level.playSound(null, BlockPos.containing(at), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1f, 0.6f);
                if (mode() == Mode.ARTILLERY) level.explode(source, at.x, at.y, at.z, 2f, Level.ExplosionInteraction.NONE);
                drop(level, at, getItem());
            }
            case DENSE -> {
                level.explode(source, at.x, at.y, at.z, (mode() == Mode.ARTILLERY ? 2.5f : 1f), Level.ExplosionInteraction.NONE);
                drop(level, at, getItem());
            }
            case LIGHT -> {
                level.explode(source, at.x, at.y, at.z, (1.2f + charge) * boost,
                        griefing ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
                drop(level, at, getItem());
            }
        }
        discard();
    }

    private void igniteAround(ServerLevel level, Vec3 at, double radius, @Nullable LivingEntity owner) {
        for (LivingEntity near : AbilityUtil.getNearbyEntities(owner, level, at, radius)) {
            near.igniteForSeconds(6);
            near.hurt(Destruction.source(level, ModDamageTypes.FIRE, owner == null ? this : owner, near), damage * 0.35f);
        }
    }

    private static void scatterFire(ServerLevel level, Vec3 at, double radius) {
        for (BlockPos pos : AbilityUtil.getBlocksInCircle(level, at, radius)) {
            if (level.random.nextFloat() > 0.35f) continue;
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos p = pos.offset(0, dy, 0);
                if (level.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(level, p, Direction.UP)) {
                    level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
                    break;
                }
            }
        }
    }

    private void drop(ServerLevel level, Vec3 at, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(level, at.x, at.y + 0.2, at.z, stack.copy());
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (forcedChunk != Long.MIN_VALUE && level() instanceof ServerLevel level) {
            level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(forcedChunk), net.minecraft.world.level.ChunkPos.getZ(forcedChunk), false);
            forcedChunk = Long.MIN_VALUE;
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Mode", entityData.get(MODE));
        tag.putFloat("Charge", charge);
        tag.putFloat("Damage", damage);
        tag.putBoolean("Griefing", griefing);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(MODE, tag.getInt("Mode"));
        charge = tag.getFloat("Charge");
        damage = tag.getFloat("Damage");
        griefing = tag.getBoolean("Griefing");
    }
}
