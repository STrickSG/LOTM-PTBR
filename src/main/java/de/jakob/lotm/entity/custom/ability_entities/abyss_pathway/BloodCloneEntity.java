package de.jakob.lotm.entity.custom.ability_entities.abyss_pathway;

import de.jakob.lotm.particle.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Blood clone: trembles for LIFETIME ticks, explodes (a local burst of blood) and strikes
 * with a DIRECTIONAL splash (see BloodSprayEffect).
 */
public class BloodCloneEntity extends LivingEntity {
    /** 20 ticks = 1 second until the explosion */
    public static final int LIFETIME = 20;
    /** How many ticks after the explosion the splash waves continue (0 = a single strike) */
    public static final int POST_TICKS = 14;
    /** Directional splash settings (cone angle, reach, density...). */
    public static final BloodSprayEffect.Settings SPRAY = new BloodSprayEffect.Settings();

    private double sprayDirX;
    private double sprayDirZ;
    private boolean sprayDirSet;

    public BloodCloneEntity(EntityType<? extends BloodCloneEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Splash direction (horizontal, need not be normalised). Optional: default is behind the entity (opposite to its facing). */
    public void setSprayDirection(double dx, double dz) {
        double len = Math.hypot(dx, dz);
        if (len > 1.0E-6) {
            this.sprayDirX = dx / len;
            this.sprayDirZ = dz / len;
            this.sprayDirSet = true;
        }
    }

    private void resolveSprayDirection() {
        if (this.sprayDirSet) {
            return;
        }
        double yaw = Math.toRadians(this.getYRot());
        this.sprayDirX = Math.sin(yaw);
        this.sprayDirZ = -Math.cos(yaw);
    }

    @Override
    public void tick() {
        // super.tick() is deliberately not called: the clone stands still, no physics needed.
        if (this.level().isClientSide) {
            return;
        }
        ServerLevel level = (ServerLevel) this.level();

        if (this.tickCount == LIFETIME) {
            explode(level);
            if (POST_TICKS <= 0) {
                this.discard();
            }
            return;
        }
        if (this.tickCount > LIFETIME + POST_TICKS) {
            this.discard();
            return;
        }
        if (this.tickCount > LIFETIME) {
            // prolonged splash: waves every 2 ticks, weaker, in the same direction
            int t = this.tickCount - LIFETIME;
            if (t % 2 == 0) {
                float power = 1.0F - t / (float) POST_TICKS;
                BloodSprayEffect.spawn(level, getX(), getY(), getZ(), sprayDirX, sprayDirZ, power * 0.7, SPRAY);
            }
            return;
        }

        // Blood seeps from the trembling body: the closer the explosion, the thicker
        int drips = 1 + this.tickCount / 4;
        level.sendParticles(ModParticles.BLOOD_DROP.get(),
                getX(), getY() + 1.0, getZ(), drips, 0.25, 0.6, 0.25, 0.01);
        if (this.tickCount % 2 == 0) {
            level.sendParticles(ModParticles.BLOOD_MIST.get(),
                    getX(), getY() + 0.9, getZ(), 1, 0.25, 0.6, 0.25, 0.004);
        }
    }

    /** Body explosion: a small local burst in place + the main directional strike. */
    private void explode(ServerLevel level) {
        RandomSource rnd = this.getRandom();
        double x = getX();
        double z = getZ();
        double baseY = getY();
        double cy = baseY + 0.9;

        // Local burst: the body bursts in place (drops, mist, splats around)
        level.sendParticles(ModParticles.BLOOD_DROP.get(), x, cy, z, 150, 0.3, 0.5, 0.3, 0.3);
        level.sendParticles(ModParticles.BLOOD_MIST.get(), x, cy, z, 40, 0.6, 0.8, 0.6, 0.06);
        level.sendParticles(ModParticles.BLOOD_SPLAT.get(), x, baseY + 0.02, z, 25, 1.2, 0.0, 1.2, 0.0);

        // Main directional splash
        resolveSprayDirection();
        BloodSprayEffect.spawn(level, x, baseY, z, sprayDirX, sprayDirZ, 1.0, SPRAY);

    }

    // ---- The clone is invulnerable, not clickable and interacts with nothing ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // can only be killed with /kill and the void
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public void push(Entity entity) {}
    @Override protected void doPush(Entity entity) {}

    // ---- Required LivingEntity methods (the clone has no equipment) ----

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
