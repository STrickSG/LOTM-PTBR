package de.jakob.lotm.entity.custom.ability_entities.red_priest_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.acting.method.ActingDetectors;
import de.jakob.lotm.combat.TargetLock;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.PerformantExplosion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HunterTrapEntity extends Entity implements TargetLock.Grip {

    public enum Kind {
        EXPLOSIVE, SNARE, POISON;

        public static Kind byId(int id) {
            Kind[] values = values();
            return id >= 0 && id < values.length ? values[id] : EXPLOSIVE;
        }
    }

    public static final int ARM_TICKS = 20;
    public static final int SNARE_TICKS = 60;
    public static final int POISON_TICKS = 60;
    private static final double TRIGGER_RADIUS = 1.35;
    private static final ResourceLocation SNARE_SPEED = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hunter_snare_speed");
    private static final ResourceLocation SNARE_JUMP = ResourceLocation.fromNamespaceAndPath(LOTMCraft.MOD_ID, "hunter_snare_jump");

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(HunterTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(HunterTrapEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(HunterTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SPRUNG_AT = SynchedEntityData.defineId(HunterTrapEntity.class, EntityDataSerializers.INT);

    private static final Map<UUID, Integer> COUNTS = new ConcurrentHashMap<>();

    private int lifetime = 20 * 60;
    private float damage = 5f;
    private boolean griefing;
    private boolean counted;

    public HunterTrapEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public HunterTrapEntity(Level level, LivingEntity owner, Kind kind, float damage, int lifetime) {
        this(ModEntities.HUNTER_TRAP.get(), level);
        entityData.set(KIND, kind.ordinal());
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        this.damage = damage;
        this.lifetime = lifetime;
        this.griefing = BeyonderData.isGriefingEnabled(owner);
        setYRot(owner.getYRot());
    }

    public static int liveTraps(UUID owner) {
        return COUNTS.getOrDefault(owner, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(OWNER, Optional.empty());
        builder.define(VICTIM, -1);
        builder.define(SPRUNG_AT, -1);
    }

    public Kind kind() {
        return Kind.byId(entityData.get(KIND));
    }

    @Nullable
    public UUID ownerId() {
        return entityData.get(OWNER).orElse(null);
    }

    public int victimId() {
        return entityData.get(VICTIM);
    }

    public int sprungAt() {
        return entityData.get(SPRUNG_AT);
    }

    public boolean isArmed() {
        return tickCount >= ARM_TICKS;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        UUID owner = ownerId();
        if (!level().isClientSide && owner != null && !counted) {
            COUNTS.merge(owner, 1, Integer::sum);
            counted = true;
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (level().isClientSide) return;
        UUID owner = ownerId();
        if (owner != null && counted) {
            COUNTS.computeIfPresent(owner, (k, v) -> v <= 1 ? null : v - 1);
            counted = false;
        }
        releaseVictim();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;

        if (sprungAt() >= 0) {
            holdVictim(level);
            return;
        }
        if (tickCount > lifetime) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.1, getZ(), 6, 0.2, 0.05, 0.2, 0.01);
            discard();
            return;
        }
        if (!isArmed()) return;

        LivingEntity owner = owner(level);
        List<LivingEntity> victims = new java.util.ArrayList<>(AbilityUtil.getNearbyEntities(owner, level, position().add(0, 0.4, 0), TRIGGER_RADIUS));
        UUID ownerId = ownerId();
        victims.removeIf(e -> e.getUUID().equals(ownerId) || e.isSpectator());
        if (victims.isEmpty()) return;
        spring(level, owner, victims);
    }

    @Nullable
    private LivingEntity owner(ServerLevel level) {
        UUID id = ownerId();
        if (id == null) return null;
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    private void spring(ServerLevel level, @Nullable LivingEntity owner, List<LivingEntity> victims) {
        entityData.set(SPRUNG_AT, tickCount);
        if (owner instanceof ServerPlayer sp && !victims.isEmpty() && BeyonderData.isBeyonder(sp)) {
            sp.getData(ModAttachments.ACTING_STATE).misc.putLong("m_trap_sprung", level.getGameTime());
            ActingDetectors.event(sp, "trap_sprung", victims.get(0));
        }
        Vec3 pos = position();
        switch (kind()) {
            case EXPLOSIVE -> {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0f, 1.0f);
                if (griefing) PerformantExplosion.blocksOnly(level, owner, pos, 4, true, Explosion.BlockInteraction.DESTROY_WITH_DECAY);
                for (LivingEntity victim : victims) {
                    victim.hurt(Destruction.source(level, ModDamageTypes.IMPACT, owner, victim), damage);
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 5, 3));
                }
                discard();
            }
            case SNARE -> {
                LivingEntity victim = victims.getFirst();
                entityData.set(VICTIM, victim.getId());
                pin(victim, true);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 1.2f, 0.6f);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 1.2f, 0.8f);
            }
            case POISON -> {
                for (LivingEntity victim : victims) {
                    victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 1));
                    victim.hurt(Destruction.source(level, ModDamageTypes.IMPACT, owner, victim), damage * 0.3f);
                }
                FxHandler.play(level, "hunter_trap_venom", pos, 1);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SLIME_ATTACK, SoundSource.BLOCKS, 1f, 0.6f);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SPIDER_STEP, SoundSource.BLOCKS, 1f, 1.4f);
                discard();
            }
        }
    }

    private void holdVictim(ServerLevel level) {
        Entity entity = level.getEntity(victimId());
        boolean done = tickCount - sprungAt() >= SNARE_TICKS;
        if (!(entity instanceof LivingEntity victim) || !victim.isAlive() || done || victim.distanceToSqr(this) > 9) {
            if (done) level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1f, 0.6f);
            discard();
            return;
        }
        pin(victim, false);
    }

    private void pin(LivingEntity victim, boolean first) {
        if (first) {
            addModifier(victim.getAttribute(Attributes.MOVEMENT_SPEED), SNARE_SPEED);
            addModifier(victim.getAttribute(Attributes.JUMP_STRENGTH), SNARE_JUMP);
        }
        Vec3 motion = victim.getDeltaMovement();
        victim.setDeltaMovement(0, Math.min(0, motion.y), 0);
        victim.hurtMarked = true;
    }

    private static void addModifier(@Nullable AttributeInstance attribute, ResourceLocation id) {
        if (attribute == null || attribute.hasModifier(id)) return;
        attribute.addTransientModifier(new AttributeModifier(id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public boolean isHolding(Entity entity) {
        return sprungAt() >= 0 && victimId() == entity.getId();
    }

    @Override
    public UUID holderId() {
        return ownerId();
    }

    @Override
    public void letGo() {
        discard();
    }

    private void releaseVictim() {
        if (!(level() instanceof ServerLevel level) || victimId() < 0) return;
        if (level.getEntity(victimId()) instanceof LivingEntity victim) {
            AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(SNARE_SPEED);
            AttributeInstance jump = victim.getAttribute(Attributes.JUMP_STRENGTH);
            if (jump != null) jump.removeModifier(SNARE_JUMP);
        }
        entityData.set(VICTIM, -1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 48 * 48;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
