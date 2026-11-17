package de.jakob.lotm.entity.custom.ability_entities.hanged_man_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RisenShadowEntity extends PathfinderMob {

    public static final int LIFETIME = 80;
    public static final ResourceLocation SEVERED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "severed_shadow");
    private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(RisenShadowEntity.class, EntityDataSerializers.INT);

    private Vec3 anchor;

    public RisenShadowEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOST, -1);
    }

    public void bindTo(LivingEntity host) {
        entityData.set(HOST, host.getId());
        anchor = host.position();
    }

    @Nullable
    public LivingEntity host() {
        return level().getEntity(entityData.get(HOST)) instanceof LivingEntity living ? living : null;
    }

    public float riseProgress(float partialTick) {
        return Math.min(1f, (tickCount + partialTick) / 12f);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity host = host();
        if (host != null) {
            Vec3 behind = host.position().subtract(host.getLookAngle().multiply(1, 0, 1).normalize().scale(0.9));
            setPos(behind.x, host.getY(), behind.z);
            setYRot(host.getYRot());
            yBodyRot = host.yBodyRot;
            yHeadRot = host.yHeadRot;
        }
        if (level().isClientSide) return;
        if (host == null || !host.isAlive() || tickCount > LIFETIME) {
            if (level() instanceof ServerLevel level) FxHandler.play(level, "shadow_lurk_enter", position(), 1);
            discard();
            return;
        }
        if (anchor != null) {
            if (host.position().distanceToSqr(anchor) > 0.04) host.teleportTo(anchor.x, Math.min(host.getY(), anchor.y + 0.1), anchor.z);
            host.setDeltaMovement(0, Math.min(0, host.getDeltaMovement().y), 0);
            host.hurtMarked = true;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.getEntity() == null) return false;
        LivingEntity host = host();
        if (host == null) return false;
        if (level() instanceof ServerLevel level) {
            FxHandler.play(level, "shadow_curse_pulse", position(), 1);
            level.playSound(null, blockPosition(), SoundEvents.SCULK_SHRIEKER_BREAK, SoundSource.HOSTILE, 1f, 0.6f);
        }
        if (host instanceof Player player) {
            player.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityAndSync(0.04f, player);
            BeyonderData.reduceSpirituality(player, BeyonderData.getMaxSpirituality(player) * 0.06f);
        } else {
            AttributeInstance maxHealth = host.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                AttributeModifier existing = maxHealth.getModifier(SEVERED);
                double current = existing == null ? 0 : existing.amount();
                maxHealth.removeModifier(SEVERED);
                maxHealth.addPermanentModifier(new AttributeModifier(SEVERED, Math.max(-0.5, current - 0.1), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                if (host.getHealth() > host.getMaxHealth()) host.setHealth(host.getMaxHealth());
                if (level() instanceof ServerLevel level) {
                    ServerScheduler.scheduleDelayed(20 * 60, () -> maxHealth.removeModifier(SEVERED), level);
                }
            }
        }
        hurtTime = 10;
        hurtDuration = 10;
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
