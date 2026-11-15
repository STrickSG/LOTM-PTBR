package de.jakob.lotm.entity.custom.ability_entities.justiciar_pathway;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.network.packets.handlers.ClientHandler;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.RingEffectManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.UUID;

public class JudgmentSwordEntity extends Entity {

    private static final EntityDataAccessor<Float> DAMAGE =
            SynchedEntityData.defineId(JudgmentSwordEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(JudgmentSwordEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> TARGET_UUID =
            SynchedEntityData.defineId(JudgmentSwordEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(JudgmentSwordEntity.class, EntityDataSerializers.INT);

    public static final int HOVER_TICKS = 14;
    public static final int LINGER_TICKS = 40;
    public static final double HOVER_HEIGHT = 15;

    private static final DustParticleOptions GOLD_DUST =
            new DustParticleOptions(new Vector3f(1.0f, 0.82f, 0.35f), 1.6f);
    private static final DustParticleOptions WHITE_DUST =
            new DustParticleOptions(new Vector3f(1.0f, 0.97f, 0.85f), 1.2f);

    private Ability ability;
    boolean hasHitGround = false;
    int lifeTime = 0;
    private int impactTick = -1;
    private double groundY = Double.NaN;

    public JudgmentSwordEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        setDamage(10.0F);
        setOwnerUUID(Optional.empty());
        setTargetUUID(Optional.empty());
    }

    public JudgmentSwordEntity(Level level, Vec3 position, float damage,
                                LivingEntity owner, LivingEntity target, Ability ability) {
        this(ModEntities.JUDGMENT_SWORD.get(), level);
        this.setPos(position);
        this.setDamage(damage);
        this.ability = ability;
        if (owner != null) setOwnerUUID(Optional.of(owner.getUUID()));
        if (target != null) {
            setTargetUUID(Optional.of(target.getUUID()));
            entityData.set(TARGET_ID, target.getId());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DAMAGE, 10.0F);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(TARGET_UUID, Optional.empty());
        builder.define(TARGET_ID, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setDamage(tag.getFloat("Damage"));
        if (tag.contains("OwnerUUID")) setOwnerUUID(Optional.of(tag.getUUID("OwnerUUID")));
        if (tag.contains("TargetUUID")) setTargetUUID(Optional.of(tag.getUUID("TargetUUID")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", getDamage());
        if (getOwnerUUID() != null) tag.putUUID("OwnerUUID", getOwnerUUID());
        if (getTargetUUID() != null) tag.putUUID("TargetUUID", getTargetUUID());
    }

    public void setDamage(float v) { entityData.set(DAMAGE, v); }
    public float getDamage()       { return entityData.get(DAMAGE); }

    public void setOwnerUUID(Optional<UUID> id) { entityData.set(OWNER_UUID, id); }
    public UUID getOwnerUUID() { return entityData.get(OWNER_UUID).orElse(null); }

    public void setTargetUUID(Optional<UUID> id) { entityData.set(TARGET_UUID, id); }
    public UUID getTargetUUID() { return entityData.get(TARGET_UUID).orElse(null); }

    private LivingEntity getOwner(ServerLevel lvl) {
        UUID id = getOwnerUUID();
        if (id == null) return null;
        Entity e = lvl.getEntity(id);
        return e instanceof LivingEntity le ? le : null;
    }

    private LivingEntity getTarget(ServerLevel lvl) {
        UUID id = getTargetUUID();
        if (id == null) return null;
        Entity e = lvl.getEntity(id);
        return e instanceof LivingEntity le ? le : null;
    }

    public Entity getTrackedTarget() {
        int id = entityData.get(TARGET_ID);
        return id < 0 ? null : level().getEntity(id);
    }

    public float getAge(float partialTick) {
        return lifeTime + partialTick;
    }

    public float getImpactAge(float partialTick) {
        return impactTick < 0 ? -1 : lifeTime - impactTick + partialTick;
    }

    public double getGroundY() {
        return groundY;
    }

    @Override
    public void tick() {
        super.tick();

        lifeTime++;
        if (impactTick >= 0 ? lifeTime > impactTick + LINGER_TICKS : lifeTime > 20 * 5) {
            discard();
            return;
        }

        if (impactTick >= 0) {
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide) {
                ServerLevel serverLevel = (ServerLevel) level();
                if (lifeTime - impactTick == 6) {
                    serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2.0f, 0.6f);
                }
                if ((lifeTime - impactTick) % 4 == 0 && lifeTime - impactTick < LINGER_TICKS - 10) {
                    serverLevel.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 2, 0.25, 2.5, 0.25, 0.02);
                }
            }
            return;
        }

        Entity target = getTrackedTarget();
        if (target != null && target.isAlive()) {
            groundY = target.getY();
        } else if (Double.isNaN(groundY)) {
            groundY = getY() - HOVER_HEIGHT;
        }

        if (lifeTime < HOVER_TICKS) {
            if (target != null && target.isAlive()) {
                double settle = 1.5 * (1 - Mth.clamp(lifeTime / (float) HOVER_TICKS, 0, 1));
                setPos(target.getX(), target.getY() + HOVER_HEIGHT + settle, target.getZ());
            }
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide) tickHoverServer((ServerLevel) level());
            return;
        }

        if (lifeTime == HOVER_TICKS) {
            setDeltaMovement(0, -2.4, 0);
            if (!level().isClientSide) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 3.0f, 0.6f);
            }
        } else {
            setDeltaMovement(getDeltaMovement().add(0, -1D, 0));
        }
        if (target != null && target.isAlive()) {
            setPos(target.getX(), getY(), target.getZ());
        }
        move(MoverType.SELF, getDeltaMovement());

        if (!level().isClientSide) {
            ((ServerLevel) level()).sendParticles(WHITE_DUST, getX(), getY() + 3, getZ(), 6, 0.3, 2.5, 0.3, 0);
        }

        if (onGround() && !hasHitGround) {
            hasHitGround = true;
            impactTick = lifeTime;
            groundY = getY();
            setDeltaMovement(Vec3.ZERO);

            if (level().isClientSide()) {
                ClientHandler.applyCameraShakeToPlayersInRadius(3f, 25, (ClientLevel) level(), position(), 50);
            } else {
                ServerLevel serverLevel = (ServerLevel) level();
                LivingEntity livingTarget = getTarget(serverLevel);
                if (livingTarget != null) {
                    livingTarget.setHealth(livingTarget.getHealth() - getDamage());
                    livingTarget.hurt(ModDamageTypes.source(serverLevel, ModDamageTypes.BEYONDER_GENERIC, getOwner(serverLevel)), 1);
                }

                spawnImpactEffects(serverLevel);

                if (ability != null) {
                    LivingEntity owner = getOwner(serverLevel);
                    if (owner != null) {
                        NeoForge.EVENT_BUS.post(new AbilityUsedEvent(serverLevel, position(), owner, ability,
                                ability.getInteractionFlags(), ability.getInteractionRadius(),
                                ability.getInteractionCacheTicks()));
                    }
                }
            }
        }
    }

    private void tickHoverServer(ServerLevel level) {
        if (lifeTime == 1) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 3.0f, 0.5f);
            level.playSound(null, getX(), groundY, getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0f, 0.7f);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4, getZ(), 40, 0.6, 2.5, 0.6, 0.15);
        }
        level.sendParticles(GOLD_DUST, getX(), getY() + 3.5, getZ(), 6, 1.4, 3.0, 1.4, 0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), groundY + 0.2, getZ(), 2, 2.0, 0.05, 2.0, 0.03);
        if (lifeTime == HOVER_TICKS - 4) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 2.0f, 0.5f);
        }
    }

    private void spawnImpactEffects(ServerLevel level) {
        Vec3 pos = position();
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 3.0f, 0.8f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 2.0f, 0.5f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 0.7f);

        RingEffectManager.createRingForAll(pos, 6, 30,
                1.0f, 0.96f, 0.72f, 0.85f, 1f, 3.5f, level);
        RingEffectManager.createRingForAll(pos.add(0, 0.1, 0), 11, 22,
                1.0f, 0.85f, 0.45f, 0.6f, 0.6f, 1.5f, level);

        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 1, pos.z, 2, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 0.5, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 6, pos.z, 80, 0.3, 6, 0.3, 0.05);
        for (int i = 0; i < 48; i++) {
            double a = i / 48.0 * Math.PI * 2;
            double dx = Math.cos(a), dz = Math.sin(a);
            level.sendParticles(ParticleTypes.END_ROD, pos.x + dx * 0.8, pos.y + 0.2, pos.z + dz * 0.8,
                    0, dx, 0.05, dz, 0.6);
            level.sendParticles(GOLD_DUST, pos.x + dx * 2.5, pos.y + 0.3, pos.z + dz * 2.5, 2, 0.4, 0.1, 0.4, 0);
        }
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 0.3, pos.z, 30, 1.5, 0.2, 1.5, 0.15);
    }

    private void spawnFallingBlocks(Level level, Vec3 startPos, BlockPos b) {
        if (random.nextInt(3) != 0) return;
        BlockState state = level.getBlockState(b);
        BlockState above = level.getBlockState(b.above());
        if (state.getCollisionShape(level, b).isEmpty() ||
                !above.getCollisionShape(level, b.above()).isEmpty()) return;

        Vec3 dir = new Vec3(b.getX() + 0.5 - startPos.x, 0, b.getZ() + 0.5 - startPos.z).normalize();
        FallingBlockEntity block = FallingBlockEntity.fall(level, b.above(), state);
        block.setDeltaMovement(new Vec3(dir.x, 1, dir.z).normalize().scale(0.65));
        block.disableDrop();
        block.hurtMarked = true;
    }

    @Override
    public boolean isNoGravity() {
        return false;
    }
}