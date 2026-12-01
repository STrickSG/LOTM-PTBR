package de.jakob.lotm.entity.custom.ability_entities.hermit_pathway;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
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

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class StarDomeEntity extends Entity {

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(StarDomeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(StarDomeEntity.class, EntityDataSerializers.INT);

    private static final Set<StarDomeEntity> LIVE = ConcurrentHashMap.newKeySet();

    public StarDomeEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public StarDomeEntity(Level level, Vec3 at, float radius, int life) {
        this(ModEntities.STAR_DOME.get(), level);
        setPos(at);
        entityData.set(RADIUS, radius);
        entityData.set(LIFE, life);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 6f);
        builder.define(LIFE, 600);
    }

    public float radius() { return entityData.get(RADIUS); }
    public int life() { return entityData.get(LIFE); }

    public boolean inside(Vec3 pos) {
        return pos.distanceToSqr(position()) <= radius() * radius() && pos.y >= getY() - 1.5;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) LIVE.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        LIVE.remove(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerLevel level = (ServerLevel) level();
        if (tickCount >= life()) {
            FxHandler.play(level, "hermit_star_dome_fade", position(), radius() / 6f);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
            discard();
            return;
        }
        float r = radius();
        AABB box = getBoundingBox().inflate(r + 2);
        if (tickCount % 10 == 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> inside(e.position()))) {
                e.addEffect(new MobEffectInstance(ModEffects.CONCEALMENT, 25, 0, false, false, false));
            }
        }
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box)) {
            Entity owner = p.getOwner();
            if (owner != null && inside(owner.position())) continue;
            Vec3 next = p.position().add(p.getDeltaMovement());
            if (!inside(p.position()) && inside(next)) {
                FxHandler.play(level, "hermit_barrier_ripple", p.position(), 0.8);
                p.discard();
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (LIVE.isEmpty()) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker == null) return;
        LivingEntity victim = event.getEntity();
        for (StarDomeEntity dome : LIVE) {
            if (dome.level() != victim.level()) continue;
            if (dome.inside(victim.position()) && !dome.inside(attacker.position())) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
