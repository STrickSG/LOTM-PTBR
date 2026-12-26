package de.jakob.lotm.entity.custom.projectiles;

import com.lowdragmc.photon.client.fx.EntityEffectExecutor;
import com.lowdragmc.photon.client.fx.FX;
import com.lowdragmc.photon.client.fx.FXHelper;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.aratrail.AraTrailEmitter;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.item.ModItems;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.function.Consumer;

public class WaterBoltEntity extends AbstractArrow {

    private final Level level;
    private LivingEntity owner;
    private final double damage;
    private final boolean griefing;

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(WaterBoltEntity.class, EntityDataSerializers.FLOAT);

    Vec3 lastPos = null;
    Double blocksPerTick = null;

    private int ticks = 0;
    private boolean destructive;
    private EntityEffectExecutor executor;
    private double knockback;
    private Consumer<LivingEntity> onHit;
    private Consumer<Vec3> onImpact;

    public WaterBoltEntity(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
        this.level = level;
        this.owner = null;
        this.damage = 0;
        this.griefing = false;
        this.setSize(1.0f);
        init();
    }

    public WaterBoltEntity(Level level, LivingEntity owner, double damage, boolean griefing) {
        super(ModEntities.WATER_BOLT.get(), level);
        this.level = level;
        this.owner = owner;
        this.damage = damage;
        this.setOwner(owner);
        this.griefing = griefing;
        this.setSize(1.0f);
        init();
    }

    public WaterBoltEntity(Level level, LivingEntity owner, double damage, boolean griefing, float size) {
        super(ModEntities.WATER_BOLT.get(), level);
        this.level = level;
        this.owner = owner;
        this.damage = damage;
        this.griefing = griefing;
        this.setSize(size);
        this.setBoundingBox(this.getBoundingBox().inflate(size));
        init();
    }

    private void init() {
        this.setNoGravity(true);
    }

    public void setKnockback(double knockback) {
        this.knockback = knockback;
    }

    public void setOnHit(Consumer<LivingEntity> onHit) {
        this.onHit = onHit;
    }

    public void setOnImpact(Consumer<Vec3> onImpact) {
        this.onImpact = onImpact;
    }

    public void setDestructive(boolean destructive) {
        this.destructive = destructive;
    }

    private void burst(Vec3 hit) {
        if (!destructive || !(level instanceof ServerLevel serverLevel)) return;
        destructive = false;
        Vec3 motion = getDeltaMovement();
        Vec3 at = motion.lengthSqr() > 1.0E-6 ? hit.subtract(motion.normalize().scale(0.8)) : hit;
        LivingEntity source = this.getOwner() instanceof LivingEntity livingOwner ? livingOwner : null;
        FxHandler.play(serverLevel, "explosion", at, 2.2);
        FxHandler.play(serverLevel, "water_bolt_hit", at, 3.0);
        serverLevel.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 3.0f, 0.7f);
        serverLevel.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, getSoundSource(), 3.0f, 0.6f);
        for (LivingEntity target : AbilityUtil.getNearbyEntities(source, serverLevel, at, 6)) {
            target.hurt(source != null ? ModDamageTypes.source(level, ModDamageTypes.WATER, source) : ModDamageTypes.source(level, ModDamageTypes.WATER), (float) (damage * 1.6));
            Vec3 push = target.position().subtract(at).normalize().scale(1.4);
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.5, push.z));
            target.hurtMarked = true;
        }
        if (griefing) {
            for (BlockPos pos : AbilityUtil.getBlocksInSphereRadius(serverLevel, at, 3, true)) {
                if (level.getBlockState(pos).getDestroySpeed(level, pos) < 0) continue;
                level.setBlockAndUpdate(pos, random.nextInt(4) == 0 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
        }
        if (source == null) return;
        int bolts = 18;
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < bolts; i++) {
            double y = 1 - (i + 0.5) * 2.0 / bolts;
            double r = Math.sqrt(1 - y * y);
            double theta = golden * i;
            Vec3 direction = new Vec3(Math.cos(theta) * r, y * 0.6 + 0.15, Math.sin(theta) * r).normalize();
            WaterBoltEntity bolt = new WaterBoltEntity(level, source, damage * 0.6, false, 0.6f);
            bolt.setOwner(source);
            Vec3 start = at.add(direction.scale(0.6));
            bolt.setPos(start.x, start.y, start.z);
            bolt.shoot(direction.x, direction.y, direction.z, 1.8f, 0);
            level.addFreshEntity(bolt);
        }
    }

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(1.0f, .95f, .95f), 2.0f);

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();

        if(!level().isClientSide) {
            return;
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "water_bolt");
        FX fx = FXHelper.getFX(id);

        executor = new EntityEffectExecutor(fx, level(), this, EntityEffectExecutor.AutoRotate.NONE);
        executor.setForcedDeath(true);
        float scale = Math.max(0.8F, getSize());
        executor.setScale(scale, scale, scale);
        executor.setOffset(0, getBbHeight() / 2 - getEyeHeight(), 0);
        if (getDeltaMovement().lengthSqr() > 1.0E-6) executor.setRotation(FxHandler.pointing(getDeltaMovement()));

        try {
            executor.start();
        } catch (ConcurrentModificationException | NullPointerException ignored) {

        }
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        super.lerpMotion(x, y, z);
        if (executor != null && executor.getRuntime() != null && !(x * x + y * y + z * z < 1.0E-6)) {
            executor.getRuntime().getRoot().updateRotation(FxHandler.pointing(new Vec3(x, y, z)));
        }
    }

    @Override
    public void setOwner(@Nullable Entity entity) {
        super.setOwner(entity);
        if (entity instanceof LivingEntity living) {
            this.owner = living;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if(level.isClientSide)
            return;

        ticks++;
        if(ticks > 20 * 8) {
            this.onHitBlock(new BlockHitResult(this.position(), this.getDirection(), BlockPos.containing(this.position()), false));
            return;
        }

        blocksPerTick = lastPos != null ? lastPos.distanceTo(position()) : null;
        lastPos = position();
    }

    private void splash(Vec3 at) {
        if (level instanceof ServerLevel serverLevel) {
            FxHandler.play(serverLevel, "water_bolt_hit", at, Math.max(1.0, getSize()));
            serverLevel.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, getSoundSource(), 1.2f, 0.9f);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (onImpact != null && !level.isClientSide) onImpact.accept(result.getLocation());
        splash(result.getLocation());
        burst(result.getLocation());
        this.discard();
        if(!(result.getEntity() instanceof LivingEntity target) || result.getEntity() == owner)
            return;

        // check if the owner exists before - to not crash
        if (this.getOwner() instanceof LivingEntity livingOwner) {
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER, livingOwner), (float) damage);
        } else {
            target.hurt(ModDamageTypes.source(level, ModDamageTypes.WATER), (float) damage);
        }

        if (knockback > 0) {
            Vec3 push = getDeltaMovement().multiply(1, 0, 1).normalize().scale(knockback);
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.35, push.z));
            target.hurtMarked = true;
        }
        if (onHit != null) onHit.accept(target);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (onImpact != null && !level.isClientSide) onImpact.accept(result.getLocation());
        if (!level.isClientSide) splash(result.getLocation());
        burst(result.getLocation());
        this.discard();
        if(griefing && level instanceof ServerLevel serverLevel) {
            List<BlockPos> waterBlocks = AbilityUtil.getBlocksInSphereRadius(serverLevel, result.getBlockPos().getCenter(), 2, true);
            for(BlockPos pos : waterBlocks) {
                if (level.getBlockState(pos).isAir() || level.getBlockState(pos).getBlock() == Blocks.WATER)
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            }
        }
    }



    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE, 1.0f);
    }

    public void setSize(float size) {
        this.entityData.set(SIZE, size);
    }

    public float getSize() {
        return this.entityData.get(SIZE);
    }

    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.FOOL_Card.get());
    }

    @Override
    protected boolean tryPickup(Player player) {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("Size", this.getSize());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setSize(compound.getFloat("Size"));
    }
}
