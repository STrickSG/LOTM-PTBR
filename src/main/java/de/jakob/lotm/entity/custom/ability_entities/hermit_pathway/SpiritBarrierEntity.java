package de.jakob.lotm.entity.custom.ability_entities.hermit_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SpiritBarrierEntity extends Entity {

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SpiritBarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpiritBarrierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LAST_HIT = SynchedEntityData.defineId(SpiritBarrierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(SpiritBarrierEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public SpiritBarrierEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public SpiritBarrierEntity(Level level, LivingEntity owner, Vec3 at, float radius, int life) {
        this(ModEntities.SPIRIT_BARRIER.get(), level);
        setPos(at);
        entityData.set(RADIUS, radius);
        entityData.set(LIFE, life);
        entityData.set(OWNER, Optional.of(owner.getUUID()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 4f);
        builder.define(LIFE, 400);
        builder.define(LAST_HIT, -100);
        builder.define(OWNER, Optional.empty());
    }

    public float radius() { return entityData.get(RADIUS); }
    public int life() { return entityData.get(LIFE); }
    public int lastHit() { return entityData.get(LAST_HIT); }

    private boolean friendly(Entity e) {
        UUID owner = entityData.get(OWNER).orElse(null);
        if (owner == null) return false;
        if (e.getUUID().equals(owner)) return true;
        if (!(level() instanceof ServerLevel server)) return false;
        Entity o = server.getEntity(owner);
        return o instanceof LivingEntity ownerLiving && e instanceof LivingEntity living && AllyUtil.areAllies(ownerLiving, living);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerLevel level = (ServerLevel) level();
        if (tickCount >= life()) {
            FxHandler.play(level, "hermit_barrier_fade", position(), radius() / 4f);
            discard();
            return;
        }
        float r = radius();
        Vec3 c = position();
        AABB box = new AABB(c, c).inflate(r + 1.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (friendly(e) || e.isSpectator()) continue;
            Vec3 d = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(c);
            double dist = d.length();
            if (dist > r + 0.6) continue;
            Vec3 out = dist < 0.01 ? new Vec3(1, 0, 0) : d.normalize();
            e.setDeltaMovement(out.scale(0.55).add(0, 0.15, 0));
            e.hurtMarked = true;
            touched(level, c.add(out.scale(r)));
        }
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box)) {
            if (p.getOwner() != null && friendly(p.getOwner())) continue;
            Vec3 d = p.position().subtract(c);
            Vec3 next = p.position().add(p.getDeltaMovement()).subtract(c);
            if (d.length() >= r - 0.3 && next.length() < r + 0.3) {
                touched(level, c.add(d.normalize().scale(r)));
                p.discard();
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity attacker = event.getSource().getEntity();
        Vec3 from = attacker != null ? attacker.position().add(0, attacker.getBbHeight() * 0.5, 0) : event.getSource().getSourcePosition();
        if (from == null) return;
        Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
        for (SpiritBarrierEntity barrier : level.getEntitiesOfClass(SpiritBarrierEntity.class, victim.getBoundingBox().inflate(8))) {
            if (!barrier.isAlive() || !barrier.friendly(victim)) continue;
            if (attacker != null && barrier.friendly(attacker)) continue;
            Vec3 c = barrier.position();
            float r = barrier.radius();
            if (at.distanceTo(c) > r || from.distanceTo(c) <= r) continue;
            Vec3 out = from.subtract(c);
            barrier.touched(level, out.lengthSqr() < 1.0E-4 ? c : c.add(out.normalize().scale(r)));
            event.setCanceled(true);
            return;
        }
    }

    private void touched(ServerLevel level, Vec3 at) {
        if (tickCount - lastHit() < 4) return;
        entityData.set(LAST_HIT, tickCount);
        FxHandler.play(level, "hermit_barrier_ripple", at, 1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8f, 1.6f);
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
