package de.jakob.lotm.entity.custom.mother;

import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class GolemBoulderEntity extends Projectile {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(GolemBoulderEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(GolemBoulderEntity.class, EntityDataSerializers.FLOAT);
    private static final double GRAVITY = 0.045;
    private float damage = 10f;
    private boolean debris = false;

    public GolemBoulderEntity(EntityType<? extends GolemBoulderEntity> type, Level level) {
        super(type, level);
    }

    public GolemBoulderEntity(Level level, MotherGolemEntity golem, BlockState block, float damage) {
        this(ModEntities.GOLEM_BOULDER.get(), level);
        setOwner(golem);
        entityData.set(BLOCK, block);
        this.damage = damage;
    }

    public static GolemBoulderEntity debris(ServerLevel level, Vec3 at, BlockState block, Vec3 velocity, float scale) {
        GolemBoulderEntity rock = new GolemBoulderEntity(ModEntities.GOLEM_BOULDER.get(), level);
        rock.entityData.set(BLOCK, block);
        rock.entityData.set(SCALE, scale);
        rock.debris = true;
        rock.damage = 0;
        rock.setPos(at.x, at.y, at.z);
        rock.setDeltaMovement(velocity);
        level.addFreshEntity(rock);
        return rock;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(BLOCK, Blocks.COBBLESTONE.defaultBlockState());
        builder.define(SCALE, 1f);
    }

    public float getScale() {
        return entityData.get(SCALE);
    }

    public BlockState getBlock() {
        return entityData.get(BLOCK);
    }

    public void aimAt(Vec3 target) {
        Vec3 delta = target.subtract(position());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double ticks = Math.max(8, horizontal / 1.1);
        double vy = (delta.y + 0.5 * GRAVITY * ticks * ticks) / ticks;
        setDeltaMovement(delta.x / ticks, vy, delta.z / ticks);
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved()) return;
        }
        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        setDeltaMovement(motion.x * 0.99, motion.y - GRAVITY, motion.z * 0.99);
        if (tickCount > 120) discard();
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        if (debris || !super.canHitEntity(target) || !(target instanceof LivingEntity living)) return false;
        return !(getOwner() instanceof MotherGolemEntity golem) || golem.isFoe(living);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (level() instanceof ServerLevel level && result.getEntity() instanceof LivingEntity living) {
            Entity owner = getOwner();
            living.hurt(ModDamageTypes.source(level, ModDamageTypes.IMPACT, owner), damage);
            Vec3 push = getDeltaMovement().normalize().scale(0.6);
            living.setDeltaMovement(living.getDeltaMovement().add(push.x, 0.3, push.z));
            living.hurtMarked = true;
        }
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            BlockState block = getBlock();
            float scale = getScale();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), getX(), getY() + 0.5, getZ(), (int) (40 * scale), 0.4 * scale, 0.4 * scale, 0.4 * scale, 0.15);
            if (!debris || random.nextInt(3) == 0)
                level.playSound(null, blockPosition(), block.getSoundType().getBreakSound(), SoundSource.HOSTILE, 1.5f, 0.6f);
            discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Boulder", NbtUtils.writeBlockState(getBlock()));
        tag.putFloat("Damage", damage);
        tag.putFloat("Scale", getScale());
        tag.putBoolean("Debris", debris);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Boulder"))
            entityData.set(BLOCK, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Boulder")));
        damage = tag.getFloat("Damage");
        if (tag.contains("Scale")) entityData.set(SCALE, tag.getFloat("Scale"));
        debris = tag.getBoolean("Debris");
    }
}
