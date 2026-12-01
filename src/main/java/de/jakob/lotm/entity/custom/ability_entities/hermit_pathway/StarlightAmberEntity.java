package de.jakob.lotm.entity.custom.ability_entities.hermit_pathway;

import de.jakob.lotm.beyonders.abilities.hermit.HermitControl;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.FxHandler;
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
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class StarlightAmberEntity extends Entity {

    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(StarlightAmberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(StarlightAmberEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(StarlightAmberEntity.class, EntityDataSerializers.FLOAT);

    public StarlightAmberEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public StarlightAmberEntity(Level level, LivingEntity held) {
        this(ModEntities.STARLIGHT_AMBER.get(), level);
        entityData.set(HELD, held.getId());
        entityData.set(WIDTH, held.getBbWidth());
        entityData.set(HEIGHT, held.getBbHeight());
        setPos(held.position());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HELD, -1);
        builder.define(WIDTH, 0.6f);
        builder.define(HEIGHT, 1.8f);
    }

    public float heldWidth() { return entityData.get(WIDTH); }
    public float heldHeight() { return entityData.get(HEIGHT); }

    @Override
    public void tick() {
        super.tick();
        Entity held = level().getEntity(entityData.get(HELD));
        if (held != null) setPos(held.position());
        if (level().isClientSide) return;
        if (!(held instanceof LivingEntity living) || !living.isAlive() || !HermitControl.isHeld(living, HermitControl.Kind.AMBER)) {
            shatter();
        }
    }

    public void shatter() {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        FxHandler.play(level, "hermit_amber_shatter", position().add(0, heldHeight() * 0.5, 0), Math.max(0.8, heldHeight() / 1.8));
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4f, 0.8f);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.3f);
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
